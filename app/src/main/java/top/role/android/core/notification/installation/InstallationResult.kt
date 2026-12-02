package top.role.android.core.notification.installation

import kotlinx.serialization.Serializable

@Serializable
data class InstallationResult(

    val ok: Boolean,

    val created: Boolean? = null,
)