package com.noctuai.integrationtest.license.online

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.noctuai.commons.dto.license.request.LicenseInitializationRequestDTO
import com.noctuai.commons.dto.license.response.RefreshTokenApiDTO
import com.noctuai.commons.dto.license.response.error.OutputErrorCode
import com.noctuai.commons.dto.license.response.error.RequestProcessingFailureResponseDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.integrationtest.collection.createDummyRefreshTokenDTO
import com.noctuai.integrationtest.collection.createRandomRefreshTokenAllowedToRefreshImmediately
import com.noctuai.integrationtest.collection.createRandomStreamsWithVPABoxesAndEnabledAnalytics
import com.noctuai.integrationtest.license.assertSentAnalyticControlRequestsWithClearedStreams
import com.noctuai.integrationtest.setup.AnalyticControlResponseMockingSetup
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.annotation.OnlineLicenseTest
import com.noctuai.integrationtest.starter.MockServerStarter
import com.noctuai.integrationtest.testbase.SecuredIntegrationTest
import com.noctuai.integrationtest.util.ManualLicenseInitializerConfig
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.createVPAConsumer
import com.noctuai.integrationtest.util.post
import com.noctuai.integrationtest.util.respond
import com.noctuai.integrationtest.util.toRequest
import com.noctuai.integrationtest.util.withJsonBody
import com.noctuai.integrationtest.util.withStatus
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.config.LicenseApiConfig
import com.noctuai.standalone.service.extensions.toAnalyticLicensesMap
import com.noctuai.standalone.service.service.license.LicenseInitializer
import com.noctuai.standalone.service.service.license.online.LicenseDecryptionService
import io.mockk.every
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.awaitility.kotlin.await
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockserver.matchers.MatchType
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.seconds

private const val LICENSE_API_SUB_PATH = "/license-api/functions"

