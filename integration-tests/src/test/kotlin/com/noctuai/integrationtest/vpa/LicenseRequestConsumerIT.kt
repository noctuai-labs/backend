package com.noctuai.integrationtest.vpa

import com.noctuai.commons.utils.atMost
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.untilCompleted
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.collection.toAnalyticsLicenseDTO
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.kafka.TestKafkaConsumerFactory
import com.noctuai.integrationtest.util.kafka.TestVpaKafkaTemplate
import com.noctuai.integrationtest.util.kafka.createVPAConsumer
import com.noctuai.loadbalancer.config.KafkaProducerTopics
import com.noctuai.loadbalancer.kafka.model.VPALicenseRequest
import com.noctuai.loadbalancer.kafka.model.VPALicenseResponse
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.junit.jupiter.api.Test
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.seconds

private val selectedAnalyticsTypes = SUPPORTED_ANALYTICS_TYPES.shuffled().take(3)
private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = selectedAnalyticsTypes.map { it.toAnalyticsLicenseDTO(Random.nextInt(1..10)) }
)

@OfflineLicenseTest
class LicenseRequestConsumerIT(
    private val testVpaKafkaTemplate: TestVpaKafkaTemplate,
    testKafkaConsumerFactory: TestKafkaConsumerFactory,
    kafkaProducerTopics: KafkaProducerTopics,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup) {
    private val consumer =
        testKafkaConsumerFactory.createVPAConsumer<VPALicenseResponse>(kafkaProducerTopics.vpaLicenseResponse)

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(licenseDTO)
        }
    }

    @Test
    fun `should properly consume VPALicenseRequest and send proper VPALicenseResponse`() {
        // Given
        val licenseRequest = VPALicenseRequest(
            appId = UUID.randomUUID(),
            requestId = UUID.randomUUID().toString()
        )
        val expectedResponse = VPALicenseResponse(
            appId = licenseRequest.appId,
            requestId = licenseRequest.requestId,
            enabledAnalytics = selectedAnalyticsTypes
        )

        // When
        testVpaKafkaTemplate.sendLicenseRequestEvent(licenseRequest)

        // Then
        await.atMost(5.seconds).untilCompleted {
            val sentResponse = consumer.getUpdatedRecords(1.seconds).single()
            assertThat(sentResponse)
                .usingRecursiveComparison()
                .ignoringCollectionOrder()
                .isEqualTo(expectedResponse)
        }
    }
}
