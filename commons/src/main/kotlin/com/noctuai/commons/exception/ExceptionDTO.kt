package com.noctuai.commons.exception

import java.util.UUID

data class ExceptionDTO(
    val id: String? = null,
    val errorId: UUID,
    val description: String
) {
    constructor(id: String?, errorId: UUID = UUID.randomUUID(), genericException: GenericException) : this(
        id,
        errorId,
        genericException.message ?: "no message"
    )
}
