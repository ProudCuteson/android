package top.role.android.feature.account.profile

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.role.android.core.data.image.ImageRepository
import top.role.android.core.model.account.MobileAccountProfile
import top.role.android.core.model.image.MobileImageScene
import top.role.android.feature.account.AccountRepository

class ProfileEditViewModel(
    private val repository: AccountRepository,
    private val imageRepository: ImageRepository,
    private val initialProfile: MobileAccountProfile,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileEditUiState(
            displayName = initialProfile.name,
            avatarUrl = initialProfile.avatarUrl,
        )
    )

    val uiState: StateFlow<ProfileEditUiState> =
        _uiState.asStateFlow()

    private var preparedAvatarUrl: String? = null

    // Display Name

    fun updateDisplayName(value: String) {
        if (_uiState.value.saving || _uiState.value.saved) return

        _uiState.update {
            it.copy(
                displayName = value,
                hasChanges = hasChanges(
                    displayName = value,
                    avatarUri = it.selectedAvatarUri,
                ),
                errorMessage = null,
            )
        }
    }

    // Avatar

    fun selectAvatar(uri: Uri) {
        if (_uiState.value.saving || _uiState.value.saved) return

        preparedAvatarUrl = null

        _uiState.update {
            it.copy(
                selectedAvatarUri = uri,
                hasChanges = true,
                errorMessage = null,
            )
        }
    }

    fun resetAvatarSelection() {
        if (_uiState.value.saving || _uiState.value.saved) return

        preparedAvatarUrl = null

        _uiState.update {
            it.copy(
                selectedAvatarUri = null,
                hasChanges = hasChanges(
                    displayName = it.displayName,
                    avatarUri = null,
                ),
                errorMessage = null,
            )
        }
    }

    // Save

    fun save() {
        val state = _uiState.value

        if (!state.canSave) return

        _uiState.update {
            it.copy(
                saving = true,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val displayName = state.displayName.trim()

                val nameChanged =
                    displayName != initialProfile.name.trim()

                val avatarUrl = state.selectedAvatarUri?.let { uri ->
                    prepareAvatar(uri)
                }

                val result = repository.updateProfile(
                    displayName = displayName.takeIf { nameChanged },
                    avatarUrl = avatarUrl,
                )

                if (!result.ok) {
                    _uiState.update {
                        it.copy(
                            saving = false,
                            errorMessage = resolveErrorMessage(result.code),
                        )
                    }

                    return@launch
                }

                _uiState.update {
                    it.copy(
                        displayName = displayName,
                        avatarUrl = avatarUrl ?: it.avatarUrl,
                        selectedAvatarUri = null,
                        hasChanges = false,
                        saving = false,
                        saved = true,
                        errorMessage = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(
                    "ProfileEdit",
                    "Failed to update profile",
                    error,
                )

                _uiState.update {
                    it.copy(
                        saving = false,
                        errorMessage = "资料保存失败，请稍后重试。",
                    )
                }
            }
        }
    }

    // Helpers

    private suspend fun prepareAvatar(uri: Uri): String {
        preparedAvatarUrl?.let { return it }

        val asset = imageRepository.uploadPrivateImage(
            sourceUri = uri,
            scene = MobileImageScene.Avatar,
        )

        val avatar = repository.prepareAvatar(
            imageId = asset.id,
        )

        return avatar.publicUrl.also {
            preparedAvatarUrl = it
        }
    }

    private fun hasChanges(
        displayName: String,
        avatarUri: Uri?,
    ): Boolean {
        return displayName.trim() != initialProfile.name.trim() ||
                avatarUri != null
    }

    private fun resolveErrorMessage(code: String?): String {
        return when (code) {
            "DISPLAY_NAME_REQUIRED" -> "请输入名字。"
            "AVATAR_URL_REQUIRED" -> "头像地址无效，请重新选择。"
            "PROFILE_NOT_FOUND" -> "个人资料不存在或已不可用。"
            else -> "资料保存失败，请稍后重试。"
        }
    }

    // Factory

    companion object {

        fun factory(
            repository: AccountRepository,
            imageRepository: ImageRepository,
            initialProfile: MobileAccountProfile,
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    modelClass: Class<T>,
                ): T {
                    return ProfileEditViewModel(
                        repository = repository,
                        imageRepository = imageRepository,
                        initialProfile = initialProfile,
                    ) as T
                }
            }
        }
    }
}