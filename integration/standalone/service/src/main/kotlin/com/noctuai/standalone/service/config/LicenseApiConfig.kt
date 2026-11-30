package com.noctuai.standalone.service.config

import com.noctuai.standalone.service.service.license.online.OnlineLicensingBean
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@OnlineLicensingBean
@ConfigurationProperties("application.licensing.online.functions-api")
@Validated
class LicenseApiConfig(
    @field:NotBlank val url: String,
    @field:NotBlank val initEndpoint: String,
    @field:NotBlank val refreshEndpoint: String,
    val maximumRefreshBackoffSeconds: Int,
    val backoffRefreshIntervalSeconds: Int,
    val maximumInitializationBackoffSeconds: Int,
    val backoffInitializationIntervalSeconds: Int,
    val responseTimeoutSeconds: Int
)
