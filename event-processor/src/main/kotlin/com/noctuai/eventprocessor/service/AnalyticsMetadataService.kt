package com.noctuai.eventprocessor.service

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.eventprocessor.model.metadata.StreamAnalyticsMetadata

interface AnalyticsMetadataService<T : StreamAnalyticsMetadata> {
    val supportedAnalytics: Set<AnalyticsType>

    fun getAnalyticsMetadata(streamId: String, analyticsType: AnalyticsType): T

    fun removeStreamAnalyticsMetadata(streamId: String)
}
