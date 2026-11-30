package com.noctuai.standalone.service.config

import com.noctuai.loadbalancer.config.RtspStreamerApiConfig
import com.noctuai.standalone.service.client.RtspStreamerClientInterceptor
import com.noctuai.standalone.service.client.filter.LicensingApiFilter
import com.noctuai.standalone.service.service.license.online.OnlineLicensingBean
import generated.com.noctuai.integrator.client.rtspStreamer.api.DefaultApi
import generated.com.noctuai.integrator.client.rtspStreamer.infrastructure.ApiClient
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.client.reactive.ReactorClientHttpConnector
import org.springframework.web.reactive.function.client.WebClient
import reactor.netty.http.client.HttpClient
import java.time.Duration

typealias RtspStreamerApi = DefaultApi

const val LICENSE_API = "licenseApi"

@Configuration
class RestClientsConfiguration {
    @Bean
    fun rtspStreamerApi(rtspStreamerApiConfig: RtspStreamerApiConfig) = RtspStreamerApi(
        basePath = rtspStreamerApiConfig.apiUrl,
        client = buildRtspStreamerApiClient()
    )

    @Bean
    @OnlineLicensingBean
    @Qualifier(LICENSE_API)
    fun licenseApi(licenseApiConfig: LicenseApiConfig): WebClient {
        val preconfiguredHttpClient =
            HttpClient.create().responseTimeout(Duration.ofSeconds(licenseApiConfig.responseTimeoutSeconds.toLong()))

        return WebClient
            .builder()
            .clientConnector(ReactorClientHttpConnector(preconfiguredHttpClient))
            .baseUrl(licenseApiConfig.url)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .filter(LicensingApiFilter.licensingErrorFilter())
            .build()
    }

    private fun buildRtspStreamerApiClient() = ApiClient.builder
        .addInterceptor(RtspStreamerClientInterceptor)
        .build()
}
