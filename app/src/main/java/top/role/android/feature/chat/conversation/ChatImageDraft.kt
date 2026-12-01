package top.role.android.feature.chat.conversation

import android.net.Uri

data class ChatImageDraft(
    val sourceUri: Uri,
    val uploadedImageId: String? = null,
    val uploading: Boolean = false,
    val sending: Boolean = false,
    val errorMessage: String? = null,
)