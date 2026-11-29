package top.role.android.feature.note.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import top.role.android.core.data.image.ImageRepository
import top.role.android.core.data.note.NoteImageService
import top.role.android.core.data.note.ai.NoteAiRemoteDataSource
import top.role.android.core.database.note.repository.LocalNoteRepository

class NoteEditorViewModelFactory(
    private val localRoomId: String,
    private val localNoteRepository: LocalNoteRepository,
    private val noteAiRemoteDataSource: NoteAiRemoteDataSource,
    private val noteImageService: NoteImageService,
    private val imageRepository: ImageRepository,
    private val initialLocalNoteId: String? = null,
    private val initialDayKey: String? = null,
    private val openAsDayOnly: Boolean = false,
    private val createAsNormal: Boolean = false,
    private val createAsDated: Boolean = false,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {
        if (
            modelClass.isAssignableFrom(
                NoteEditorViewModel::class.java,
            )
        ) {
            return NoteEditorViewModel(
                localRoomId = localRoomId,
                localNoteRepository = localNoteRepository,
                noteAiRemoteDataSource = noteAiRemoteDataSource,
                noteImageService = noteImageService,
                imageRepository = imageRepository,
                initialLocalNoteId = initialLocalNoteId,
                initialDayKey = initialDayKey,
                openAsDayOnly = openAsDayOnly,
                createAsNormal = createAsNormal,
                createAsDated = createAsDated,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}
