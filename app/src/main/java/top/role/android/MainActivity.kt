package top.role.android

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

import top.role.android.app.TopRoleApp
import top.role.android.core.notification.NotificationInbox
import top.role.android.core.notification.NotificationIntent
import top.role.android.core.notification.NotificationDispatcher
import top.role.android.core.notification.fcm.FcmTokenManager

class MainActivity : ComponentActivity() {

    override fun onCreate(
        savedInstanceState: Bundle?,
    ) {
        super.onCreate(
            savedInstanceState
        )

        // MARK: - Notification Initialization

        NotificationDispatcher.createChannels(this)

        FcmTokenManager.refresh()

        handleNotificationIntent(intent)

        enableEdgeToEdge()

        setContent {
            TopRoleApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)

        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(
        intent: Intent?,
    ) {
        val payload = NotificationIntent.read(intent)

        // 避免同一个 Intent 被重复处理。
        NotificationIntent.clear(intent)

        if (payload == null) return

        NotificationInbox.offer(payload)

        Log.d(
            "TopRoleNotification",
            "Received notification: " +
                    "id=${payload.notificationId}, " +
                    "channel=${payload.channel}, " +
                    "target=${payload.target?.type}",
        )
    }
}