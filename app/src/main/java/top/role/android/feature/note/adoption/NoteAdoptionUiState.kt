package top.role.android.feature.note.adoption

import top.role.android.core.database.note.entity.LocalNoteEntity

/**
 * onlyDay 认领冲突。
 *
 * 用户需要选择：
 * 1. 降级 Guest Note
 * 2. 降级目标 Room 中原有的 Note
 */
data class NoteAdoptionDayConflict(
    val guestNote: LocalNoteEntity,
    val targetNote: LocalNoteEntity,
)

data class NoteAdoptionUiState(

    // Guest Notes
    val notes: List<LocalNoteEntity> = emptyList(),

    val loading: Boolean = true,

    // Claim
    val claimingNoteId: String? = null,

    val claimedCount: Int = 0,

    // onlyDay Conflict
    val dayConflict: NoteAdoptionDayConflict? = null,

    // Feedback
    val errorMessage: String? = null,

    val successMessage: String? = null,
) {

    val isClaiming: Boolean
        get() = claimingNoteId != null

    val isEmpty: Boolean
        get() = !loading && notes.isEmpty()
}