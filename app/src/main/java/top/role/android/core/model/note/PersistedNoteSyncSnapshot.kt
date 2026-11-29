package top.role.android.core.model.note

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class PersistedNoteSyncSnapshot(
    val requestId: String,

    // Remote Identity
    val noteId: String? = null,
    val clientKey: String,
    val baseVersion: Long? = null,

    // Placement
    val dayKey: String? = null,
    val onlyDay: Boolean,

    // Content
    val title: String? = null,
    val content: JsonElement? = null,

    // Media
    val media: List<NoteSyncMedia> = emptyList(),

    // Properties
    val pinned: Boolean = false,
)

@Serializable
data class NoteSyncMedia(
    val type: String = "image",
    val imageId: String,
    val order: Double,
)