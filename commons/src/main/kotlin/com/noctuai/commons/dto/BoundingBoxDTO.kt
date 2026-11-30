package com.noctuai.commons.dto

import java.math.BigDecimal

data class BoundingBoxDTO(
    val topLeft: PointDTO,
    val bottomRight: PointDTO
)

data class PointDTO(
    val x: BigDecimal,
    val y: BigDecimal
)
