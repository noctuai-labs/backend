package com.noctuai.commons.utils.collection

import com.noctuai.commons.dto.analytics.settings.AlarmingAnalyticsSettingsDTO
import com.noctuai.commons.dto.analytics.settings.AnalyticsEventingSettingsDTO
import com.noctuai.commons.dto.analytics.settings.ReportingAnalyticsSettingsDTO
import com.noctuai.commons.dto.license.AnalyticsLicenseDTO
import com.noctuai.commons.dto.license.ClientDTO
import com.noctuai.commons.dto.license.LicenseDTO
import com.noctuai.commons.dto.telemetry.TelemetryBoundingBoxDTO
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.dto.telemetry.TelemetryPointDTO
import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.types.Point
import com.noctuai.commons.types.Zone
import com.noctuai.commons.utils.plus
import org.apache.commons.lang3.RandomStringUtils
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.days

const val STREAM_URL = "streamUrl"
const val TEST_STREAM_NAME = "streamName"
const val TEST_STREAM_URL = "streamUrl"
val UNSCALED_ANALYTICS_THRESHOLD: BigDecimal = BigDecimal.valueOf(0.14)
val UNSCALED_ANALYTICS_THRESHOLD_2: BigDecimal = BigDecimal.valueOf(0.65)
val SAMPLE_ANALYTICS_THRESHOLD: BigDecimal = BigDecimal.valueOf(0.1)
val SAMPLE_ANALYTICS_THRESHOLD_2: BigDecimal = BigDecimal.valueOf(0.7)
val SQUARE_AS_POINTS = Zone(
    listOf(
        Point(0.4, 0.1),
        Point(0.6, 0.1),
        Point(0.6, 0.3),
        Point(0.4, 0.3)
    )
)
val SAMPLE_EXCLUSION_AREA = Zone(
    listOf(
        Point(0.3, 0.1),
        Point(0.5, 0.1),
        Point(0.5, 0.5),
        Point(0.3, 0.5)
    )
)

val DEFAULT_INCLUSION_AREA = listOf(
    Point(0.0, 0.0),
    Point(1.0, 0.0),
    Point(1.0, 1.0),
    Point(0.0, 1.0)
)

val ZONED_DEFAULT_INCLUSION_AREA = Zone(DEFAULT_INCLUSION_AREA)

val ZONED_DEFAULT_INCLUSION_AREA_AS_LIST = listOf(ZONED_DEFAULT_INCLUSION_AREA)

fun createSampleEventingSettingsDTO(
    minEventSeconds: Int = 5,
    nextEventCooldownSeconds: Int = 5,
    analysisIntervalSeconds: Int = 4,
    analysedTimeFrameSeconds: Int = 60,
    reportingEnabled: Boolean = false,
    alarmingEnabled: Boolean = true,
    cumulativeEventOccurrenceTime: BigDecimal = BigDecimal("0.5")
) = AnalyticsEventingSettingsDTO(
    delayTimeSeconds = minEventSeconds,
    reportingSettings = ReportingAnalyticsSettingsDTO(
        isEnabled = reportingEnabled,
        analysisIntervalSeconds = analysisIntervalSeconds,
        cumulativeEventOccurrenceTime = cumulativeEventOccurrenceTime,
        analysedTimeFrameSeconds = analysedTimeFrameSeconds
    ),
    alarmingSettings = AlarmingAnalyticsSettingsDTO(
        isEnabled = alarmingEnabled,
        nextEventCooldownSeconds = nextEventCooldownSeconds
    )
)

fun createRandomBoundingBox(): TelemetryBoundingBoxDTO {
    val topLeft = TelemetryPointDTO(
        x = randomFloat(0.0f, 0.5f),
        y = randomFloat(0.5f, 1.0f)
    )
    val bottomRight = TelemetryPointDTO(
        x = randomFloat(topLeft.x, 1.0f),
        y = randomFloat(0.0f, topLeft.y)
    )
    return TelemetryBoundingBoxDTO(topLeft = topLeft, bottomRight = bottomRight)
}

fun randomFloat(from: Float, until: Float) = Random.nextDouble(from.toDouble(), until.toDouble()).toFloat()

fun prepareRandomLicenseDTO(
    analyticsLicenses: List<AnalyticsLicenseDTO> = prepareRandomAnalyticsLicenses(),
    expireDate: OffsetDateTime? = OffsetDateTime.now() + 30.days
) = LicenseDTO(
    assignedAnalytics = analyticsLicenses,
    client = ClientDTO(
        id = UUID.randomUUID().toString(),
        name = RandomStringUtils.randomAlphabetic(10)
    ),
    expireDate = expireDate
)

fun TelemetryDTO.toVpaTelemetryDTO(vpaStreamId: String) = VPATelemetryDTO(
    vpaStreamId = vpaStreamId,
    analytics = analytics,
    timestamp = timestamp
)

private fun prepareRandomAnalyticsLicenses(): List<AnalyticsLicenseDTO> =
    AnalyticsType.entries.shuffled()
        .take(Random.nextInt(1, AnalyticsType.entries.size))
        .map {
            AnalyticsLicenseDTO(
                id = UUID.randomUUID().toString(),
                type = it.name,
                count = Random.nextInt(0, 10)
            )
        }
