package com.noctuai.standalone.service.service.license

import com.noctuai.commons.dto.license.AnalyticsLicenseDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.collection.prepareRandomLicenseDTO
import com.noctuai.commons.utils.splitAt
import com.noctuai.persistence.repository.AnalyticsRepository
import com.noctuai.standalone.service.exception.AnalyticsLicenseLimitExceeded
import com.noctuai.standalone.service.exception.AnalyticsLicenseNotFound
import com.noctuai.standalone.service.extensions.toAnalyticLicensesMap
import com.noctuai.standalone.service.service.AnalyticsLicenseService
import com.noctuai.standalone.service.utils.prepareFireAnalytics
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import java.util.UUID
import kotlin.random.Random

class AnalyticsLicenseServiceTest {
    private val analyticsRepository: AnalyticsRepository = mockk()

    private fun getTested(): AnalyticsLicenseService = AnalyticsLicenseService(analyticsRepository)

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Nested
    inner class VerifyAnalyticsLicense {
        @Test
        fun `should successfully verify analytics license`() = runTest {
            // Given
            val testAnalytics = prepareFireAnalytics()
            val licenseDTO = prepareRandomLicenseDTO(
                analyticsLicenses = listOf(
                    AnalyticsLicenseDTO(
                        id = "testAnalyticId1",
                        type = "FireSmoke",
                        count = 3
                    ),
                    AnalyticsLicenseDTO(
                        id = "testAnalyticId2",
                        type = "FallDetection",
                        count = 2
                    )
                )
            )
            every { analyticsRepository.findAllByEnabledTrue() } returns listOf(testAnalytics)
            val tested = getTested().apply { assignAnalyticsLicenses(licenseDTO) }

            // Expect
            assertDoesNotThrow {
                tested.reserveLicenseForAnalytics(UUID.randomUUID().toString(), AnalyticsType.FireSmoke)
            }
        }

        @Test
        fun `should throw AnalyticsLicenseLimitExceeded on exceeded count of analytics for license`() = runTest {
            // Given
            val testAnalytics = prepareFireAnalytics()
            val licenseDTO = prepareRandomLicenseDTO(
                analyticsLicenses = listOf(
                    AnalyticsLicenseDTO(
                        id = "testAnalyticId1",
                        type = "FireSmoke",
                        count = 1
                    ),
                    AnalyticsLicenseDTO(
                        id = "testAnalyticId2",
                        type = "FallDetection",
                        count = 2
                    )
                )
            )
            every { analyticsRepository.findAllByEnabledTrue() } returns listOf(testAnalytics)
            val tested = getTested().apply { assignAnalyticsLicenses(licenseDTO) }

            // Expect
            assertThrows<AnalyticsLicenseLimitExceeded> {
                tested.reserveLicenseForAnalytics(UUID.randomUUID().toString(), AnalyticsType.FireSmoke)
            }
        }

        @Test
        fun `should throw AnalyticsLicenseNotFound exception on missing license for analytics type`() = runTest {
            // Given
            val licenseDTO = prepareRandomLicenseDTO(
                analyticsLicenses = listOf(
                    AnalyticsLicenseDTO(
                        id = "testAnalyticId2",
                        type = "FallDetection",
                        count = 2
                    )
                )
            )
            every { analyticsRepository.findAllByEnabledTrue() } returns emptyList()
            val tested = getTested().apply { assignAnalyticsLicenses(licenseDTO) }

            // Expect
            assertThrows<AnalyticsLicenseNotFound> {
                tested.reserveLicenseForAnalytics(UUID.randomUUID().toString(), AnalyticsType.FireSmoke)
            }
        }
    }

    @Nested
    inner class AssignAnalyticsLicensesTest {

        @Test
        fun `should throw AnalyticsLicenseNotFound exception on missing license for analytics type`() {
            // Given
            val analyticsLicenses = listOf(
                AnalyticsLicenseDTO(
                    id = UUID.randomUUID().toString(),
                    type = AnalyticsType.FireSmoke.name,
                    count = 5
                ),
                AnalyticsLicenseDTO(
                    id = UUID.randomUUID().toString(),
                    type = AnalyticsType.FallDetection.name,
                    count = 5
                )
            )
            val licenseDTO = prepareRandomLicenseDTO(analyticsLicenses)
            val expectedResult = mutableMapOf(
                AnalyticsType.FireSmoke to 5,
                AnalyticsType.FallDetection to 5
            )

            // When
            val result = licenseDTO.toAnalyticLicensesMap()

            // Then
            assertEquals(expectedResult, result)
        }

        @Test
        fun `should successfully assign licenses and return proper available analytics`() {
            // Given
            every { analyticsRepository.findAllByEnabledTrue() } returns emptyList()
            val mockedAnalyticsTypes = AnalyticsType.entries.shuffled().take(7)
            val (typesWithPositiveCount, typesWithZeroCount) = mockedAnalyticsTypes.splitAt(3)

            val analyticsLicenses =
                typesWithPositiveCount.map { it.toAnalyticsLicenseDTO(Random.nextInt(1, 10)) } +
                    typesWithZeroCount.map { it.toAnalyticsLicenseDTO(0) }

            val licenseDTO = prepareRandomLicenseDTO(analyticsLicenses = analyticsLicenses)

            // When
            val tested = getTested().apply { assignAnalyticsLicenses(licenseDTO) }
            val availableAnalytics = tested.getRegisteredAnalyticsTypes()

            // Then
            assertThat(availableAnalytics).hasSameElementsAs(typesWithPositiveCount)
            assertThat(availableAnalytics).doesNotContainAnyElementsOf(typesWithZeroCount)
        }
    }

    private fun AnalyticsType.toAnalyticsLicenseDTO(count: Int) = AnalyticsLicenseDTO(
        id = UUID.randomUUID().toString(),
        type = name,
        count = count
    )
}
