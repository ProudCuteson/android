package top.role.android.feature.note.templates.hint

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import top.role.android.core.model.note.NoteSyncState
import top.role.android.core.model.note.content.NoteContentCodec
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.repository.LocalNoteRepository

/**
 * 维护场景入口到普通 Note 的本地引用。
 *
 * 场景关联按 Local Room 隔离。
 * 内容写入、Revision 与同步使用统一的 Note 体系。
 */
class SecretHintNoteWriter(
    context: Context,
    private val notes: LocalNoteRepository,
) {

    private val preferences =
        context.applicationContext.getSharedPreferences(
            "note_scene_targets",
            Context.MODE_PRIVATE,
        )

    private val mutex = Mutex()

    // MARK: - Append

    suspend fun append(
        localRoomId: String,
        draft: SecretHintDraft,
    ): LocalNoteEntity = mutex.withLock {

        require(localRoomId.isNotBlank()) {
            "本地 Room 身份为空"
        }

        require(draft.name.isNotBlank()) {
            "请输入名称"
        }

        val savedClientKey = preferences.getString(
            linkKey(localRoomId),
            null,
        )

        val existing = savedClientKey?.let { clientKey ->

            notes.findByClientKey(
                localRoomId = localRoomId,
                clientKey = clientKey,
            )
        }

        if (savedClientKey != null && existing == null) {
            error("之前关联的 Note 暂未找到，请先恢复或重新选择目标 Note")
        }

        val created = existing == null

        val note = existing ?: notes.createNormalNote(
            localRoomId = localRoomId,
        )

        requireEditableNote(
            localRoomId = localRoomId,
            note = note,
        )

        // MARK: - Intro

        val introKey = introKey(
            localRoomId = localRoomId,
            note = note,
        )

        val initialized = preferences.getBoolean(
            introKey,
            false,
        )

        val includeIntro =
            !initialized &&
                    !SecretHintTemplate.hasIntro(note.contentJson)

        // MARK: - Content

        val contentJson = SecretHintTemplate.append(
            existingContentJson = note.contentJson,
            draft = draft,
            includeIntro = includeIntro,
        )

        val content = requireNotNull(
            NoteContentCodec.parse(contentJson)
        )

        val updated = notes.updateRichContent(
            note = note,
            title = note.title.ifBlank {
                SecretHintTemplate.DEFAULT_NOTE_TITLE
            },
            text = NoteContentCodec.extractText(content),
            contentJson = contentJson,
        )

        // 首次创建时默认置顶。

        val finalNote = if (created) {

            notes.setPinned(
                note = updated,
                pinned = true,
            )

        } else {
            updated
        }

        // MARK: - Save Scene Link

        preferences.edit()
            .putString(
                linkKey(localRoomId),
                finalNote.clientKey,
            )
            .putBoolean(
                introKey,
                true,
            )
            .apply()

        finalNote
    }

    // MARK: - Bind Existing Note

    suspend fun bindExistingNote(
        localRoomId: String,
        clientKey: String,
    ) = mutex.withLock {

        val note = notes.findByClientKey(
            localRoomId = localRoomId,
            clientKey = clientKey,
        ) ?: error("目标 Note 不存在")

        requireEditableNote(
            localRoomId = localRoomId,
            note = note,
        )

        preferences.edit()
            .putString(
                linkKey(localRoomId),
                note.clientKey,
            )
            .apply()
    }

    // MARK: - Clear Link

    /**
     * 清理场景关联。
     * 不删除 Note，也不清除一次性开头标志。
     */
    fun clearLink(
        localRoomId: String,
    ) {

        preferences.edit()
            .remove(linkKey(localRoomId))
            .apply()
    }

    // MARK: - Validation

    private fun requireEditableNote(
        localRoomId: String,
        note: LocalNoteEntity,
    ) {

        check(note.localRoomId == localRoomId) {
            "目标 Note 不属于当前 Room"
        }

        check(
            note.status == "active" &&
                    note.syncState != NoteSyncState.Conflict.rawValue
        ) {
            "当前 Note 无法追加，请先解决冲突或更换目标 Note"
        }
    }

    // MARK: - Preference Keys

    private fun linkKey(
        localRoomId: String,
    ): String {
        return "secret_hint.target.$localRoomId"
    }

    private fun introKey(
        localRoomId: String,
        note: LocalNoteEntity,
    ): String {
        return "secret_hint.intro.$localRoomId.${note.clientKey}"
    }
}