@OnlineLicenseTest
@Import(ManualLicenseInitializerConfig::class, AnalyticControlResponseMockingSetup::class)
class OnlineLicenseValidationFailureIT(
    private val licenseApiConfig: LicenseApiConfig,
    @Value("\${application.licensing.online.license-key}") private val licenseKey: String,
    @MockkBean private val licenseDecryptionService: LicenseDecryptionService,
    private val licenseInitializer: LicenseInitializer,
    private val streamRepository: StreamRepository,
    private val objectMapper: ObjectMapper,
    private val analyticControlResponseMockingSetup: AnalyticControlResponseMockingSetup,
    consumerFactory: TestKafkaConsumerFactory,
    fullIntegrationSetup: FullIntegrationSetup,
    kafkaProducerTopics: KafkaProducerTopics
) : SecuredIntegrationTest(fullIntegrationSetup) {

    private val kafkaConsumer =
        consumerFactory.createVPAConsumer<AnalyticControlRequest>(kafkaProducerTopics.vpaAnalyticControlRequest)

    @BeforeEach
    fun setUp() {
        analyticControlResponseMockingSetup.mockAnalyticControlResponse()
    }

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun mockServerProperties(registry: DynamicPropertyRegistry) {
            registry.add("application.licensing.online.functions-api.url") { MockServerStarter.url + LICENSE_API_SUB_PATH }
        }
    }

    @Test
    fun `should properly disable all analytics informing VPA when license cannot be initialized`() {
        // Given
        val mockedInitializationErrorResponse = RequestProcessingFailureResponseDTO(
            requestId = UUID.randomUUID().toString(),
            outputErrorCode = OutputErrorCode.INVALID_INSTANCE_ID
        )
        mockLicenseInitializationErrorResponse(
            expectedLicenseKey = licenseKey,
            errorResponse = mockedInitializationErrorResponse
        )
        val streamsOnStartup = createRandomStreamsWithVPABoxesAndEnabledAnalytics(
            maxNumberOfStreams = 50,
            streamsPerAnalytics = AnalyticsType.entries.associateWith { Random.nextInt(1..10) }
        ).run(streamRepository::saveAll)

        // Expect
        assertThatThrownBy {
            licenseInitializer.initializeLicense()
        }
        assertAnalyticsDisabledInDB(streamsOnStartup)
        await.atMost(2.seconds).untilCompleted {
            assertSentAnalyticControlRequestsWithClearedStreams(kafkaConsumer.getUpdatedRecords(), streamsOnStartup)
        }
    }

    @Test
    fun `should properly disable all analytics informing VPA when license token cannot be refreshed`() {
        // Given
        val mockedRefreshTokenOnStartup = createDummyRefreshTokenDTO()
        mockLicenseInitializationResponse(expectedLicenseKey = licenseKey, mockedResponse = mockedRefreshTokenOnStartup)
        val mockedDecryptedTokenAsReadyToBeRefreshed = createRandomRefreshTokenAllowedToRefreshImmediately()
        every {
            licenseDecryptionService.decryptRefreshToken(mockedRefreshTokenOnStartup)
        } returns mockedDecryptedTokenAsReadyToBeRefreshed

        mockRefreshTokenErrorResponse(
            existingToken = mockedRefreshTokenOnStartup,
            errorResponse = RequestProcessingFailureResponseDTO(
                requestId = UUID.randomUUID().toString(),
                outputErrorCode = OutputErrorCode.LICENSE_EXPIRED
            )
        )
        val streamsOnStartup = createRandomStreamsWithVPABoxesAndEnabledAnalytics(
            maxNumberOfStreams = 10,
            streamsPerAnalytics = mockedDecryptedTokenAsReadyToBeRefreshed.licenseInfo.toAnalyticLicensesMap()
        ).run(streamRepository::saveAll)

        // When
        licenseInitializer.initializeLicense()

        // Then
        await.atMost(10.seconds).untilCompleted {
            assertAnalyticsDisabledInDB(streamsOnStartup)
            assertSentAnalyticControlRequestsWithClearedStreams(kafkaConsumer.getUpdatedRecords(), streamsOnStartup)
        }
    }

    private fun assertAnalyticsDisabledInDB(streamsOnStartup: List<Stream>) {
        val allStreams = streamRepository.findAllWithAnalytics()
        assertThat(allStreams.map { it.id }).containsExactlyInAnyOrderElementsOf(streamsOnStartup.map { it.id })
        allStreams.forEach { stream ->
            stream.analytics.forEach { assertThat(it.enabled).isFalse() }
        }
    }

    private fun mockLicenseInitializationResponse(expectedLicenseKey: String, mockedResponse: RefreshTokenApiDTO) {
        toLicenseInitializationRequest(expectedLicenseKey) respond {
            withStatus(HttpStatus.OK)
            withJsonBody(objectMapper.writeValueAsString(mockedResponse))
        }
    }

    private fun mockRefreshTokenErrorResponse(
        existingToken: RefreshTokenApiDTO,
        errorResponse: RequestProcessingFailureResponseDTO
    ) {
        toRequest {
            post("$LICENSE_API_SUB_PATH${licenseApiConfig.refreshEndpoint}")
            withJsonBody(objectMapper.writeValueAsString(existingToken))
        } respond {
            withStatus(HttpStatus.BAD_REQUEST)
            withJsonBody(objectMapper.writeValueAsString(errorResponse))
        }
    }

    private fun mockLicenseInitializationErrorResponse(
        expectedLicenseKey: String,
        errorResponse: RequestProcessingFailureResponseDTO
    ) {
        toLicenseInitializationRequest(expectedLicenseKey) respond {
            withStatus(HttpStatus.BAD_REQUEST)
            withJsonBody(objectMapper.writeValueAsString(errorResponse))
        }
    }

    private fun toLicenseInitializationRequest(expectedLicenseKey: String) = toRequest {
        post("$LICENSE_API_SUB_PATH${licenseApiConfig.initEndpoint}")
        withJsonBody(
            jsonString = """ {"${LicenseInitializationRequestDTO::licenseKey.name}": "$expectedLicenseKey" } """,
            matchType = MatchType.ONLY_MATCHING_FIELDS
        )
    }
}
