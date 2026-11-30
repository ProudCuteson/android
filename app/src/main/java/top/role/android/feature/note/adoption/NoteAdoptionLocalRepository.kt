package top.role.android.core.data.note

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import top.role.android.core.database.note.entity.LocalNoteEntity

/**
 * TODO: Local First V1 临时占位。
 *
 * 后续基于 LocalRoom 实现 Guest Room
 * 到 User Room 的数据认领。
 */
class NoteAdoptionLocalRepository {

    fun observeUnclaimedNotes(
        guestLocalOwnerId: String,
    ): Flow<List<LocalNoteEntity>> {
        return flowOf(emptyList())
    }

    fun observeUnclaimedNoteCount(
        guestLocalOwnerId: String,
    ): Flow<Int> {
        return flowOf(0)
    }

    suspend fun claimGuestNotes(
        guestLocalOwnerId: String,
        accountUserId: String,
    ): Int {
        // TODO: 后续基于 LocalRoom 重新实现认领。
        error("记录认领功能暂未开放")
    }
}