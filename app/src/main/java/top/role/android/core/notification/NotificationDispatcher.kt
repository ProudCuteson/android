package top.role.android.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import top.role.android.R

object NotificationDispatcher {

    const val CHANNEL_GENERAL =
        NotificationContract.Channel.GENERAL

    /**
     * 创建应用支持的系统通知渠道。
     */
    fun createChannels(context: Context) {

        val manager = context.getSystemService(
            NotificationManager::class.java
        )

        val channels = listOf(

            NotificationChannel(
                NotificationContract.Channel.GENERAL,
                "通用通知",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "TopRole 应用通知"
            },

            NotificationChannel(
                NotificationContract.Channel.PLATFORM,
                "平台消息",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "平台公告及动态"
            },

            NotificationChannel(
                NotificationContract.Channel.SERVICE,
                "专属服务",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "空间专属服务通知"
            },

            NotificationChannel(
                NotificationContract.Channel.CHAT,
                "聊天消息",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "私人聊天及群组消息"
            },
        )

        manager.createNotificationChannels(channels)
    }

    /**
     * 保留原来的本地通知接口。
     */
    @RequiresPermission(
        Manifest.permission.POST_NOTIFICATIONS
    )
    fun show(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ): Boolean {

        return show(
            context = context,
            payload = NotificationPayload(
                notificationId = notificationId.toString(),
                channel = CHANNEL_GENERAL,
                title = title,
                body = body,
            ),
            systemNotificationId = notificationId,
        )
    }

    /**
     * 通用 Payload 通知接口。
     */
    @RequiresPermission(
        Manifest.permission.POST_NOTIFICATIONS
    )
    fun show(
        context: Context,
        payload: NotificationPayload,
        systemNotificationId: Int =
            payload.notificationId.hashCode(),
    ): Boolean {

        if (!NotificationPermission.isEnabled(context)) {
            return false
        }

        if (
            payload.version != NotificationContract.VERSION ||
            payload.notificationId.isBlank()
        ) {
            return false
        }

        val expiresAt = payload.expiresAt

        if (
            expiresAt != null &&
            expiresAt <= System.currentTimeMillis()
        ) {
            return false
        }

        createChannels(context)

        val channelId = resolveChannel(payload.channel)

        val intent = NotificationIntent.create(
            context = context,
            payload = payload,
        )

        val pendingIntent = PendingIntent.getActivity(
            context,
            systemNotificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(
            context,
            channelId,
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(payload.body)
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(
                NotificationCompat.VISIBILITY_PRIVATE
            )
            .build()

        NotificationManagerCompat
            .from(context)
            .notify(
                systemNotificationId,
                notification,
            )

        return true
    }

    /**
     * 未知渠道降级到通用通知。
     */
    private fun resolveChannel(channel: String): String =
        when (channel) {

            NotificationContract.Channel.PLATFORM ->
                NotificationContract.Channel.PLATFORM

            NotificationContract.Channel.SERVICE ->
                NotificationContract.Channel.SERVICE

            NotificationContract.Channel.CHAT ->
                NotificationContract.Channel.CHAT

            else -> CHANNEL_GENERAL
        }
}