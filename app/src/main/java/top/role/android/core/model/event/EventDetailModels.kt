package top.role.android.core.model.event

import kotlinx.serialization.Serializable

import top.role.android.core.model.space.MobileSpaceEventMedia

// Event Detail Response

@Serializable
data class MobileEventDetailResponse(
    val ok: Boolean,
    val code: String? = null,

    val space: MobileEventSpace? = null,
    val viewer: MobileEventViewer? = null,
    val event: MobileEventDetail? = null,
)

// 发布空间

@Serializable
data class MobileEventSpace(
    val spaceId: String,
    val number: Double,
    val name: String,

    val avatarUrl: String? = null,
    val verifyStatus: String? = null,
)

// 当前访问者

@Serializable
data class MobileEventViewer(
    val canAccess: Boolean,
    val reason: String,

    val isSignedIn: Boolean,
    val isMember: Boolean,
    val isManager: Boolean,
)

// Event 基础信息

@Serializable
data class MobileEventDetail(
    val eventId: String,
    val publishId: String,

    val title: String,
    val description: String? = null,

    val accessLevel: String,

    val publishedAt: Double,
    val updatedAt: Double,

    val media: List<MobileSpaceEventMedia> =
        emptyList(),

    val details: MobileEventDetails? = null,
)

// Event 完整详情

@Serializable
data class MobileEventDetails(
    val status: String,
    val kind: String,
    val visibility: String,

    // 时间

    val dayKey: String? = null,
    val startTime: Double? = null,
    val endTime: Double? = null,

    val isAllDay: Boolean = false,
    val timeZone: String? = null,

    // 活动状态

    val completionStatus: String? = null,
    val completedAt: Double? = null,
    val completedBy: String? = null,
    val priority: String? = null,

    // 报名配置

    val registrationOpen: Boolean = false,
    val registrationDeadline: Double? = null,
    val registrationLimit: Double? = null,
    val registrationCount: Double = 0.0,

    val registrationConfig: MobileEventRegistrationConfig? = null,

    val registrationPayment:
    MobileEventRegistrationPayment,

    // 扩展信息

    val recurrence: MobileEventRecurrence? = null,
    val location: String? = null,

    val refs: List<MobileEventReference> =
        emptyList(),

    val createdAt: Double? = null,
    val updatedAt: Double? = null,
)

@Serializable
data class MobileEventRecurrence(
    val frequency: String,

    val interval: Double? = null,

    val until: String? = null,
    val byDay: List<String>? = null,
    val startOn: String? = null,
)

@Serializable
data class MobileEventRegistrationConfig(
    val note: String? = null,

    val requireName: Boolean? = null,
    val requireMobile: Boolean? = null,
    val requireEmail: Boolean? = null,
    val allowComment: Boolean? = null,

    val allowTimePreference: Boolean? = null,

    val timeSlots: List<MobileEventTimeSlot> = emptyList(),

    val allowCustomTime: Boolean? = null,
    val showTimePreferenceResults: Boolean? = null,
)

@Serializable
data class MobileEventTimeSlot(
    val startTime: Double,
    val endTime: Double,
)

@Serializable
data class MobileEventRegistrationPayment(
    val kind: String,

    val available: Boolean? = null,

    val priceCents: Double? = null,
    val currency: String? = null,
)

@Serializable
data class MobileEventReference(
    val targetType: String,
    val targetId: String,

    val label: String? = null,
    val purpose: String? = null,

    val createdAt: Double? = null,
)