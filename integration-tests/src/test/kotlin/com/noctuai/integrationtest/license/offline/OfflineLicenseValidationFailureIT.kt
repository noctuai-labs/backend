package com.noctuai.integrationtest.license.offline

import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.minus
import com.noctuai.integrationtest.collection.createRandomStreamsWithVPABoxesAndEnabledAnalytics
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.license.assertSentAnalyticControlRequestsWithClearedStreams
import com.noctuai.integrationtest.setup.AnalyticControlResponseMockingSetup
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.SecuredIntegrationTest
import com.noctuai.integrationtest.util.ManualLicenseInitializerConfig
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.createVPAConsumer
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.extensions.toAnalyticLicensesMap
import com.noctuai.standalone.service.service.license.LicenseInitializer
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.annotation.DirtiesContext.MethodMode
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.time.OffsetDateTime
import kotlin.time.Duration.Companion.hours

private val expiredLicenseDTO = prepareRandomLicenseDTO(expireDate = OffsetDateTime.now() - 1.hours)

@OfflineLicenseTest
@Import(ManualLicenseInitializerConfig::class, AnalyticControlResponseMockingSetup::class)
class OfflineLicenseValidationFailureIT(
    private val licenseInitializer: LicenseInitializer,
    private val streamRepository: StreamRepository,
    private val analyticControlResponseMockingSetup: AnalyticControlResponseMockingSetup,
    kafkaProducerTopics: KafkaProducerTopics,
    consumerFactory: TestKafkaConsumerFactory,
    fullIntegrationSetup: FullIntegrationSetup
) : SecuredIntegrationTest(fullIntegrationSetup) {
    private val kafkaConsumer =
        consumerFactory.createVPAConsumer<AnalyticControlRequest>(kafkaProducerTopics.vpaAnalyticControlRequest)

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(expiredLicenseDTO)
        }
    }

    @Test
    @DirtiesContext(methodMode = MethodMode.AFTER_METHOD)
    fun `should properly disable all analytics informing VPA when trying to initialize expired offline license`() {
        // Given
        val streamsOnStartup = createRandomStreamsWithVPABoxesAndEnabledAnalytics(
            maxNumberOfStreams = 10,
            streamsPerAnalytics = expiredLicenseDTO.toAnalyticLicensesMap()
        ).run(streamRepository::saveAll)
        analyticControlResponseMockingSetup.mockAnalyticControlResponse()

        // Expect
        assertThatThrownBy {
            licenseInitializer.initializeLicense()
        }
        assertAnalyticsDisabledInDB(streamsOnStartup)
        assertSentAnalyticControlRequestsWithClearedStreams(kafkaConsumer.getUpdatedRecords(), streamsOnStartup)
    }

    private fun assertAnalyticsDisabledInDB(streamsOnStartup: List<Stream>) {
        val allStreams = streamRepository.findAllWithAnalytics()
        assertThat(allStreams.map { it.id }).containsExactlyInAnyOrderElementsOf(streamsOnStartup.map { it.id })
        allStreams.forEach { stream ->
            stream.analytics.forEach { assertThat(it.enabled).isFalse() }
        }
    }
}
