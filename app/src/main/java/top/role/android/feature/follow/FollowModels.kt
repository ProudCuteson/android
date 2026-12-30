package top.role.android.feature.follow

import kotlinx.serialization.Serializable

@Serializable
enum class MobileFollowTargetType {
    space,
    collection,
}

@Serializable
data class MobileSetFollowResponse(
    val ok: Boolean,
    val followed: Boolean? = null,
    val followId: String? = null,
    val reused: Boolean? = null,
    val code: String? = null,
)