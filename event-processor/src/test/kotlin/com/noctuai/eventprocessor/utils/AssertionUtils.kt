package com.noctuai.eventprocessor.utils

import com.noctuai.commons.utils.matchNotThrowing
import com.noctuai.eventprocessor.model.AlarmingEventData
import io.mockk.MockKVerificationScope
import org.assertj.core.api.Assertions.assertThat

inline fun <reified T : AlarmingEventData> MockKVerificationScope.alarmingEventMatcher(
    expectedEvent: T,
    ignoreAlarmId: Boolean = true
): T = matchNotThrowing { passedEventData ->
    val fieldsToIgnore = buildList {
        add(AlarmingEventData::id)
        if (ignoreAlarmId) add(AlarmingEventData::alarmId)
    }
    assertThat(passedEventData)
        .usingRecursiveComparison()
        .ignoringFields(*fieldsToIgnore.map { it.name }.toTypedArray())
        .isEqualTo(expectedEvent)
}
