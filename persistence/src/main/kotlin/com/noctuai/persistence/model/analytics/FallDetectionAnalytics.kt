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
@DiscriminatorValue("FallDetection")
class FallDetectionAnalytics(
    stream: Stream,

    @Column(name = COLUMN_PREFIX + "detector_threshold")
    var detectorThreshold: BigDecimal = DEFAULT_DETECTOR_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "threshold")
    var threshold: BigDecimal = DEFAULT_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "exclusion_zones")
    @Convert(converter = ZoneListConverter::class)
    var exclusionZones: List<Zone> = DEFAULT_EXCLUSION_ZONES,

    @Column(name = COLUMN_PREFIX + "inclusion_zones")
    @Convert(converter = ZoneListConverter::class)
    var inclusionZones: List<Zone> = DEFAULT_INCLUSION_ZONES
) : Analytics(type = AnalyticsType.FallDetection, stream = stream) {

    override fun toString() = "FallDetectionAnalytics(" +
        "id=$id, " +
        "type=$type, " +
        "streamId=${stream.id}, " +
        "enabled=$enabled, " +
        "detectorThreshold=$detectorThreshold, " +
        "threshold=$threshold, " +
        "exclusionZones=$exclusionZones, " +
        "inclusionZones=$inclusionZones" +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        val DEFAULT_DETECTOR_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_EXCLUSION_ZONES = emptyList<Zone>()
        val DEFAULT_INCLUSION_ZONES = FULL_FRAME_INCLUSION_ZONES
    }
}
