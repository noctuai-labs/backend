package com.noctuai.persistence.model

import com.noctuai.persistence.model.StreamTag.Companion.TABLE_NAME
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.ManyToMany
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = TABLE_NAME)
class StreamTag(
    @Column(name = COLUMN_PREFIX + "name", unique = true)
    var name: String,

    @Column(name = COLUMN_PREFIX + "description")
    var description: String
) : BaseEntity<UUID>() {
    @Id
    override val id: UUID = UUID.randomUUID()

    @ManyToMany(mappedBy = "_tags")
    private val _streams = mutableSetOf<Stream>()
    val streams: Set<Stream> get() = _streams

    @Deprecated(
        message = "Mutable reference should only be used directly by other side of the @ManyToMany relation",
        level = DeprecationLevel.ERROR
    )
    fun mutableStreamsReference() = _streams

    override fun toString(): String = "StreamTag(id=$id, name=$name, description=$description)"

    companion object {
        const val COLUMN_PREFIX = "st_"
        const val TABLE_NAME = "stream_tag"
    }
}
