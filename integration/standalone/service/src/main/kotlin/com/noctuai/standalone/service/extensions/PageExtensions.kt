package com.noctuai.standalone.service.extensions

import com.noctuai.commons.dto.PageableDTO
import org.springframework.data.domain.Page

fun <T> Page<T>.toDTO() = PageableDTO<T>(
    items = content,
    first = isFirst,
    last = isLast,
    pageSize = size,
    pageNumber = number,
    totalPages = totalPages,
    totalElements = totalElements
)
