package com.noctuai.persistence.model

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.commons.enums.VPABoxComputeType
import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.persistence.converters.AnalyticsTypesConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = VPABox.TABLE_NAME)
class VPABox(
    @Id
    @Column(name = COLUMN_PREFIX + "id")
    override val id: UUID,

    @Column(name = COLUMN_PREFIX + "capability", nullable = false)
    val capability: Int,

    @Column(name = COLUMN_PREFIX + "available_analytics")
    @Convert(converter = AnalyticsTypesConverter::class)
    val availableAnalytics: List<AnalyticsType>,

    @OneToMany(mappedBy = "vpaBox")
    val currentStreams: MutableSet<Stream> = mutableSetOf(),

    @Column(name = COLUMN_PREFIX + "compute_type")
    @Enumerated(EnumType.STRING)
    val computeType: VPABoxComputeType = VPABoxComputeType.gpu,

    @Column(name = COLUMN_PREFIX + "status")
    @Enumerated(EnumType.STRING)
    var status: VPABoxStatus = VPABoxStatus.INITIALIZING
) : BaseEntity<UUID>() {

    override fun toString() = "VPABox(" +
        "id=$id, " +
        "capability=$capability, " +
        "availableAnalytics=$availableAnalytics, " +
        "computeType=$computeType, " +
        "status=$status, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        const val COLUMN_PREFIX = "vb_"
        const val TABLE_NAME = "vpa_box"
    }
}
