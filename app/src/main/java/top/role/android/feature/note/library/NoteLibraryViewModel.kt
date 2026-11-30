package top.role.android.feature.note.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.repository.LocalNoteRepository
import top.role.android.core.data.note.sync.NoteLifecycleOperationService

class NoteLibraryViewModel(
    private val localRoomId: String,
    private val localNoteRepository: LocalNoteRepository,
    private val operationService: NoteLifecycleOperationService,
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(
            NoteLibraryUiState(),
        )

    val uiState:
            StateFlow<NoteLibraryUiState> =
        _uiState.asStateFlow()

    private var observeJob:
            Job? = null

    init {
        observeCurrent()
    }

    // MARK: - Section

    fun selectSection(
        section: NoteLibrarySection,
    ) {
        if (
            _uiState.value.selectedSection == section
        ) {
            return
        }

        _uiState.value =
            _uiState.value.copy(
                selectedSection = section,
            )

        observeCurrent()
    }

    // MARK: - Search

    fun updateSearchQuery(
        value: String,
    ) {
        _uiState.value = _uiState.value.copy(
            searchQuery = value,
        )

        observeCurrent()
    }

    // MARK: - Observe

    private fun observeCurrent() {
        observeJob?.cancel()

        observeJob =
            viewModelScope.launch {
                val state = _uiState.value
                val query = state.searchQuery.trim()

                val flow = if (query.isNotEmpty()) {
                    localNoteRepository
                        .searchNotes(
                            localRoomId = localRoomId,
                            query = query,
                        )
                    } else {
                        when (
                            state.selectedSection
                        ) {
                            NoteLibrarySection.Recent ->
                                localNoteRepository
                                    .observeRecentNotes(
                                        localRoomId = localRoomId,
                                    )

                            NoteLibrarySection.Pinned ->
                                localNoteRepository
                                    .observePinnedNotes(
                                        localRoomId = localRoomId,
                                    )

                            NoteLibrarySection.Diary ->
                                localNoteRepository
                                    .observeDiaryNotes(
                                        localRoomId = localRoomId,
                                    )

                            NoteLibrarySection.Archived ->
                                localNoteRepository
                                    .observeArchivedNotes(
                                        localRoomId = localRoomId,
                                    )
                        }
                    }

                flow.collect { notes ->
                    _uiState.value =
                        _uiState.value.copy(
                            notes = notes,
                            loading = false,
                            errorMessage = null,
                        )
                }
            }
    }

    // MARK: - Pin

    fun togglePinned(
        note: LocalNoteEntity,
    ) {
        viewModelScope.launch {
            try {
                localNoteRepository.setPinned(
                    note = note,
                    pinned = !note.pinned,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setError(
                    error.message ?: "更新置顶状态失败",
                )
            }
        }
    }

    // MARK: - Archive

    fun archiveNote(
        note: LocalNoteEntity,
    ) {
        viewModelScope.launch {
            try {
                operationService.archiveNote(
                    localRoomId = localRoomId,
                    localNoteId = note.localNoteId,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setError(
                    error.message ?: "归档记录失败",
                )
            }
        }
    }

// MARK: - Restore

    fun restoreNote(
        note: LocalNoteEntity,
    ) {
        viewModelScope.launch {
            try {
                operationService.restoreNote(
                    localRoomId = localRoomId,
                    localNoteId = note.localNoteId,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setError(
                    error.message ?: "取消归档失败",
                )
            }
        }
    }

// MARK: - Delete

    fun deleteNote(
        note: LocalNoteEntity,
    ) {
        viewModelScope.launch {
            try {
                operationService.deleteNote(
                    localRoomId = localRoomId,
                    localNoteId = note.localNoteId,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setError(
                    error.message ?: "删除记录失败",
                )
            }
        }
    }

    private fun setError(
        message: String,
    ) {
        _uiState.value =
            _uiState.value.copy(
                errorMessage =
                    message,
            )
    }
}