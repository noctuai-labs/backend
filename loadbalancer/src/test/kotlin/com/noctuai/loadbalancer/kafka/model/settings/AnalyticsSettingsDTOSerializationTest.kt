package com.noctuai.loadbalancer.kafka.model.settings

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import org.skyscreamer.jsonassert.JSONAssert
import org.skyscreamer.jsonassert.JSONCompareMode
import org.springframework.core.io.ClassPathResource
import kotlin.reflect.KClass

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AnalyticsSettingsDTOSerializationTest {
    private val objectMapper = jacksonObjectMapper()
        .registerModules(JavaTimeModule())
        .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)

    private val correspondingSettingsJsons = mapOf(
        BedExitAnalyticsSettingsDTO::class to "bed_exit",
        FallDetectionAnalyticsSettingsDTO::class to "fall_detection",
        FireBasedAnalyticsSettingsDTO::class to "fire_smoke",
        FireBasedAnalyticsSettingsDTO::class to "fire_smoke_tunnel",
        FlareInspectionAnalyticsSettingsDTO::class to "flare_inspection",
        PPEAnalyticsSettingsDTO::class to "ppe",
        IntruderDetectionAnalyticsSettingsDTO::class to "intruder_detection"
    ).mapValues { (_, fileName) ->
        ClassPathResource("models/settings/$fileName.json").file.readText()
    }

    @ParameterizedTest
    @MethodSource("source")
    fun `should deserialize analytics settings json to DTO class and properly serialize DTO to match original json`(
        expectedClass: KClass<out AnalyticsSettingsDTO>,
        originalJson: String
    ) {
        // Given
        val deserializedDTO = objectMapper.readValue(originalJson, expectedClass.java)

        // When
        val serializedJson = objectMapper.writeValueAsString(deserializedDTO)

        // Then
        JSONAssert.assertEquals(originalJson, serializedJson, JSONCompareMode.STRICT)
    }

    private fun source() = correspondingSettingsJsons.map { (expectedClass, json) ->
        arguments(named(expectedClass.simpleName, expectedClass), json)
    }
}
