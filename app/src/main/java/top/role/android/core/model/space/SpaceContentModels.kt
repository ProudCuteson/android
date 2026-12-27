package top.role.android.core.model.space

import kotlinx.serialization.Serializable

enum class SpaceContentType(
    val value: String,
) {
    Event("event"),
    Topic("collection"),
    Slide("slide"),
    Doc("doc"),
}

// Published content

@Serializable
data class MobileSpacePublishedItem(
    val publishId: String,

    val targetContent: String,
    val targetId: String,
    val versionId: String? = null,

    val title: String,
    val description: String? = null,
    val coverUrl: String? = null,

    val media: List<MobileSpaceEventMedia> = emptyList(),

    val accessLevel: String,
    val featured: Boolean = false,

    val publishedAt: Double,
    val updatedAt: Double,

    val viewer: MobileSpaceContentAccess,
)

// Content access

@Serializable
data class MobileSpaceContentAccess(
    val canAccess: Boolean,
    val reason: String,
)

// Event media

@Serializable
data class MobileSpaceEventMedia(
    val type: String,
    val imageId: String,
    val order: Double,
)

@Serializable
data class MobileSpaceContentsPage(
    val page: List<MobileSpacePublishedItem> = emptyList(),

    val isDone: Boolean,
    val continueCursor: String,
)