package top.role.android.core.data.note.remote

import kotlinx.serialization.Serializable

@Serializable
data class RemoteNotePullRequest(
    val checkpoint: Double? = null,
    val snapshotAt: Double? = null,
    val cursor: String? = null,
    val limit: Int = 100,
)