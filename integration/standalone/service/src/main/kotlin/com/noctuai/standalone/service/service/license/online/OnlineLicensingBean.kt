package com.noctuai.standalone.service.service.license.online

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty

@ConditionalOnProperty(
    value = ["application.licensing.type"],
    havingValue = "online",
    matchIfMissing = true
)
annotation class OnlineLicensingBean
