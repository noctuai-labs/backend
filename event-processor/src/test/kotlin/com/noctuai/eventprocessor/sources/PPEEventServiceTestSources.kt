package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.commons.utils.plus
import com.noctuai.eventprocessor.collection.createRandomPPEPersonTelemetry
import com.noctuai.eventprocessor.collection.createTestPPEDetectionSettings
import com.noctuai.eventprocessor.extensions.toBoundingBox
import com.noctuai.eventprocessor.model.ActiveAlarmingEventState
import com.noctuai.eventprocessor.model.PPEAnalyticsAnalyticsDetectionSettingsCache
import com.noctuai.eventprocessor.model.ppe.PPEEventData
import com.noctuai.eventprocessor.model.ppe.PPETelemetry
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

object PPEEventServiceTestSources {

    object SingleStreamAndSinglePerson {
        fun ppeEventingSource(): List<Named<PPEEventTestInput>> = listOf(
            missingVestsAndHatsBothPassingDeadTime(),
            missingVestsAndHatsBothPassingDeadTimeButHatsNotTracked(),
            missingVestsAndHatsBothPassingDeadTimeButVestsNotTracked(),
            missingVestsAndHatsNeitherPassingDeadTime(),
            missingVestsPassingDeadTimeAndCancelledMissingHats(),
            cancelledMissingVestsAndHats(),
            missingVestsAndHatsPassingDeadTimeAndPassingCooldownThreeTimes(),
            missingVestsAndHatsPassingDeadTimeButNotPassingCooldown(),
            onlyMissingVestsPassingDeadTimeAndThenOnlyMissingHatsPassingDeadTime()
        )

