package com.noctuai.commons.utils

import java.math.BigDecimal
import java.math.RoundingMode

private const val DEFAULT_OUTPUT_BIG_DECIMAL_SCALE = 4

fun Float.toOutputBigDecimal(scale: Int = DEFAULT_OUTPUT_BIG_DECIMAL_SCALE): BigDecimal =
    toBigDecimal().setScale(scale, RoundingMode.HALF_UP)

fun Double.toOutputBigDecimal(scale: Int = DEFAULT_OUTPUT_BIG_DECIMAL_SCALE): BigDecimal =
    toBigDecimal().setScale(scale, RoundingMode.HALF_UP)

fun BigDecimal.toOutputBigDecimal(scale: Int = DEFAULT_OUTPUT_BIG_DECIMAL_SCALE): BigDecimal =
    setScale(scale, RoundingMode.HALF_UP)
