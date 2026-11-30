package com.noctuai.standalone.service.service.license.online

import java.util.UUID

object InstanceIdGenerator {

    fun generateInstanceId(): UUID = UUID.randomUUID()
}
