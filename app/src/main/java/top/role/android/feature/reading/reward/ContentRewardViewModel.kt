package top.role.android.feature.reading.reward

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import top.role.android.feature.reading.interaction.ContentInteractionTarget

// MARK: - UI State

data class ContentRewardUiState(

    val panel: ContentRewardPanel? = null,

    val isLoading: Boolean = false,
    val isSending: Boolean = false,

    val selectedPresetKey: String? = null,

    val actionResult: ContentRewardActionResult? = null,

    val errorMessage: String? = null,
) {

    val canReward: Boolean
        get() {
            val current = panel ?: return false

            return current.enabled &&
                    current.canReward &&
                    !current.isOwner &&
                    current.presets.isNotEmpty() &&
                    !isSending
        }

    val selectedPreset: ContentRewardPreset?
        get() {
            return panel?.presets?.firstOrNull {
                it.key == selectedPresetKey
            }
        }

    val hasSufficientCredits: Boolean
        get() {
            val preset = selectedPreset ?: return false
            val current = panel ?: return false

            return current.spendableCredits >= preset.amountC
        }
}

// MARK: - ViewModel

class ContentRewardViewModel(
    private val target: ContentInteractionTarget,
    private val repository: ContentRewardRepository,
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(ContentRewardUiState())

    val uiState: StateFlow<ContentRewardUiState> =
        _uiState.asStateFlow()

    private var panelJob: Job? = null

    private var currentPublishId: String? = null

    // MARK: - Observe Panel

    fun observePanel(
        publishId: String,
    ) {

        if (publishId.isBlank()) {
            return
        }

        if (currentPublishId == publishId &&
            panelJob?.isActive == true
        ) {
            return
        }

        currentPublishId = publishId

        panelJob?.cancel()

        _uiState.update {
            it.copy(
                panel = null,
                isLoading = true,
                selectedPresetKey = null,
                actionResult = null,
                errorMessage = null,
            )
        }

        panelJob = viewModelScope.launch {

            try {

                repository
                    .observeRewardPanel(
                        target = target,
                        publishId = publishId,
                    )
                    .collect { result ->

                        result
                            .onSuccess { response ->

                                if (!response.ok ||
                                    response.panel == null
                                ) {
                                    _uiState.update {
                                        it.copy(
                                            panel = null,
                                            isLoading = false,
                                            selectedPresetKey = null,
                                            errorMessage = response.reason
                                                ?: response.code
                                                ?: "打赏信息暂不可用。",
                                        )
                                    }

                                    return@onSuccess
                                }

                                val panel = response.panel

                                _uiState.update { current ->

                                    current.copy(
                                        panel = panel,
                                        isLoading = false,
                                        selectedPresetKey =
                                            current.selectedPresetKey
                                                ?.takeIf { key ->
                                                    panel.presets.any {
                                                        it.key == key
                                                    }
                                                }
                                                ?: panel.presets
                                                    .minByOrNull {
                                                        it.sortOrder
                                                    }
                                                    ?.key,
                                        errorMessage = null,
                                    )
                                }
                            }
                            .onFailure { error ->

                                error.printStackTrace()

                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        errorMessage =
                                            "打赏信息加载失败。",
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
                        errorMessage = "打赏信息加载失败。",
                    )
                }
            }
        }
    }

    // MARK: - Select Preset

    fun selectPreset(
        presetKey: String,
    ) {

        val current = _uiState.value

        if (!current.canReward) {
            return
        }

        val exists = current.panel
            ?.presets
            ?.any { it.key == presetKey }
            ?: false

        if (!exists) {
            return
        }

        _uiState.update {
            it.copy(
                selectedPresetKey = presetKey,
                actionResult = null,
                errorMessage = null,
            )
        }
    }

    // MARK: - Send Reward

    /**
     * 仅在用户明确确认打赏后调用。
     */
    fun sendReward() {

        val current = _uiState.value
        val panel = current.panel ?: return
        val preset = current.selectedPreset ?: return

        if (!current.canReward) {
            return
        }

        if (!current.hasSufficientCredits) {

            _uiState.update {
                it.copy(
                    actionResult =
                        ContentRewardActionResult.INSUFFICIENT_CREDITS,
                    errorMessage = "可用积分不足。",
                )
            }

            return
        }

        val publishId = panel.publishId

        _uiState.update {
            it.copy(
                isSending = true,
                actionResult = null,
                errorMessage = null,
            )
        }

        viewModelScope.launch {

            try {

                val response = repository.sendReward(
                    target = target,
                    publishId = publishId,
                    presetKey = preset.key,
                )

                if (response.ok) {

                    _uiState.update {
                        it.copy(
                            isSending = false,
                            actionResult =
                                ContentRewardActionResult.SUCCESS,
                        )
                    }

                } else {

                    handleRewardFailure(
                        code = response.code,
                        reason = response.reason,
                    )
                }

            } catch (error: CancellationException) {

                throw error

            } catch (error: Exception) {

                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        isSending = false,
                        actionResult =
                            ContentRewardActionResult.FAILED,
                        errorMessage = "打赏失败，请稍后重试。",
                    )
                }
            }
        }
    }

    fun clearPanel() {
        currentPublishId = null

        panelJob?.cancel()
        panelJob = null

        _uiState.update {
            ContentRewardUiState()
        }
    }

    // MARK: - Failure

    private fun handleRewardFailure(
        code: String?,
        reason: String?,
    ) {

        val insufficient = code == "INSUFFICIENT_CREDITS"

        val unavailable = code in setOf(
            "PUBLISH_NOT_FOUND",
            "PUBLISH_NOT_AVAILABLE",
            "PUBLISH_TARGET_MISMATCH",
            "TARGET_NOT_FOUND",
            "TARGET_NOT_AVAILABLE",
            "REWARD_DISABLED",
            "CANNOT_REWARD_OWN_CONTENT",
        )

        _uiState.update {

            it.copy(
                isSending = false,

                actionResult = when {
                    insufficient ->
                        ContentRewardActionResult.INSUFFICIENT_CREDITS

                    unavailable ->
                        ContentRewardActionResult.UNAVAILABLE

                    else ->
                        ContentRewardActionResult.FAILED
                },

                errorMessage = when {
                    insufficient ->
                        "可用积分不足。"

                    unavailable ->
                        reason ?: "该内容暂时无法接受打赏。"

                    else ->
                        reason ?: code ?: "打赏失败，请稍后重试。"
                },
            )
        }
    }

    // MARK: - Reset

    fun clearActionResult() {

        _uiState.update {
            it.copy(
                actionResult = null,
                errorMessage = null,
            )
        }
    }

    override fun onCleared() {
        panelJob?.cancel()
        super.onCleared()
    }
}

// MARK: - Factory

class ContentRewardViewModelFactory(
    private val target: ContentInteractionTarget,
    private val repository: ContentRewardRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {

        if (
            modelClass.isAssignableFrom(
                ContentRewardViewModel::class.java,
            )
        ) {

            return ContentRewardViewModel(
                target = target,
                repository = repository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}",
        )
    }
}