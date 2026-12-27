package top.role.android.core.model.space

import kotlinx.serialization.Serializable

// Space Detail

@Serializable
data class MobileSpaceDetailResponse(
    val ok: Boolean,
    val code: String? = null,

    val space: MobileSpaceDetail? = null,
    val viewer: MobileSpaceViewer? = null,
    val announcement: SpaceAnnouncement? = null,
    val membership: MobileSpaceMembership? = null,
)

@Serializable
data class SpaceAnnouncementBlock(
    val title: String? = null,
    val subtitle: String? = null,
    val text: String? = null,
)

@Serializable
data class SpaceAnnouncement(
    val style: String? = null,
    val blocks: List<SpaceAnnouncementBlock> = emptyList(),
    val md: String = "",
    val updatedAt: Double,
    val updatedBy: String? = null,
)

@Serializable
data class MobileSpaceDetail(
    val spaceId: String,
    val number: Double,
    val kind: String,

    val name: String,
    val description: String? = null,
    val avatarUrl: String? = null,

    val status: String,
    val verifyStatus: String? = null,
    val verifyKind: String? = null,

    val tags: List<String> = emptyList(),

    val following: Boolean = false,
    val membershipEnabled: Boolean = false,
)

// Viewer

@Serializable
data class MobileSpaceViewer(
    val isSignedIn: Boolean,
    val isMember: Boolean,
    val isManager: Boolean,
)

// Membership

@Serializable
data class MobileSpaceMembership(
    val enabled: Boolean,
    val invalid: Boolean = false,

    val description: String? = null,
    val monthlyBasePriceCents: Double = 0.0,
    val enabledPlanKeys: List<String>? = null,

    val plans: List<MobileSpaceMembershipPlan> = emptyList(),
)

@Serializable
data class MobileSpaceMembershipPlan(
    val key: String,
    val label: String,

    val months: Double,
    val factorBps: Double,

    val totalPriceCents: Double,
    val avgMonthlyPriceCents: Double,
    val currency: String,
)