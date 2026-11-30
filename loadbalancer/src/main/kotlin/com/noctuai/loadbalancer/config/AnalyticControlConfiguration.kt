package com.noctuai.loadbalancer.config

import com.noctuai.commons.utils.CompletableTaskMap
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

typealias AnalyticControlTaskMap = CompletableTaskMap<String, AnalyticControlResponse>

@Configuration
class AnalyticControlConfiguration {

    @Bean
    fun analyticControlTaskMap(): AnalyticControlTaskMap = CompletableTaskMap()
}
