
package top.role.android.feature.day

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import top.role.android.core.database.note.repository.LocalNoteRepository

class DayHomeViewModelFactory(
    private val localRoomId: String,
    private val localNoteRepository: LocalNoteRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DayHomeViewModel::class.java)) {
            return DayHomeViewModel(
                localRoomId = localRoomId,
                localNoteRepository = localNoteRepository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}