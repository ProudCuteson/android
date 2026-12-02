package top.role.android.feature.reading.block

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContentBlockUiState(
    val isBlocking: Boolean = false,
    val isBlocked: Boolean = false,
    val errorMessage: String? = null,
)

class ContentBlockViewModel(
    private val userId: String,
    private val sourceType: String?,
    private val sourceId: String?,
    private val repository: ContentBlockRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ContentBlockUiState(),
    )

    val uiState: StateFlow<ContentBlockUiState> =
        _uiState.asStateFlow()

    // MARK: - Block

    fun blockUser() {
        val current = _uiState.value

        if (current.isBlocking || current.isBlocked) {
            return
        }

        _uiState.update {
            it.copy(
                isBlocking = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val response = repository.blockUser(
                    userId = userId,
                    sourceType = sourceType,
                    sourceId = sourceId,
                )

                _uiState.update {
                    if (response.ok && response.blocked != false) {
                        it.copy(
                            isBlocking = false,
                            isBlocked = true,
                            errorMessage = null,
                        )
                    } else {
                        it.copy(
                            isBlocking = false,
                            errorMessage = response.code
                                ?: "屏蔽操作失败，请稍后重试。",
                        )
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                error.printStackTrace()

                _uiState.update {
                    it.copy(
                        isBlocking = false,
                        errorMessage = "屏蔽失败：${error.localizedMessage ?: "请稍后重试"}",
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }
}

// MARK: - Factory

class ContentBlockViewModelFactory(
    private val userId: String,
    private val sourceType: String?,
    private val sourceId: String?,
    private val repository: ContentBlockRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
    ): T {
        if (
            modelClass.isAssignableFrom(
                ContentBlockViewModel::class.java,
            )
        ) {
            return ContentBlockViewModel(
                userId = userId,
                sourceType = sourceType,
                sourceId = sourceId,
                repository = repository,
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}",
        )
    }
}