package top.role.android.feature.reading.comment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import top.role.android.feature.reading.interaction.ContentInteractionTarget

// MARK: - UI State

data class ContentCommentUiState(

    val comments: List<ContentCommentItem> = emptyList(),

    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,

    val inputText: String = "",

    val replyingTo: ContentCommentItem? = null,

    val likingCommentIds: Set<String> = emptySet(),
    val deletingCommentIds: Set<String> = emptySet(),

    val errorMessage: String? = null,
) {
    val canSubmit: Boolean
        get() = inputText.isNotBlank() && !isSubmitting
}

// MARK: - ViewModel

class ContentCommentViewModel(
    private val target: ContentInteractionTarget,
    private val repository: ContentCommentRepository,
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(ContentCommentUiState())

    val uiState: StateFlow<ContentCommentUiState> =
        _uiState.asStateFlow()

    private var commentListJob: Job? = null

    private var submitJob: Job? = null

    private val likeJobs = mutableMapOf<String, Job>()

    private val deleteJobs = mutableMapOf<String, Job>()

    // MARK: - Observe Comments

    fun observeComments() {

        if (commentListJob?.isActive == true) {
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
            )
        }

        commentListJob = viewModelScope.launch {

            try {
                repository.observeComments(
                    target = target,
                    limit = 50,
                ).collect { result ->

                    result.onSuccess { response ->

                        if (!response.ok) {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = response.reason
                                        ?: response.code
                                        ?: "评论加载失败。",
                                )
                            }
                            return@onSuccess
                        }

                        _uiState.update {
                            it.copy(
                                comments = response.comments
                                    ?: emptyList(),
                                isLoading = false,
                                errorMessage = null,
                            )
                        }
                    }

                    result.onFailure { error ->

                        error.printStackTrace()

                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "评论加载失败，请稍后重试。",
                            )
                        }
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "评论加载失败，请稍后重试。",
                    )
                }
            }
        }
    }

    // MARK: - Input

    fun updateInputText(value: String) {

        _uiState.update {
            it.copy(
                inputText = value,
                errorMessage = null,
            )
        }
    }

    // MARK: - Reply

    fun replyTo(comment: ContentCommentItem) {

        if (
            _uiState.value.isSubmitting ||
            comment.hidden ||
            comment.kind != ContentCommentKind.user
        ) {
            return
        }

        _uiState.update {
            it.copy(
                replyingTo = comment,
                errorMessage = null,
            )
        }
    }

    fun cancelReply() {

        if (_uiState.value.isSubmitting) {
            return
        }

        _uiState.update {
            it.copy(replyingTo = null)
        }
    }

    // MARK: - Add Comment

    fun submitComment() {

        val current = _uiState.value

        if (!current.canSubmit) {
            return
        }

        if (submitJob?.isActive == true) {
            return
        }

        val content = current.inputText.trim()

        if (content.isEmpty()) {
            return
        }

        val quotedCommentId =
            current.replyingTo?.id

        _uiState.update {
            it.copy(
                isSubmitting = true,
                errorMessage = null,
            )
        }

        submitJob = viewModelScope.launch {

            try {

                val response = repository.addComment(
                    target = target,
                    content = content,
                    quotedCommentId = quotedCommentId,
                )

                if (response.ok) {

                    _uiState.update { state ->

                        state.copy(
                            inputText = "",
                            replyingTo = null,
                            isSubmitting = false,
                            errorMessage = null,
                        )
                    }

                } else {

                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = response.reason
                                ?: response.code
                                ?: "评论提交失败。",
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = "评论提交失败，请稍后重试。",
                    )
                }
            }
        }
    }

    // MARK: - Comment Like

    fun toggleCommentLike(comment: ContentCommentItem) {

        if (comment.kind != ContentCommentKind.user ||
            comment.hidden ||
            likeJobs[comment.id]?.isActive == true
        ) {
            return
        }

        val commentId = comment.id

        _uiState.update {
            it.copy(
                likingCommentIds =
                    it.likingCommentIds + commentId,
                errorMessage = null,
            )
        }

        likeJobs[commentId] = viewModelScope.launch {

            try {

                val response =
                    repository.toggleCommentLike(
                        target = target,
                        commentId = commentId,
                    )

                if (!response.ok) {

                    _uiState.update {
                        it.copy(
                            errorMessage = response.reason
                                ?: response.code
                                ?: "评论点赞失败。",
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        errorMessage = "评论点赞失败，请稍后重试。",
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(
                        likingCommentIds =
                            it.likingCommentIds - commentId,
                    )
                }

                likeJobs.remove(commentId)
            }
        }
    }

    // MARK: - Delete Comment

    fun deleteComment(comment: ContentCommentItem) {

        if (!comment.canDelete ||
            comment.hidden ||
            deleteJobs[comment.id]?.isActive == true
        ) {
            return
        }

        val commentId = comment.id

        _uiState.update {
            it.copy(
                deletingCommentIds =
                    it.deletingCommentIds + commentId,
                errorMessage = null,
            )
        }

        deleteJobs[commentId] = viewModelScope.launch {

            try {

                val response =
                    repository.hideComment(commentId)

                if (!response.ok) {

                    _uiState.update {
                        it.copy(
                            errorMessage = response.reason
                                ?: response.code
                                ?: "删除评论失败。",
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        errorMessage = "删除评论失败，请稍后重试。",
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(
                        deletingCommentIds =
                            it.deletingCommentIds - commentId,
                    )
                }

                deleteJobs.remove(commentId)
            }
        }
    }

    fun cancel() {

        commentListJob?.cancel()
        commentListJob = null

        _uiState.update {
            it.copy(
                comments = emptyList(),
                isLoading = false,
                replyingTo = null,
            )
        }
    }

    // MARK: - Error

    fun clearError() {

        _uiState.update {
            it.copy(errorMessage = null)
        }
    }

    override fun onCleared() {

        commentListJob?.cancel()
        submitJob?.cancel()

        likeJobs.values.forEach {
            it.cancel()
        }

        deleteJobs.values.forEach {
            it.cancel()
        }

        super.onCleared()
    }
}

// MARK: - Factory

class ContentCommentViewModelFactory(
    private val target: ContentInteractionTarget,
    private val repository: ContentCommentRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {

        if (
            modelClass.isAssignableFrom(
                ContentCommentViewModel::class.java,
            )
        ) {
            return ContentCommentViewModel(
                target = target,
                repository = repository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}",
        )
    }
}