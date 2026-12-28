package top.role.android.feature.market.order.detail

import top.role.android.core.model.market.MobileMarketOrderDetail

data class MarketOrderDetailUiState(
    val isLoading: Boolean = true,
    val order: MobileMarketOrderDetail? = null,
    val errorMessage: String? = null,

    val paying: Boolean = false,
    val confirming: Boolean = false,
    val cancelling: Boolean = false,

    val actionError: String? = null,
    val actionMessage: String? = null,
) {
    val actionInProgress: Boolean
        get() = paying || confirming || cancelling

    val canContinuePayment: Boolean
        get() = order?.let {
            it.status == "pending" &&
                    it.paymentChannel == "app" &&
                    !it.outTradeNo.isNullOrBlank()
        } == true

    val canCancel: Boolean
        get() = order?.status == "pending"
}