package top.role.android.feature.space.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update

import top.role.android.core.model.market.MobileMarketCard
import top.role.android.core.model.space.MobileSpaceDetailResponse
import top.role.android.core.model.space.MobileSpacePublishedItem
import top.role.android.core.model.space.SpaceContentType
import top.role.android.feature.follow.FollowRepository
import top.role.android.feature.follow.MobileFollowTargetType

// Space Detail State

data class SpaceDetailUiState(
    val detail: MobileSpaceDetailResponse? = null,

    val isLoading: Boolean = true,
    val errorMessage: String? = null,

    val isFollowPending: Boolean = false,
    val followError: String? = null,
)

// 分页列表状态

data class SpacePageUiState<T>(
    val items: List<T> = emptyList(),

    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,

    val isDone: Boolean = false,
    val continueCursor: String? = null,

    val errorMessage: String? = null,
)

// ViewModel 内部使用的分页结果

private data class SpacePageResult<T>(
    val items: List<T>,
    val isDone: Boolean,
    val continueCursor: String,
)

class SpaceDetailViewModel(
    private val spaceId: String,
    private val repository: SpaceDetailRepository,
    private val followRepository: FollowRepository,
) : ViewModel() {

    // Space Detail

    private val _detailState =
        MutableStateFlow(SpaceDetailUiState())

    val detailState =
        _detailState.asStateFlow()

    // Published Contents
    // Published Contents

    private val contentsStates =
        SpaceContentType.entries.associateWith {
            MutableStateFlow(
                SpacePageUiState<MobileSpacePublishedItem>()
            )
        }

    val eventState =
        contentsStates
            .getValue(SpaceContentType.Event)
            .asStateFlow()

    val topicState =
        contentsStates
            .getValue(SpaceContentType.Topic)
            .asStateFlow()

    val slideState =
        contentsStates
            .getValue(SpaceContentType.Slide)
            .asStateFlow()

    val docState =
        contentsStates
            .getValue(SpaceContentType.Doc)
            .asStateFlow()

    // Market Listings

    private val _marketState =
        MutableStateFlow(
            SpacePageUiState<MobileMarketCard>()
        )

    val marketState =
        _marketState.asStateFlow()

    private var detailJob: Job? = null
    private val contentsJobs =
        mutableMapOf<SpaceContentType, Job?>()
    private var marketJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        observeDetail()

        SpaceContentType.entries.forEach { type ->
            refreshContents(type)
        }

        refreshMarket()
    }

    fun retryDetail() {
        observeDetail()
    }

    // Space Detail subscription

    private fun observeDetail() {
        detailJob?.cancel()

        _detailState.update {
            it.copy(
                detail = null,
                isLoading = true,
                errorMessage = null,
            )
        }

        detailJob = viewModelScope.launch {
            try {
                repository
                    .observeDetail(spaceId)
                    .collect { result ->

                        ensureActive()

                        val response = result.getOrThrow()

                        _detailState.update {
                            it.copy(
                                detail = response,
                                isLoading = false,

                                errorMessage =
                                    if (response.ok) null
                                    else response.code
                                        ?: "加载空间失败",
                            )
                        }
                    }

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                _detailState.update {
                    it.copy(
                        detail = null,
                        isLoading = false,
                        errorMessage =
                            error.message ?: "加载空间失败",
                    )
                }
            }
        }
    }

    // Contents pagination

    fun refreshContents(
        type: SpaceContentType,
    ) {
        contentsJobs[type]?.cancel()

        contentsJobs[type] = loadContents(
            type = type,
            initial = true,
        )
    }

    fun loadMoreContents(
        type: SpaceContentType,
    ) {
        if (contentsJobs[type]?.isActive == true) {
            return
        }

        contentsJobs[type] = loadContents(
            type = type,
            initial = false,
        )
    }

    private fun loadContents(
        type: SpaceContentType,
        initial: Boolean,
    ): Job? {
        return loadPage(
            state = contentsStates.getValue(type),
            initial = initial,

            key = { it.publishId },

            fetch = { cursor ->
                repository
                    .loadContentsPage(
                        spaceId = spaceId,
                        targetContent = type,
                        cursor = cursor,
                    )
                    .map { result ->
                        SpacePageResult(
                            items = result.page,
                            isDone = result.isDone,
                            continueCursor = result.continueCursor,
                        )
                    }
            },
        )
    }

    // Market pagination

    fun refreshMarket() {
        marketJob?.cancel()

        marketJob = loadMarket(
            initial = true,
        )
    }

    fun loadMoreMarket() {
        if (marketJob?.isActive == true) return

        marketJob = loadMarket(
            initial = false,
        )
    }

    private fun loadMarket(
        initial: Boolean,
    ): Job? {
        return loadPage(
            state = _marketState,
            initial = initial,

            key = { it.id },

            fetch = { cursor ->
                repository
                    .loadMarketPage(
                        spaceId = spaceId,
                        cursor = cursor,
                    )
                    .map { result ->
                        SpacePageResult(
                            items = result.page,
                            isDone = result.isDone,
                            continueCursor = result.continueCursor,
                        )
                    }
            },
        )
    }

    // 公共分页逻辑

    private fun <T> loadPage(
        state: MutableStateFlow<SpacePageUiState<T>>,
        initial: Boolean,
        key: (T) -> String,
        fetch: suspend (String?) -> Result<SpacePageResult<T>>,
    ): Job? {

        val current = state.value

        val cursor = if (initial) {
            null
        } else {
            if (
                current.isLoading ||
                current.isLoadingMore ||
                current.isDone
            ) {
                return null
            }

            current.continueCursor ?: return null
        }

        state.value = if (initial) {
            SpacePageUiState(
                isLoading = true,
            )
        } else {
            current.copy(
                isLoadingMore = true,
                errorMessage = null,
            )
        }

        return viewModelScope.launch {
            try {
                val result = fetch(cursor).getOrThrow()

                ensureActive()

                val items = if (initial) {
                    mergeById(
                        current = emptyList(),
                        incoming = result.items,
                        key = key,
                    )
                } else {
                    mergeById(
                        current = state.value.items,
                        incoming = result.items,
                        key = key,
                    )
                }

                state.value =
                    SpacePageUiState(
                        items = items,

                        isLoading = false,
                        isLoadingMore = false,

                        isDone = result.isDone,

                        continueCursor =
                            result.continueCursor.takeIf {
                                !result.isDone
                            },

                        errorMessage = null,
                    )

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                state.value =
                    state.value.copy(
                        isLoading = false,
                        isLoadingMore = false,

                        errorMessage =
                            error.message ?: "加载失败",
                    )
            }
        }
    }

    private fun <T> mergeById(
        current: List<T>,
        incoming: List<T>,
        key: (T) -> String,
    ): List<T> {
        val result = LinkedHashMap<String, T>()

        current.forEach {
            result[key(it)] = it
        }

        incoming.forEach {
            result[key(it)] = it
        }

        return result.values.toList()
    }

    fun toggleFollow() {
        val current = _detailState.value

        val space = current.detail?.space
            ?: return

        if (current.isFollowPending) {
            return
        }

        val followed = !space.following

        _detailState.update {
            it.copy(
                isFollowPending = true,
                followError = null,
            )
        }

        viewModelScope.launch {
            try {
                val response = followRepository.setFollow(
                    targetType = MobileFollowTargetType.space,
                    targetId = space.spaceId,
                    followed = followed,
                )

                if (response.ok && response.followed != null) {

                    _detailState.update { state ->
                        state.copy(
                            detail = state.detail?.let { detail ->
                                detail.copy(
                                    space = detail.space?.copy(
                                        following = response.followed,
                                    ),
                                )
                            },
                        )
                    }

                } else {

                    _detailState.update {
                        it.copy(
                            followError = "关注操作失败，请稍后重试。",
                        )
                    }
                }

            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _detailState.update {
                    it.copy(
                        followError = "关注操作失败，请稍后重试。",
                    )
                }
            } finally {
                _detailState.update {
                    it.copy(
                        isFollowPending = false,
                    )
                }
            }
        }
    }

}

class SpaceDetailViewModelFactory(
    private val spaceId: String,
    private val repository: SpaceDetailRepository,
    private val followRepository: FollowRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {
        if (
            modelClass.isAssignableFrom(
                SpaceDetailViewModel::class.java
            )
        ) {
            return SpaceDetailViewModel(
                spaceId = spaceId,
                repository = repository,
                followRepository = followRepository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}