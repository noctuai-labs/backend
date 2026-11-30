package com.noctuai.integrationtest.setup

import com.ninjasquad.springmockk.SpykBean
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.integrationtest.collection.toTestKafkaPayload
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlResponse
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlResponseStatus
import io.github.oshai.kotlinlogging.KotlinLogging
import io.mockk.MockKAnswerScope
import io.mockk.MockKMatcherScope
import io.mockk.clearMocks
import io.mockk.every
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.kafka.core.KafkaTemplate

@TestConfiguration
class AnalyticControlResponseMockingSetup(
    @SpykBean private val kafkaTemplate: KafkaTemplate<String, Any>,
    private val topics: KafkaProducerTopics,
    @Value("\${application.kafka.topics.inbound.vpa-analytic-control-response}")
    private val analyticControlResponseTopic: String
) : TestSetup {
    private val logger = KotlinLogging.logger { }

    override fun afterEach() {
        clearMocks(kafkaTemplate)
    }

    fun mockAnalyticControlResponse(
        requestMatcher: MockKMatcherScope.() -> AnalyticControlRequest = { any() },
        mockedResponse: MockKAnswerScope<*, *>.() -> AnalyticControlResponse = defaultAnalyticControlResponse
    ) {
        every {
            kafkaTemplate.send(topics.vpaAnalyticControlRequest, any(), requestMatcher())
        } answers {
            callOriginal().also { sendAnalyticControlResponse(mockedResponse()) }
        }
    }

    private val defaultAnalyticControlResponse: MockKAnswerScope<*, *>.() -> AnalyticControlResponse = {
        val request = thirdArg<KafkaPayload<AnalyticControlRequest>>().message.payload
        AnalyticControlResponse(
            appId = request.appId,
            requestId = request.requestId,
            status = AnalyticControlResponseStatus.OK,
            details = null
        )
    }

    private fun sendAnalyticControlResponse(analyticControlResponse: AnalyticControlResponse) {
        logger.info { "Sending mocked analytic control response: $analyticControlResponse" }
        kafkaTemplate.send(
            analyticControlResponseTopic,
            analyticControlResponse.appId.toString(),
            analyticControlResponse.toTestKafkaPayload()
        ).get()
    }
}
