package com.noctuai.standalone.service.extensions

import com.noctuai.commons.dto.license.LicenseDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.utils.toEnumMap

fun LicenseDTO.toAnalyticLicensesMap(): Map<AnalyticsType, Int> = assignedAnalytics
    .filter { it.count > 0 }
    .associate { AnalyticsType.valueOf(it.type) to it.count }
    .toEnumMap()
