package top.role.android.feature.account

import kotlinx.coroutines.flow.Flow

import top.role.android.core.convex.ConvexMobileClient
import top.role.android.core.model.account.MobileAccountHome
import top.role.android.core.model.account.RemoteMobileAvatar
import top.role.android.core.model.account.RemoteMobileProfileUpdate


class AccountRepository(
    private val convexClient: ConvexMobileClient,
) {

    fun observeAccountHome(): Flow<Result<MobileAccountHome>> {
        return convexClient.subscribe(
            name = "mobile/native/account/get:getMobileAccountHome",
            args = emptyMap(),
        )
    }

    suspend fun prepareAvatar(
        imageId: String,
    ): RemoteMobileAvatar {
        require(imageId.isNotBlank()) {
            "IMAGE_ID_REQUIRED"
        }

        return convexClient.action<RemoteMobileAvatar>(
            name = "mobile/native/account/profile:prepareMobileAvatar",
            args = mapOf("imageId" to imageId),
        )
    }

    suspend fun updateProfile(
        displayName: String? = null,
        avatarUrl: String? = null,
    ): RemoteMobileProfileUpdate {
        val args = buildMap<String, Any?> {
            displayName?.let { put("displayName", it) }
            avatarUrl?.let { put("avatarUrl", it) }
        }

        return convexClient.mutation<RemoteMobileProfileUpdate>(
            name = "mobile/native/account/profile:updateMobileProfile",
            args = args,
        )
    }

}