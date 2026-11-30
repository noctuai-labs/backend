package com.noctuai.standalone.webapp.extensions

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity

internal fun <T> T.toResponseEntity(httpStatus: HttpStatus = HttpStatus.OK) = ResponseEntity(this, httpStatus)

internal fun noContentResponseEntity(): ResponseEntity<Unit> = ResponseEntity.noContent().build()
