package top.role.android.core.data.note

import androidx.room.withTransaction
import java.util.UUID
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import top.role.android.core.data.note.remote.RemoteNote
import top.role.android.core.data.note.remote.RemoteNoteMedia
import top.role.android.core.database.NoteDatabase
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.model.note.NoteSyncState
import top.role.android.core.model.note.content.NoteContentCodec

data class NotePullMergeResult(
    val inserted: Int = 0,
    val updated: Int = 0,
    val preserved: Int = 0,
)

class NotePullMerger(
    private val database: NoteDatabase,
) {

    private val noteDao = database.localNoteDao()

    private val json = Json {
        encodeDefaults = true
        explicitNulls = false
    }

    suspend fun mergePage(
        localRoomId: String,
        remoteNotes: List<RemoteNote>,
    ): NotePullMergeResult {

        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        return database.withTransaction {

            var inserted = 0
            var updated = 0
            var preserved = 0

            remoteNotes.forEach { remote ->

                validateRemote(remote)

                // 1. 优先使用远端 Convex _id 匹配。
                val byRemoteId = noteDao.findByRemoteNoteId(
                    localRoomId = localRoomId,
                    remoteNoteId = remote.id,
                )

                // 2. 其次使用 clientKey 匹配。
                val byClientKey = remote.clientKey
                    ?.takeIf { it.isNotBlank() }
                    ?.let {
                        noteDao.findByClientKey(
                            localRoomId = localRoomId,
                            clientKey = it,
                        )
                    }

                // 两种身份指向不同本地记录，禁止自动合并。
                require(
                    byRemoteId == null ||
                            byClientKey == null ||
                            byRemoteId.localNoteId == byClientKey.localNoteId
                ) {
                    "NOTE_PULL_IDENTITY_COLLISION"
                }

                val local = byRemoteId ?: byClientKey

                if (local == null) {

                    // 3. 本地不存在，插入远端记录。
                    noteDao.insert(
                        remote.toLocalEntity(
                            localRoomId = localRoomId,
                        )
                    )

                    inserted++
                    return@forEach
                }

                // 4. 校验稳定身份。
                require(
                    remote.clientKey == null ||
                            remote.clientKey == local.clientKey
                ) {
                    "NOTE_PULL_CLIENT_KEY_MISMATCH"
                }

                // 5. 仅允许已同步记录被远端覆盖。
                // 其他状态保留本地内容、快照和同步状态。
                if (
                    local.syncState !=
                    NoteSyncState.Synced.rawValue
                ) {
                    preserved++
                    return@forEach
                }

                // 6. 更新远端快照，不增加 localRevision。
                noteDao.update(
                    local.copy(
                        remoteNoteId = remote.id,

                        dayKey = remote.dayKey,
                        onlyDay = remote.onlyDay,

                        title = remote.title ?: "",
                        text = NoteContentCodec.extractText(remote.content),
                        contentJson = remote.content?.let(NoteContentCodec::stringify),
                        mediaJson = remote.media.encodeJson(),

                        pinned = remote.pinned ?: false,
                        status = remote.status,
                        archivedAt = remote.archivedAt?.toLong(),
                        deletedAt = remote.deletedAt?.toLong(),

                        remoteVersion = remote.version.toLong(),
                        remoteUpdatedAt = remote.updatedAt.toLong(),

                        syncState = NoteSyncState.Synced.rawValue,
                        lastSyncError = null,

                        pendingSnapshotJson = null,
                        pendingSnapshotBaseVersion = null,
                        conflictSnapshotJson = null,
                    )
                )

                updated++
            }

            NotePullMergeResult(
                inserted = inserted,
                updated = updated,
                preserved = preserved,
            )
        }
    }

    private fun validateRemote(
        remote: RemoteNote,
    ) {
        require(remote.id.isNotBlank()) {
            "REMOTE_NOTE_ID_REQUIRED"
        }

        require(remote.ownerId.isNotBlank()) {
            "REMOTE_NOTE_OWNER_REQUIRED"
        }

        require(remote.version.isFinite() && remote.version >= 0) {
            "REMOTE_NOTE_VERSION_INVALID"
        }

        require(remote.updatedAt.isFinite() && remote.updatedAt >= 0) {
            "REMOTE_NOTE_UPDATED_AT_INVALID"
        }
    }

    private fun RemoteNote.toLocalEntity(
        localRoomId: String,
    ): LocalNoteEntity {

        return LocalNoteEntity(
            localNoteId = UUID.randomUUID().toString(),
            localRoomId = localRoomId,

            remoteNoteId = id,
            clientKey = clientKey
                ?.takeIf { it.isNotBlank() }
                ?: UUID.randomUUID().toString(),

            dayKey = dayKey,
            onlyDay = onlyDay,

            title = title ?: "",
            text = NoteContentCodec.extractText(content),
            contentJson = content?.let(NoteContentCodec::stringify),
            mediaJson = media.encodeJson(),

            pinned = pinned ?: false,

            status = status,
            archivedAt = archivedAt?.toLong(),
            deletedAt = deletedAt?.toLong(),

            localRevision = 0,
            submittedRevision = 0,

            remoteVersion = version.toLong(),
            remoteUpdatedAt = updatedAt.toLong(),

            pendingSnapshotJson = null,
            pendingSnapshotBaseVersion = null,
            conflictSnapshotJson = null,

            syncState = NoteSyncState.Synced.rawValue,
            lastSyncError = null,

            localUpdatedAt = System.currentTimeMillis(),
        )
    }

    private fun JsonElement.encodeJson(): String {
        return json.encodeToString(
            JsonElement.serializer(),
            this,
        )
    }

    private fun List<RemoteNoteMedia>.encodeJson(): String {
        return json.encodeToString(
            ListSerializer(RemoteNoteMedia.serializer()),
            this,
        )
    }
}