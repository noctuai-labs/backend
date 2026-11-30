package com.noctuai.persistence.model.analytics

import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone

val FULL_FRAME_INCLUSION_ZONES = listOf(
    Zone(
        listOf(
            Point(0.0, 0.0),
            Point(1.0, 0.0),
            Point(1.0, 1.0),
            Point(0.0, 1.0)
        )
    )
)
