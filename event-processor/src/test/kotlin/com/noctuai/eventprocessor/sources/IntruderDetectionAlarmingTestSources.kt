package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.map
import com.noctuai.commons.utils.splitAt
import com.noctuai.eventprocessor.collection.createIntruderDetectionTelemetryInputs
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.IntruderDetectionSettingsCache
import com.noctuai.eventprocessor.model.intruderdetection.IntruderDetectionEventData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.util.UUID
import kotlin.random.Random

object IntruderDetectionAlarmingTestSources {

    private data class DispatchedEventsExpectation(
        val expectedEvents: List<IntruderDetectionEventData>,
        val additionalExpectation: ((List<IntruderDetectionEventData>) -> Unit)? = null
    ) : (List<IntruderDetectionEventData>) -> Unit {
        override fun invoke(events: List<IntruderDetectionEventData>) {
            assertThat(events)
                .usingRecursiveComparison()
                .ignoringFields(IntruderDetectionEventData::id.name, IntruderDetectionEventData::alarmId.name)
                .isEqualTo(expectedEvents)
            additionalExpectation?.invoke(events)
        }
    }

    fun source(): List<Named<IntruderDetectionAlarmingTestInput>> = listOf(
        detectedPassingDeadTimeNotPassingCooldown(),
        detectedContinousPassingDeadTimeAndPassingCooldownFiveTimes(),
        detectedPassingDeadTimeCancelledAndDetectedAgain(),
        detectedButCancelledBeforeDeadTime(),
        notDetected()
    )

    private fun detectedPassingDeadTimeNotPassingCooldown(): Named<IntruderDetectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(1, 4)
        val cooldownSeconds = Random.nextInt(5, 10)
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = delayTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val detectionThreshold = Random.nextFloat()
        val analyticsSettings = IntruderDetectionSettingsCache(detectionThreshold.toBigDecimal())

        val totalTelemetriesCount = delayTimeSeconds + 1 + cooldownSeconds - 1
        val incomingTelemetries = createIntruderDetectionTelemetryInputs(
            count = totalTelemetriesCount,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { true }
        )
        val expectedSentEvents = listOf(
            incomingTelemetries[delayTimeSeconds].toIntruderDetectionEventData(isNew = true)
        )

