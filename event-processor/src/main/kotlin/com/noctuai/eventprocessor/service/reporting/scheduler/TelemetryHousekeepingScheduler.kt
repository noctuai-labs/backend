package com.noctuai.eventprocessor.service.reporting.scheduler

import com.noctuai.eventprocessor.config.ReportEventModeConfig
import com.noctuai.persistence.repository.TelemetryRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit
import kotlin.time.measureTimedValue

@Component
class TelemetryHousekeepingScheduler(
    private val telemetryRepository: TelemetryRepository,
    private val reportEventModeConfig: ReportEventModeConfig
) {
    private val logger = KotlinLogging.logger { }

    @Scheduled(
        fixedRateString = "\${application.eventing.reporting.housekeeping.scheduling-fixed-rate-seconds}",
        initialDelayString = "\${application.eventing.reporting.housekeeping.initial-delay-seconds}",
        timeUnit = TimeUnit.SECONDS
    )
    fun removeObsoleteTelemetries() {
        val obsoleteTelemetriesTimestamp =
            OffsetDateTime.now().minusSeconds(reportEventModeConfig.maxAnalysedTimeFrameSizeSeconds.toLong())
        val batchSize = reportEventModeConfig.housekeeping.maxDeleteBatchSize
        logger.info { "Removing telemetries older than $obsoleteTelemetriesTimestamp from DB in batches of $batchSize" }

        val (totalDeletions, deletionDuration) = measureTimedValue {
            generateSequence {
                telemetryRepository.deleteByTimestampBeforeLimitingMaxDeletions(
                    timestamp = obsoleteTelemetriesTimestamp,
                    maxDeletions = batchSize
                )
            }.takeWhile { it == batchSize }.sum()
        }
        logger.info { "Deleted total of $totalDeletions obsolete telemetries in $deletionDuration" }
    }
}
