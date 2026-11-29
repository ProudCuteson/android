package top.role.android.core.data.note.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class RemoteNote(

    // MARK: - Convex Identity

    @SerialName("_id")
    val id: String,

    @SerialName("_creationTime")
    val creationTime: Double,

    // MARK: - Ownership

    val ownerId: String,
    val clientKey: String? = null,

    // MARK: - Placement

    val dayKey: String? = null,
    val onlyDay: Boolean,

    // MARK: - Content

    val title: String? = null,
    val content: JsonElement? = null,

    // MARK: - Media

    val media: List<RemoteNoteMedia> = emptyList(),

    // MARK: - Properties

    val pinned: Boolean? = null,

    // MARK: - Sync Version

    val version: Double,
    val baseVersion: Double? = null,

    // MARK: - Lifecycle

    val status: String,
    val archivedAt: Double? = null,
    val deletedAt: Double? = null,

    // MARK: - Time

    val createdAt: Double,
    val updatedAt: Double,
)