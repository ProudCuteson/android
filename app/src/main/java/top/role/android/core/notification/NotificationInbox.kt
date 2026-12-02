package top.role.android.core.notification

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 应用级待处理通知入口。
 *
 * 独立于账户、Local Room 和具体业务模块。
 */
object NotificationInbox {

    private val _pending =
        MutableStateFlow<NotificationPayload?>(null)

    val pending = _pending.asStateFlow()

    /**
     * 接收用户点击的系统通知。
     */
    fun offer(payload: NotificationPayload) {
        _pending.value = payload
    }

    /**
     * 消费指定通知。
     *
     * 避免旧通知处理完成时，
     * 意外清除刚刚收到的新通知。
     */
    fun consume(notificationId: String) {
        _pending.update { current ->
            if (current?.notificationId == notificationId) {
                null
            } else {
                current
            }
        }
    }

    fun clear() {
        _pending.value = null
    }
}