package top.role.android.feature.reading.reward

import kotlinx.coroutines.flow.Flow
import top.role.android.core.convex.ConvexMobileClient
import top.role.android.feature.reading.interaction.ContentInteractionTarget

class ContentRewardRepository(
    private val convex: ConvexMobileClient,
) {

    companion object {
        private const val REWARD_PANEL_PATH =
            "mobile/native/content/interaction:getRewardPanel"

        private const val SEND_REWARD_PATH =
            "mobile/native/content/interaction:sendReward"
    }

    // MARK: - Observe Panel

    fun observeRewardPanel(
        target: ContentInteractionTarget,
        publishId: String,
    ): Flow<Result<ContentRewardPanelResponse>> {

        return convex.subscribe(
            name = REWARD_PANEL_PATH,
            args = mapOf(
                "targetType" to target.targetType.name,
                "targetId" to target.targetId,
                "publishId" to publishId,
            ),
        )
    }

    // MARK: - Send Reward

    suspend fun sendReward(
        target: ContentInteractionTarget,
        publishId: String,
        presetKey: String,
    ): ContentSendRewardResponse {

        return convex.mutation(
            name = SEND_REWARD_PATH,
            args = mapOf(
                "targetType" to target.targetType.name,
                "targetId" to target.targetId,
                "publishId" to publishId,
                "presetKey" to presetKey,
            ),
        )
    }
}