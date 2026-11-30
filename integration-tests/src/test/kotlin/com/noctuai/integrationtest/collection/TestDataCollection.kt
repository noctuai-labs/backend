package com.noctuai.integrationtest.collection

import com.noctuai.commons.dto.license.AnalyticsLicenseDTO
import com.noctuai.commons.dto.license.ClientDTO
import com.noctuai.commons.dto.license.LicenseDTO
import com.noctuai.commons.dto.license.RefreshTokenDTO
import com.noctuai.commons.dto.license.response.EncryptedApplicationIdDTO
import com.noctuai.commons.dto.license.response.EncryptedRefreshTokenDTO
import com.noctuai.commons.dto.license.response.RefreshTokenApiDTO
import com.noctuai.commons.dto.telemetry.TelemetryAnalyticsDTO
import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.commons.dto.telemetry.VPATelemetryDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeStatus
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionFireSmokeValueDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionValueDTO
import com.noctuai.commons.dto.telemetry.flareinspection.TelemetryFlareInspectionZoneValueDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionAnalyticsDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionIntruderDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionSettingsDTO
import com.noctuai.commons.dto.telemetry.intruderdetection.TelemetryIntruderDetectionValueDTO
import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.commons.kafka.KafkaMessage
import com.noctuai.commons.kafka.KafkaPayload
import com.noctuai.commons.types.Zone
import com.noctuai.commons.utils.collection.createRandomBoundingBox
import com.noctuai.commons.utils.collection.randomFloat
import com.noctuai.commons.utils.collection.toVpaTelemetryDTO
import com.noctuai.commons.utils.plus
import com.noctuai.commons.utils.toEnumSet
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlRequest
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.AnalyticControlStreamData
import com.noctuai.loadbalancer.kafka.model.analyticcontrol.SimpleStreamData
import com.noctuai.loadbalancer.kafka.model.settings.AnalyticsSettingsDTO
import com.noctuai.loadbalancer.kafka.model.settings.AnalyticsSettingsMap
import com.noctuai.loadbalancer.kafka.model.settings.ZoneAsNestedPointArraysDTO
import com.noctuai.loadbalancer.kafka.model.settings.ZoneDTO
import com.noctuai.loadbalancer.mapper.toDTO
import com.noctuai.loadbalancer.mapper.toPointAsArrayDTO
import com.noctuai.persistence.extensions.forType
import com.noctuai.persistence.model.Stream
import com.noctuai.persistence.model.StreamTag
import com.noctuai.persistence.model.VPABox
import com.noctuai.persistence.model.analytics.Analytics
import com.noctuai.persistence.model.analytics.IntruderDetectionAnalytics
import org.apache.commons.lang3.RandomStringUtils
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.random.nextInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.times

const val VALID_USER_PASSWORD = "TestAdminP@ssword1234"

val SUPPORTED_ANALYTICS_TYPES = (AnalyticsType.entries - AnalyticsType.BedExit).toEnumSet()

fun AnalyticsType.toAnalyticsLicenseDTO(count: Int) = AnalyticsLicenseDTO(
    id = UUID.randomUUID().toString(),
    type = name,
    count = count
)

fun createRandomStreamsWithVPABoxesAndEnabledAnalytics(
    maxNumberOfStreams: Int,
    streamsPerAnalytics: Map<AnalyticsType, Int>
): List<Stream> {
    val vpaBoxes = List((maxNumberOfStreams / 5).coerceAtLeast(1)) {
        VPABox(
            id = UUID.randomUUID(),
            capability = 500,
            availableAnalytics = streamsPerAnalytics.keys.toList(),
            status = VPABoxStatus.READY
        )
    }
    val analyticsTypeBatches = distributeAnalyticCounts(streamsPerAnalytics).take(maxNumberOfStreams)

    return analyticsTypeBatches.map { analyticsTypes ->
        createRandomStream().apply {
            vpaBox = vpaBoxes.random()
            val analyticsEntities = analyticsTypes.map { Analytics.forType(it, this) }
            analytics.addAll(analyticsEntities)
        }
    }
}

fun distributeAnalyticCounts(analyticsWithCounts: Map<AnalyticsType, Int>): List<List<AnalyticsType>> {
    val remainingAnalyticsCounts = analyticsWithCounts.filterValues { it > 0 }.toMutableMap()

    return buildList {
        while (remainingAnalyticsCounts.isNotEmpty()) {
            add(
                remainingAnalyticsCounts.keys
                    .shuffled()
                    .take(Random.nextInt(1..remainingAnalyticsCounts.size))
                    .onEach { analyticsType ->
                        remainingAnalyticsCounts.computeIfPresent(analyticsType) { _, oldCount ->
                            (oldCount - 1).takeIf { it > 0 }
                        }
                    }
            )
        }
    }
}

fun createDummyRefreshTokenDTO() = RefreshTokenApiDTO(
    encryptedRefreshToken = EncryptedRefreshTokenDTO(
        refreshToken = "mock",
        encryptedSymmetricKey = "mock",
        initializationVector = "mock"
    ),
    encryptedAppId = EncryptedApplicationIdDTO(
        encryptedAppId = "mockedAppId",
        initializationVector = "mockedInitializationVector"
    )
)

fun createRandomRefreshTokenAllowedToRefreshImmediately() = RefreshTokenDTO(
    id = UUID.randomUUID().toString(),
    licenseInfo = LicenseDTO(
        assignedAnalytics = AnalyticsType.entries.shuffled().take(3).map {
            AnalyticsLicenseDTO(
                id = UUID.randomUUID().toString(),
                type = it.name,
                count = Random.nextInt(0, 10)
            )
        },
        client = ClientDTO(id = UUID.randomUUID().toString(), name = UUID.randomUUID().toString()),
        expireDate = OffsetDateTime.now().plusSeconds(10)
    ),
    issuedAt = OffsetDateTime.now(),
    expiresAt = OffsetDateTime.now().plusHours(1),
    refreshAllowedAfterDate = OffsetDateTime.now()
)

