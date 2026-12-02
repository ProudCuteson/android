package top.role.android.core.notification.fcm

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

import top.role.android.core.notification.NotificationCodec
import top.role.android.core.notification.NotificationContract
import top.role.android.core.notification.NotificationDispatcher
import top.role.android.core.notification.NotificationPayload
import top.role.android.core.notification.NotificationPermission

class FcmMessagingService :
    FirebaseMessagingService() {

    override fun onNewToken(
        token: String,
    ) {
        super.onNewToken(token)

        FcmTokenManager.updateToken(token)
    }

    override fun onMessageReceived(
        message: RemoteMessage,
    ) {
        super.onMessageReceived(message)

        Log.d(
            TAG,
            "FCM message received",
        )

        val payload =
            resolvePayload(message) ?: return

        if (
            !NotificationPermission.isEnabled(
                applicationContext,
            )
        ) {
            return
        }

        try {

            NotificationDispatcher.show(
                context = applicationContext,
                payload = payload,
            )

        } catch (error: Exception) {

            Log.e(
                TAG,
                "FCM notification display failed",
                error,
            )
        }
    }

    private fun resolvePayload(
        message: RemoteMessage,
    ): NotificationPayload? {

        // MARK: - TopRole Payload

        val raw = message.data[
            NotificationContract.Extra.PAYLOAD
        ]

        if (raw != null) {

            return NotificationCodec.decode(raw)
        }

        // MARK: - Firebase Standard Notification

        val notification =
            message.notification ?: return null

        val title =
            notification.title ?: "TopRole"

        val body =
            notification.body.orEmpty()

        return NotificationPayload(
            notificationId =
                message.messageId
                    ?: "fcm:${System.currentTimeMillis()}",

            channel =
                NotificationContract.Channel.GENERAL,

            title = title,

            body = body,
        )
    }

    companion object {

        private const val TAG = "TopRoleFCM"
    }
}