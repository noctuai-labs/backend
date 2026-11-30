package com.noctuai.persistence.repository

import com.noctuai.persistence.model.Stream
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface StreamRepository : JpaRepository<Stream, String> {
    @Query("select s.name from Stream s where s.id = :id")
    fun findStreamNameById(id: String): String?

    @Query("select s from Stream s left join fetch s.analytics where s.vpaBox is null")
    fun findAllMissingVpaBoxWithAnalytics(): List<Stream>

    @Query("select s.id from Stream s")
    fun findAllStreamIds(): List<String>

    @Query("select distinct s from Stream s left join fetch s.analytics where s.id = :id")
    fun findByIdWithAnalytics(id: String): Stream?

    @Query("select distinct s from Stream s left join fetch s.analytics left join fetch s._tags where s.id = :id")
    fun findByIdWithAnalyticsAndTags(id: String): Stream?

    @Query("select distinct s from Stream s left join fetch s.analytics left join fetch s._tags order by s.name")
    fun findAllWithAnalyticsAndTagsOrderByNameAsc(): List<Stream>

    @Query("select distinct s from Stream s left join fetch s.analytics")
    fun findAllWithAnalytics(): List<Stream>

    @Query("select distinct s from Stream s left join fetch s.analytics where s.vpaBox.id = :vpaBoxId")
    fun findAllForVpaBoxWithAnalytics(vpaBoxId: UUID): List<Stream>

    @Query("select distinct s from Stream s left join fetch s._tags where s.id in :ids")
    fun findAllByIdInWithTags(ids: Collection<String>): List<Stream>
}
