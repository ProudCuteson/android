package top.role.android.feature.reading.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


data class ContentReportUiState(
    val isSubmitting: Boolean = false,
    val isSubmitted: Boolean = false,
    val errorMessage: String? = null,
)

class ContentReportViewModel(
    private val targetType: MobileReportTargetType,
    private val targetId: String,
    private val repository: ContentReportRepository,
) : ViewModel() {

    constructor(
        docId: String,
        repository: ContentReportRepository,
    ) : this(
        targetType = MobileReportTargetType.doc,
        targetId = docId,
        repository = repository,
    )

    private val _uiState = MutableStateFlow(
        ContentReportUiState(),
    )

    val uiState: StateFlow<ContentReportUiState> =
        _uiState.asStateFlow()

    // MARK: - Submit

    fun submit(
        reason: MobileReportReason,
        description: String?,
    ) {
        val current = _uiState.value

        if (current.isSubmitting || current.isSubmitted) {
            return
        }

        val normalizedDescription = description
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        if ((normalizedDescription?.length ?: 0) > 1000) {
            _uiState.update {
                it.copy(errorMessage = "补充说明不能超过 1000 个字符。")
            }
            return
        }

        _uiState.update {
            it.copy(
                isSubmitting = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val response = repository.createReport(
                    targetType = targetType,
                    targetId = targetId,
                    reason = reason,
                    description = normalizedDescription,
                )

                _uiState.update {
                    if (response.ok) {
                        it.copy(
                            isSubmitting = false,
                            isSubmitted = true,
                            errorMessage = null,
                        )
                    } else {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = response.errorMessage,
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
                        errorMessage = "举报提交失败：${error.localizedMessage ?: "请稍后重试"}",
                    )
                }
            }
        }
    }

    fun reset() {
        if (_uiState.value.isSubmitting) {
            return
        }

        _uiState.value = ContentReportUiState()
    }

    fun clearError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }
}

// MARK: - Factory

class ContentReportViewModelFactory(
    private val targetType: MobileReportTargetType,
    private val targetId: String,
    private val repository: ContentReportRepository,
) : ViewModelProvider.Factory {

    constructor(
        docId: String,
        repository: ContentReportRepository,
    ) : this(
        targetType = MobileReportTargetType.doc,
        targetId = docId,
        repository = repository,
    )

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {
        if (
            modelClass.isAssignableFrom(
                ContentReportViewModel::class.java,
            )
        ) {
            return ContentReportViewModel(
                targetType = targetType,
                targetId = targetId,
                repository = repository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}",
        )
    }
}