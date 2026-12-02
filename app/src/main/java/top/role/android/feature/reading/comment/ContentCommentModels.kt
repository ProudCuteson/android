package top.role.android.feature.reading.comment

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// MARK: - Comment Kind

@Serializable
enum class ContentCommentKind {
    user,
    system,
}

// MARK: - Comment Channel

@Serializable
enum class ContentCommentChannel {
    external,
    internal,
}

// MARK: - Comment Item

@Serializable
data class ContentCommentItem(
    @SerialName("_id")
    val id: String,

    val targetType: String,
    val targetId: String,

    val kind: ContentCommentKind,

    val authorKind: ContentCommentKind,
    val authorId: String? = null,

    val authorName: String? = null,
    val authorAvatarUrl: String? = null,

    val content: String,
    val quotedCommentId: String? = null,

    val channel: ContentCommentChannel,
    val hidden: Boolean,

    val createdAt: Double,

    val likeCount: Double,
    val myLiked: Boolean,

    val canDelete: Boolean,
)

// MARK: - Quoted Comment

@Serializable
data class ContentQuotedComment(
    val id: String,
    val authorName: String? = null,
    val preview: String,
)

// MARK: - List Response

@Serializable
data class ContentCommentListResponse(
    val ok: Boolean,

    val channel: ContentCommentChannel? = null,
    val comments: List<ContentCommentItem>? = null,

    val code: String? = null,
    val reason: String? = null,
)

// MARK: - Add Response

@Serializable
data class ContentAddCommentResponse(
    val ok: Boolean,

    val commentId: String? = null,

    val code: String? = null,
    val reason: String? = null,
)

// MARK: - Hide Response

@Serializable
data class ContentHideCommentResponse(
    val ok: Boolean,

    val code: String? = null,
    val reason: String? = null,
)

// MARK: - Like Response

@Serializable
data class ContentCommentLikeResponse(
    val ok: Boolean,

    val liked: Boolean? = null,

    val code: String? = null,
    val reason: String? = null,
)