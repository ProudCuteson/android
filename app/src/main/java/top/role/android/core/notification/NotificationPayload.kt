package top.role.android.core.notification

import kotlinx.serialization.Serializable

/**
 * 通用通知协议。
 *
 * 不依赖具体业务、推送服务商或 Local Room。
 */
@Serializable
data class NotificationPayload(
    val version: Int = 1,

    val notificationId: String,

    val channel: String,

    val title: String,

    val body: String,

    val recipientUserId: String? = null,

    val target: NotificationTarget? = null,

    val expiresAt: Long? = null,
)

/**
 * 通知点击目标。
 *
 * type 表示客户端支持的导航能力。
 * params 保存对应目标所需的参数。
 */
@Serializable
data class NotificationTarget(
    val type: String,

    val params: Map<String, String> = emptyMap(),
)