package com.noctuai.eventprocessor.service

import com.noctuai.eventprocessor.model.EventData

interface EventProcessor<E : EventData> {

    fun processEvent(eventData: E)
}
