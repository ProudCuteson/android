package top.role.android.feature.reading.interaction

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import top.role.android.core.convex.ConvexMobileClient

class ContentInteractionRepository(
    private val convex: ConvexMobileClient,
) {

    companion object {
        private const val STATE_PATH =
            "mobile/native/content/interaction:getInteractionState"

        private const val TOGGLE_LIKE_PATH =
            "mobile/native/content/interaction:toggleLike"

        private const val SET_RATING_PATH =
            "mobile/native/content/interaction:setRating"
    }

    // MARK: - Interaction State

    fun observeState(
        target: ContentInteractionTarget,
    ): Flow<ContentInteractionStateResponse> {

        return convex.subscribe<ContentInteractionStateResponse>(
            name = STATE_PATH,
            args = targetArgs(target),
        ).map { result ->
            result.getOrThrow()
        }
    }

    // MARK: - Like

    suspend fun toggleLike(
        target: ContentInteractionTarget,
    ): ContentInteractionLikeResponse {

        return convex.mutation(
            name = TOGGLE_LIKE_PATH,
            args = targetArgs(target),
        )
    }

    // MARK: - Rating

    suspend fun setRating(
        target: ContentInteractionTarget,
        ratingValue: Double,
    ): ContentInteractionRatingResponse {

        val args = targetArgs(target).toMutableMap()

        args["ratingValue"] = ratingValue

        return convex.mutation(
            name = SET_RATING_PATH,
            args = args,
        )
    }

    // MARK: - Arguments

    private fun targetArgs(
        target: ContentInteractionTarget,
    ): Map<String, Any?> {

        return buildMap {
            put("targetType", target.targetType.name)
            put("targetId", target.targetId)

            target.spaceId?.let {
                put("spaceId", it)
            }

            target.topicId?.let {
                put("topicId", it)
            }
        }
    }
}