package top.role.android.feature.reading.block

import top.role.android.core.convex.ConvexMobileClient

class ContentBlockRepository(
    private val convex: ConvexMobileClient,
) {

    companion object {

        private const val BLOCK_USER_PATH =
            "mobile/native/account/block:blockUserMobile"

        private const val UNBLOCK_USER_PATH =
            "mobile/native/account/block:unblockUserMobile"
    }

    // MARK: - Block User

    suspend fun blockUser(
        userId: String,
        sourceType: String?,
        sourceId: String?,
    ): BlockUserResponse {

        val args = buildMap<String, Any?> {

            put("blockedUserId", userId)

            sourceType?.let {
                put("sourceType", it)
            }

            sourceId?.let {
                put("sourceId", it)
            }
        }

        return convex.mutation(
            name = BLOCK_USER_PATH,
            args = args,
        )
    }

    // MARK: - Unblock User

    suspend fun unblockUser(
        userId: String,
    ): UnblockUserResponse {

        return convex.mutation(
            name = UNBLOCK_USER_PATH,
            args = mapOf(
                "blockedUserId" to userId,
            ),
        )
    }
}