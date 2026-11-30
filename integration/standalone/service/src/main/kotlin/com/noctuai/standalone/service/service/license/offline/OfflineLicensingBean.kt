package com.noctuai.standalone.service.service.license.offline

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty

@ConditionalOnProperty(
    value = ["application.licensing.type"],
    havingValue = "offline",
    matchIfMissing = false
)
annotation class OfflineLicensingBean
