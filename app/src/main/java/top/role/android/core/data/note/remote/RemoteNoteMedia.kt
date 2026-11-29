package top.role.android.core.data.note.remote

import kotlinx.serialization.Serializable

@Serializable
data class RemoteNoteMedia(
    val type: String = "image",
    val imageId: String,
    val order: Double,
)