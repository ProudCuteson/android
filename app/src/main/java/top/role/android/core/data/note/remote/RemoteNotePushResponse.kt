package top.role.android.core.data.note.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class RemoteNotePushOutcome {

    @SerialName("created")
    Created,

    @SerialName("updated")
    Updated,

    @SerialName("replayed")
    Replayed,

    @SerialName("identity_resolved")
    IdentityResolved,
}

@Serializable
data class RemoteNotePushResponse(
    val outcome: RemoteNotePushOutcome,
    val note: RemoteNote,
)