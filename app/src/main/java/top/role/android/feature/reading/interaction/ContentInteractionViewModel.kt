package top.role.android.feature.reading.interaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// MARK: - UI State

data class ContentInteractionUiState(
    val state: ContentInteractionState? = null,
    val isLoading: Boolean = true,
    val isLiking: Boolean = false,
    val isRating: Boolean = false,
    val errorMessage: String? = null,
) {

    // MARK: - Display

    val showsLikes: Boolean
        get() {
            val config = state?.context?.interaction
                ?: return false

            return config.likesEnabled || config.showLikes
        }

    val showsLikeCount: Boolean
        get() = state?.context?.interaction?.showLikes == true

    val showsRatings: Boolean
        get() {
            val config = state?.context?.interaction
                ?: return false

            return config.ratingsEnabled || config.showRatings
        }

    val showsRatingStats: Boolean
        get() = state?.context?.interaction?.showRatings == true

    // MARK: - Capabilities

    val canLike: Boolean
        get() {
            return state?.context?.interaction?.likesEnabled == true &&
                    state.capabilities.canLike &&
                    !isLiking
        }

    val canRate: Boolean
        get() {
            return state?.context?.interaction?.ratingsEnabled == true &&
                    state.capabilities.canRate &&
                    !isRating
        }

    // MARK: - Values

    val myLiked: Boolean
        get() = state?.summary?.myLiked ?: false

    val myRating: Double?
        get() = state?.summary?.myRating

    val likeCount: Double
        get() = state?.summary?.likeCount ?: 0.0

    val ratingCount: Double
        get() = state?.summary?.ratingCount ?: 0.0

    val ratingAvg: Double?
        get() = state?.summary?.ratingAvg

    val ratingScale: Double
        get() = state?.context?.interaction?.ratingScale ?: 5.0
}

// MARK: - ViewModel

class ContentInteractionViewModel(
    private val target: ContentInteractionTarget,
    private val repository: ContentInteractionRepository,
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(ContentInteractionUiState())

    val uiState: StateFlow<ContentInteractionUiState> =
        _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observeState()
    }

    // MARK: - Observe State

    private fun observeState() {

        observeJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
            )
        }

        observeJob = viewModelScope.launch {

            repository
                .observeState(target)
                .catch { error ->

                    error.printStackTrace()

                    println(
                        "INTERACTION_ERROR: ${error.javaClass.name}: ${error.message}"
                    )

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            state = null,
                            errorMessage =
                                "互动信息加载失败，请稍后重试。",
                        )
                    }
                }
                .collect { response ->

                    handleStateResponse(response)
                }
        }
    }

    private fun handleStateResponse(
        response: ContentInteractionStateResponse,
    ) {

        if (!response.ok || response.state == null) {

            _uiState.update {
                it.copy(
                    isLoading = false,
                    state = null,
                    errorMessage = message(response.code),
                )
            }

            return
        }

        _uiState.update {
            it.copy(
                isLoading = false,
                state = response.state,
                errorMessage = null,
            )
        }
    }

    // MARK: - Like

    /**
     * 切换当前用户的内容点赞状态。
     *
     * 点赞数量及状态由实时订阅更新，
     * 不在本地进行乐观更新。
     */
    fun toggleLike() {

        if (!_uiState.value.canLike) {
            return
        }

        // 立即锁定，防止连续点击
        _uiState.update {
            it.copy(
                isLiking = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {

            try {

                val response =
                    repository.toggleLike(target)

                handleLikeResponse(response)

            } catch (error: CancellationException) {

                throw error

            } catch (error: Exception) {

                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        errorMessage = "点赞失败，请稍后重试。",
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(isLiking = false)
                }
            }
        }
    }

    private fun handleLikeResponse(
        response: ContentInteractionLikeResponse,
    ) {

        if (!response.ok) {

            _uiState.update {
                it.copy(
                    errorMessage = message(response.code),
                )
            }
        }

        // 不直接修改 myLiked 和 likeCount。
        // 等待 Interaction State Subscription 更新。
    }

    // MARK: - Rating

    /**
     * 提交用户选择的评分。
     *
     * 评分范围以当前有效 Publish 配置为准。
     */
    fun setRating(
        value: Double,
    ) {

        val current = _uiState.value

        if (!current.canRate ||
            !value.isFinite() ||
            value < 1 ||
            value > current.ratingScale
        ) {
            return
        }

        // 立即锁定，防止重复提交
        _uiState.update {
            it.copy(
                isRating = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {

            try {

                val response =
                    repository.setRating(
                        target = target,
                        ratingValue = value,
                    )

                handleRatingResponse(response)

            } catch (error: CancellationException) {

                throw error

            } catch (error: Exception) {

                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        errorMessage = "评分提交失败，请稍后重试。",
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(isRating = false)
                }
            }
        }
    }

    private fun handleRatingResponse(
        response: ContentInteractionRatingResponse,
    ) {

        if (!response.ok) {

            _uiState.update {
                it.copy(
                    errorMessage = message(response.code),
                )
            }
        }

        // 评分结果同样由实时订阅更新。
    }

    // MARK: - Retry

    fun retry() {

        val current = _uiState.value

        if (current.isLiking || current.isRating) {
            return
        }

        observeState()
    }

    // MARK: - Error

    fun clearError() {

        _uiState.update {
            it.copy(errorMessage = null)
        }
    }

    private fun message(
        code: String?,
    ): String {

        return when (code) {

            "UNAUTHORIZED" ->
                "请先登录。"

            "TARGET_NOT_FOUND",
            "TARGET_NOT_AVAILABLE" ->
                "内容不存在或已下架。"

            "PUBLISH_NOT_FOUND",
            "PUBLISH_NOT_AVAILABLE",
            "PUBLISH_TARGET_MISMATCH" ->
                "该内容的发布状态已发生变化。"

            "AMBIGUOUS_PUBLISH" ->
                "无法确定当前内容的发布来源。"

            "TOPIC_NOT_AVAILABLE",
            "TOPIC_TARGET_MISMATCH" ->
                "专题或专题内容暂不可访问。"

            "SPACE_NOT_AVAILABLE" ->
                "该空间暂不可访问。"

            "NO_CONTENT_ACCESS" ->
                "暂无该内容的访问权限。"

            "LIKE_DISABLED" ->
                "该内容暂未开启点赞。"

            "RATING_DISABLED" ->
                "该内容暂未开启评分。"

            "INVALID_RATING_VALUE" ->
                "请选择有效评分。"

            else ->
                "操作失败，请稍后重试。"
        }
    }
}

// MARK: - Factory

class ContentInteractionViewModelFactory(
    private val target: ContentInteractionTarget,
    private val repository: ContentInteractionRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {

        if (
            modelClass.isAssignableFrom(
                ContentInteractionViewModel::class.java,
            )
        ) {

            return ContentInteractionViewModel(
                target = target,
                repository = repository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}",
        )
    }
}