        private fun missingVestsAndHatsBothPassingDeadTime(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings()
            val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 7)
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(eventingSettings.delayTimeSeconds + 1) {
                val peopleInTelemetry = List(20) {
                    createRandomPPEPersonTelemetry(
                        personId = Random.nextLong(1, 100),
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                } + createRandomPPEPersonTelemetry(
                    personId = affectedPersonId,
                    hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                    vestStatus = TelemetryPPEStatus.NOT_DETECTED
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }
            val expectedProcessedEvents = listOf(
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = incomingTelemetries.last(),
                    missingItemType = PPETrackedItem.HARD_HAT
                ),
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = incomingTelemetries.last(),
                    missingItemType = PPETrackedItem.VEST
                )
            )

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing hat and vest detected ${incomingTelemetries.size} times," +
                    " passing delay time of ${eventingSettings.delayTimeSeconds} seconds for single person within single stream",
                source
            )
        }

        private fun missingVestsAndHatsBothPassingDeadTimeButHatsNotTracked(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings(enumSetOf(PPETrackedItem.VEST))
            val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 7)
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(eventingSettings.delayTimeSeconds + 1) {
                val peopleInTelemetry = List(20) {
                    createRandomPPEPersonTelemetry(
                        personId = Random.nextLong(1, 100),
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                } + createRandomPPEPersonTelemetry(
                    personId = affectedPersonId,
                    hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                    vestStatus = TelemetryPPEStatus.NOT_DETECTED
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }
            val expectedProcessedEvents = listOf(
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = incomingTelemetries.last(),
                    missingItemType = PPETrackedItem.VEST
                )
            )

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing hat and vest detected ${incomingTelemetries.size} times," +
                    " passing delay time of ${eventingSettings.delayTimeSeconds} seconds for single person within single stream",
                source
            )
        }

        private fun missingVestsAndHatsBothPassingDeadTimeButVestsNotTracked(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings(enumSetOf(PPETrackedItem.HARD_HAT))
            val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 7)
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(eventingSettings.delayTimeSeconds + 1) {
                val peopleInTelemetry = List(20) {
                    createRandomPPEPersonTelemetry(
                        personId = Random.nextLong(1, 100),
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                } + createRandomPPEPersonTelemetry(
                    personId = affectedPersonId,
                    hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                    vestStatus = TelemetryPPEStatus.NOT_DETECTED
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }
            val expectedProcessedEvents = listOf(
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = incomingTelemetries.last(),
                    missingItemType = PPETrackedItem.HARD_HAT
                )
            )

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing hat and vest detected ${incomingTelemetries.size} times," +
                    " passing delay time of ${eventingSettings.delayTimeSeconds} seconds for single person within single stream",
                source
            )
        }

        private fun missingVestsAndHatsNeitherPassingDeadTime(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings()
            val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 7)
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(eventingSettings.delayTimeSeconds) {
                val peopleInTelemetry = listOf(
                    createRandomPPEPersonTelemetry(
                        personId = affectedPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }
            val expectedProcessedEvents = emptyList<PPEEventData>()
            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing hat and vest detected ${incomingTelemetries.size} times," +
                    " neither passing delay time of ${eventingSettings.delayTimeSeconds} seconds for single person within single stream",
                source
            )
        }

        private fun missingVestsPassingDeadTimeAndCancelledMissingHats(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings()
            val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 7)
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(eventingSettings.delayTimeSeconds + 1) {
                val peopleInTelemetry = listOf(
                    createRandomPPEPersonTelemetry(
                        personId = affectedPersonId,
                        hardHatStatus = if (it != eventingSettings.delayTimeSeconds - 1) TelemetryPPEStatus.NOT_DETECTED else TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }
            val expectedProcessedEvents = listOf(
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = incomingTelemetries.last(),
                    missingItemType = PPETrackedItem.VEST
                )
            )

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing vest detected ${incomingTelemetries.size} times," +
                    " passing delay time of ${eventingSettings.delayTimeSeconds} seconds," +
                    " missing hat detected but cancelled, for single person within single stream",
                source
            )
        }

        private fun cancelledMissingVestsAndHats(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings()
            val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 7)
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(eventingSettings.delayTimeSeconds + 1) {
                val peopleInTelemetry = listOf(
                    createRandomPPEPersonTelemetry(
                        personId = affectedPersonId,
                        hardHatStatus = if (it != eventingSettings.delayTimeSeconds - 1) TelemetryPPEStatus.NOT_DETECTED else TelemetryPPEStatus.DETECTED,
                        vestStatus = if (it != eventingSettings.delayTimeSeconds - 1) TelemetryPPEStatus.NOT_DETECTED else TelemetryPPEStatus.DETECTED
                    )
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }
            val expectedProcessedEvents = emptyList<PPEEventData>()

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing vest and hat both detected but cancelled, for single person within single stream",
                source
            )
        }

        private fun missingVestsAndHatsPassingDeadTimeAndPassingCooldownThreeTimes(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings()
            val delayTimeSeconds = 7
            val cooldownTimeSeconds = 2
            val cooldownPassCount = 3
            val eventingSettings = createSampleEventingSettingsDTO(
                minEventSeconds = delayTimeSeconds,
                nextEventCooldownSeconds = cooldownTimeSeconds
            )
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(1 + delayTimeSeconds + cooldownTimeSeconds * cooldownPassCount) {
                val peopleInTelemetry = listOf(
                    createRandomPPEPersonTelemetry(
                        personId = affectedPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp + it.seconds
                )
            }

            val expectedTelemetriesResultingInEvents = generateSequence(delayTimeSeconds) { it + cooldownTimeSeconds }
                .take(cooldownPassCount + 1)
                .map { incomingTelemetries[it] }
                .toList()

            val expectedProcessedEvents = expectedTelemetriesResultingInEvents.flatMapIndexed { index, telemetry ->
                listOf(
                    createPPEEventData(
                        isNew = index == 0,
                        affectedPersonId = affectedPersonId,
                        ppeTelemetry = telemetry,
                        missingItemType = PPETrackedItem.HARD_HAT
                    ),
                    createPPEEventData(
                        isNew = index == 0,
                        affectedPersonId = affectedPersonId,
                        ppeTelemetry = telemetry,
                        missingItemType = PPETrackedItem.VEST
                    )
                )
            }

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing hat and vest detected ${incomingTelemetries.size} times," +
                    " passing delay time of ${eventingSettings.delayTimeSeconds} seconds" +
                    " and cooldown time of ${eventingSettings.alarmingSettings.nextEventCooldownSeconds} seconds" +
                    " for single person within single stream",
                source
            )
        }

        private fun missingVestsAndHatsPassingDeadTimeButNotPassingCooldown(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings()
            val delayTimeSeconds = 7
            val cooldownTimeSeconds = 10
            val eventingSettings = createSampleEventingSettingsDTO(
                minEventSeconds = delayTimeSeconds,
                nextEventCooldownSeconds = cooldownTimeSeconds
            )
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(delayTimeSeconds + 1 + cooldownTimeSeconds - 1) {
                val peopleInTelemetry = listOf(
                    createRandomPPEPersonTelemetry(
                        personId = affectedPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }

            val expectedTelemetryToBeProcessed = incomingTelemetries[delayTimeSeconds]

            val expectedProcessedEvents = listOf(
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = expectedTelemetryToBeProcessed,
                    missingItemType = PPETrackedItem.HARD_HAT
                ),
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = expectedTelemetryToBeProcessed,
                    missingItemType = PPETrackedItem.VEST
                )
            )

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Missing hat and vest detected ${incomingTelemetries.size} times," +
                    " passing delay time of ${eventingSettings.delayTimeSeconds} seconds" +
                    " but not passing cooldown time of ${eventingSettings.alarmingSettings.nextEventCooldownSeconds} seconds" +
                    " for second dispatch" +
                    " for single person within single stream",
                source
            )
        }

        private fun onlyMissingVestsPassingDeadTimeAndThenOnlyMissingHatsPassingDeadTime(): Named<PPEEventTestInput> {
            val analyticsDetectionSettings = createTestPPEDetectionSettings()
            val delayTimeSeconds = 7
            val cooldownTimeSeconds = 20
            val eventingSettings = createSampleEventingSettingsDTO(
                minEventSeconds = delayTimeSeconds,
                nextEventCooldownSeconds = cooldownTimeSeconds
            )
            val streamId = UUID.randomUUID().toString()
            val affectedPersonId = Random.nextLong(1, 100)
            val initialTimestamp = OffsetDateTime.now()
            val incomingTelemetries = List(delayTimeSeconds + 1) {
                val peopleInTelemetry = listOf(
                    createRandomPPEPersonTelemetry(
                        personId = affectedPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            } + List(delayTimeSeconds + 1) {
                val peopleInTelemetry = listOf(
                    createRandomPPEPersonTelemetry(
                        personId = affectedPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    )
                )
                PPETelemetry(
                    streamId = streamId,
                    people = peopleInTelemetry,
                    timestamp = initialTimestamp.plusSeconds(it.toLong())
                )
            }

            val telemetryProcessingMissingVest = incomingTelemetries[delayTimeSeconds]

            val telemetryProcessingMissingHat = incomingTelemetries.last()

            val expectedProcessedEvents = listOf(
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = telemetryProcessingMissingVest,
                    missingItemType = PPETrackedItem.VEST
                ),
                createPPEEventData(
                    isNew = true,
                    affectedPersonId = affectedPersonId,
                    ppeTelemetry = telemetryProcessingMissingHat,
                    missingItemType = PPETrackedItem.HARD_HAT
                )
            )

            val source = PPEEventTestInput(
                incomingTelemetries = incomingTelemetries,
                eventingSettings = eventingSettings,
                expectedProcessedEvents = expectedProcessedEvents,
                analyticsDetectionSettings = analyticsDetectionSettings
            )

            return named(
                "Only missing vest detected and passing delay time of $delayTimeSeconds seconds" +
                    " and then only missing hat detected and passing delay time of $delayTimeSeconds seconds," +
                    " should dispatch ${expectedProcessedEvents.size} separate events counting cooldown separately for each item" +
                    " for single person within single stream",
                source
            )
        }
    }

    private fun createPPEEventData(
        isNew: Boolean,
        affectedPersonId: Long,
        ppeTelemetry: PPETelemetry,
        missingItemType: PPETrackedItem
    ): PPEEventData {
        val personData = ppeTelemetry.findPerson(affectedPersonId)
        val missingItemInTelemetry = when (missingItemType) {
            PPETrackedItem.VEST -> personData.vest
            PPETrackedItem.HARD_HAT -> personData.hardHat
        }
        return PPEEventData(
            alarmId = UUID.randomUUID().toString(),
            state = if (isNew) ActiveAlarmingEventState.NEW else ActiveAlarmingEventState.CONTINUED,
            streamId = ppeTelemetry.streamId,
            missingItemType = missingItemType,
            personId = affectedPersonId.toString(),
            detectionBox = personData.bbox.toBoundingBox(),
            personDetectionConfidence = personData.detectionConfidence,
            itemDetectionConfidence = missingItemInTelemetry.detectionConfidence,
            telemetryTimestamp = ppeTelemetry.timestamp
        )
    }

    private fun PPETelemetry.findPerson(personId: Long) = people.first { it.id == personId }
}

data class PPEEventTestInput(
    val incomingTelemetries: List<PPETelemetry>,
    val eventingSettings: AnalyticsEventingSettingsDTO,
    val expectedProcessedEvents: List<PPEEventData>,
    val analyticsDetectionSettings: PPEAnalyticsAnalyticsDetectionSettingsCache
)
