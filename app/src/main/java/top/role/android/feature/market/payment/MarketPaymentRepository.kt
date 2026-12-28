package top.role.android.feature.market.payment

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

import top.role.android.core.convex.ConvexMobileClient
import top.role.android.core.model.market.CancelMarketOrderRequest
import top.role.android.core.model.market.CancelMarketOrderResponse
import top.role.android.core.model.market.MarketAppPaymentRequest
import top.role.android.core.model.market.MarketAppPaymentResponse
import top.role.android.core.network.AppHttpClient

class MarketPaymentRepository(
    private val convexClient: ConvexMobileClient,
    private val appHttpClient: AppHttpClient,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    /*
     * Initialize App Payment
     */

    suspend fun beginAppPayment(
        orderId: String,
        outTradeNo: String,
    ): Result<MarketAppPaymentResponse> {
        return try {

            val request = MarketAppPaymentRequest(
                orderId = orderId,
                outTradeNo = outTradeNo,
            )

            val response = appHttpClient.postJson(
                path = "/api/pay/wechat/app/market/pay-order",
                jsonBody = json.encodeToString(request),
            )

            Result.success(
                json.decodeFromString<MarketAppPaymentResponse>(
                    response.body
                )
            )

        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    /*
     * Cancel Market Order
     */

    suspend fun cancelOrder(
        orderId: String,
    ): Result<CancelMarketOrderResponse> {
        return try {

            // 1. 优先通过 Convex 直接取消

            val direct = convexClient
                .mutation<CancelMarketOrderResponse>(
                    name = "mobile/native/purchase/market:cancelAppUnstartedMarketOrder",
                    args = mapOf(
                        "orderId" to orderId,
                    ),
                )

            if (
                direct.ok ||
                direct.code != "WECHAT_CLOSE_REQUIRED"
            ) {
                return Result.success(direct)
            }

            // 2. 确实需要微信关单时才请求 Next.js

            val request = CancelMarketOrderRequest(
                orderId = orderId,
            )

            val response = appHttpClient.postJson(
                path = "/api/pay/wechat/app/market/cancel-order",
                jsonBody = json.encodeToString(request),
            )

            Result.success(
                json.decodeFromString<CancelMarketOrderResponse>(
                    response.body
                )
            )

        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
}