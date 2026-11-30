package com.noctuai.persistence.model.analytics

import com.noctuai.commons.dto.telemetry.TelemetryDTO
import com.noctuai.persistence.converters.TelemetryDTOConverter
import com.noctuai.persistence.model.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = Telemetry.TABLE_NAME)
class Telemetry(
    @Column(name = COLUMN_PREFIX + "stream_id", nullable = false)
    val streamId: String,

    @Column(name = COLUMN_PREFIX + "timestamp", nullable = false)
    val timestamp: OffsetDateTime,

    @Convert(converter = TelemetryDTOConverter::class)
    @Column(name = COLUMN_PREFIX + "telemetry_data", nullable = false)
    val telemetryData: TelemetryDTO
) : BaseEntity<UUID>() {

    @Id
    @Column(name = COLUMN_PREFIX + "id")
    override val id: UUID = UUID.randomUUID()

    companion object {
        const val COLUMN_PREFIX = "t_"
        const val TABLE_NAME = "telemetry"
    }

    override fun toString(): String = "Telemetry(" +
        "id=$id, " +
        "streamId=$streamId, " +
        "timestamp=$timestamp, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"
}
