package com.noctuai.loadbalancer.kafka.model.analyticcontrol

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonTypeRef
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.loadbalancer.config.AnalyticsSettingsDTODeserializationModule
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.skyscreamer.jsonassert.Customization
import org.skyscreamer.jsonassert.JSONAssert
import org.skyscreamer.jsonassert.JSONCompareMode
import org.skyscreamer.jsonassert.comparator.CustomComparator
import org.springframework.core.io.ClassPathResource
import java.time.OffsetDateTime

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AnalyticControlKafkaMessageSerializationTest {
    private val objectMapper = jacksonObjectMapper().apply {
        registerModules(JavaTimeModule(), AnalyticsSettingsDTODeserializationModule())
        disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
    }

    private val correspondingJsons = mapOf(
        jacksonTypeRef<KafkaPayload<AnalyticControlResponse>>() to "analytic_control_response_kafka_payload",
        jacksonTypeRef<KafkaPayload<AnalyticControlRequest>>() to "analytic_control_request_kafka_payload"
    ).mapValues { (_, fileName) ->
        ClassPathResource("models/analytic-control/$fileName.json").file.readText()
    }

    @ParameterizedTest
    @MethodSource("source")
    fun `should deserialize analytics settings json to DTO class and properly serialize DTO to match original json`(
        expectedTypeRef: TypeReference<*>,
        originalJson: String
    ) {
        // Given
        val deserializedPayload = objectMapper.readValue(originalJson, expectedTypeRef)

        // When
        val serializedJson = objectMapper.writeValueAsString(deserializedPayload)

        // Then
        JSONAssert.assertEquals(
            originalJson,
            serializedJson,
            jsonTimestampComparator("message.timestamp")
        )
    }

    private fun source() = correspondingJsons.map { (typeRef, json) ->
        Arguments.arguments(Named.named(typeRef.type.typeName, typeRef), json)
    }

    private fun jsonTimestampComparator(timestampJsonPath: String) = CustomComparator(
        JSONCompareMode.LENIENT,
        Customization(timestampJsonPath) { first, second ->
            OffsetDateTime.parse(first.toString()) == OffsetDateTime.parse(second.toString())
        }
    )
}
