package top.role.android.core.data.note

import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.entity.LocalNoteImageEntity
import top.role.android.core.model.note.PersistedNoteSyncSnapshot

data class PreparedNotePush(
    val note: LocalNoteEntity,
    val images: List<LocalNoteImageEntity>,
    val snapshot: PersistedNoteSyncSnapshot,
    val expectedRevision: Long,
)