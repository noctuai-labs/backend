package com.noctuai.eventprocessor.model.metadata

import java.math.BigDecimal

data class FallDetectionMetadata(
    val eventState: DeadTimeEventState,
    val fallConfidence: BigDecimal,
    val numberOfPeopleOnFrame: Int
) : StreamAnalyticsMetadata {
    companion object {
        val Empty = FallDetectionMetadata(
            eventState = DeadTimeEventState.Inactive,
            fallConfidence = BigDecimal.ZERO,
            numberOfPeopleOnFrame = 0
        )
    }
}
