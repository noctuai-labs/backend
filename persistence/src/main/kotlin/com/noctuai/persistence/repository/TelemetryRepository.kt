package com.noctuai.persistence.repository

import com.noctuai.persistence.model.analytics.Telemetry
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional
import java.time.OffsetDateTime
import java.util.UUID

interface TelemetryRepository : JpaRepository<Telemetry, UUID> {

    fun findByStreamIdAndTimestampAfterOrderByTimestamp(
        streamId: String,
        timestamp: OffsetDateTime
    ): List<Telemetry>

    @Modifying
    @Transactional
    @Query(
        nativeQuery = true,
        value = """
            delete from telemetry
            where t_id in (
                select t_id from telemetry
                where t_timestamp < :timestamp
                limit :maxDeletions
            );
        """
    )
    fun deleteByTimestampBeforeLimitingMaxDeletions(timestamp: OffsetDateTime, maxDeletions: Int): Int
}
