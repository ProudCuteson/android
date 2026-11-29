package top.role.android.core.database.note.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_rooms",
    indices = [
        Index(
            value = ["identityKey"],
            unique = true,
        ),
    ],
)
data class LocalRoomEntity(

    @PrimaryKey
    val localRoomId: String,

    // guest 或 user:<remoteUserId>
    val identityKey: String,

    // Guest Room 为 null
    val remoteUserId: String? = null,

    val createdAt: Long,

    val lastActiveAt: Long,
)