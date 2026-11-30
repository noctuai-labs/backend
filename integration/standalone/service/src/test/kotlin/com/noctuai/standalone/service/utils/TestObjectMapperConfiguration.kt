package com.noctuai.standalone.service.utils

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper

fun createTestObjectMapper() = jacksonObjectMapper().apply {
    registerModule(JavaTimeModule())
    enable(
        DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
        DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES
    )
    disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
}
