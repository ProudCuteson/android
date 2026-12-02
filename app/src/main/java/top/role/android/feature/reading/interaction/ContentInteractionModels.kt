package top.role.android.feature.reading.interaction

import kotlinx.serialization.Serializable

// MARK: - Target

@Serializable
enum class ContentInteractionTargetType {
    doc,
    slide
}

data class ContentInteractionTarget(
    val targetType: ContentInteractionTargetType,
    val targetId: String,
    val spaceId: String? = null,
    val topicId: String? = null,
)

// MARK: - Publish Source

@Serializable
enum class ContentInteractionPublishSource {
    direct,
    topic,
}

// MARK: - Configuration

@Serializable
data class ContentInteractionConfig(
    val likesEnabled: Boolean,
    val ratingsEnabled: Boolean,
    val commentsEnabled: Boolean,

    val showLikes: Boolean,
    val showRatings: Boolean,
    val showComments: Boolean,

    val ratingScale: Double,
    val commentChannel: String,
)

// MARK: - Viewer

@Serializable
data class ContentInteractionViewer(
    val userId: String?,

    val isSignedIn: Boolean,
    val isManager: Boolean,
    val isMember: Boolean,
    val isOwner: Boolean,
)

// MARK: - Access

@Serializable
data class ContentInteractionAccess(
    val canAccess: Boolean,
    val reason: String,
)

// MARK: - Reward Config

@Serializable
data class ContentInteractionRewardConfig(
    val enabled: Boolean,
)

// MARK: - Context

@Serializable
data class ContentInteractionContext(
    val targetType: ContentInteractionTargetType,
    val targetId: String,

    val ownerId: String,
    val title: String,

    val publishId: String,
    val publishSource: ContentInteractionPublishSource,

    val spaceId: String,
    val topicId: String? = null,

    val accessLevel: String,

    val interaction: ContentInteractionConfig,
    val reward: ContentInteractionRewardConfig,

    val viewer: ContentInteractionViewer,
    val access: ContentInteractionAccess,
)

// MARK: - Summary

@Serializable
data class ContentInteractionSummary(
    val targetType: ContentInteractionTargetType,
    val targetId: String,

    val likeCount: Double,
    val myLiked: Boolean,

    val ratingCount: Double,
    val ratingAvg: Double?,
    val myRating: Double?,

    val commentCount: Double,
)

@Serializable
data class ContentRewardSummary(
    val rewardCount: Double,
    val rewardAmountC: Double,
)

// MARK: - Capabilities

@Serializable
data class ContentInteractionCapabilities(
    val canLike: Boolean,
    val canRate: Boolean,
    val canComment: Boolean,
    val canReward: Boolean,
)

// MARK: - State

@Serializable
data class ContentInteractionState(
    val context: ContentInteractionContext,

    val summary: ContentInteractionSummary,
    val rewardSummary: ContentRewardSummary,

    val capabilities: ContentInteractionCapabilities,
)

// MARK: - Responses

@Serializable
data class ContentInteractionStateResponse(
    val ok: Boolean,

    val state: ContentInteractionState? = null,

    val code: String? = null,
    val reason: String? = null,
)

@Serializable
data class ContentInteractionLikeResponse(
    val ok: Boolean,

    val liked: Boolean? = null,

    val code: String? = null,
    val reason: String? = null,
)

@Serializable
data class ContentInteractionRatingResponse(
    val ok: Boolean,

    val ratingValue: Double? = null,

    val code: String? = null,
    val reason: String? = null,
)