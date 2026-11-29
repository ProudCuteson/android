package top.role.android.core.database.note.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_notes",
    indices = [
        Index(
            value = ["localRoomId", "localUpdatedAt"],
        ),
        Index(
            value = ["localRoomId", "remoteNoteId"],
        ),
        Index(
            value = ["localRoomId", "clientKey"],
        ),
        Index(
            value = ["localRoomId", "status"],
        ),
        Index(
            value = ["localRoomId", "syncState", "localUpdatedAt"],
        ),
    ],
)

data class LocalNoteEntity(

    // MARK: - Local Identity

    @PrimaryKey
    val localNoteId: String,
    val localRoomId: String,

    // MARK: - Remote Identity

    val remoteNoteId: String? = null,
    val clientKey: String,

    // MARK: - Placement

    val dayKey: String?,
    val onlyDay: Boolean,
    val title: String,
    val text: String,
    val contentJson: String? = null,
    val mediaJson: String? = null,

    val pinned: Boolean = false,

    // MARK: - Lifecycle

    val status: String = "active",
    val archivedAt: Long? = null,
    val deletedAt: Long? = null,

    // MARK: - Local Revision

    val localRevision: Long = 0,
    val submittedRevision: Long? = null,

    // MARK: - Remote State
    val remoteVersion: Long? = null,
    val remoteUpdatedAt: Long? = null,

    // MARK: - Snapshot
    val pendingSnapshotJson: String? = null,
    val pendingSnapshotBaseVersion: Long? = null,
    val conflictSnapshotJson: String? = null,

    // MARK: - Sync
    val syncState: String = "localOnly",
    val lastSyncError: String? = null,

    // MARK: - Time

    val localUpdatedAt: Long,
)
