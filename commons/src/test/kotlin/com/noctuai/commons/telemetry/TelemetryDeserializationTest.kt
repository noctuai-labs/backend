package com.noctuai.commons.telemetry

import com.fasterxml.jackson.annotation.JsonInclude.Include
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.skyscreamer.jsonassert.Customization
import org.skyscreamer.jsonassert.JSONAssert
import org.skyscreamer.jsonassert.JSONCompareMode
import org.skyscreamer.jsonassert.comparator.CustomComparator
import org.springframework.core.io.ClassPathResource
import java.time.Instant

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TelemetryDeserializationTest {
    private val objectMapper = jacksonObjectMapper()
        .registerModule(JavaTimeModule())
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .setSerializationInclusion(Include.NON_NULL)

    private val timeZoneIgnoringComparator =
        CustomComparator(
            JSONCompareMode.STRICT_ORDER,
            Customization("**.timestamp") { first, second ->
                Instant.parse(first.toString()) == Instant.parse(second.toString())
            }
        )

    @ParameterizedTest
    @MethodSource("source")
    fun `should deserialize telemetry json to DTO class and properly serialize DTO to match original json`(
        input: TelemetryDeserializationInput
    ) {
        // When
        val telemetryDTO = objectMapper.readValue<VPATelemetryDTO>(input.inputJson)
        val serializedJson = objectMapper.writeValueAsString(telemetryDTO)

        // Then
        JSONAssert.assertEquals(input.inputJson, serializedJson, timeZoneIgnoringComparator)
        input.expectations(telemetryDTO)
    }

    private fun source() = listOf(
        named(
            "FlareInspection",
            TelemetryDeserializationInput(
                inputJson = ClassPathResource("flare_inspection_telemetry.json").file.readText(),
                expectations = { assertThat(it.analytics.flareInspection).isNotNull }
            )
        ),
        named(
            "IntruderDetection",
            TelemetryDeserializationInput(
                inputJson = ClassPathResource("intruder_detection_telemetry.json").file.readText(),
                expectations = { assertThat(it.analytics.intruderDetection).isNotNull }
            )
        )

    )

    data class TelemetryDeserializationInput(
        val inputJson: String,
        val expectations: (VPATelemetryDTO) -> Unit
    )
}
