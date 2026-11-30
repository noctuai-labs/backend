package com.noctuai.integrationtest.license

import com.noctuai.commons.dto.AvailableAnalyticsDTO
import com.noctuai.commons.dto.license.AnalyticsLicenseDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.asyncList
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.plus
import com.noctuai.integrationtest.collection.SUPPORTED_ANALYTICS_TYPES
import com.noctuai.integrationtest.collection.distributeAnalyticCounts
import com.noctuai.integrationtest.collection.registerLicenseTokenProperty
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.setup.SimpleStreamCreationSetup
import com.noctuai.integrationtest.setup.WithRTSPStreamerMockServerProperties
import com.noctuai.integrationtest.setup.annotation.OfflineLicenseTest
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.integrationtest.util.RestCalls
import com.noctuai.persistence.repository.StreamRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.apache.commons.lang3.RandomStringUtils
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

private val analyticsLicenses = SUPPORTED_ANALYTICS_TYPES
    .shuffled()
    .take(Random.nextInt(2..SUPPORTED_ANALYTICS_TYPES.size))
    .map {
        AnalyticsLicenseDTO(
            id = UUID.randomUUID().toString(),
            type = it.name,
            count = Random.nextInt(1..10)
        )
    }

private val licenseDTO = prepareRandomLicenseDTO(
    analyticsLicenses = analyticsLicenses,
    expireDate = OffsetDateTime.now() + 10.days
)

@Import(SimpleStreamCreationSetup::class)
@OfflineLicenseTest
class AvailableAnalyticsIT(
    fullIntegrationSetup: FullIntegrationSetup,
    private val simpleStreamCreationSetup: SimpleStreamCreationSetup,
    private val streamRepository: StreamRepository
) : UnsecuredIntegrationTest(fullIntegrationSetup), WithRTSPStreamerMockServerProperties {

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun offlineLicenseProperties(registry: DynamicPropertyRegistry) {
            registry.registerLicenseTokenProperty(licenseDTO)
        }
    }

    @Test
    fun `should allow creating only exact number of streams for one analytics type of those specified within license on parallel requests`() =
        runTest(timeout = 20.seconds) {
            // Given
            val analyticsLicense = analyticsLicenses.random()
            val analyticsType = AnalyticsType.valueOf(analyticsLicense.type)
            simpleStreamCreationSetup.prepareVpaBox(analyticsType)
            val allowedLicencesCount = analyticsLicense.count
            val streamsOverLimitCount = 20
            val totalStreams = allowedLicencesCount + streamsOverLimitCount

            // When
            val streamsCreationResponses = asyncList(totalStreams, Dispatchers.IO) {
                createNewStreamOnRestCall(selectedAnalytics = listOf(analyticsType))
            }
            val streamsFromDBAfterCreations = streamRepository.findAll()
            val successResponses = streamsCreationResponses.mapNotNull { it.getOrNull() }
            val streamFailureResponses = streamsCreationResponses.mapNotNull { it.exceptionOrNull() }

            // Then
            assertThat(successResponses.map { it.id })
                .hasSize(allowedLicencesCount)
                .hasSameElementsAs(streamsFromDBAfterCreations.map { it.id })

            assertThat(streamFailureResponses).hasSize(streamsOverLimitCount)
        }

    @Test
    fun `should allow creating only exact number of streams for one analytics type of those specified within license on synchronous requests`() =
        runTest(timeout = 20.seconds) {
            // Given
            val analyticsLicense = analyticsLicenses.random()
            val analyticsType = AnalyticsType.valueOf(analyticsLicense.type)
            simpleStreamCreationSetup.prepareVpaBox(analyticsType)
            val allowedLicencesCount = analyticsLicense.count
            val streamsOverLimitCount = 20

            // When
            val streamsCreationResponses = List(allowedLicencesCount + streamsOverLimitCount) {
                createNewStreamOnRestCall(selectedAnalytics = listOf(analyticsType))
            }
            val streamsFromDBAfterCreations = streamRepository.findAll()
            val successResponses = streamsCreationResponses.mapNotNull { it.getOrNull() }
            val streamFailureResponses = streamsCreationResponses.mapNotNull { it.exceptionOrNull() }

            // Then
            assertThat(successResponses.map { it.id })
                .hasSize(allowedLicencesCount)
                .hasSameElementsAs(streamsFromDBAfterCreations.map { it.id })

            assertThat(streamFailureResponses).hasSize(streamsOverLimitCount)
        }

    @Test
    fun `should properly retrieve number of remaining analytics licenses before and after adding new stream`() =
        runTest(timeout = 20.seconds) {
            // Given
            val expectedRemainingAnalyticsOnStart = AvailableAnalyticsDTO(
                availableAnalyticsLicenses = licenseDTO.assignedAnalytics
                    .associate { AnalyticsType.valueOf(it.type) to it.count }
            )

            val selectedAnalyticsWithCounts = licenseDTO.assignedAnalytics
                .filter { it.count > 0 }
                .associate { AnalyticsType.valueOf(it.type) to Random.nextInt(0..it.count) }
                .filterValues { it > 0 }

            simpleStreamCreationSetup.prepareVpaBox(selectedAnalyticsWithCounts.keys)

            val distributedAnalyticsTypesBatches = distributeAnalyticCounts(selectedAnalyticsWithCounts)

            val expectedRemainingAnalyticsAfterAddingStreams = expectedRemainingAnalyticsOnStart
                .availableAnalyticsLicenses
                .mapValues { (analyticsType, count) ->
                    count - selectedAnalyticsWithCounts.getOrDefault(analyticsType, 0)
                }.run(::AvailableAnalyticsDTO)

            // Expect
            queryAndAssertRemainingAvailableAnalytics(expectedRemainingAnalyticsOnStart)

            // When
            withContext(Dispatchers.IO) {
                distributedAnalyticsTypesBatches.forEach { analyticsTypes ->
                    launch { createNewStreamOnRestCall(analyticsTypes) }
                }
            }

            // Then
            queryAndAssertRemainingAvailableAnalytics(expectedRemainingAnalyticsAfterAddingStreams)
        }

    private fun queryAndAssertRemainingAvailableAnalytics(expectedRemainingAnalytics: AvailableAnalyticsDTO) {
        val remainingAvailableAnalytics = RestCalls.getRemainingAvailableAnalytics()
        assertThat(remainingAvailableAnalytics).isEqualTo(expectedRemainingAnalytics)
    }

    private fun createNewStreamOnRestCall(selectedAnalytics: List<AnalyticsType>) = runCatching {
        simpleStreamCreationSetup.setupStreamMocksAndCreateStreamOnRestCall(
            streamName = RandomStringUtils.randomAlphabetic(10),
            streamUrl = UUID.randomUUID().toString(),
            selectedAnalytics = selectedAnalytics
        )
    }
}
