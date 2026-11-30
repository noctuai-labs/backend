package com.noctuai.persistence.generators

import com.noctuai.commons.dto.telemetry.TelemetryAnalyticsDTO
import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.dto.telemetry.TelemetryPointDTO
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitAnalyticsDTO
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitDetectionDTO
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitSettingsDTO
import com.noctuai.commons.dto.telemetry.bedexit.TelemetryBedExitValueDTO
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionPersonDTO
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionPostureType
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionSettingsDTO
import com.noctuai.commons.dto.telemetry.falldetection.TelemetryFallDetectionValueDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeAnalyticsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeResultDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeSettingsDTO
import com.noctuai.commons.dto.telemetry.firesmoke.TelemetryFireSmokeStatus
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeValueDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionValueDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionZoneSettingsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionZoneValueDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEAnalyticsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEItemDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEPersonDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPESettingsDTO
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEStatus
import com.noctuai.commons.dto.telemetry.ppe.TelemetryPPEValueDTO
import com.noctuai.commons.utils.then
import java.math.BigDecimal
import java.time.OffsetDateTime

object TelemetryProvider {
    private const val FALL_BASE_OBJECT_ID = 10L
    private const val PPE_BASE_OBJECT_ID = 20L
    private const val BED_EXIT_PERSON_OBJECT_ID = 30L
    private const val BED_EXIT_HEAD_OBJECT_ID = 40L
    private const val BED_EXIT_BED_OBJECT_ID = 50L

    data class TelemetryInstruction(
        val fallDetection: FallDetectionInstruction = FallDetectionInstruction(),
        val ppe: PPEInstruction = PPEInstruction(),
        val fireSmoke: FireInstruction = FireInstruction(),
        val fireSmokeTunnel: FireInstruction = FireInstruction(),
        val bedExit: BedExitInstruction = BedExitInstruction(),
        val flareInspection: FlareInspectionInstruction = FlareInspectionInstruction()
    )

    data class FallDetectionInstruction(
        val enabled: Boolean = false,
        val postures: List<TelemetryFallDetectionPostureType> = emptyList()
    )

    data class PPEInstruction(
        val enabled: Boolean = false,
        val people: List<PPEPersonInstruction> = emptyList()
    )

    data class PPEPersonInstruction(
        val hatStatus: TelemetryPPEStatus = TelemetryPPEStatus.DETECTED,
        val hatConfidence: Float = 0.9f,
        val vestStatus: TelemetryPPEStatus = TelemetryPPEStatus.DETECTED,
        val vestConfidence: Float = 0.9f,
        val personConfidence: Float = 0.9f
    )

    data class FireInstruction(
        val enabled: Boolean = false,
        val fireStatus: TelemetryFireSmokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
        val smokeStatus: TelemetryFireSmokeStatus = TelemetryFireSmokeStatus.NOT_DETECTED,
        val fireConfidence: Float = 0.9f,
        val smokeConfidence: Float = 0.9f,
        val settings: TelemetryFireSmokeSettingsDTO = TelemetryFireSmokeSettingsDTO(
            fireThreshold = BigDecimal("0.5"),
            smokeThreshold = BigDecimal("0.5")
        )
    )

    data class BedExitInstruction(
        val enabled: Boolean = false,
        val people: List<BedExitPersonInstruction> = emptyList(),
        val beds: List<BedExitBedInstruction> = emptyList()
    )

    data class BedExitPersonInstruction(
        val detectionConfidence: Float = 0.5f
    )

    data class BedExitBedInstruction(
        val detectionConfidence: Float = 0.5f
    )

    data class FlareInspectionInstruction(
        val enabled: Boolean = false,
        val settings: TelemetryFlareInspectionSettingsDTO = TelemetryFlareInspectionSettingsDTO(
            monitoringZones = List(5) {
                "zone_id_$it" to TelemetryFlareInspectionZoneSettingsDTO(
                    TelemetryBoundingBoxDTO(
                        topLeft = TelemetryPointDTO(it / 10f, it / 10f),
                        bottomRight = TelemetryPointDTO(it / 10f, it / 10f)
                    )
                )
            }.toMap(),
            fireThreshold = BigDecimal("0.5"),
            smokeThreshold = BigDecimal("0.5")
        ),
        val monitoringZones: List<FlareInspectionZoneInstruction> = emptyList()
    )

