package com.noctuai.persistence.model.analytics

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.Stream
import jakarta.persistence.Column
import jakarta.persistence.DiscriminatorValue
import jakarta.persistence.Entity
import java.math.BigDecimal

@Entity
@DiscriminatorValue("BedExit")
class BedExitAnalytics(
    stream: Stream,

    @Column(name = COLUMN_PREFIX + "person_threshold", nullable = true)
    var personThreshold: BigDecimal = DEFAULT_PERSON_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "head_threshold", nullable = true)
    var headThreshold: BigDecimal = DEFAULT_HEAD_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "bed_threshold", nullable = true)
    var bedThreshold: BigDecimal = DEFAULT_BED_THRESHOLD,

    @Column(name = COLUMN_PREFIX + "min_bed_exit_seconds", nullable = true)
    var minBedExitSeconds: Int = DEFAULT_MIN_BED_EXIT_SECONDS,

    @Column(name = COLUMN_PREFIX + "min_bed_enter_seconds", nullable = true)
    var minBedEnterSeconds: Int = DEFAULT_MIN_BED_ENTER_SECONDS
) : Analytics(type = AnalyticsType.BedExit, stream = stream) {

    override fun toString() = "BedExitAnalytics(" +
        "id=$id, " +
        "type=$type, " +
        "streamId=${stream.id}, " +
        "enabled=$enabled, " +
        "personThreshold=$personThreshold, " +
        "headThreshold=$headThreshold, " +
        "bedThreshold=$bedThreshold, " +
        "minBedExitSeconds=$minBedExitSeconds, " +
        "minBedEnterSeconds=$minBedEnterSeconds, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        val DEFAULT_PERSON_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_HEAD_THRESHOLD = BigDecimal("0.5")
        val DEFAULT_BED_THRESHOLD = BigDecimal("0.5")
        const val DEFAULT_MIN_BED_EXIT_SECONDS = 5
        const val DEFAULT_MIN_BED_ENTER_SECONDS = 5
    }
}
