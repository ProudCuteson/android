package top.role.android.core.data.note.remote

import kotlinx.serialization.Serializable

@Serializable
data class RemoteNotePullResponse(

    // MARK: - Changes

    val changes: List<RemoteNote> = emptyList(),

    // MARK: - Snapshot

    val snapshotAt: Double,

    // MARK: - Pagination

    val continueCursor: String? = null,

    val isDone: Boolean,

    // MARK: - Checkpoint

    val nextCheckpoint: Double? = null,
)