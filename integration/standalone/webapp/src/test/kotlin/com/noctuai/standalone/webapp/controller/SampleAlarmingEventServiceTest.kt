package com.noctuai.standalone.webapp.controller

import com.noctuai.eventprocessor.model.SampleAnalyticsType
import com.noctuai.eventprocessor.service.SampleEventService
import com.noctuai.standalone.webapp.model.SampleAnalyticsTypeDTO
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.util.UUID

internal class SampleAlarmingEventServiceTest {

    private val sampleEventService: SampleEventService = mockk()
    private val tested = SampleEventController(sampleEventService)

    @Test
    fun `should delegate sendTestEvents to service`() {
        // Given
        val streamId = UUID.randomUUID()
        justRun { sampleEventService.sendSampleEvents(any(), any()) }

        // When
        tested.sendTestEvents(streamId, SampleAnalyticsTypeDTO.FireSmoke)

        // Then
        verify(exactly = 1) {
            sampleEventService.sendSampleEvents(streamId.toString(), SampleAnalyticsType.FireSmoke)
        }
    }
}
