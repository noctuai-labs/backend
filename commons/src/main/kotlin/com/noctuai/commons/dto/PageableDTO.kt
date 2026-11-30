package com.noctuai.commons.dto

data class PageableDTO<T>(
    val items: List<T>,
    val first: Boolean,
    val last: Boolean,
    val pageSize: Int,
    val pageNumber: Int,
    val totalPages: Int,
    val totalElements: Long
)
