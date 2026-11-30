package com.noctuai.persistence.model.analytics

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.BaseEntity
import com.noctuai.persistence.model.Stream
import jakarta.persistence.Column
import jakarta.persistence.DiscriminatorColumn
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Inheritance
import jakarta.persistence.InheritanceType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = Analytics.COLUMN_PREFIX + "type")
@Table(name = Analytics.TABLE_NAME)
abstract class Analytics(
    @Enumerated(EnumType.STRING)
    @Column(name = COLUMN_PREFIX + "type", insertable = false, updatable = false, nullable = false)
    val type: AnalyticsType,

    @ManyToOne
    @JoinColumn(name = Stream.COLUMN_PREFIX + "id", nullable = false)
    val stream: Stream,

    @Column(name = COLUMN_PREFIX + "enabled", nullable = false)
    var enabled: Boolean = true
) : BaseEntity<UUID>() {

    @Id
    @Column(name = COLUMN_PREFIX + "id", nullable = false)
    override val id: UUID = UUID.randomUUID()

    companion object {
        const val COLUMN_PREFIX = "a_"
        const val TABLE_NAME = "analytics"
    }
}