        val source = IntruderDetectionAlarmingTestInput(
            incomingTelemetries = incomingTelemetries,
            eventingSettings = eventingSettings,
            intruderDetectionSettings = analyticsSettings,
            dispatchedEventsExpectation = DispatchedEventsExpectation(expectedSentEvents)
        )
        return named(
            "Intrusion detected ${incomingTelemetries.size} times, " +
                "passing delay time of $delayTimeSeconds seconds, not passing cooldown of $cooldownSeconds seconds",
            source
        )
    }

    private fun detectedContinousPassingDeadTimeAndPassingCooldownFiveTimes(): Named<IntruderDetectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(10, 20)
        val cooldownSeconds = Random.nextInt(2, 5)
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = delayTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val detectionThreshold = Random.nextFloat()
        val analyticsSettings = IntruderDetectionSettingsCache(detectionThreshold.toBigDecimal())
        val cooldownPassCount = 5
        val totalTelemetriesCount = 1 + delayTimeSeconds + cooldownSeconds * cooldownPassCount
        val incomingTelemetries = createIntruderDetectionTelemetryInputs(
            count = totalTelemetriesCount,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { true }
        )
        val expectedSentEvents = generateSequence(delayTimeSeconds) { it + cooldownSeconds }
            .take(cooldownPassCount + 1)
            .mapIndexed { index, telemetryIndex ->
                incomingTelemetries[telemetryIndex].toIntruderDetectionEventData(isNew = index == 0)
            }.toList()

        val expectation = DispatchedEventsExpectation(expectedSentEvents) { events ->
            val alarmIds = events.map { it.alarmId }.toSet()
            assertThat(alarmIds).singleElement()
        }
        val source = IntruderDetectionAlarmingTestInput(
            incomingTelemetries = incomingTelemetries,
            eventingSettings = eventingSettings,
            intruderDetectionSettings = analyticsSettings,
            dispatchedEventsExpectation = expectation
        )
        return named(
            "Intrusion detected ${incomingTelemetries.size} times, " +
                "passing delay time of $delayTimeSeconds seconds and cooldown $cooldownSeconds seconds 5 times",
            source
        )
    }

    private fun detectedPassingDeadTimeCancelledAndDetectedAgain(): Named<IntruderDetectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(5, 10)
        val cooldownSeconds = Random.nextInt(2, delayTimeSeconds)
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = delayTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val detectionThreshold = Random.nextFloat()
        val analyticsSettings = IntruderDetectionSettingsCache(detectionThreshold.toBigDecimal())
        val beforeCancellationCooldownPassCount = Random.nextInt(3, 5)
        val afterCancellationCooldownPassCount = Random.nextInt(2, 4)
        val beforeCancellationTelemetriesCount =
            1 + delayTimeSeconds + beforeCancellationCooldownPassCount * cooldownSeconds
        val afterCancellationTelemetriesCount =
            1 + delayTimeSeconds + afterCancellationCooldownPassCount * cooldownSeconds
        val totalTelemetriesCount = beforeCancellationTelemetriesCount + afterCancellationTelemetriesCount + 1
        val incomingTelemetries = createIntruderDetectionTelemetryInputs(
            count = totalTelemetriesCount,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { index -> index != beforeCancellationTelemetriesCount }
        )
        val expectedSentEventsBeforeCancellation = generateSequence(delayTimeSeconds) { it + cooldownSeconds }
            .take(beforeCancellationCooldownPassCount + 1)
            .mapIndexed { index, telemetryIndex ->
                incomingTelemetries[telemetryIndex].toIntruderDetectionEventData(isNew = index == 0)
            }.toList()

        val expectedSentEventsAfterCancellation =
            generateSequence(beforeCancellationTelemetriesCount + 1 + delayTimeSeconds) { it + cooldownSeconds }
                .take(afterCancellationCooldownPassCount + 1)
                .mapIndexed { index, telemetryIndex ->
                    incomingTelemetries[telemetryIndex].toIntruderDetectionEventData(isNew = index == 0)
                }.toList()

        val totalSentEvents = expectedSentEventsBeforeCancellation + expectedSentEventsAfterCancellation
        val expectation = DispatchedEventsExpectation(totalSentEvents) { events ->
            val (alarmIdsBeforeCancellation, alarmIdsAfterCancellation) = events
                .splitAt(expectedSentEventsBeforeCancellation.size)
                .map { it.map(IntruderDetectionEventData::alarmId).toSet() }

            assertThat(alarmIdsBeforeCancellation).singleElement()
            assertThat(alarmIdsAfterCancellation).singleElement()
            assertThat(alarmIdsBeforeCancellation).isNotEqualTo(alarmIdsAfterCancellation)
        }

        val source = IntruderDetectionAlarmingTestInput(
            incomingTelemetries = incomingTelemetries,
            eventingSettings = eventingSettings,
            intruderDetectionSettings = analyticsSettings,
            dispatchedEventsExpectation = expectation
        )

        return named(
            "Intrusion detected $beforeCancellationTelemetriesCount times, " +
                "passing delay time of $delayTimeSeconds seconds, " +
                "cancelled in following telemetry, but detected again $afterCancellationTelemetriesCount times",
            source
        )
    }

    private fun detectedButCancelledBeforeDeadTime(): Named<IntruderDetectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(1, 4)
        val cooldownSeconds = Random.nextInt(5, 10)
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = delayTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val detectionThreshold = Random.nextFloat()
        val analyticsSettings = IntruderDetectionSettingsCache(detectionThreshold.toBigDecimal())
        val totalTelemetriesCount = delayTimeSeconds + 1 + cooldownSeconds
        val incomingTelemetries = createIntruderDetectionTelemetryInputs(
            count = totalTelemetriesCount,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { it < delayTimeSeconds }
        )

        val source = IntruderDetectionAlarmingTestInput(
            incomingTelemetries = incomingTelemetries,
            eventingSettings = eventingSettings,
            dispatchedEventsExpectation = DispatchedEventsExpectation(emptyList()),
            intruderDetectionSettings = analyticsSettings
        )

        return named(
            "Intrusion detected $delayTimeSeconds times, " +
                "cancelled just before passing delay time of $delayTimeSeconds seconds",
            source
        )
    }

    private fun notDetected(): Named<IntruderDetectionAlarmingTestInput> {
        val streamId = UUID.randomUUID().toString()
        val delayTimeSeconds = Random.nextInt(1, 4)
        val cooldownSeconds = Random.nextInt(5, 10)
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = delayTimeSeconds,
            nextEventCooldownSeconds = cooldownSeconds
        )
        val detectionThreshold = Random.nextFloat()
        val analyticsSettings = IntruderDetectionSettingsCache(detectionThreshold.toBigDecimal())
        val totalTelemetriesCount = delayTimeSeconds + 1 + cooldownSeconds
        val incomingTelemetries = createIntruderDetectionTelemetryInputs(
            count = totalTelemetriesCount,
            streamId = streamId,
            detectionThreshold = detectionThreshold,
            instructionDetectedMapping = { false }
        )

        val source = IntruderDetectionAlarmingTestInput(
            incomingTelemetries = incomingTelemetries,
            eventingSettings = eventingSettings,
            intruderDetectionSettings = analyticsSettings,
            dispatchedEventsExpectation = DispatchedEventsExpectation(emptyList())
        )

        return named("Intrusion not detected", source)
    }

    private fun IntruderDetectionSingleTelemetryInput.toIntruderDetectionEventData(isNew: Boolean) =
        IntruderDetectionEventData(
            alarmId = UUID.randomUUID().toString(),
            state = if (isNew) ActiveAlarmingEventState.NEW else ActiveAlarmingEventState.CONTINUED,
            streamId = telemetry.streamId,
            timestamp = telemetry.timestamp,
            smoothingResult = smoothingResult
        )
}

data class IntruderDetectionAlarmingTestInput(
    val incomingTelemetries: List<IntruderDetectionSingleTelemetryInput>,
    val eventingSettings: AnalyticsEventingSettingsDTO,
    val intruderDetectionSettings: IntruderDetectionSettingsCache,
    val dispatchedEventsExpectation: (List<IntruderDetectionEventData>) -> Unit
)