    data class FlareInspectionZoneInstruction(
        val fire: FlareInspectionFireSmokeInstruction,
        val smoke: FlareInspectionFireSmokeInstruction,
        val customZoneId: String? = null
    )

    sealed interface FlareInspectionFireSmokeInstruction {
        val confidence: Float

        data class Detected(
            override val confidence: Float = 0.9f,
            val bbox: TelemetryBoundingBoxDTO = TelemetryBoundingBoxDTO(
                topLeft = TelemetryPointDTO(0.1f, 0.2f),
                bottomRight = TelemetryPointDTO(0.3f, 0.4f)
            )
        ) : FlareInspectionFireSmokeInstruction

        data class NotDetected(override val confidence: Float = 0.2f) : FlareInspectionFireSmokeInstruction
    }

    fun generateTelemetryDTO(
        streamId: String,
        timestamp: OffsetDateTime = OffsetDateTime.now(),
        instruction: TelemetryInstruction = TelemetryInstruction()
    ): TelemetryDTO {
        return TelemetryDTO(
            streamId = streamId,
            timestamp = timestamp,
            analytics = TelemetryAnalyticsDTO(
                fallDetection = generateFallDetectionTelemetryDTO(instruction.fallDetection),
                ppe = generatePPETelemetryDTO(instruction.ppe),
                fireSmoke = generateFireSmokeTelemetryDTO(instruction.fireSmoke),
                bedExit = generateBedExitTelemetryDTO(instruction.bedExit),
                fireSmokeTunnel = generateFireSmokeTelemetryDTO(instruction.fireSmokeTunnel),
                flareInspection = generateFlareInspectionTelemetryDTO(instruction.flareInspection)
            )
        )
    }

    private fun generateFallDetectionTelemetryDTO(instruction: FallDetectionInstruction): TelemetryFallDetectionAnalyticsDTO? {
        return instruction.enabled.then {
            TelemetryFallDetectionAnalyticsDTO(
                value = TelemetryFallDetectionValueDTO(
                    people = instruction.postures.mapIndexed { idx, posture ->
                        TelemetryFallDetectionPersonDTO(
                            id = FALL_BASE_OBJECT_ID + idx,
                            bbox = TelemetryBoundingBoxDTO(
                                topLeft = TelemetryPointDTO(0.1f, 0.2f),
                                bottomRight = TelemetryPointDTO(0.3f, 0.4f)
                            ),
                            detectionConfidence = 0.8f,
                            fallConfidence = 0.9f,
                            posture = posture
                        )
                    }
                ),
                settings = TelemetryFallDetectionSettingsDTO(
                    detectionThreshold = BigDecimal("0.5"),
                    fallThreshold = BigDecimal("0.5")
                )
            )
        }
    }

    private fun generatePPETelemetryDTO(instruction: PPEInstruction): TelemetryPPEAnalyticsDTO? {
        return instruction.enabled.then {
            TelemetryPPEAnalyticsDTO(
                value = TelemetryPPEValueDTO(
                    people = instruction.people.mapIndexed { idx, person ->
                        TelemetryPPEPersonDTO(
                            id = PPE_BASE_OBJECT_ID + idx,
                            bbox = TelemetryBoundingBoxDTO(
                                topLeft = TelemetryPointDTO(0.1f, 0.2f),
                                bottomRight = TelemetryPointDTO(0.3f, 0.4f)
                            ),
                            hardHat = TelemetryPPEItemDTO(
                                status = person.hatStatus,
                                detectionConfidence = person.hatConfidence
                            ),
                            vest = TelemetryPPEItemDTO(
                                status = person.vestStatus,
                                detectionConfidence = person.vestConfidence
                            ),
                            detectionConfidence = person.personConfidence
                        )
                    }
                ),
                settings = TelemetryPPESettingsDTO(
                    personDetectionThreshold = BigDecimal("0.5"),
                    hatThreshold = BigDecimal("0.5"),
                    vestThreshold = BigDecimal("0.5")
                )
            )
        }
    }

