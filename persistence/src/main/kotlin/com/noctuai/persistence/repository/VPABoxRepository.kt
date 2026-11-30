package com.noctuai.persistence.repository

import com.noctuai.commons.enums.VPABoxStatus
import com.noctuai.persistence.model.VPABox
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface VPABoxRepository : JpaRepository<VPABox, UUID> {

    @Query("select distinct vb from VPABox vb left join fetch vb.currentStreams where vb.status = :status")
    fun findByStatusFetchingStreams(status: VPABoxStatus): List<VPABox>
}
