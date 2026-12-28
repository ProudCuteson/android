package top.role.android.core.model.event

import kotlinx.serialization.Serializable

// 当前用户报名记录

@Serializable
data class MobileEventRegistration(
    val registrationId: String,
    val eventId: String,

    val spaceId: String? = null,
    val publishId: String? = null,

    val status: String,

    val listingId: String? = null,
    val marketOrderId: String? = null,

    val order: MobileEventRegistrationOrder? = null,

    val createdAt: Double,
    val updatedAt: Double,
)

// 报名关联订单

@Serializable
data class MobileEventRegistrationOrder(
    val orderId: String,
    val outTradeNo: String? = null,

    val status: String,

    val totalPriceCents: Double,
    val currency: String,

    val paymentProvider: String? = null,
    val paymentChannel: String? = null,

    val dueAt: Double? = null,
    val paidAt: Double? = null,
)

// 提交报名结果

@Serializable
data class MobileEventRegistrationSubmitResponse(
    val ok: Boolean,

    val registrationId: String,
    val status: String,

    // 收费报名返回

    val orderId: String? = null,
    val outTradeNo: String? = null,
    val totalPriceCents: Double? = null,
    val currency: String? = null,
)

// 取消报名结果

@Serializable
data class MobileEventRegistrationCancelResponse(
    val ok: Boolean,
)

// 报名扩展信息

@Serializable
data class MobileEventRegistrationPayload(
    val timeSlots: List<MobileEventTimeSlot>? = null,
    val customTimeText: String? = null,

    val optionKeys: List<String>? = null,
    val extraText: String? = null,
)

// 提交报名请求

@Serializable
data class MobileEventRegistrationSubmitRequest(
    val eventId: String,
    val publishId: String,

    val name: String? = null,
    val email: String? = null,
    val mobile: String? = null,
    val comment: String? = null,

    val payload: MobileEventRegistrationPayload? = null,
)