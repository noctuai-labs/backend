package com.noctuai.integrationtest.license

import com.noctuai.commons.dto.AvailableAnalyticsDTO
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.splitAt
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.collection.createRandomStreamsWithVPABoxesAndEnabledAnalytics
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.collection.toAnalyticsLicenseDTO
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.ManualLicenseInitializerConfig
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.persistence.repository.StreamRepository
import com.noctuai.standalone.service.extensions.toAnalyticLicensesMap
import com.noctuai.standalone.service.service.license.LicenseInitializer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import kotlin.random.Random
import kotlin.random.nextInt

private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = SUPPORTED_ANALYTICS_TYPES
        .shuffled()
        .take(4)
        .map { it.toAnalyticsLicenseDTO(count = Random.nextInt(1, 10)) }
)

@Import(ManualLicenseInitializerConfig::class)
@OfflineLicenseTest
class OnStartupLicenseReservationIT(
    private val streamRepository: StreamRepository,
    private val licenseInitializer: LicenseInitializer,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup) {

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(licenseDTO)
        }
    }

    @Test
    fun `should properly reserve licenses for enabled analytics covered in license and disable the rest`() {
        // Given
        val analyticsLicensesMap = licenseDTO.toAnalyticLicensesMap()
        val analyticsTypesNotInLicense = SUPPORTED_ANALYTICS_TYPES - analyticsLicensesMap.keys
        val (analyticsWithCountFittingLicense, analyticsWithCountOverLicense) =
            analyticsLicensesMap.keys.splitAt(analyticsLicensesMap.keys.size / 2)

        val numberOfStreamsPerAnalyticsNotInLicense =
            analyticsTypesNotInLicense.associateWith { Random.nextInt(1..10) }
        val numberOfStreamsPerAnalyticsWithCountOverLicense =
            analyticsWithCountOverLicense.associateWith { Random.nextInt(analyticsLicensesMap[it]!! + 1, 20) }
        val numberOfStreamsPerAnalyticsWithCountFittingLicense =
            analyticsWithCountFittingLicense.associateWith { Random.nextInt(1..analyticsLicensesMap[it]!!) }
        val expectedRemainingAnalyticsAfterInitialization = AvailableAnalyticsDTO(
            availableAnalyticsLicenses = analyticsLicensesMap.mapValues { (type, initialCount) ->
                initialCount - numberOfStreamsPerAnalyticsWithCountFittingLicense.getOrDefault(type, 0)
            }
        )

        val streamsOnStartup = createRandomStreamsWithVPABoxesAndEnabledAnalytics(
            maxNumberOfStreams = 999,
            streamsPerAnalytics = numberOfStreamsPerAnalyticsNotInLicense +
                numberOfStreamsPerAnalyticsWithCountFittingLicense +
                numberOfStreamsPerAnalyticsWithCountOverLicense
        ).run(streamRepository::saveAll)

        // When
        licenseInitializer.initializeLicense()

        // Then
        val allStreamsFromDB = streamRepository.findAllWithAnalytics()
        assertThat(allStreamsFromDB).hasSameSizeAs(streamsOnStartup)
        val allAnalyticsByType = allStreamsFromDB
            .flatMap { it.analytics }
            .groupBy { it.type }

        (numberOfStreamsPerAnalyticsNotInLicense.keys + numberOfStreamsPerAnalyticsWithCountOverLicense.keys).forEach { type ->
            assertThat(allAnalyticsByType[type]!!).noneMatch { it.enabled }
        }
        numberOfStreamsPerAnalyticsWithCountFittingLicense.keys.forEach { type ->
            assertThat(allAnalyticsByType[type]!!).allMatch { it.enabled }
        }
        val remainingAvailableAnalytics = RestCalls.getRemainingAvailableAnalytics()
        assertThat(remainingAvailableAnalytics).isEqualTo(expectedRemainingAnalyticsAfterInitialization)
    }
}
