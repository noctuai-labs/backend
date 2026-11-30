package com.noctuai.eventprocessor.model.metadata

import java.math.BigDecimal

data class IntruderDetectionMetadata(
    val eventState: DeadTimeEventState,
    val detectionConfidence: BigDecimal,
    val numberOfPeopleOnFrame: Int
) : StreamAnalyticsMetadata {
    companion object {
        val Empty = IntruderDetectionMetadata(
            eventState = DeadTimeEventState.Inactive,
            detectionConfidence = BigDecimal.ZERO,
            numberOfPeopleOnFrame = 0
        )
    }
}
