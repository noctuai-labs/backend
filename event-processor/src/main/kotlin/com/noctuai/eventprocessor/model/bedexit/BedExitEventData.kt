package com.noctuai.eventprocessor.model.bedexit

import com.noctuai.eventprocessor.model.EventData
import java.util.UUID

data class BedExitEventData(
    override val streamId: String,
    val telemetry: BedExitTelemetry,
    override val id: UUID = UUID.randomUUID()
) : EventData
