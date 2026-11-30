package com.noctuai.standalone.service.client

import com.noctuai.commons.dto.license.request.LicenseInitializationRequestDTO
import com.noctuai.commons.dto.license.response.RefreshTokenApiDTO
import com.noctuai.standalone.service.config.LICENSE_API
import com.noctuai.standalone.service.config.LicenseApiConfig
import com.noctuai.standalone.service.exception.licensing.online.LicensingGenericServerException
import com.noctuai.standalone.service.exception.licensing.online.OnlineLicensingNonRetryableException
import com.noctuai.standalone.service.service.license.online.OnlineLicensingBean
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.bodyToMono
import reactor.core.publisher.Mono
import reactor.util.retry.Retry
import java.time.Duration
import java.time.OffsetDateTime

@Service
@OnlineLicensingBean
class LicenseServiceApi(
    @Qualifier(LICENSE_API) private val licenseClient: WebClient,
    private val licenseApiConfig: LicenseApiConfig
) {
    private val logger = KotlinLogging.logger { }

    fun initializeLicense(
        licenseInitializationRequest: LicenseInitializationRequestDTO
    ): RefreshTokenApiDTO = executeLicenseApiPostRequest(
        body = licenseInitializationRequest,
        endpoint = licenseApiConfig.initEndpoint
    )
        .retryWhen(createInitializeLicenseRetryPolicy())
        .blockingGetApiDTOOrThrow()

    fun getRefreshToken(
        refreshTokenRequest: RefreshTokenApiDTO,
        retryAllowedUntil: OffsetDateTime
    ): RefreshTokenApiDTO =
        executeLicenseApiPostRequest(refreshTokenRequest, licenseApiConfig.refreshEndpoint)
            .retryWhen(createRefreshTokenRetryPolicy(retryAllowedUntil))
            .blockingGetApiDTOOrThrow()

    private fun createInitializeLicenseRetryPolicy() = Retry
        .backoff(
            Long.MAX_VALUE,
            Duration.ofSeconds(licenseApiConfig.backoffInitializationIntervalSeconds.toLong())
        ).maxBackoff(Duration.ofSeconds(licenseApiConfig.maximumInitializationBackoffSeconds.toLong()))
        .filter { throwable ->
            throwable.isRetryableException()
                .also { if (it) logger.warn(throwable) { "Retrying license initialization, retried exception:" } }
        }

    private fun createRefreshTokenRetryPolicy(retryAllowedUntil: OffsetDateTime) = Retry
        .backoff(
            Long.MAX_VALUE,
            Duration.ofSeconds(licenseApiConfig.backoffRefreshIntervalSeconds.toLong())
        )
        .maxBackoff(Duration.ofSeconds(licenseApiConfig.maximumRefreshBackoffSeconds.toLong()))
        .filter { throwable ->
            (OffsetDateTime.now() < retryAllowedUntil && throwable.isRetryableException())
                .also { if (it) logger.warn(throwable) { "Retrying refreshing license token, retried exception:" } }
        }

    private fun executeLicenseApiPostRequest(body: Any, endpoint: String): Mono<RefreshTokenApiDTO> =
        licenseClient.post().uri(endpoint).bodyValue(body).retrieve().bodyToMono()

    private fun Mono<RefreshTokenApiDTO>.blockingGetApiDTOOrThrow(): RefreshTokenApiDTO =
        block() ?: throw LicensingGenericServerException("No response body received from license server")

    private fun Throwable.isRetryableException() = this !is OnlineLicensingNonRetryableException
}
