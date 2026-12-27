package top.role.android.core.model.space

import kotlinx.serialization.Serializable
import top.role.android.core.model.market.MobileMarketCard

@Serializable
data class MobileSpaceMarketPage(
    val page: List<MobileMarketCard> = emptyList(),

    val isDone: Boolean,
    val continueCursor: String,
)