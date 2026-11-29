package top.role.android.core.data.note.remote

import kotlinx.serialization.Serializable

@Serializable
data class RemoteNoteLifecycleResponse(
    val outcome: String,
    val note: RemoteNote,
)