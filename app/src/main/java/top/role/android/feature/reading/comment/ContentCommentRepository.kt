package top.role.android.feature.reading.comment

import kotlinx.coroutines.flow.Flow

import top.role.android.core.convex.ConvexMobileClient
import top.role.android.feature.reading.interaction.ContentInteractionTarget

class ContentCommentRepository(
    private val convex: ConvexMobileClient,
) {

    companion object {
        private const val COMMENT_LIST_PATH =
            "mobile/native/content/comment:getCommentList"

        private const val ADD_COMMENT_PATH =
            "mobile/native/content/comment:addComment"

        private const val HIDE_COMMENT_PATH =
            "mobile/native/content/comment:hideComment"

        private const val TOGGLE_COMMENT_LIKE_PATH =
            "mobile/native/content/comment:toggleCommentLike"
    }

    // MARK: - Observe Comments

    fun observeComments(
        target: ContentInteractionTarget,
        limit: Int = 50,
    ): Flow<Result<ContentCommentListResponse>> {

        val args = buildMap<String, Any?> {
            put("targetType", target.targetType.name)
            put("targetId", target.targetId)
            put("limit", limit.toDouble())

            target.spaceId?.let {
                put("spaceId", it)
            }

            target.topicId?.let {
                put("topicId", it)
            }
        }

        return convex.subscribe(
            name = COMMENT_LIST_PATH,
            args = args,
        )
    }

    // MARK: - Add Comment

    suspend fun addComment(
        target: ContentInteractionTarget,
        content: String,
        quotedCommentId: String? = null,
    ): ContentAddCommentResponse {

        val args = buildMap<String, Any?> {
            put("targetType", target.targetType.name)
            put("targetId", target.targetId)
            put("content", content)

            target.spaceId?.let {
                put("spaceId", it)
            }

            target.topicId?.let {
                put("topicId", it)
            }

            quotedCommentId?.let {
                put("quotedCommentId", it)
            }
        }

        return convex.mutation(
            name = ADD_COMMENT_PATH,
            args = args,
        )
    }

    // MARK: - Hide Comment

    suspend fun hideComment(
        commentId: String,
    ): ContentHideCommentResponse {

        return convex.mutation(
            name = HIDE_COMMENT_PATH,
            args = mapOf(
                "commentId" to commentId,
            ),
        )
    }

    // MARK: - Toggle Comment Like

    suspend fun toggleCommentLike(
        target: ContentInteractionTarget,
        commentId: String,
    ): ContentCommentLikeResponse {

        val args = buildMap<String, Any?> {

            put("commentId", commentId)

            target.spaceId?.let {
                put("spaceId", it)
            }

            target.topicId?.let {
                put("topicId", it)
            }
        }

        return convex.mutation(
            name = TOGGLE_COMMENT_LIKE_PATH,
            args = args,
        )
    }
}