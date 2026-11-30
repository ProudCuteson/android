package top.role.android.feature.note.adoption

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import top.role.android.core.database.note.repository.LocalNoteRepository

class NoteAdoptionViewModelFactory(
    private val guestRoomId: String,
    private val targetRoomId: String,
    private val repository: LocalNoteRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {
        if (
            modelClass.isAssignableFrom(
                NoteAdoptionViewModel::class.java,
            )
        ) {
            return NoteAdoptionViewModel(
                guestRoomId = guestRoomId,
                targetRoomId = targetRoomId,
                repository = repository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}