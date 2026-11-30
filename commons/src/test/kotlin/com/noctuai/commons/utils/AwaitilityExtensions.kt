package com.noctuai.commons.utils

import io.github.oshai.kotlinlogging.KotlinLogging
import org.awaitility.core.ConditionFactory
import kotlin.time.Duration
import kotlin.time.toJavaDuration

private val logger = KotlinLogging.logger { }

infix fun ConditionFactory.atMost(duration: Duration): ConditionFactory = atMost(duration.toJavaDuration())

infix fun ConditionFactory.atLeast(duration: Duration): ConditionFactory = atLeast(duration.toJavaDuration())

infix fun ConditionFactory.pollInterval(pollInterval: Duration): ConditionFactory =
    pollInterval(pollInterval.toJavaDuration())

infix fun ConditionFactory.pollDelay(pollDelay: Duration): ConditionFactory = pollDelay(pollDelay.toJavaDuration())

infix fun ConditionFactory.untilCompleted(block: () -> Unit): Unit = dontCatchUncaughtExceptions()
    .ignoreExceptions()
    .untilAsserted {
        runCatching { block() }
            .onFailure { logger.error(it) { "Exception during await block evaluation: " } }
            .getOrThrow()
    }

infix fun <T> ConditionFactory.untilNotThrows(block: () -> T): T =
    until({ runCatching { block() } }, { it.isSuccess }).getOrThrow()