    private fun generateFireSmokeTelemetryDTO(instruction: FireInstruction): TelemetryFireSmokeAnalyticsDTO? {
        return instruction.enabled.then {
            TelemetryFireSmokeAnalyticsDTO(
                value = TelemetryFireSmokeResultDTO(
                    fireStatus = instruction.fireStatus,
                    fireConfidence = instruction.fireConfidence,
                    smokeStatus = instruction.smokeStatus,
                    smokeConfidence = instruction.smokeConfidence
                ),
                settings = instruction.settings
            )
        }
    }

    private fun generateBedExitTelemetryDTO(instruction: BedExitInstruction): TelemetryBedExitAnalyticsDTO? {
        return instruction.enabled.then {
            TelemetryBedExitAnalyticsDTO(
                value = TelemetryBedExitValueDTO(
                    beds = instruction.beds.mapIndexed { idx, bed ->
                        TelemetryBedExitDetectionDTO(
                            id = BED_EXIT_BED_OBJECT_ID + idx,
                            bbox = TelemetryBoundingBoxDTO(
                                topLeft = TelemetryPointDTO(0.1f, 0.2f),
                                bottomRight = TelemetryPointDTO(0.3f, 0.4f)
                            ),
                            detectionConfidence = bed.detectionConfidence
                        )
                    },
                    heads = instruction.people.mapIndexed { idx, person ->
                        TelemetryBedExitDetectionDTO(
                            id = BED_EXIT_HEAD_OBJECT_ID + idx,
                            bbox = TelemetryBoundingBoxDTO(
                                topLeft = TelemetryPointDTO(0.1f, 0.2f),
                                bottomRight = TelemetryPointDTO(0.3f, 0.4f)
                            ),
                            detectionConfidence = person.detectionConfidence
                        )
                    },
                    people = instruction.people.mapIndexed { idx, person ->
                        TelemetryBedExitDetectionDTO(
                            id = BED_EXIT_PERSON_OBJECT_ID + idx,
                            bbox = TelemetryBoundingBoxDTO(
                                topLeft = TelemetryPointDTO(0.1f, 0.2f),
                                bottomRight = TelemetryPointDTO(0.3f, 0.4f)
                            ),
                            detectionConfidence = person.detectionConfidence
                        )
                    }
                ),
                settings = TelemetryBedExitSettingsDTO(
                    bedDetectionThreshold = BigDecimal("0.5"),
                    headDetectionThreshold = BigDecimal("0.5"),
                    personDetectionThreshold = BigDecimal("0.5")
                )
            )
        }
    }

    private fun generateFlareInspectionTelemetryDTO(instruction: FlareInspectionInstruction) =
        instruction.enabled then {
            TelemetryFlareInspectionAnalyticsDTO(
                settings = instruction.settings,
                value = TelemetryFlareInspectionValueDTO(
                    monitoringZones = instruction.monitoringZones.mapIndexed { idx, instruction ->
                        (instruction.customZoneId ?: "zone_id_$idx") to TelemetryFlareInspectionZoneValueDTO(
                            fire = instruction.fire.toTelemetryValueDTO(),
                            smoke = instruction.smoke.toTelemetryValueDTO()
                        )
                    }.toMap()
                )
            )
        }

    private fun FlareInspectionFireSmokeInstruction.toTelemetryValueDTO() =
        when (this) {
            is FlareInspectionFireSmokeInstruction.Detected -> TelemetryFlareInspectionFireSmokeValueDTO(
                status = TelemetryFlareInspectionFireSmokeStatus.DETECTED,
                confidence = confidence,
                bbox = bbox
            )

            is FlareInspectionFireSmokeInstruction.NotDetected -> TelemetryFlareInspectionFireSmokeValueDTO(
                status = TelemetryFlareInspectionFireSmokeStatus.NOT_DETECTED,
                confidence = confidence,
                bbox = null
            )
        }
}
