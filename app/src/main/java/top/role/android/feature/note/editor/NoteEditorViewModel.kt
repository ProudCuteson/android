package top.role.android.feature.note.editor

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.json.Json
import top.role.android.core.data.note.NoteImageService
import top.role.android.core.data.note.ai.NoteAiMode
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.entity.LocalNoteImageEntity
import top.role.android.core.database.note.repository.LocalNoteRepository
import top.role.android.core.model.note.content.BlockContent
import top.role.android.core.model.note.content.NoteContentCodec
import top.role.android.core.data.note.ai.NoteAiRemoteDataSource

class NoteEditorViewModel(
    private val localRoomId: String,
    private val localNoteRepository: LocalNoteRepository,
    private val noteImageService: NoteImageService,
    private val noteAiRemoteDataSource: NoteAiRemoteDataSource,
    private val initialLocalNoteId: String? = null,
    private val initialDayKey: String? = null,
    private val openAsDayOnly: Boolean = false,
    private val createAsNormal: Boolean = false,
    private val createAsDated: Boolean = false,
) : ViewModel() {

    private val richContentJson = Json {
        encodeDefaults = true
        explicitNulls = false
    }
    private val checklistWriteMutex = Mutex()
    private val _uiState = MutableStateFlow(
        NoteEditorUiState()
    )

    val uiState: StateFlow<NoteEditorUiState> =
        _uiState.asStateFlow()
    private var currentNote: LocalNoteEntity? = null
    private var currentImageEntities: List<LocalNoteImageEntity> = emptyList()
    private var saveJob: Job? = null
    private var observeNoteJob: Job? = null
    private var observeImagesJob: Job? = null
    private var observedLocalNoteId: String? = null
    private var observedImageNoteId: String? = null
    private val remotePreviewUrls = mutableMapOf<String, String>()
    private val resolvingPreviewImageIds = mutableSetOf<String>()

    // Ai Run
    val aiSuggestionMode: NoteAiMode? = null
    private var lastAiRunAt: Long = 0L


    init {
        load()
    }

    // MARK: - Load

    private fun load() {
        viewModelScope.launch {
            try {
                val result = loadInitialNote()
                val note = result.note

                if (note == null) {
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        errorMessage = "记录不存在",
                    )
                    return@launch
                }

                if (note.localRoomId != localRoomId) {
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        errorMessage = "当前记录不属于当前空间",
                    )
                    return@launch
                }

                currentNote = note

                val baseState = NoteEditorUiState.fromNote(note)

                _uiState.value = baseState.copy(
                    mode = if (
                        result.startEditing && baseState.canEdit
                    ) {
                        NoteEditorMode.Editing
                    } else {
                        NoteEditorMode.Reading
                    },
                )

                observeCurrentNote(note.localNoteId)
                observeCurrentNoteImages(note.localNoteId)

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    errorMessage = error.message ?: "读取记录失败",
                )
            }
        }
    }

    private suspend fun loadInitialNote(): InitialNoteResult {

        initialLocalNoteId?.let { localNoteId ->
            return InitialNoteResult(
                note = localNoteRepository.findNote(
                    localRoomId = localRoomId,
                    localNoteId = localNoteId,
                ),
                startEditing = false,
            )
        }

        // DayOnly

        if (openAsDayOnly && initialDayKey != null) {

            val existing = localNoteRepository.findDayOnlyNote(
                localRoomId = localRoomId,
                dayKey = initialDayKey,
            )

            if (existing != null) {
                return InitialNoteResult(
                    note = existing,
                    startEditing = false,
                )
            }

            return InitialNoteResult(
                note = localNoteRepository.getOrCreateDayOnlyNote(
                    localRoomId = localRoomId,
                    dayKey = initialDayKey,
                ),
                startEditing = true,
            )
        }

        // Dated Note

        if (createAsDated && initialDayKey != null) {
            return InitialNoteResult(
                note = localNoteRepository.createDatedNote(
                    localRoomId = localRoomId,
                    dayKey = initialDayKey,
                ),
                startEditing = true,
            )
        }

        // Normal Note

        if (createAsNormal) {
            return InitialNoteResult(
                note = localNoteRepository.createNormalNote(
                    localRoomId = localRoomId,
                ),
                startEditing = true,
            )
        }

        return InitialNoteResult(
            note = null,
            startEditing = false,
        )
    }

    // MARK: - Note Observation

    private fun observeCurrentNote(localNoteId: String) {

        if (
            observedLocalNoteId == localNoteId &&
            observeNoteJob?.isActive == true
        ) {
            return
        }

        observeNoteJob?.cancel()
        observedLocalNoteId = localNoteId

        observeNoteJob = viewModelScope.launch {

            localNoteRepository.observeNote(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ).collectLatest { note ->

                if (note == null) {
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        errorMessage = "记录不存在",
                    )
                    return@collectLatest
                }

                applyObservedNote(note)
            }
        }
    }

    private fun applyObservedNote(note: LocalNoteEntity) {

        if (note.localRoomId != localRoomId) return

        val previous = _uiState.value

        currentNote = note

        val baseState = NoteEditorUiState.fromNote(note)

        /*
         * Editing:
         * 保留尚未保存的编辑器内容。
         * 只更新 Room 提供的主体元数据。
         */
        if (previous.isEditing) {
            _uiState.value = baseState.copy(
                title = previous.title,
                text = previous.text,
                contentJson = previous.contentJson,
                editorResetVersion = previous.editorResetVersion,
                images = previous.images,
                mode = NoteEditorMode.Editing,
                errorMessage = previous.errorMessage,
            )
            return
        }

        // Reading: 完整接受 Room 最新状态。

        _uiState.value = baseState.copy(
            images = previous.images,
            mode = NoteEditorMode.Reading,
            errorMessage = note.lastSyncError,
        )
    }

    // MARK: - Mode

    fun startEditing() {

        val state = _uiState.value

        if (!state.canEdit) return

        if (state.mode == NoteEditorMode.Editing) return

        _uiState.value = state.copy(
            mode = NoteEditorMode.Editing,
            errorMessage = null,
        )
    }

    fun finishEditing() {

        val state = _uiState.value

        if (!state.isEditing) return

        if (
            state.title.isBlank() &&
            state.text.isBlank() &&
            state.images.isEmpty()
        ) {
            _uiState.value = state.copy(
                errorMessage = "标题、正文和图片不能同时为空",
            )
            return
        }

        saveJob?.cancel()
        saveJob = null

        viewModelScope.launch {

            val note = saveCurrentContent() ?: return@launch

            currentNote = note

            _uiState.value = _uiState.value.copy(
                mode = NoteEditorMode.Reading,
                errorMessage = null,
            )
        }
    }

    // MARK: - Content

    fun updateTitle(value: String) {

        if (!isEditingCurrentNote()) return

        val current = _uiState.value

        if (current.title == value) return

        _uiState.value = current.copy(
            title = value,
            errorMessage = null,
        )

        scheduleSave()
    }

    // Legacy plain-text path

    fun updateText(value: String) {

        if (!isEditingCurrentNote()) return

        val current = _uiState.value

        if (current.text == value) return

        val nextContentJson = NoteContentCodec.stringify(
            NoteContentCodec.fromPlainText(value)
        )

        _uiState.value = current.copy(
            text = value,
            contentJson = nextContentJson,
            editorResetVersion = current.editorResetVersion + 1,
            errorMessage = null,
        )

        scheduleSave()
    }

    // Native rich-editor path

    fun updateRichContent(content: BlockContent) {

        if (!isEditingCurrentNote()) return

        require(content.v == 1) {
            "UNSUPPORTED_BLOCK_CONTENT_VERSION"
        }

        val element = richContentJson.encodeToJsonElement(
            BlockContent.serializer(),
            content,
        )

        val encoded = NoteContentCodec.stringify(element)
        val plainText = NoteContentCodec.extractText(element)

        val current = _uiState.value

        if (
            current.contentJson == encoded &&
            current.text == plainText
        ) {
            return
        }

        _uiState.value = current.copy(
            text = plainText,
            contentJson = encoded,
            errorMessage = null,
        )

        scheduleSave()
    }

    // MARK: - Checklist

    fun setChecklistChecked(
        lineId: String,
        checked: Boolean,
    ) {

        viewModelScope.launch {

            checklistWriteMutex.withLock {

                val state = _uiState.value

                if (!state.canEdit || state.isEditing) {
                    return@withLock
                }

                try {
                    val note = currentNote ?: return@withLock

                    val latest = localNoteRepository.findNote(
                        localRoomId = localRoomId,
                        localNoteId = note.localNoteId,
                    ) ?: return@withLock

                    val raw = latest.contentJson
                        ?.takeIf { it.isNotBlank() }
                        ?: return@withLock

                    val content = NoteContentCodec.readModel(
                        requireNotNull(NoteContentCodec.parse(raw))
                    )

                    if (content.v != 1) return@withLock

                    val target = content.lines.firstOrNull {
                        it.id == lineId
                    } ?: return@withLock

                    if (
                        target.list?.type != "checkbox" ||
                        target.list.checked == checked
                    ) {
                        return@withLock
                    }

                    val nextContent = content.copy(
                        lines = content.lines.map { line ->
                            if (line.id == lineId) {
                                line.copy(
                                    list = line.list?.copy(
                                        checked = checked,
                                    )
                                )
                            } else {
                                line
                            }
                        }
                    )

                    val element = richContentJson.encodeToJsonElement(
                        BlockContent.serializer(),
                        nextContent,
                    )

                    val updated = localNoteRepository.updateRichContent(
                        note = latest,
                        title = latest.title,
                        text = NoteContentCodec.extractText(element),
                        contentJson = NoteContentCodec.stringify(element),
                    )

                    currentNote = updated

                    if (!_uiState.value.isEditing) {
                        _uiState.value = NoteEditorUiState.fromNote(updated).copy(
                            images = _uiState.value.images,
                            mode = NoteEditorMode.Reading,
                        )
                    }

                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = error.message ?: "更新待办状态失败",
                    )
                }
            }
        }
    }

    // MARK: - Pin

    fun setPinned(value: Boolean) {

        val state = _uiState.value

        if (!state.canEdit || state.pinned == value) return

        _uiState.value = state.copy(
            pinned = value,
            errorMessage = null,
        )

        viewModelScope.launch {
            try {
                saveJob?.cancel()
                saveJob = null

                val note = saveCurrentContent() ?: return@launch

                val updated = localNoteRepository.setPinned(
                    note = note,
                    pinned = value,
                )

                currentNote = updated

                _uiState.value = _uiState.value.copy(
                    pinned = updated.pinned,
                    errorMessage = null,
                )

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "更新置顶状态失败",
                )
            }
        }
    }

    // MARK: - Placement

    fun setDayKey(dayKey: String?) {

        val state = _uiState.value

        if (
            !state.canEdit ||
            !state.isEditing ||
            state.onlyDay ||
            state.dayKey == dayKey
        ) {
            return
        }

        saveJob?.cancel()
        saveJob = null

        viewModelScope.launch {
            try {
                val note = saveCurrentContent() ?: return@launch

                val updated = localNoteRepository.setPlacement(
                    note = note,
                    dayKey = dayKey,
                    onlyDay = false,
                )

                currentNote = updated

                _uiState.value = _uiState.value.copy(
                    dayKey = updated.dayKey,
                    errorMessage = null,
                )

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "关联日期失败",
                )
            }
        }
    }

    // MARK: - Save

    private fun scheduleSave() {

        if (!isEditingCurrentNote()) return

        saveJob?.cancel()

        saveJob = viewModelScope.launch {
            delay(500.milliseconds)
            saveCurrentContent()
        }
    }

    private suspend fun saveCurrentContent(): LocalNoteEntity? {

        val note = currentNote ?: return null

        if (!isEditingCurrentNote()) return note

        val state = _uiState.value

        if (
            note.title == state.title &&
            note.text == state.text &&
            note.contentJson == state.contentJson
        ) {
            return note
        }

        return try {

            val updated = if (state.contentJson != null) {

                localNoteRepository.updateRichContent(
                    note = note,
                    title = state.title,
                    text = state.text,
                    contentJson = state.contentJson,
                )

            } else {

                localNoteRepository.updateContent(
                    note = note,
                    title = state.title,
                    text = state.text,
                )
            }

            currentNote = updated

            _uiState.value = _uiState.value.copy(
                errorMessage = null,
            )

            updated

        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {

            _uiState.value = _uiState.value.copy(
                errorMessage = error.message ?: "保存记录失败",
            )

            null
        }
    }

    fun saveNow() {

        if (!isEditingCurrentNote()) return

        saveJob?.cancel()
        saveJob = null

        viewModelScope.launch {
            saveCurrentContent()
        }
    }

    suspend fun flush() {

        saveJob?.cancel()
        saveJob = null

        if (!isEditingCurrentNote()) return

        saveCurrentContent()
    }

    // MARK: - Delete

    fun deleteNote(
        onDeleted: () -> Unit,
    ) {

        viewModelScope.launch {

            saveJob?.cancel()
            saveJob = null

            val note = currentNote ?: return@launch

            try {
                /*
                 * 当前阶段先采用本地删除流程。
                 *
                 * 远端删除标记及同步后续接入。
                 */

                noteImageService.removeAllImagesForNote(
                    localRoomId = localRoomId,
                    localNoteId = note.localNoteId,
                )

                localNoteRepository.deleteLocal(note)

                currentNote = null

                onDeleted()

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "删除记录失败",
                )
            }
        }
    }

    suspend fun flushAndCleanup() {

        saveJob?.cancel()
        saveJob = null

        if (!isEditingCurrentNote()) return

        val note = saveCurrentContent() ?: return

        if (!isEmptyNote(note)) return

        noteImageService.removeAllImagesForNote(
            localRoomId = localRoomId,
            localNoteId = note.localNoteId,
        )

        localNoteRepository.deleteLocal(note)

        currentNote = null
    }

    private suspend fun isEmptyNote(
        note: LocalNoteEntity,
    ): Boolean {

        if (
            note.title.isNotBlank() ||
            note.text.isNotBlank()
        ) {
            return false
        }

        return noteImageService.listImages(
            localRoomId = localRoomId,
            localNoteId = note.localNoteId,
        ).isEmpty()
    }

    // MARK: - Guards

    private fun isEditingCurrentNote(): Boolean {
        return _uiState.value.isEditing
    }

    // MARK: - Lifecycle

    override fun onCleared() {

        saveJob?.cancel()
        observeNoteJob?.cancel()
        observeImagesJob?.cancel()

        super.onCleared()
    }

    private data class InitialNoteResult(
        val note: LocalNoteEntity?,
        val startEditing: Boolean,
    )

    // MARK: - Image Observation

    private fun observeCurrentNoteImages(
        localNoteId: String,
    ) {

        if (
            observedImageNoteId == localNoteId &&
            observeImagesJob?.isActive == true
        ) {
            return
        }

        observeImagesJob?.cancel()
        observedImageNoteId = localNoteId

        observeImagesJob = viewModelScope.launch {

            noteImageService.observeImages(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ).collectLatest { images ->

                currentImageEntities = images

                updateImageUiState()

                resolveMissingRemotePreviews(images)
            }
        }
    }

    private fun updateImageUiState() {

        _uiState.value = _uiState.value.copy(
            images = currentImageEntities.map {
                it.toEditorImageUi()
            }
        )
    }

    private fun LocalNoteImageEntity.toEditorImageUi(): NoteEditorImageUi {

        val localUrl = localPath
            .takeIf { it.isNotBlank() }
            ?.let { File(it).toUri().toString() }

        val remoteUrl = imageId
            ?.takeIf { it.isNotBlank() }
            ?.let { remotePreviewUrls[it] }

        return NoteEditorImageUi(
            localImageKey = localImageId,
            imageId = imageId,
            displayUrl = localUrl ?: remoteUrl,
            uploadState = uploadState,
            uploadError = uploadError,
        )
    }

    // MARK: - Remote Preview

    private fun resolveMissingRemotePreviews(
        images: List<LocalNoteImageEntity>,
    ) {

        val imageIds = images
            .asSequence()
            .filter { it.localPath.isBlank() }
            .mapNotNull {
                it.imageId?.takeIf(String::isNotBlank)
            }
            .distinct()
            .filter { it !in remotePreviewUrls }
            .filter { it !in resolvingPreviewImageIds }
            .toList()

        imageIds.forEach { imageId ->

            resolvingPreviewImageIds += imageId

            viewModelScope.launch {
                try {
                    // 预览地址解析暂时保留原有实现位置。
                    // 后续接入 ImageRepository.getPreviewUrl。

                } finally {
                    resolvingPreviewImageIds -= imageId
                    updateImageUiState()
                }
            }
        }
    }

    // MARK: - Image Actions

    fun addImage(sourceUri: Uri) {

        val state = _uiState.value

        if (!state.canEdit) return

        val note = currentNote ?: return

        viewModelScope.launch {
            try {
                noteImageService.addImage(
                    localRoomId = localRoomId,
                    localNoteId = note.localNoteId,
                    sourceUri = sourceUri,
                )

                _uiState.value = _uiState.value.copy(
                    errorMessage = null,
                )

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "添加图片失败",
                )
            }
        }
    }

    fun retryImageUpload(localImageId: String) {

        viewModelScope.launch {
            try {
                noteImageService.retryUpload(
                    localRoomId = localRoomId,
                    localImageId = localImageId,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "图片上传失败",
                )
            }
        }
    }

    fun removeImage(localImageId: String) {

        if (!_uiState.value.canEdit) return

        viewModelScope.launch {
            try {
                noteImageService.removeImage(
                    localRoomId = localRoomId,
                    localImageId = localImageId,
                )

                _uiState.value = _uiState.value.copy(
                    errorMessage = null,
                )

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "删除图片失败",
                )
            }
        }
    }

    // Content AI

    fun runAi(mode: NoteAiMode) {
        val current = _uiState.value

        /*
         * AI 只允许 Editing。
         */
        if (!current.isEditing || !current.canEdit) {
            return
        }

        if (current.aiRunning) {
            return
        }

        /*
         * 简单防止连续点击。
         */
        val now = System.currentTimeMillis()

        if (now - lastAiRunAt < 1_000L) {
            return
        }

        val title = current.title.trim()

        val text = current.text.trim()

        /*
         * 与 iOS 保持相同 input contract：
         *
         * title
         *
         * text
         */
        val input = when {
            title.isEmpty() -> text

            text.isEmpty() -> title

            else -> "$title\n\n$text"
        }

        if (input.isBlank()) {
            _uiState.value = current.copy(
                aiErrorMessage = "请先输入一些内容",
                aiSuggestion = null,
                aiSuggestionMode = null,
            )

            return
        }

        if (now - lastAiRunAt < 1_000L) {
            return
        }

        _uiState.value = current.copy(
            aiRunning = true,
            aiErrorMessage = null,
            aiSuggestion = null,
            aiSuggestionMode = null,
        )

        viewModelScope.launch {
            try {
                val response = noteAiRemoteDataSource.generate(
                    input = input,
                    mode = mode,
                )

                val output = response.output?.trim().orEmpty()

                if (output.isBlank()) {
                    _uiState.value = _uiState.value.copy(
                        aiRunning = false,
                        aiErrorMessage = "AI 没有返回内容",
                    )

                    return@launch
                }

                _uiState.value = _uiState.value.copy(
                    aiRunning = false,
                    aiSuggestion = output,
                    aiSuggestionMode = mode,
                    aiErrorMessage = null,
                )

            } catch (error: Throwable) {
                _uiState.value = _uiState.value.copy(
                    aiRunning = false,
                    aiSuggestion = null,
                    aiSuggestionMode = null,
                    aiErrorMessage = error.message?.takeIf {
                        it.isNotBlank()
                    } ?: "AI 处理失败",
                )
            }
        }
    }

    fun replaceTextWithAiSuggestion() {
        val current = _uiState.value

        val suggestion = current.aiSuggestion?.takeIf {
            it.isNotBlank()
        } ?: return

        if (current.aiSuggestionMode == NoteAiMode.Title) {
            return
        }

        updateText(suggestion)

        clearAiSuggestion()
    }

    fun appendAiSuggestionToText() {
        val current = _uiState.value

        val suggestion = current.aiSuggestion?.takeIf {
            it.isNotBlank()
        } ?: return

        if (current.aiSuggestionMode == NoteAiMode.Title) {
            return
        }

        val nextText = if (current.text.isBlank()) {
            suggestion
        } else {
            current.text.trimEnd() + "\n\n" + suggestion
        }

        updateText(nextText)

        clearAiSuggestion()
    }

    fun useAiSuggestionAsTitle() {
        val current = _uiState.value

        val suggestion = current.aiSuggestion?.takeIf {
            it.isNotBlank()
        } ?: return

        if (current.aiSuggestionMode != NoteAiMode.Title) {
            return
        }

        updateTitle(suggestion)

        clearAiSuggestion()
    }

    fun clearAiSuggestion() {
        _uiState.value = _uiState.value.copy(
            aiSuggestion = null,
            aiSuggestionMode = null,
            aiErrorMessage = null,
        )
    }

    // sync
    // MARK: - Sync

    private suspend fun requestSync() {
        val note = currentNote ?: return

        // TODO:
        // 1. 检查是否存在待同步内容
        // 2. 构建同步快照
        // 3. 交给 NoteSyncCoordinator
        // 4. 更新同步状态
    }

    private suspend fun syncAfterSave() {
        // 暂时只保留调用入口
        requestSync()
    }

    // MARK: - Conflict

    fun resolveConflictUsingRemote(
        onDeleted: () -> Unit,
    ) {
        viewModelScope.launch {
            // TODO:
            // 1. 获取远端冲突快照
            // 2. 使用远端版本覆盖本地内容
            // 3. 更新本地 Note 状态
            // 4. 如果远端记录已删除，执行 onDeleted()
        }
    }

    fun resolveConflictKeepingLocal() {
        viewModelScope.launch {
            // TODO:
            // 1. 保留当前本地内容
            // 2. 重新构建待同步快照
            // 3. 更新冲突状态
            // 4. 请求重新同步
        }
    }

}
