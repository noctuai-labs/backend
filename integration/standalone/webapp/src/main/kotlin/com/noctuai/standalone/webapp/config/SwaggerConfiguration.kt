package com.noctuai.standalone.webapp.config

import com.noctuai.commons.dto.AnalyticsDTO
import com.noctuai.commons.dto.AnalyticsUpdateDTO
import com.noctuai.commons.dto.BedExitAnalyticsDTO
import com.noctuai.commons.dto.BedExitAnalyticsUpdateDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsDTO
import com.noctuai.commons.dto.FallDetectionAnalyticsUpdateDTO
import com.noctuai.commons.dto.FireBasedAnalyticsDTO
import com.noctuai.commons.dto.FireBasedAnalyticsUpdateDTO
import com.noctuai.commons.dto.FlareInspectionAnalyticsDTO
import com.noctuai.commons.dto.PPEAnalyticsDTO
import com.noctuai.commons.dto.PPEAnalyticsUpdateDTO
import com.noctuai.standalone.webapp.model.AnalyticsMetadataDTO
import com.noctuai.standalone.webapp.model.FallDetectionMetadataDTO
import com.noctuai.standalone.webapp.model.FireMetadataDTO
import com.noctuai.standalone.webapp.model.PPEMetadataDTO
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.security.SecurityScheme
import org.springdoc.core.utils.SpringDocUtils
import org.springframework.context.annotation.Configuration

@SecurityScheme(
    name = "JWT Security",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT"
)
@Configuration
class SwaggerConfiguration {
    @Schema(
        name = "AnalyticsDTO",
        discriminatorProperty = "type",
        discriminatorMapping = [
            DiscriminatorMapping(value = "FallDetection", schema = FallDetectionAnalyticsDTO::class),
            DiscriminatorMapping(value = "BedExit", schema = BedExitAnalyticsDTO::class),
            DiscriminatorMapping(value = "PPE", schema = PPEAnalyticsDTO::class),
            DiscriminatorMapping(value = "FireSmoke", schema = FireBasedAnalyticsDTO::class),
            DiscriminatorMapping(value = "FireSmokeTunnel", schema = FireBasedAnalyticsDTO::class),
            DiscriminatorMapping(value = "FlareInspection", schema = FlareInspectionAnalyticsDTO::class)
        ],
        anyOf = [
            FallDetectionAnalyticsDTO::class,
            BedExitAnalyticsDTO::class,
            PPEAnalyticsDTO::class,
            FireBasedAnalyticsDTO::class,
            FlareInspectionAnalyticsDTO::class
        ]
    )
    private class AnalyticsDTOSchema

    @Schema(
        name = "AnalyticsUpdateDTO",
        discriminatorProperty = "type",
        discriminatorMapping = [
            DiscriminatorMapping(value = "FallDetection", schema = FallDetectionAnalyticsUpdateDTO::class),
            DiscriminatorMapping(value = "BedExit", schema = BedExitAnalyticsUpdateDTO::class),
            DiscriminatorMapping(value = "PPE", schema = PPEAnalyticsUpdateDTO::class),
            DiscriminatorMapping(value = "FireSmoke", schema = FireBasedAnalyticsUpdateDTO::class),
            DiscriminatorMapping(value = "FireSmokeTunnel", schema = FireBasedAnalyticsUpdateDTO::class),
            DiscriminatorMapping(value = "FlareInspection", schema = FireBasedAnalyticsUpdateDTO::class)
        ],
        oneOf = [
            FallDetectionAnalyticsUpdateDTO::class,
            BedExitAnalyticsUpdateDTO::class,
            PPEAnalyticsUpdateDTO::class,
            FireBasedAnalyticsUpdateDTO::class,
            FireBasedAnalyticsUpdateDTO::class,
            FireBasedAnalyticsUpdateDTO::class,
            FireBasedAnalyticsUpdateDTO::class
        ]
    )
    private class AnalyticsUpdateDTOSchema

    @Schema(
        name = "AnalyticsMetadataDTO",
        oneOf = [FallDetectionMetadataDTO::class, FireMetadataDTO::class, PPEMetadataDTO::class]
    )
    private class AnalyticsMetadataDTOSchema

    init {
        SpringDocUtils.getConfig()
            .replaceWithClass(AnalyticsDTO::class.java, AnalyticsDTOSchema::class.java)
            .replaceWithClass(AnalyticsUpdateDTO::class.java, AnalyticsUpdateDTOSchema::class.java)
            .replaceWithClass(AnalyticsMetadataDTO::class.java, AnalyticsMetadataDTOSchema::class.java)
    }
}
