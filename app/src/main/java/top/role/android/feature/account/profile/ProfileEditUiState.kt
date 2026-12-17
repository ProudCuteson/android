package top.role.android.feature.account.profile

import android.net.Uri

data class ProfileEditUiState(
    val displayName: String = "",
    val avatarUrl: String = "",
    val selectedAvatarUri: Uri? = null,

    val hasChanges: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val errorMessage: String? = null,
) {
    val canSave: Boolean
        get() = displayName.isNotBlank() &&
                hasChanges &&
                !saving &&
                !saved
}