package com.noctuai.persistence.model.analytics.settings

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.analytics.Analytics
import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import java.io.Serializable

@Embeddable
data class AnalyticsEventingSettingsId(
    @Column(name = Stream.COLUMN_PREFIX + "id")
    val streamId: String,

    @Enumerated(EnumType.STRING)
    @Column(name = Analytics.COLUMN_PREFIX + "type")
    val analyticsType: AnalyticsType
) : Serializable
