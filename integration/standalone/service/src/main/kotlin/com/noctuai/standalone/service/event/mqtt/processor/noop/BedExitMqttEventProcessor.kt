package com.noctuai.standalone.service.event.mqtt.processor.noop

import com.noctuai.eventprocessor.model.bedexit.BedExitEventData
import com.noctuai.eventprocessor.service.EventProcessor
import org.springframework.stereotype.Service

@Service
class BedExitMqttEventProcessor : EventProcessor<BedExitEventData> {
    override fun processEvent(eventData: BedExitEventData) {
        TODO("Bed exit event processing not implemented in standalone")
    }
}
