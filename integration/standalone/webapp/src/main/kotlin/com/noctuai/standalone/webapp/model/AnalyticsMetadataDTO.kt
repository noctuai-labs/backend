package com.noctuai.standalone.webapp.model

import com.fasterxml.jackson.annotation.JsonProperty
import java.math.BigDecimal

sealed interface AnalyticsMetadataDTO

data class FireMetadataDTO(
    @get:JsonProperty("isFireDetected") val isFireDetected: Boolean,
    val fireConfidence: BigDecimal,
    @get:JsonProperty("isSmokeDetected") val isSmokeDetected: Boolean,
    val smokeConfidence: BigDecimal
) : AnalyticsMetadataDTO

data class FallDetectionMetadataDTO(
    @get:JsonProperty("isFallDetected") val isFallDetected: Boolean,
    val fallConfidence: BigDecimal,
    val numberOfPeopleOnFrame: Int
) : AnalyticsMetadataDTO

data class PPEMetadataDTO(
    val numberOfMissingHelmets: Int,
    val numberOfMissingVests: Int,
    val numberOfPeopleOnFrame: Int
) : AnalyticsMetadataDTO

data class FlareInspectionMetadataDTO(
    val numberOfZones: Int,
    val numberOfZonesWithFire: Int,
    val numberOfZonesWithSmoke: Int
) : AnalyticsMetadataDTO

data class IntruderDetectionMetadataDTO(
    @get:JsonProperty("isIntrusionDetected") val isIntrusionDetected: Boolean,
    val detectionConfidence: BigDecimal,
    val numberOfPeopleOnFrame: Int
) : AnalyticsMetadataDTO
