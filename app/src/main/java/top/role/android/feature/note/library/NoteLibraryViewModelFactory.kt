package top.role.android.feature.note.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import top.role.android.core.data.note.sync.NoteLifecycleOperationService
import top.role.android.core.database.note.repository.LocalNoteRepository

class NoteLibraryViewModelFactory(
    private val localRoomId: String,
    private val localNoteRepository: LocalNoteRepository,
    private val operationService: NoteLifecycleOperationService,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {
        if (
            modelClass.isAssignableFrom(
                NoteLibraryViewModel::class.java,
            )
        ) {
            return NoteLibraryViewModel(
                localRoomId = localRoomId,
                localNoteRepository = localNoteRepository,
                operationService = operationService,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}