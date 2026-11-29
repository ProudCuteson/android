package top.role.android.core.data.note.sync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.repository.LocalNoteImageRepository
import top.role.android.core.model.image.NoteImageUploadState
import top.role.android.core.model.note.NoteSyncMedia
import top.role.android.core.model.note.PersistedNoteSyncSnapshot
import java.util.UUID

class NoteSyncSnapshotBuilder(
    private val imageRepository: LocalNoteImageRepository,
    private val json: Json,
) {

    suspend fun build(
        note: LocalNoteEntity,
    ): PersistedNoteSyncSnapshot {

        val contentJson = requireNotNull(note.contentJson) {
            "NOTE_CONTENT_REQUIRED"
        }

        val content: JsonElement = json.parseToJsonElement(
            contentJson
        )

        val images = imageRepository.findUploadedImagesByNote(
            localRoomId = note.localRoomId,
            localNoteId = note.localNoteId,
        )
            .filter {
                it.uploadState == NoteImageUploadState.Uploaded.rawValue &&
                        !it.imageId.isNullOrBlank()
            }
            .sortedBy { it.position }

        val media = images.map { image ->
            NoteSyncMedia(
                type = "image",
                imageId = requireNotNull(image.imageId),
                order = image.position.toDouble(),
            )
        }

        return PersistedNoteSyncSnapshot(
            requestId = UUID.randomUUID().toString(),

            noteId = note.remoteNoteId,
            clientKey = note.clientKey,
            baseVersion = note.remoteVersion,

            dayKey = note.dayKey,
            onlyDay = note.onlyDay,

            title = note.title,
            content = content,

            media = media,

            pinned = note.pinned,
        )
    }
}