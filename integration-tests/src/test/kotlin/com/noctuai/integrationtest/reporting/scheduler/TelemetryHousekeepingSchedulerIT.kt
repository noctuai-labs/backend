package com.noctuai.integrationtest.reporting.scheduler

import com.ninjasquad.springmockk.SpykBean
import com.noctuai.commons.utils.closeToMatcher
import com.noctuai.eventprocessor.collection.createRandomTelemetry
import com.noctuai.eventprocessor.service.reporting.scheduler.TelemetryHousekeepingScheduler
import com.noctuai.integrationtest.setup.FullIntegrationSetup
import com.noctuai.integrationtest.testbase.UnsecuredIntegrationTest
import com.noctuai.persistence.model.analytics.Telemetry
import com.noctuai.persistence.repository.TelemetryRepository
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

private const val MAX_DELETE_BATCH_SIZE = 5
private const val DELAY_SECONDS_TO_AVOID_AUTOMATIC_TRIGGER = 10_000_000

@SpringBootTest(
    properties = [
        "application.eventing.reporting.housekeeping.max-delete-batch-size=$MAX_DELETE_BATCH_SIZE",
        "application.eventing.reporting.housekeeping.initial-delay-seconds=$DELAY_SECONDS_TO_AVOID_AUTOMATIC_TRIGGER"
    ]
)
class TelemetryHousekeepingSchedulerIT(
    @Value("\${application.eventing.reporting.max-analysed-time-frame-size-seconds}") private val maxAnalysedTimeFrameSeconds: Long,
    @SpykBean private val telemetryRepository: TelemetryRepository,
    private val telemetryHousekeepingScheduler: TelemetryHousekeepingScheduler,
    fullIntegrationSetup: FullIntegrationSetup
) : UnsecuredIntegrationTest(fullIntegrationSetup) {

    @Test
    fun `should invoke scheduler using configured delay and remove obsolete telemetries`() {
        // Given
        val telemetries = createRandomReportingTelemetries(100)
        telemetryRepository.saveAll(telemetries)

        val (validTelemetries, obsoleteTelemetries) = telemetries
            .partition { it.timestamp >= OffsetDateTime.now().minusSeconds(maxAnalysedTimeFrameSeconds) }
        val expectedBatchDeletionsCount = obsoleteTelemetries.size / MAX_DELETE_BATCH_SIZE + 1
        val obsoleteTelemetriesThreshold = OffsetDateTime.now().minusSeconds(maxAnalysedTimeFrameSeconds)

        // When
        telemetryHousekeepingScheduler.removeObsoleteTelemetries()

        // Then
        val telemetriesLeftInDB = telemetryRepository.findAll()
        assertThat(telemetriesLeftInDB).containsExactlyInAnyOrderElementsOf(validTelemetries)

        verify(exactly = expectedBatchDeletionsCount) {
            telemetryRepository.deleteByTimestampBeforeLimitingMaxDeletions(
                timestamp = closeToMatcher(obsoleteTelemetriesThreshold, allowedMargin = 1.seconds),
                maxDeletions = MAX_DELETE_BATCH_SIZE
            )
        }
    }

    private fun createRandomReportingTelemetries(numberOfTelemetries: Int) = List(numberOfTelemetries) {
        val telemetryDTO = createRandomTelemetry(
            streamId = UUID.randomUUID().toString(),
            timestamp = OffsetDateTime.now()
                .minusSeconds(maxAnalysedTimeFrameSeconds + 100 * Random.nextLong(-100, 100)),
            includePPE = true,
            includeFallDetection = true,
            includeFireSmoke = true
        )
        Telemetry(
            streamId = telemetryDTO.streamId,
            timestamp = telemetryDTO.timestamp,
            telemetryData = telemetryDTO
        )
    }
}
