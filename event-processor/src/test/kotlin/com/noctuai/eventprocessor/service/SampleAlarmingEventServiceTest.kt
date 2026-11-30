package com.noctuai.eventprocessor.service

import com.noctuai.eventprocessor.model.SampleAnalyticsType
import com.noctuai.eventprocessor.model.bedexit.BedExitEventData
import com.noctuai.eventprocessor.model.falldetection.FallDetectionEventData
import com.noctuai.eventprocessor.model.firesmoke.FireSmokeEventData
import com.noctuai.eventprocessor.model.flareinspection.FlareInspectionEventData
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.util.UUID

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal class SampleAlarmingEventServiceTest {

    private val fallDetectionEventProcessor = mockk<EventProcessor<FallDetectionEventData>>(relaxed = true)
    private val fireSmokeEventProcessor = mockk<EventProcessor<FireSmokeEventData>>(relaxed = true)
    private val flareInspectionEventProcessor = mockk<EventProcessor<FlareInspectionEventData>>(relaxed = true)
    private val bedExitEventProcessor = mockk<EventProcessor<BedExitEventData>>(relaxed = true)
    private val ppeEventProcessor = mockk<EventProcessor<PPEEventData>>(relaxed = true)
    private val intruderDetectionEventProcessor = mockk<EventProcessor<IntruderDetectionEventData>>(relaxed = true)
    private val tested: SampleEventService = SampleEventService(
        fallDetectionEventProcessors = listOf(fallDetectionEventProcessor),
        fireSmokeEventProcessors = listOf(fireSmokeEventProcessor),
        flareInspectionEventProcessors = listOf(flareInspectionEventProcessor),
        bedExitEventProcessors = listOf(bedExitEventProcessor),
        ppeEventProcessors = listOf(ppeEventProcessor),
        intruderDetectionEventProcessors = listOf(intruderDetectionEventProcessor)
    )

    @ParameterizedTest
    @MethodSource("generateTestInput")
    fun `should call correct processor for analyticsType`(inputAnalyticsType: SampleAnalyticsType) {
        // Given
        val streamId = UUID.randomUUID().toString()

        // When
        tested.sendSampleEvents(streamId, inputAnalyticsType)

        // Then
        verify {
            when (inputAnalyticsType) {
                SampleAnalyticsType.FireSmoke, SampleAnalyticsType.FireSmokeTunnel ->
                    fireSmokeEventProcessor.processEvent(any())

                SampleAnalyticsType.FallDetection -> fallDetectionEventProcessor.processEvent(any())
                SampleAnalyticsType.BedExit -> bedExitEventProcessor.processEvent(any())
                SampleAnalyticsType.FlareInspection -> flareInspectionEventProcessor.processEvent(any())
                SampleAnalyticsType.PPE -> ppeEventProcessor.processEvent(any())
                SampleAnalyticsType.IntruderDetection -> intruderDetectionEventProcessor.processEvent(any())
            }
        }
    }

    private fun generateTestInput() = listOf(
        SampleAnalyticsType.FallDetection,
        SampleAnalyticsType.FireSmoke,
        SampleAnalyticsType.FireSmokeTunnel,
        SampleAnalyticsType.FlareInspection,
        SampleAnalyticsType.BedExit,
        SampleAnalyticsType.PPE
    )
}
