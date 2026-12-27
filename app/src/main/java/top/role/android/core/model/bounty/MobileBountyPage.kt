package top.role.android.core.model.bounty

import kotlinx.serialization.Serializable

@Serializable
data class MobileBountyPage(
    val page:
    List<MobileBountyCard> =
        emptyList(),

    val isDone:
    Boolean = true,

    val continueCursor:
    String = "",
)