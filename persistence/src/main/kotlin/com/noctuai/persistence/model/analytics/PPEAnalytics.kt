package com.noctuai.persistence.model.analytics

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.PPETrackedItem
import com.noctuai.commons.types.Zone
import com.noctuai.commons.utils.enumSetOf
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.converters.PPETrackedItemsConverter
import com.noctuai.persistence.model.analytics.converters.ZoneListConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.DiscriminatorValue
import jakarta.persistence.Entity
import java.math.BigDecimal

@Entity
@DiscriminatorValue("PPE")
class PPEAnalytics(
    stream: Stream,

    @Column(name = COLUMN_PREFIX + "person_detection_threshold", nullable = true)
    var personDetectionThreshold: BigDecimal = DEFAULT_PERSON_DETECTION_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "vest_threshold", nullable = true)
    var vestThreshold: BigDecimal = DEFAULT_VEST_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "hat_threshold", nullable = true)
    var hatThreshold: BigDecimal = DEFAULT_HAT_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "exclusion_zones")
    @Convert(converter = ZoneListConverter::class)
    var exclusionZones: List<Zone> = DEFAULT_EXCLUSION_ZONES,

    @Column(name = COLUMN_PREFIX + "inclusion_zones")
    @Convert(converter = ZoneListConverter::class)
    var inclusionZones: List<Zone> = DEFAULT_INCLUSION_ZONES,

    @Convert(converter = PPETrackedItemsConverter::class)
    @Column(name = COLUMN_PREFIX + "tracked_items")
    var trackedItems: Set<PPETrackedItem> = enumSetOf(PPETrackedItem.HARD_HAT, PPETrackedItem.VEST)
) : Analytics(type = AnalyticsType.PPE, stream = stream) {

    override fun toString(): String = "PPEAnalytics(" +
        "id=$id, " +
        "type=$type, " +
        "streamId=${stream.id}, " +
        "enabled=$enabled, " +
        "personDetectionThreshold=$personDetectionThreshold, " +
        "vestThreshold=$vestThreshold, " +
        "hatThreshold=$hatThreshold, " +
        "exclusionZones=$exclusionZones, " +
        "inclusionZones=$inclusionZones, " +
        "trackedItems=$trackedItems, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        val DEFAULT_PERSON_DETECTION_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_VEST_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_HAT_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_EXCLUSION_ZONES = emptyList<Zone>()
        val DEFAULT_INCLUSION_ZONES = FULL_FRAME_INCLUSION_ZONES
    }
}
