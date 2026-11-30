package com.noctuai.loadbalancer.service

import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.exception.AnalyticControlResponseTimeoutException
import com.noctuai.commons.exception.UnsupportedVPAOperationException
import com.noctuai.loadbalancer.config.AnalyticControlTaskMap
import com.noctuai.loadbalancer.config.RtspStreamerApiConfig
import com.noctuai.loadbalancer.kafka.client.VPABoxKafkaClient
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlResponse
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlResponseStatus
import com.noctuai.loadbalancer.mapper.toAnalyticsControlStreamData
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Service
class AnalyticControlService(
    private val streamRepository: StreamRepository,
    @Value("\${application.vpa.analytic-control.response-timeout-millis}")
    private val analyticControlResponseTimeoutMillis: Long,
    private val analyticControlTaskMap: AnalyticControlTaskMap,
    private val vpaBoxKafkaClient: VPABoxKafkaClient,
    private val rtspStreamerApiConfig: RtspStreamerApiConfig,
    private val streamVpaIdCache: StreamVpaIdCache
) {
    private val vpaBoxProcessingLocks = ConcurrentHashMap<UUID, Mutex>()

    suspend fun handleAnalyticControlRequest(vpaBoxId: UUID): Unit = runExclusiveVpaBoxTask(vpaBoxId) {
        val analyticControlRequest = streamRepository.findAllForVpaBoxWithAnalytics(vpaBoxId)
            .toAnalyticControlRequest(vpaBoxId, rtspStreamerApiConfig.rtspUrl)

        analyticControlTaskMap.submitTask(analyticControlRequest.requestId)
        vpaBoxKafkaClient.sendAnalyticControlRequest(analyticControlRequest)
        val response = try {
            analyticControlTaskMap.awaitTask(
                key = analyticControlRequest.requestId,
                timeoutMillis = analyticControlResponseTimeoutMillis
            )
        } catch (ex: TimeoutCancellationException) {
            throw AnalyticControlResponseTimeoutException(analyticControlRequest.requestId, ex)
        }
        handleAnalyticControlResponse(response)
    }

    private fun handleAnalyticControlResponse(response: AnalyticControlResponse) {
        when (response.status) {
            AnalyticControlResponseStatus.OK -> Unit
            AnalyticControlResponseStatus.CANNOT_CHANGE_STREAM_SOURCE -> throw UnsupportedVPAOperationException(
                "Illegal change of VPA stream source requested, details: ${response.details}"
            )

            AnalyticControlResponseStatus.INVALID_ANALYTICS_REQUESTED -> throw UnsupportedVPAOperationException(
                "Invalid analytics operation requested, detail: ${response.details}"
            )
        }
    }

    private suspend inline fun <T> runExclusiveVpaBoxTask(vpaBoxId: UUID, block: () -> T) =
        vpaBoxProcessingLocks
            .getOrPut(vpaBoxId) { Mutex() }
            .withLock { block() }

    private fun Iterable<Stream>.toAnalyticControlRequest(
        vpaBoxId: UUID,
        restreamerRTSPUrl: String
    ): AnalyticControlRequest {
        val analyticsSettingsPerStream = this.associate { stream ->
            val vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(stream.id)
            vpaStreamId to stream.toAnalyticsControlStreamData(restreamerRTSPUrl, vpaStreamId)
        }
        return AnalyticControlRequest(
            appId = vpaBoxId,
            requestId = UUID.randomUUID().toString(),
            streams = analyticsSettingsPerStream
        )
    }
}
