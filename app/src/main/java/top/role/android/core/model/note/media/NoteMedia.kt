// 和 Remote 保持一致，不相互依赖

package top.role.android.core.model.note.media

import kotlinx.serialization.Serializable

@Serializable
data class NoteMedia(
    val type: String = "image",
    val imageId: String,
    val order: Double,
)