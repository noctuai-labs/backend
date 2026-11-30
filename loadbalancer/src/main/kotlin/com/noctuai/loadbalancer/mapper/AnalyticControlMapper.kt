package com.noctuai.loadbalancer.mapper

import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlStreamData
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.SimpleStreamData
import com.noctuai.persistence.model.Stream

fun Stream.toAnalyticsControlStreamData(rtspUrl: String, vpaStreamId: String) = AnalyticControlStreamData(
    stream = SimpleStreamData(uri = buildRTSPStreamUrlForVPA(rtspUrl, vpaStreamId)),
    analytics = analytics.filter { it.enabled }.toAnalyticsSettingsMap()
)

private fun buildRTSPStreamUrlForVPA(rtspUrl: String, vpaStreamId: String): String = "$rtspUrl/$vpaStreamId"
