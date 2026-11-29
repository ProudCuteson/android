package top.role.android.core.database.note.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_note_operations",
    indices = [
        Index(
            value = ["localRoomId", "status", "createdAt"],
        ),
        Index(
            value = ["localRoomId", "localNoteId"],
        ),
    ],
)
data class LocalNoteOperationEntity(

    @PrimaryKey
    val operationId: String,

    val localRoomId: String,
    val localNoteId: String,
    val remoteNoteId: String,

    val type: String,
    val status: String,

    val createdAt: Long,
    val updatedAt: Long,

    val retryCount: Int = 0,
    val lastError: String? = null,
)