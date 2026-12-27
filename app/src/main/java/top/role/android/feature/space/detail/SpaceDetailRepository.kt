package top.role.android.feature.space.detail

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

import top.role.android.core.convex.ConvexMobileClient
import top.role.android.core.model.space.SpaceContentType
import top.role.android.core.model.space.MobileSpaceDetailResponse
import top.role.android.core.model.space.MobileSpaceContentsPage
import top.role.android.core.model.space.MobileSpaceMarketPage

class SpaceDetailRepository (
    private val convexClient: ConvexMobileClient,
) {

    // Space Detail

    fun observeDetail(
        spaceId: String,
    ): Flow<Result<MobileSpaceDetailResponse>> {
        return convexClient.subscribe(
            name = "mobile/native/space/detail:getSpaceDetail",
            args = mapOf(
                "spaceId" to spaceId,
            ),
        )
    }

    // Published Contents

    suspend fun loadContentsPage(
        spaceId: String,
        targetContent: SpaceContentType,
        cursor: String? = null,
        pageSize: Int = 6,
    ): Result<MobileSpaceContentsPage> {
        return convexClient
            .subscribe<MobileSpaceContentsPage>(
                name = "mobile/native/space/detail:listSpaceContents",
                args = mapOf(
                    "spaceId" to spaceId,
                    "targetContent" to targetContent.value,

                    "paginationOpts" to mapOf(
                        "numItems" to pageSize.toDouble(),
                        "cursor" to cursor,
                    ),
                ),
            )
            .first()
    }

    // Market Listings

    suspend fun loadMarketPage(
        spaceId: String,
        cursor: String? = null,
        pageSize: Int = 12,
    ): Result<MobileSpaceMarketPage> {
        return convexClient
            .subscribe<MobileSpaceMarketPage>(
                name = "mobile/native/space/detail:listSpaceMarketListings",
                args = mapOf(
                    "spaceId" to spaceId,

                    "paginationOpts" to mapOf(
                        "numItems" to pageSize.toDouble(),
                        "cursor" to cursor,
                    ),
                ),
            )
            .first()
    }
}