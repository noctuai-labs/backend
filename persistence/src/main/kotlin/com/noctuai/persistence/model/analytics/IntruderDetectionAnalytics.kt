package com.noctuai.persistence.model.analytics

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.types.Zone
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.converters.ZoneListConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.DiscriminatorValue
import jakarta.persistence.Entity
import java.math.BigDecimal

@Entity
@DiscriminatorValue("IntruderDetection")
class IntruderDetectionAnalytics(
    stream: Stream,

    @Column(name = COLUMN_PREFIX + "intruder_detection_threshold")
    var intruderDetectionThreshold: BigDecimal = DEFAULT_INTRUDER_DETECTION_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "inclusion_zones")
    @Convert(converter = ZoneListConverter::class)
    var inclusionZones: List<Zone> = DEFAULT_INCLUSION_ZONES
) : Analytics(type = AnalyticsType.IntruderDetection, stream = stream) {

    override fun toString(): String = "PPEAnalytics(" +
        "id=$id, " +
        "type=$type, " +
        "streamId=${stream.id}, " +
        "enabled=$enabled, " +
        "intruderDetectionThreshold=$intruderDetectionThreshold, " +
        "inclusionZones=$inclusionZones, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        val DEFAULT_INTRUDER_DETECTION_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_INCLUSION_ZONES = FULL_FRAME_INCLUSION_ZONES
    }
}
