package com.noctuai.eventprocessor.exception

import com.noctuai.commons.exception.GenericException

class InvalidTelemetryException(
    streamId: String
) : GenericException(message = "Telemetry is missing values for necessary fields - streamId: $streamId")
