package top.role.android.core.notification.installation

import kotlinx.serialization.Serializable

@Serializable
data class InstallationIdentity(

    val installationId: String,

    val installationSecret: String,
)