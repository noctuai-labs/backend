package com.noctuai.eventprocessor.service.reporting.scheduler

import com.noctuai.eventprocessor.config.ReportEventModeConfig
import com.noctuai.eventprocessor.config.ReportingHousekeepingProperties
import com.noctuai.persistence.repository.TelemetryRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

private const val MOCKED_MAX_ANALYSED_TIME_FRAME_SECONDS = 123
private const val MAX_DELETE_BATCH_SIZE = 500

class TelemetryHousekeepingSchedulerTest {
    private val telemetryRepository = mockk<TelemetryRepository>(relaxed = true)
    private val reportEventModeConfig = ReportEventModeConfig(
        maxAnalysedTimeFrameSizeSeconds = MOCKED_MAX_ANALYSED_TIME_FRAME_SECONDS,
        allocatedProcessingThreads = 0,
        housekeeping = ReportingHousekeepingProperties(maxDeleteBatchSize = MAX_DELETE_BATCH_SIZE),
        persistence = mockk()
    )

    private val tested = TelemetryHousekeepingScheduler(
        telemetryRepository = telemetryRepository,
        reportEventModeConfig = reportEventModeConfig
    )

    @Test
    fun `should properly remove telemetries older than configured time frame on scheduled call`() {
        // Given
        val expectedDeleteBeforeTimestamp =
            OffsetDateTime.now().minusSeconds(MOCKED_MAX_ANALYSED_TIME_FRAME_SECONDS.toLong())

        val mockedDeleteCount = 124
        val passedTimestamp = slot<OffsetDateTime>()
        every {
            telemetryRepository.deleteByTimestampBeforeLimitingMaxDeletions(
                timestamp = capture(passedTimestamp),
                maxDeletions = MAX_DELETE_BATCH_SIZE
            )
        } returns mockedDeleteCount

        // When
        tested.removeObsoleteTelemetries()

        // Then
        assertThat(passedTimestamp.captured).isCloseTo(expectedDeleteBeforeTimestamp, within(1, ChronoUnit.SECONDS))
    }
}
