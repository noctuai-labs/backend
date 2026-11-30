package com.noctuai.standalone.service.service.stream

import com.noctuai.api.service.StreamStatusCache
import com.noctuai.api.service.StreamVpaIdCache
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.StreamNotFoundException
import com.noctuai.eventprocessor.service.reporting.ReportingJobOrchestrationService
import com.noctuai.loadbalancer.exceptions.VPABoxNotFoundException
import com.noctuai.loadbalancer.service.LoadbalancerService
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.persistence.repository.StreamTagRepository
import com.noctuai.standalone.service.extensions.toEntity
import com.noctuai.standalone.service.extensions.toModel
import com.noctuai.standalone.service.extensions.updateWith
import com.noctuai.standalone.service.model.stream.NewStreamDTO
import com.noctuai.standalone.service.model.stream.StreamDTO
import com.noctuai.standalone.service.model.stream.UpdateStreamDTO
import com.noctuai.standalone.service.service.analytics.AnalyticsService
import com.noctuai.standalone.service.service.rtspstreamer.RtspStreamerService
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.runBlocking
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class StreamService(
    private val streamRepository: StreamRepository,
    private val streamTagRepository: StreamTagRepository,
    private val analyticsService: AnalyticsService,
    private val loadbalancerService: LoadbalancerService,
    private val rtspStreamerService: RtspStreamerService,
    private val reportingJobOrchestrationService: ReportingJobOrchestrationService,
    private val streamVpaIdCache: StreamVpaIdCache,
    private val streamStatusCache: StreamStatusCache
) {
    private val logger = KotlinLogging.logger { }

    @Transactional
    fun addStream(newStreamDto: NewStreamDTO): StreamDTO = runBlocking {
        logger.info { "Adding stream with url: ${newStreamDto.url} and name ${newStreamDto.name}" }
        val streamEntity = newStreamDto.toEntity()
        streamTagRepository.findAllById(newStreamDto.assignedTagsIds).forEach { streamEntity.addTag(it) }

        analyticsService.runHandlingReservationsRollback(streamEntity.id) {
            streamEntity.addAnalytics(newStreamDto.selectedAnalytics)
                .also { streamWithAnalytics ->
                    streamStatusCache.updateInitialStatus(streamWithAnalytics.id)
                    addNewStreamInExternalSystems(streamWithAnalytics)
                }.run(streamRepository::save)
                .toModel()
        }
    }

    private suspend fun Stream.addAnalytics(selectedAnalytics: Set<AnalyticsType>) = apply {
        selectedAnalytics.forEach {
            analyticsService.createNewAnalyticsForStream(this, it)
        }
    }

    fun getStream(streamId: String): StreamDTO =
        streamRepository.findByIdWithAnalyticsAndTags(streamId)
            ?.toModel()
            ?: throw StreamNotFoundException(streamId)

    fun listStreams(): List<StreamDTO> = streamRepository
        .findAllWithAnalyticsAndTagsOrderByNameAsc()
        .map { it.toModel() }

    @Transactional
    fun removeStream(streamId: String): Unit = runBlocking {
        logger.info { "Starting to delete stream [ $streamId ]" }
        val stream = streamRepository.findByIdOrNull(streamId) ?: throw StreamNotFoundException(streamId)
        analyticsService.clearAllAnalyticsForStream(stream)
        reportingJobOrchestrationService.cancelScheduledReportProcessing(stream.id)
        removeStreamFromExternalSystems(stream)
        streamStatusCache.removeStatus(streamId)
        streamRepository.delete(stream)
        logger.info { "Successfully deleted stream [$streamId ]" }
    }

    @Transactional
    fun updateStream(updateStreamDTO: UpdateStreamDTO): StreamDTO = runBlocking {
        val stream = streamRepository.findByIdWithAnalyticsAndTags(updateStreamDTO.id)
            ?: throw StreamNotFoundException(updateStreamDTO.id)
        val updateResult = stream.updateWith(updateStreamDTO)
        if (updateResult.credentialsChanged) {
            updateStreamInExternalSystems(stream)
        }
        updateTagsForStream(stream, updateStreamDTO)
        stream.run(streamRepository::save).toModel()
    }

    private fun updateTagsForStream(stream: Stream, updateDTO: UpdateStreamDTO) {
        val tagIdsToBeAdded = updateDTO.newTagsIds - stream.tags.map { it.id }.toSet()
        streamTagRepository.findAllByIdWithStreams(tagIdsToBeAdded)
            .forEach(stream::addTag)

        val removedTagIdsSet = updateDTO.removedTagsIds.toSet()
        stream.tags
            .filter { it.id in removedTagIdsSet }
            .forEach(stream::removeTag)
    }

    private suspend fun removeStreamFromExternalSystems(stream: Stream) {
        rtspStreamerService.removeStream(stream.id)
        loadbalancerService.removeStream(stream)
        streamVpaIdCache.removeStreamVpaIdMapping(stream.id)
    }

    private suspend fun addNewStreamInExternalSystems(stream: Stream) {
        streamVpaIdCache.updateVpaStreamIdMapping(stream.id)
        rtspStreamerService.addStream(stream)
        loadbalancerService.assignNewStream(stream)
    }

    private suspend fun updateStreamInExternalSystems(stream: Stream) {
        val vpaBoxId = stream.vpaBox?.id
            ?: throw VPABoxNotFoundException("VPA Box not assigned for stream with id ${stream.id}")
        rtspStreamerService.removeStream(stream.id)
        streamVpaIdCache.updateVpaStreamIdMapping(stream.id)
        rtspStreamerService.addStream(stream)
        loadbalancerService.handleStateUpdate(vpaBoxId)
    }

    private fun Stream.toModel() = toModel(
        vpaStreamId = streamVpaIdCache.getCorrespondingVpaStreamId(id),
        streamStatus = streamStatusCache.getStatus(id)
    )
}
