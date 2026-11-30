package com.noctuai.integrationtest.util

import com.noctuai.commons.utils.withComparator
import com.noctuai.integrationtest.util.kafka.VPAKafkaConsumer
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.RecursiveComparisonAssert
import java.math.BigDecimal
import kotlin.time.Duration.Companion.seconds

fun assertProperAnalyticControlRequestSent(
    vpaStreamId: String,
    kafkaConsumer: VPAKafkaConsumer<AnalyticControlRequest>,
    expectedAnalyticControlRequest: AnalyticControlRequest,
    expectedRequestForBoxSentCount: Int = 1
) {
    val sentAnalyticControlsRequests = kafkaConsumer.getUpdatedRecords(1.seconds)
    val messageForStream = sentAnalyticControlsRequests.single { it.streams.keys == setOf(vpaStreamId) }
    assertThat(sentAnalyticControlsRequests.count { it.appId == expectedAnalyticControlRequest.appId })
        .isEqualTo(expectedRequestForBoxSentCount)
    assertMatchingAnalyticControls(messageForStream, expectedAnalyticControlRequest)
}

fun assertMatchingAnalyticControls(
    actual: AnalyticControlRequest,
    expected: AnalyticControlRequest
): RecursiveComparisonAssert<*> =
    assertThat(actual)
        .usingRecursiveComparison()
        .ignoringFields(AnalyticControlRequest::requestId.name)
        .withComparator(BigDecimal::compareTo)
        .isEqualTo(expected)
