package com.noctuai.persistence.model

import com.noctuai.commons.enums.AnalyticsType
import com.noctuai.persistence.model.analytics.Analytics
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinTable
import jakarta.persistence.ManyToMany
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.util.UUID

private const val STREAM_TAG_JOIN_TABLE_NAME = "stream_join_stream_tag"

@Entity
@Table(name = Stream.TABLE_NAME)
class Stream(

    @ManyToOne(cascade = [CascadeType.PERSIST, CascadeType.DETACH])
    @JoinColumn(name = VPABox.COLUMN_PREFIX + "id", nullable = true)
    var vpaBox: VPABox? = null,

    @OneToMany(mappedBy = "stream", cascade = [CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REMOVE])
    val analytics: MutableSet<Analytics> = mutableSetOf(),

    @Column(name = COLUMN_PREFIX + "url")
    var url: String,

    @Column(name = COLUMN_PREFIX + "username", nullable = true)
    var username: String? = null,

    @Column(name = COLUMN_PREFIX + "password", nullable = true)
    var password: String? = null,

    @Column(name = COLUMN_PREFIX + "name", nullable = false)
    var name: String
) : BaseEntity<String>() {

    @Id
    @Column(name = COLUMN_PREFIX + "id")
    override val id: String = UUID.randomUUID().toString()

    @ManyToMany
    @JoinTable(
        name = STREAM_TAG_JOIN_TABLE_NAME,
        joinColumns = [JoinColumn(name = TABLE_NAME + "_id")],
        inverseJoinColumns = [JoinColumn(name = StreamTag.TABLE_NAME + "_id")]
    )
    private val _tags = mutableSetOf<StreamTag>()
    val tags: Set<StreamTag> get() = _tags

    fun getEnabledAnalyticsTypes(): List<AnalyticsType> = analytics.filter { it.enabled }.map { it.type }

    fun addTag(tag: StreamTag) {
        _tags += tag
        @Suppress("DEPRECATION_ERROR")
        tag.mutableStreamsReference() += this
    }

    fun removeTag(tag: StreamTag) {
        _tags -= tag
        @Suppress("DEPRECATION_ERROR")
        tag.mutableStreamsReference() -= this
    }

    override fun toString() = "Stream(" +
        "id=$id, " +
        "vpaBoxId=${vpaBox?.id}, " +
        "url=$url, " +
        "username=$username, " +
        "password=$password, " +
        "name=$name, " +
        "version=$version, " +
        "createdAt=$createdAt, " +
        "updatedAt=$updatedAt" +
        ")"

    companion object {
        const val COLUMN_PREFIX = "s_"
        const val TABLE_NAME = "stream"
    }
}
