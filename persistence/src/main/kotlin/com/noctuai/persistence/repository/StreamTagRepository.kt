package com.noctuai.persistence.repository

import com.noctuai.persistence.model.StreamTag
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface StreamTagRepository : JpaRepository<StreamTag, UUID> {
    fun existsByName(name: String): Boolean

    @Query("select st from StreamTag st left join fetch st._streams where st.id = :tagId")
    fun findByIdWithStreams(tagId: UUID): StreamTag?

    @Query("select st from StreamTag st left join fetch st._streams order by st._createdAt")
    fun findAllWithStreamsSortedByCreatedAt(): List<StreamTag>

    @Query("select st from StreamTag st left join fetch st._streams where st.id in :tagIds")
    fun findAllByIdWithStreams(tagIds: Collection<UUID>): List<StreamTag>

    @Query("select st from StreamTag st left join fetch st._streams s left join fetch s._tags where st.id = :tagId")
    fun findByIdDeeplyFetchingStreamsWithTags(tagId: UUID): StreamTag?
}
