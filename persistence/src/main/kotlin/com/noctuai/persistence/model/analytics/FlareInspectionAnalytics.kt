package com.noctuai.persistence.model.analytics

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.converters.MonitoringZonesConverter
import com.noctuai.persistence.model.Stream
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.DiscriminatorValue
import jakarta.persistence.Entity
import java.math.BigDecimal

@Entity
@DiscriminatorValue("FlareInspection")
class FlareInspectionAnalytics(
    stream: Stream,

    @Convert(converter = MonitoringZonesConverter::class)
    @Column(name = COLUMN_PREFIX + "monitoring_zones", nullable = false)
    var monitoringZones: List<MonitoringZone> = emptyList(),

    @Column(name = COLUMN_PREFIX + "fire_threshold")
    var fireThreshold: BigDecimal = DEFAULT_FIRE_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "smoke_threshold")
    var smokeThreshold: BigDecimal = DEFAULT_SMOKE_THRESHOLD
) : Analytics(type = AnalyticsType.FlareInspection, stream = stream) {

    override fun toString() = "FlareInspectionAnalytics(" +
        "id=$id, " +
        "type=$type, " +
        "streamId=${stream.id}, " +
        "enabled=$enabled, " +
        "monitoringZones=$monitoringZones, " +
        "fireThreshold=$fireThreshold, " +
        "smokeThreshold=$smokeThreshold, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        val DEFAULT_FIRE_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_SMOKE_THRESHOLD = BigDecimal("0.5")
    }
}
