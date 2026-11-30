package com.noctuai.loadbalancer.config

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.databind.DeserializationContext
import com.fasterxml.jackson.databind.JsonDeserializer
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.module.SimpleModule
import com.fasterxml.jackson.module.kotlin.addDeserializer
import com.fasterxml.jackson.module.kotlin.convertValue
import com.fasterxml.jackson.module.kotlin.jacksonTypeRef
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.loadbalancer.kafka.model.settings.AnalyticsSettingsMap
import com.noctuai.loadbalancer.kafka.model.settings.BedExitAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FallDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FireBasedAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.FlareInspectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.IntruderDetectionAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.PPEAnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.asAnalyticsSettingsMap

class AnalyticsSettingsDTODeserializationModule(
    objectMapper: ObjectMapper
) : SimpleModule("AnalyticsSettingsDTODeserializationModule") {

    init {
        addDeserializer(AnalyticsSettingsMap::class, AnalyticsSettingsMapDeserializer(objectMapper))
    }
}

@Suppress("FunctionName")
fun ObjectMapper.AnalyticsSettingsDTODeserializationModule() = AnalyticsSettingsDTODeserializationModule(this)

private class AnalyticsSettingsMapDeserializer(
    private val objectMapper: ObjectMapper
) : JsonDeserializer<AnalyticsSettingsMap>() {

    override fun deserialize(p: JsonParser, ctxt: DeserializationContext): AnalyticsSettingsMap {
        val tree = p.readValueAsTree<JsonNode>()
        return tree.fields().asSequence().associate { (analyticsTypeKey, analyticsSettingsJson) ->
            val analyticsType = objectMapper.convertValue<AnalyticsType>(analyticsTypeKey)
            analyticsType to objectMapper.convertValue(analyticsSettingsJson, analyticsType.toSettingsClassTypeRef())
        }.asAnalyticsSettingsMap()
    }

    private fun AnalyticsType.toSettingsClassTypeRef() = when (this) {
        AnalyticsType.FallDetection -> jacksonTypeRef<FallDetectionAnalyticsSettingsDTO>()
        AnalyticsType.BedExit -> jacksonTypeRef<BedExitAnalyticsSettingsDTO>()
        AnalyticsType.PPE -> jacksonTypeRef<PPEAnalyticsSettingsDTO>()
        AnalyticsType.FlareInspection -> jacksonTypeRef<FlareInspectionAnalyticsSettingsDTO>()
        AnalyticsType.FireSmoke, AnalyticsType.FireSmokeTunnel -> jacksonTypeRef<FireBasedAnalyticsSettingsDTO>()
        AnalyticsType.IntruderDetection -> jacksonTypeRef<IntruderDetectionAnalyticsSettingsDTO>()
    }
}
