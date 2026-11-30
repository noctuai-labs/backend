package com.noctuai.integrationtest.license

import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.persistence.model.Stream
import org.assertj.core.api.Assertions

fun assertSentAnalyticControlRequestsWithClearedStreams(
    sentAnalyticsControls: List<AnalyticControlRequest>,
    streamsOnStartup: List<Stream>
) {
    val affectedVpaBoxesIds = streamsOnStartup.mapNotNull { it.vpaBox?.id }.toSet()
    affectedVpaBoxesIds.forEach { vpaBoxId ->
        val sentAnalyticControl = sentAnalyticsControls.single { it.appId == vpaBoxId }
        Assertions.assertThat(sentAnalyticControl.streams).isEmpty()
    }
}
