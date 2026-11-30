package com.noctuai.eventprocessor.model.metadata

data class PPEMetadata(
    val numberOfMissingHelmets: Int,
    val numberOfMissingVests: Int,
    val numberOfPeopleOnFrame: Int
) : StreamAnalyticsMetadata
