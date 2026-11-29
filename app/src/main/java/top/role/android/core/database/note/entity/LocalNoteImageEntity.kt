package top.role.android.core.database.note.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import top.role.android.core.model.image.NoteImageUploadState

@Entity(
    tableName = "local_note_images",
    indices = [
        Index(
            value = ["localRoomId", "localNoteId"],
        ),
        Index(
            value = ["localRoomId", "imageId"],
        ),
        Index(
            value = ["uploadState"],
        ),
    ],
)

data class LocalNoteImageEntity(

    @PrimaryKey
    val localImageId: String,
    val localRoomId: String,
    val localNoteId: String,

    // Remote Image Identity
    val imageId: String? = null,
    val localPath: String,
    val mime: String,
    val width: Int? = null,
    val height: Int? = null,
    val bytes: Long,

    // ImageService State
    val uploadState: String = NoteImageUploadState.Pending.rawValue,
    val uploadError: String? = null,

    // Ordering
    val position: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
