package com.noctuai.eventprocessor.service.ppe

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.exception.MetadataNotFoundException
import com.noctuai.eventprocessor.model.ppe.PPETelemetry
import com.noctuai.eventprocessor.sources.PPEMetadataServiceTestSources
import com.noctuai.eventprocessor.sources.PPEMetadataTestInput
import com.noctuai.persistence.repository.StreamRepository
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.util.UUID

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PPEMetadataServiceTest {
    private val streamRepositoryMock = mockk<StreamRepository>()
    private fun getTested() = PPEMetadataService()

    @BeforeEach
    fun setUp() {
        every { streamRepositoryMock.findAll() } returns emptyList()
    }

    @AfterEach
    fun cleanUp() {
        clearAllMocks()
    }

    @Test
    fun `should correctly remove stream metadata and throw exception on get`() {
        // Given
        val streamId = UUID.randomUUID().toString()
        val tested = getTested()
        tested.removeStreamAnalyticsMetadata(streamId)

        // Expect
        assertThrows<MetadataNotFoundException> { tested.getAnalyticsMetadata(streamId, AnalyticsType.PPE) }
    }

    @ParameterizedTest
    @MethodSource("ppeMetadataTestSource")
    fun `should update and return metadata for PPE analyticsType`(
        ppeMetadataTestInput: PPEMetadataTestInput
    ) {
        // Given
        val streamId = UUID.randomUUID().toString()
        val tested = getTested()

        // When
        ppeMetadataTestInput.incomingTelemetryData.forEach {
            tested.updateMetadata(
                ppeTelemetry = PPETelemetry(
                    streamId = streamId,
                    people = it.peopleList,
                    timestamp = it.incomingTelemetryTimestamp
                ),
                eventingSettings = ppeMetadataTestInput.eventingSettings
            )
        }
        val result = tested.getAnalyticsMetadata(streamId, AnalyticsType.PPE)

        // Then
        assertEquals(ppeMetadataTestInput.expectedResult, result)
    }

    private fun ppeMetadataTestSource() = PPEMetadataServiceTestSources.ppeMetadataSource()
}
