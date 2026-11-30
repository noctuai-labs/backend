package com.noctuai.eventprocessor.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("application.eventing.reporting")
data class ReportEventModeConfig(
    val maxAnalysedTimeFrameSizeSeconds: Int,
    val allocatedProcessingThreads: Int,
    val housekeeping: ReportingHousekeepingProperties,
    val persistence: ReportingPersistenceProperties
)

data class ReportingHousekeepingProperties(
    val maxDeleteBatchSize: Int
)

data class ReportingPersistenceProperties(
    val batchSaveIntervalMillis: Long
)
