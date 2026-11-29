package top.role.android.core.data.note.remote

import kotlinx.serialization.Serializable

@Serializable
data class RemoteNoteFullPullResponse(
    val notes: List<RemoteNote>,
    val count: Double,
    val pulledAt: Double,
)