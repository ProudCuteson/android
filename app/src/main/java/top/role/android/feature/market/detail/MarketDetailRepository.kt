package top.role.android.feature.market.detail

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

import top.role.android.core.convex.ConvexMobileClient
import top.role.android.core.model.market.CreateMarketPurchaseRequest
import top.role.android.core.model.market.CreateMarketOrderResponse
import top.role.android.core.model.market.MarketAppPaymentResponse
import top.role.android.core.model.market.MobileMarketDetailResponse
import top.role.android.core.model.market.MobileMarketPurchaseStatusResponse
import top.role.android.core.network.AppHttpClient
import top.role.android.feature.market.payment.MarketPaymentRepository

class MarketDetailRepository(
    private val convexClient: ConvexMobileClient,
    private val appHttpClient: AppHttpClient,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val paymentRepository = MarketPaymentRepository(
        convexClient = convexClient,
        appHttpClient = appHttpClient,
    )

    /*
     * Market Detail
     */

    fun observeDetail(
        listingId: String,
    ): Flow<Result<MobileMarketDetailResponse>> {
        return convexClient.subscribe(
            name = "mobile/native/market/index:getMobileMarketListingDetail",
            args = mapOf(
                "listingId" to listingId,
            ),
        )
    }

    /*
     * Create Market Order
     */

    suspend fun createOrder(
        request: CreateMarketPurchaseRequest,
    ): Result<CreateMarketOrderResponse> {
        return runCatching {
            val args = buildMap<String, Any?> {
                put("listingId", request.listingId)

                request.quantity?.let {
                    put("quantity", it)
                }

                request.buyerNote?.let {
                    put("buyerNote", it)
                }

                request.shippingInfo?.let { shipping ->
                    put(
                        "shippingInfo",
                        buildMap<String, Any?> {
                            put("receiverName", shipping.receiverName)
                            put("receiverPhone", shipping.receiverPhone)
                            put("regionText", shipping.regionText)
                            put("addressLine1", shipping.addressLine1)

                            shipping.postalCode?.let {
                                put("postalCode", it)
                            }
                        },
                    )
                }
            }

            convexClient.mutation<CreateMarketOrderResponse>(
                name = "mobile/native/purchase/market:createAppMarketOrder",
                args = args,
            )
        }
    }

    /*
     * Initialize App Payment
     */

    suspend fun beginAppPayment(
        orderId: String,
        outTradeNo: String,
    ): Result<MarketAppPaymentResponse> {
        return paymentRepository.beginAppPayment(
            orderId = orderId,
            outTradeNo = outTradeNo,
        )
    }

    /*
     * Purchase Status
     */

    suspend fun getPurchaseStatus(
        outTradeNo: String,
    ): Result<MobileMarketPurchaseStatusResponse> {
        return runCatching {
            convexClient
                .subscribe<MobileMarketPurchaseStatusResponse>(
                    name = "mobile/native/purchase/market:getAppMarketOrderStatus",
                    args = mapOf(
                        "outTradeNo" to outTradeNo,
                    ),
                )
                .first()
                .getOrThrow()
        }
    }
}