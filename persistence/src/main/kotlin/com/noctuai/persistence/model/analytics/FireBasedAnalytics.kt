package com.noctuai.persistence.model.analytics

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.converters.SingleZoneConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.DiscriminatorColumn
import jakarta.persistence.Entity
import jakarta.persistence.Inheritance
import jakarta.persistence.InheritanceType
import java.math.BigDecimal

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = Analytics.COLUMN_PREFIX + "type")
abstract class FireBasedAnalytics(
    stream: Stream,

    type: AnalyticsType,

    @Column(name = COLUMN_PREFIX + "fire_threshold")
    var fireThreshold: BigDecimal = DEFAULT_FIRE_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "smoke_threshold")
    var smokeThreshold: BigDecimal = DEFAULT_SMOKE_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "inclusion_zones")
    @Convert(converter = SingleZoneConverter::class)
    var inclusionZone: Zone = DEFAULT_INCLUSION_ZONE
) : Analytics(type = type, stream = stream) {
    companion object {
        val DEFAULT_FIRE_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_SMOKE_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_INCLUSION_ZONE = Zone(
            listOf(
                Point(0.0, 0.0),
                Point(1.0, 1.0)
            )
        )
    }
}
