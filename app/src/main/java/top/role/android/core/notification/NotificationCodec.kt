package top.role.android.core.notification

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object NotificationCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        payload: NotificationPayload,
    ): String {

        return json.encodeToString(payload)
    }

    fun decode(
        raw: String?,
    ): NotificationPayload? {

        if (raw.isNullOrBlank()) {
            return null
        }

        val payload = runCatching {
            json.decodeFromString<NotificationPayload>(
                raw,
            )
        }.getOrNull() ?: return null

        if (
            payload.version != NotificationContract.VERSION ||
            payload.notificationId.isBlank()
        ) {
            return null
        }

        val expiresAt = payload.expiresAt

        if (
            expiresAt != null &&
            expiresAt <= System.currentTimeMillis()
        ) {
            return null
        }

        return payload
    }
}