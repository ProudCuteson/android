package top.role.android.core.asset

import top.role.android.core.convex.ConvexMobileClient

class AssetRepository(
    private val convexClient: ConvexMobileClient,
) {

    suspend fun getPublicPdfDelivery(
        assetId: String,
    ): AssetDeliveryResult {

        require(assetId.isNotBlank()) {
            "ASSET_ID_REQUIRED"
        }

        val delivery = convexClient.action<AssetDeliveryResult>(
            name = "asset/public:getPublicPdfDelivery",
            args = mapOf(
                "assetId" to assetId,
                "disposition" to "inline",
            ),
        )

        require(delivery.assetId == assetId) {
            "ASSET_ID_MISMATCH"
        }

        require(delivery.url.isNotBlank()) {
            "ASSET_DELIVERY_URL_REQUIRED"
        }

        return delivery
    }
}