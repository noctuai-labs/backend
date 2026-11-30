package com.noctuai.eventprocessor.model.metadata

import java.math.BigDecimal
import java.time.OffsetDateTime

sealed interface StreamAnalyticsMetadata

data class SingleFrameConfidences(
    val fireConfidence: BigDecimal,
    val smokeConfidence: BigDecimal
)

sealed interface DeadTimeEventState {
    data object Inactive : DeadTimeEventState
    data class WithinDeadTime(val detectedAt: OffsetDateTime) : DeadTimeEventState
    data object Active : DeadTimeEventState
}

fun DeadTimeEventState.getNewState(
    isEventDetected: Boolean,
    newEventTimestamp: OffsetDateTime,
    deadTimeSeconds: Long
): DeadTimeEventState = when (isEventDetected) {
    false -> DeadTimeEventState.Inactive
    true -> when (this) {
        DeadTimeEventState.Active -> this
        DeadTimeEventState.Inactive -> DeadTimeEventState.WithinDeadTime(newEventTimestamp)
        is DeadTimeEventState.WithinDeadTime ->
            this.takeIf { it.detectedAt.plusSeconds(deadTimeSeconds) > newEventTimestamp }
                ?: DeadTimeEventState.Active
    }
}
