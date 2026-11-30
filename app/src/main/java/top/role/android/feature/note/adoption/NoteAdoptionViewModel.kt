package top.role.android.feature.note.adoption

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.repository.LocalNoteRepository

class NoteAdoptionViewModel(
    private val guestRoomId: String,
    private val targetRoomId: String,
    private val repository: LocalNoteRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NoteAdoptionUiState()
    )

    val uiState: StateFlow<NoteAdoptionUiState> =
        _uiState.asStateFlow()

    init {
        require(guestRoomId.isNotBlank()) {
            "GUEST_ROOM_ID_REQUIRED"
        }

        require(targetRoomId.isNotBlank()) {
            "TARGET_ROOM_ID_REQUIRED"
        }

        require(guestRoomId != targetRoomId) {
            "ADOPTION_ROOM_MUST_BE_DIFFERENT"
        }

        observeNotes()
    }

    // MARK: - Observe

    /**
     * 观察 Guest Room 中的全部 Note。
     *
     * 认领成功后，Note 会自动从列表中消失。
     */
    private fun observeNotes() {
        viewModelScope.launch {

            repository
                .observeNotesByRoom(guestRoomId)
                .catch { error ->
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        errorMessage = error.message
                            ?: "读取本地记录失败",
                    )
                }
                .collect { notes ->

                    _uiState.value = _uiState.value.copy(
                        notes = notes,
                        loading = false,
                    )
                }
        }
    }

    // MARK: - Claim

    /**
     * 发起单条 Note 认领。
     *
     * 如果存在 onlyDay 冲突，
     * 暂停认领并要求用户选择降级对象。
     */
    fun claimNote(note: LocalNoteEntity) {

        val current = _uiState.value

        if (current.isClaiming) return

        if (current.dayConflict != null) return

        if (current.notes.none {
                it.localNoteId == note.localNoteId
            }
        ) return

        viewModelScope.launch {

            _uiState.value = _uiState.value.copy(
                claimingNoteId = note.localNoteId,
                errorMessage = null,
                successMessage = null,
            )

            try {

                // 检查 onlyDay 冲突。
                if (note.onlyDay) {

                    val dayKey = requireNotNull(note.dayKey) {
                        "DAY_ONLY_REQUIRES_DAY_KEY"
                    }

                    val existingTargetNote =
                        repository.findDayOnlyNote(
                            localRoomId = targetRoomId,
                            dayKey = dayKey,
                        )

                    if (existingTargetNote != null) {

                        _uiState.value = _uiState.value.copy(
                            claimingNoteId = null,
                            dayConflict = NoteAdoptionDayConflict(
                                guestNote = note,
                                targetNote = existingTargetNote,
                            ),
                        )

                        return@launch
                    }
                }

                // 没有冲突，直接认领。
                performAdoption(
                    note = note,
                    downgradeNoteId = null,
                )

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                _uiState.value = _uiState.value.copy(
                    claimingNoteId = null,
                    errorMessage = error.message
                        ?: "认领记录失败，请稍后重试",
                )
            }
        }
    }

    // MARK: - Resolve Day Conflict

    /**
     * 用户确认降级对象。
     *
     * downgradeNoteId 可以是：
     * - Guest Note ID
     * - Target Room 原有 Note ID
     */
    fun confirmDayConflict(
        downgradeNoteId: String,
    ) {

        val current = _uiState.value

        if (current.isClaiming) return

        val conflict = current.dayConflict ?: return

        val validSelection =
            downgradeNoteId == conflict.guestNote.localNoteId ||
                    downgradeNoteId == conflict.targetNote.localNoteId

        if (!validSelection) return

        viewModelScope.launch {

            _uiState.value = _uiState.value.copy(
                claimingNoteId = conflict.guestNote.localNoteId,
                errorMessage = null,
                successMessage = null,
            )

            try {

                performAdoption(
                    note = conflict.guestNote,
                    downgradeNoteId = downgradeNoteId,
                )

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                _uiState.value = _uiState.value.copy(
                    claimingNoteId = null,
                    errorMessage = error.message
                        ?: "认领记录失败，请稍后重试",
                )
            }
        }
    }

    /**
     * 取消 onlyDay 冲突选择。
     *
     * 不修改任何本地数据。
     */
    fun cancelDayConflict() {

        if (_uiState.value.isClaiming) return

        _uiState.value = _uiState.value.copy(
            dayConflict = null,
            errorMessage = null,
        )
    }

    // MARK: - Adoption Transaction

    /**
     * 执行实际认领。
     *
     * 数据迁移全部交由 LocalNoteRepository
     * 在同一个 Room Transaction 中完成。
     */
    private suspend fun performAdoption(
        note: LocalNoteEntity,
        downgradeNoteId: String?,
    ) {

        repository.adoptGuestNote(
            guestRoomId = guestRoomId,
            targetRoomId = targetRoomId,
            localNoteId = note.localNoteId,
            downgradeNoteId = downgradeNoteId,
        )

        _uiState.value = _uiState.value.copy(
            claimingNoteId = null,
            dayConflict = null,
            claimedCount = _uiState.value.claimedCount + 1,
            successMessage = "认领成功",
            errorMessage = null,
        )
    }

    // MARK: - Feedback

    fun clearFeedback() {

        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            successMessage = null,
        )
    }
}