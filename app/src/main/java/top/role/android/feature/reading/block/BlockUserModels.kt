package top.role.android.feature.reading.block

import kotlinx.serialization.Serializable

@Serializable
data class BlockUserResponse(
    val ok: Boolean,
    val blocked: Boolean? = null,
    val code: String? = null,
)

@Serializable
data class UnblockUserResponse(
    val ok: Boolean,
    val code: String? = null,
)