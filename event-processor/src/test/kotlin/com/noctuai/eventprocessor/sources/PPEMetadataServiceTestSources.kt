package com.noctuai.eventprocessor.sources

import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import com.noctuai.commons.dto.telemetry.TelemetryPointDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEItemDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEPersonDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.utils.collection.createSampleEventingSettingsDTO
import com.noctuai.eventprocessor.model.metadata.PPEMetadata
import org.junit.jupiter.api.Named
import java.time.OffsetDateTime

object PPEMetadataServiceTestSources {

    fun ppeMetadataSource() = listOf(
        metadataTest2MissingHats1MissingVest4People(),
        metadataTest1MissingVest2PeopleNotPassingDeadTime()
    )

    private fun metadataTest1MissingVest2PeopleNotPassingDeadTime(): Named<PPEMetadataTestInput> {
        val eventingSettings = createSampleEventingSettingsDTO(
            minEventSeconds = 8
        )
        val firstPersonId = 1L
        val secondPersonId = 2L
        val incomingTelemetryData = listOf(
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(5),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(4),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(3),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(2),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(1),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now(),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    )
                )
            )
        )
        val source = PPEMetadataTestInput(
            incomingTelemetryData = incomingTelemetryData,
            expectedResult = PPEMetadata(
                numberOfMissingVests = 0,
                numberOfMissingHelmets = 0,
                numberOfPeopleOnFrame = 2
            ),
            eventingSettings = eventingSettings
        )

        return Named.named(
            "PPE metadata result for ${incomingTelemetryData.size} telemetries with missingHats for" +
                " ${source.expectedResult.numberOfMissingHelmets} people and missingVests " +
                "for ${source.expectedResult.numberOfMissingVests} detection that" +
                " did not pass deadTime of" +
                " ${eventingSettings.delayTimeSeconds} ",
            source
        )
    }

    private fun metadataTest2MissingHats1MissingVest4People(): Named<PPEMetadataTestInput> {
        val eventingSettings = createSampleEventingSettingsDTO(minEventSeconds = 4)
        val firstPersonId = 1L
        val secondPersonId = 2L
        val thirdPersonId = 3L
        val fourthPersonId = 4L
        val incomingTelemetryData = listOf(
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(5),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = thirdPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(4),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = thirdPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(3),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = thirdPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(2),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = thirdPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now().minusSeconds(1),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = thirdPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    )
                )
            ),
            PPEIncomingTelemetryData(
                incomingTelemetryTimestamp = OffsetDateTime.now(),
                peopleList = listOf(
                    preparePPEPersonTelemetry(
                        personId = firstPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = secondPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = thirdPersonId,
                        hardHatStatus = TelemetryPPEStatus.NOT_DETECTED,
                        vestStatus = TelemetryPPEStatus.NOT_DETECTED
                    ),
                    preparePPEPersonTelemetry(
                        personId = fourthPersonId,
                        hardHatStatus = TelemetryPPEStatus.DETECTED,
                        vestStatus = TelemetryPPEStatus.DETECTED
                    )
                )
            )
        )
        val source = PPEMetadataTestInput(
            incomingTelemetryData = incomingTelemetryData,
            expectedResult = PPEMetadata(
                numberOfMissingVests = 1,
                numberOfMissingHelmets = 2,
                numberOfPeopleOnFrame = 4
            ),
            eventingSettings = eventingSettings
        )

        return Named.named(
            "PPE metadata result for ${incomingTelemetryData.size} telemetries with missingHats for" +
                " ${source.expectedResult.numberOfMissingHelmets} people and missingVests " +
                "for ${source.expectedResult.numberOfMissingVests} detection that passed deadTime of" +
                " ${eventingSettings.delayTimeSeconds} ",
            source
        )
    }

    private fun preparePPEPersonTelemetry(
        personId: Long,
        hardHatStatus: TelemetryPPEStatus,
        vestStatus: TelemetryPPEStatus
    ) = TelemetryPPEPersonDTO(
        id = personId,
        bbox = TelemetryBoundingBoxDTO(
            topLeft = TelemetryPointDTO(
                x = 0.0f,
                y = 0.9f
            ),
            bottomRight = TelemetryPointDTO(
                x = 0.0f,
                y = 0.9f
            )
        ),
        detectionConfidence = 0.5f,
        hardHat = TelemetryPPEItemDTO(
            status = hardHatStatus,
            detectionConfidence = 0.5f
        ),
        vest = TelemetryPPEItemDTO(
            status = vestStatus,
            detectionConfidence = 0.5f
        )
    )
}

data class PPEIncomingTelemetryData(
    val peopleList: List<TelemetryPPEPersonDTO>,
    val incomingTelemetryTimestamp: OffsetDateTime
)

data class PPEMetadataTestInput(
    val incomingTelemetryData: List<PPEIncomingTelemetryData>,
    val expectedResult: PPEMetadata,
    val eventingSettings: AnalyticsEventingSettingsDTO
)
