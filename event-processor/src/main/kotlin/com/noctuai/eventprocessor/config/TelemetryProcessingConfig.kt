package com.noctuai.eventprocessor.config

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

const val DEFAULT_TELEMETRY_PROCESSING_DISPATCHER = "telemetryProcessingDispatcher"

@Configuration
class TelemetryProcessingConfig {

    @Bean
    @Qualifier(DEFAULT_TELEMETRY_PROCESSING_DISPATCHER)
    fun defaultTelemetryProcessingDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
