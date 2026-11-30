package com.noctuai.persistence.model.analytics

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.Stream
import jakarta.persistence.DiscriminatorValue
import jakarta.persistence.Entity

@Entity
@DiscriminatorValue("FireSmoke")
class FireSmokeAnalytics(
    stream: Stream
) : FireBasedAnalytics(type = AnalyticsType.FireSmoke, stream = stream) {
    override fun toString() = "FireSmokeAnalytics(" +
        "id=$id, " +
        "type=$type, " +
        "streamId=${stream.id}, " +
        "enabled=$enabled, " +
        "type=$type, " +
        "fireThreshold=$fireThreshold, " +
        "smokeThreshold=$smokeThreshold, " +
        "inclusionZone=$inclusionZone, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"
}
