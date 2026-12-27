package top.role.android.core.model.market

import kotlinx.serialization.Serializable

@Serializable
data class MobileMarketPage(
    val page:
    List<MobileMarketCard> =
        emptyList(),

    val isDone:
    Boolean = true,

    val continueCursor:
    String = "",
)