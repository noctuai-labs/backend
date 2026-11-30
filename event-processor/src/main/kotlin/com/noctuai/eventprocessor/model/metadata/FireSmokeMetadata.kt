package com.noctuai.eventprocessor.model.metadata

data class FireSmokeMetadata(
    val singleFrameConfidences: SingleFrameConfidences,
    val smoothedEventStates: FireSmokeStates
) : StreamAnalyticsMetadata

data class FireSmokeStates(
    val fire: DeadTimeEventState,
    val smoke: DeadTimeEventState
)