fun <T> T.toTestKafkaPayload(
    timestamp: OffsetDateTime = OffsetDateTime.now()
) = KafkaPayload(
    message = KafkaMessage(
        timestamp = timestamp,
        system = "test",
        uuid = UUID.randomUUID(),
        payload = this
    ),
    signature = null
)

fun createRandomStream() = Stream(
    vpaBox = null,
    analytics = mutableSetOf(),
    url = UUID.randomUUID().toString(),
    username = RandomStringUtils.randomAlphabetic(10),
    password = RandomStringUtils.randomAscii(12),
    name = RandomStringUtils.randomAlphabetic(10)
)

fun createFlareInspectionTelemetriesWithFixedResult(
    numberOfTelemetries: Int,
    streamId: String,
    vpaStreamId: String,
    fixedFlareInspectionValue: TelemetryFlareInspectionValueDTO,
    initialTimestamp: OffsetDateTime,
    timeIncrementBetweenTelemetries: Duration = 1.seconds
) = List(numberOfTelemetries) { telemetryNumber ->
    TelemetryDTO(
        streamId = streamId,
        analytics = TelemetryAnalyticsDTO(
            flareInspection = TelemetryFlareInspectionAnalyticsDTO(value = fixedFlareInspectionValue)
        ),
        timestamp = initialTimestamp + timeIncrementBetweenTelemetries * telemetryNumber
    ).toVpaTelemetryDTO(vpaStreamId)
}

fun createRandomFlareInspectionValueDTO(numberOfMonitoringZones: Int = 20) = TelemetryFlareInspectionValueDTO(
    monitoringZones = List(numberOfMonitoringZones) { UUID.randomUUID().toString() }.associateWith {
        TelemetryFlareInspectionZoneValueDTO(
            fire = TelemetryFlareInspectionFireSmokeValueDTO(
                status = TelemetryFlareInspectionFireSmokeStatus.entries.random(),
                confidence = randomFloat(0.3f, 1.0f),
                bbox = createRandomBoundingBox()
            ),
            smoke = TelemetryFlareInspectionFireSmokeValueDTO(
                status = TelemetryFlareInspectionFireSmokeStatus.entries.random(),
                confidence = randomFloat(0.3f, 1.0f),
                bbox = createRandomBoundingBox()
            )
        )
    }
)

fun createIntruderDetectionTelemetriesWithFixedResult(
    vpaStreamId: String,
    numberOfTelemetries: Int,
    fixedConfidence: Float,
    timeDeltaBetweenTelemetries: Duration = 1.seconds
): List<VPATelemetryDTO> {
    val initialTimestamp = OffsetDateTime.now()
    return List(numberOfTelemetries) {
        VPATelemetryDTO(
            vpaStreamId = vpaStreamId,
            analytics = TelemetryAnalyticsDTO(
                intruderDetection = TelemetryIntruderDetectionAnalyticsDTO(
                    settings = TelemetryIntruderDetectionSettingsDTO(IntruderDetectionAnalytics.DEFAULT_INTRUDER_DETECTION_THRESHOLD),
                    value = TelemetryIntruderDetectionValueDTO(
                        intruders = List(Random.nextInt(1..5)) {
                            TelemetryIntruderDetectionIntruderDTO(
                                fixedConfidence,
                                createRandomBoundingBox()
                            )
                        },
                        others = List(Random.nextInt(1..10)) {
                            TelemetryIntruderDetectionIntruderDTO(
                                Random.nextFloat(),
                                createRandomBoundingBox()
                            )
                        }
                    )
                )
            ),
            timestamp = initialTimestamp + it * timeDeltaBetweenTelemetries
        )
    }
}

fun createExpectedKafkaAnalyticControlRequest(
    basicVpaStreamData: BasicVpaStreamData,
    vpaBoxId: UUID,
    expectedSettings: Map<AnalyticsType, AnalyticsSettingsDTO>
) = AnalyticControlRequest(
    appId = vpaBoxId,
    requestId = UUID.randomUUID().toString(),
    streams = mapOf(
        basicVpaStreamData.vpaStreamId to AnalyticControlStreamData(
            stream = SimpleStreamData(uri = basicVpaStreamData.url),
            analytics = AnalyticsSettingsMap(expectedSettings)
        )
    )
)

fun createExpectedKafkaAnalyticControlRequest(
    basicVpaStreamData: BasicVpaStreamData,
    vpaBoxId: UUID,
    expectedSettings: AnalyticsSettingsDTO,
    analyticsType: AnalyticsType
) = createExpectedKafkaAnalyticControlRequest(
    basicVpaStreamData = basicVpaStreamData,
    vpaBoxId = vpaBoxId,
    expectedSettings = mapOf(analyticsType to expectedSettings)
)

fun List<Zone>.toNestedArraysVpaZoneSettings() =
    map { zone -> ZoneAsNestedPointArraysDTO(zone.points.map { it.toPointAsArrayDTO() }) }

fun List<Zone>.toVpaZoneSettings() = map { zone -> ZoneDTO(zone.points.map { it.toDTO() }) }

fun createRandomStreamTag() = StreamTag(
    name = RandomStringUtils.randomAlphabetic(20),
    description = RandomStringUtils.randomAlphanumeric(30)
)
