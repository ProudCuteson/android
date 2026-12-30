package top.role.android.feature.follow

import top.role.android.core.convex.ConvexMobileClient

class FollowRepository(
    private val convexClient: ConvexMobileClient,
) {

    companion object {
        private const val SET_FOLLOW_PATH =
            "mobile/native/follow/index:setFollow"
    }

    suspend fun setFollow(
        targetType: MobileFollowTargetType,
        targetId: String,
        followed: Boolean,
    ): MobileSetFollowResponse {

        return convexClient.mutation(
            name = SET_FOLLOW_PATH,
            args = mapOf(
                "targetType" to targetType.name,
                "targetId" to targetId,
                "followed" to followed,
            ),
        )
    }
}