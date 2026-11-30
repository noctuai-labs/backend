package com.noctuai.eventprocessor.exception

import com.noctuai.commons.exception.GenericException

class BedExitEventSettingsNotFoundException(
    streamId: String
) : GenericException(message = "Event settings for bed exit analytics not found for $streamId")
