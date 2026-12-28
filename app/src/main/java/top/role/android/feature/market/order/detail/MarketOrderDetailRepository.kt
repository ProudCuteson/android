package top.role.android.feature.market.order.detail

import kotlinx.coroutines.flow.Flow

import top.role.android.core.convex.ConvexMobileClient
import top.role.android.core.model.market.CancelMarketOrderResponse
import top.role.android.core.model.market.MarketAppPaymentResponse
import top.role.android.core.model.market.MobileMarketOrderDetailResponse
import top.role.android.core.network.AppHttpClient
import top.role.android.feature.market.payment.MarketPaymentRepository

class MarketOrderDetailRepository(
    private val convexClient: ConvexMobileClient,
    appHttpClient: AppHttpClient,
) {

    private val paymentRepository = MarketPaymentRepository(
        convexClient = convexClient,
        appHttpClient = appHttpClient,
    )

    fun observeOrderDetail(
        orderId: String,
    ): Flow<Result<MobileMarketOrderDetailResponse>> {

        return convexClient.subscribe(
            name = "mobile/native/purchase/market:getMyMarketOrderDetail",
            args = mapOf(
                "orderId" to orderId,
            ),
        )
    }

    suspend fun beginAppPayment(
        orderId: String,
        outTradeNo: String,
    ): Result<MarketAppPaymentResponse> {

        return paymentRepository.beginAppPayment(
            orderId = orderId,
            outTradeNo = outTradeNo,
        )
    }

    suspend fun cancelOrder(
        orderId: String,
    ): Result<CancelMarketOrderResponse> {

        return paymentRepository.cancelOrder(
            orderId = orderId,
        )
    }
}