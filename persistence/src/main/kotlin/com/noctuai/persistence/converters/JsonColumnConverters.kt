package com.noctuai.persistence.converters

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.analytics.MonitoringZone
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter

object JsonAttributeConverter {
    val defaultObjectMapper = jacksonObjectMapper().apply {
        registerModule(JavaTimeModule())
        enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
        disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    }
}

@Converter
class TelemetryDTOConverter : AttributeConverter<TelemetryDTO, String> by createJsonAttributeConverter()

@Converter
class MonitoringZonesConverter : AttributeConverter<List<MonitoringZone>, String> by createJsonAttributeConverter()

@Converter
class AnalyticsTypesConverter : AttributeConverter<List<AnalyticsType>, String> by createJsonAttributeConverter()

inline fun <reified T> createJsonAttributeConverter(
    objectMapper: ObjectMapper = JsonAttributeConverter.defaultObjectMapper
) = object : AttributeConverter<T, String> {

    override fun convertToDatabaseColumn(attribute: T): String = objectMapper.writeValueAsString(attribute)

    override fun convertToEntityAttribute(dbData: String): T = objectMapper.readValue(dbData)
}
