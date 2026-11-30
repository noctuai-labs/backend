package com.noctuai.standalone.service.event.common

import com.noctuai.commons.dto.BoundingBoxDTO
import com.noctuai.commons.dto.PointDTO
import com.noctuai.commons.types.BoundingBox
import com.noctuai.commons.types.Point
import com.noctuai.commons.utils.toOutputBigDecimal

fun BoundingBox.toBoundingBoxInEvent() = BoundingBoxDTO(
    topLeft = topLeft.toPointInEvent(),
    bottomRight = bottomRight.toPointInEvent()
)

private fun Point.toPointInEvent() = PointDTO(x = x.toOutputBigDecimal(), y = y.toOutputBigDecimal())
