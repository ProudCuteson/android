package top.role.android.core.data.note.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class RemoteNotePushRequest(

    // MARK: - Idempotency

    val requestId: String,

    // MARK: - Remote Identity

    val noteId: String? = null,
    val clientKey: String,
    val baseVersion: Long? = null,

    // MARK: - Placement

    val dayKey: String? = null,
    val onlyDay: Boolean,

    // MARK: - Content

    val title: String? = null,
    val content: JsonElement,

    // MARK: - Media

    val media: List<RemoteNoteMedia> = emptyList(),

    // MARK: - Properties

    val pinned: Boolean = false,
)