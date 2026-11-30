package com.noctuai.standalone.service.config

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.addMixIn
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.noctuai.commons.dto.AnalyticsDTO
import com.noctuai.commons.dto.AnalyticsUpdateDTO
import com.noctuai.commons.dto.BedExitAnalyticsDTO
import com.noctuai.commons.dto.BedExitAnalyticsUpdateDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.FireBasedAnalyticsDTO
import com.noctuai.commons.dto.FireBasedAnalyticsUpdateDTO
import com.noctuai.commons.dto.FlareInspectionAnalyticsDTO
import com.noctuai.commons.dto.FlareInspectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.IntruderDetectionAnalyticsDTO
import com.noctuai.commons.dto.IntruderDetectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.PPEAnalyticsDTO
import com.noctuai.commons.dto.PPEAnalyticsUpdateDTO
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class JacksonConfiguration {

    @Bean
    fun objectMapper(): ObjectMapper = jacksonObjectMapper().apply {
        registerModule(JavaTimeModule())
        enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
        disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        addMixIn<AnalyticsDTO, JacksonAnalyticsDTOPolymorphismMixIn>()
        addMixIn<AnalyticsUpdateDTO, JacksonAnalyticsUpdateDTOPolymorphismMixIn>()
    }

    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true
    )
    @JsonSubTypes(
        JsonSubTypes.Type(value = FallDetectionAnalyticsDTO::class, name = "FallDetection"),
        JsonSubTypes.Type(value = BedExitAnalyticsDTO::class, name = "BedExit"),
        JsonSubTypes.Type(value = PPEAnalyticsDTO::class, name = "PPE"),
        JsonSubTypes.Type(
            value = FireBasedAnalyticsDTO::class,
            names = ["FireSmoke", "FireSmokeTunnel"]
        ),
        JsonSubTypes.Type(value = FlareInspectionAnalyticsDTO::class, name = "FlareInspection"),
        JsonSubTypes.Type(value = IntruderDetectionAnalyticsDTO::class, name = "IntruderDetection")
    )
    private interface JacksonAnalyticsDTOPolymorphismMixIn

    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true
    )
    @JsonSubTypes(
        JsonSubTypes.Type(value = FallDetectionAnalyticsUpdateDTO::class, name = "FallDetection"),
        JsonSubTypes.Type(value = BedExitAnalyticsUpdateDTO::class, name = "BedExit"),
        JsonSubTypes.Type(value = PPEAnalyticsUpdateDTO::class, name = "PPE"),
        JsonSubTypes.Type(
            value = FireBasedAnalyticsUpdateDTO::class,
            names = ["FireSmoke", "FireSmokeTunnel"]
        ),
        JsonSubTypes.Type(value = FlareInspectionAnalyticsUpdateDTO::class, name = "FlareInspection"),
        JsonSubTypes.Type(value = IntruderDetectionAnalyticsUpdateDTO::class, name = "IntruderDetection")
    )
    private interface JacksonAnalyticsUpdateDTOPolymorphismMixIn
}
