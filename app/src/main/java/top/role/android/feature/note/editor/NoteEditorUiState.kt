package top.role.android.feature.note.editor

import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.model.note.NoteEditorPlacement
import top.role.android.core.model.note.NoteRemoteStatus
import top.role.android.core.model.note.media.NoteMediaCodec
import top.role.android.core.model.note.NoteSyncState
import top.role.android.core.data.note.ai.NoteAiMode

data class NoteEditorUiState(
    val loading: Boolean = true,

    // Local Identity
    val localNoteId: String? = null,

    // Content
    val title: String = "",
    val text: String = "",
    val contentJson: String? = null,
    val editorResetVersion: Int = 0,

    // Placement
    val dayKey: String? = null,
    val onlyDay: Boolean = false,
    val pinned: Boolean = false,

    // AI
    val aiRunning: Boolean = false,
    val aiSuggestion: String? = null,
    val aiSuggestionMode: NoteAiMode? = null,
    val aiErrorMessage: String? = null,

    // Media
    val mediaJson: String? = null,
    val images: List<NoteEditorImageUi> = emptyList(),

    // Remote Lifecycle
    val remoteStatus: NoteRemoteStatus = NoteRemoteStatus.Active,

    // Editor
    val mode: NoteEditorMode = NoteEditorMode.Reading,

    // Sync
    val syncState: NoteSyncState = NoteSyncState.LocalOnly,
    val conflict: NoteConflictUiModel? = null,
    val errorMessage: String? = null,

    ) {

    val placement: NoteEditorPlacement
        get() = when {
            onlyDay -> NoteEditorPlacement.DayOnly
            dayKey != null -> NoteEditorPlacement.Dated
            else -> NoteEditorPlacement.Normal
        }

    val isArchived: Boolean
        get() = remoteStatus == NoteRemoteStatus.Archived

    val isDeleted: Boolean
        get() = remoteStatus == NoteRemoteStatus.Deleted

    val canEdit: Boolean
        get() = !loading &&
                localNoteId != null &&
                remoteStatus == NoteRemoteStatus.Active

    val isEditing: Boolean
        get() = canEdit &&
                mode == NoteEditorMode.Editing

    val hasConflict: Boolean
        get() = syncState == NoteSyncState.Conflict

    val hasImages: Boolean
        get() = images.isNotEmpty() ||
                NoteMediaCodec.imageCount(mediaJson) > 0

    val isContentEmpty: Boolean
        get() = title.isBlank() &&
                text.isBlank() &&
                !hasImages

    companion object {

        fun fromNote(
            note: LocalNoteEntity,
        ): NoteEditorUiState {

            return NoteEditorUiState(
                loading = false,

                localNoteId = note.localNoteId,

                // Content
                title = note.title,
                text = note.text,
                contentJson = note.contentJson,

                // Media
                mediaJson = note.mediaJson,

                // Placement
                dayKey = note.dayKey,
                onlyDay = note.onlyDay,
                pinned = note.pinned,

                // Lifecycle
                remoteStatus = when (note.status) {
                    "active" -> NoteRemoteStatus.Active
                    "archived" -> NoteRemoteStatus.Archived
                    "deleted" -> NoteRemoteStatus.Deleted
                    else -> error(
                        "Unsupported Note status: ${note.status}"
                    )
                },

                // Sync
                syncState = NoteSyncState.fromRaw(
                    note.syncState,
                ),

                conflict = null,
                errorMessage = null,
            )
        }
    }

}
