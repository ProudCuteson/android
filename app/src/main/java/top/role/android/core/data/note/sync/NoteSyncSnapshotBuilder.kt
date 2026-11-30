package top.role.android.core.data.note.sync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.model.note.NoteSyncMedia
import top.role.android.core.model.note.PersistedNoteSyncSnapshot
import top.role.android.core.model.note.media.NoteMediaCodec
import java.util.UUID

class NoteSyncSnapshotBuilder(
    private val json: Json,
) {

    fun build(
        note: LocalNoteEntity,
    ): PersistedNoteSyncSnapshot {

        // MARK: - Content

        val contentJson = requireNotNull(note.contentJson) {
            "NOTE_CONTENT_REQUIRED"
        }

        val content: JsonElement = json.parseToJsonElement(
            contentJson,
        )

        // MARK: - Media

        val media = NoteMediaCodec.readModel(
            note.mediaJson,
        ).map { item ->

            NoteSyncMedia(
                type = item.type,
                imageId = item.imageId,
                order = item.order,
            )
        }

        // MARK: - Snapshot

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