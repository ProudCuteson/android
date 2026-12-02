package top.role.android.core.notification

import android.content.Context
import android.content.Intent

import top.role.android.MainActivity

object NotificationIntent {

    fun create(
        context: Context,
        payload: NotificationPayload,
    ): Intent {

        return Intent(
            context,
            MainActivity::class.java,
        ).apply {

            flags =
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            putExtra(
                NotificationContract.Extra.PAYLOAD,
                NotificationCodec.encode(payload),
            )
        }
    }

    fun read(
        intent: Intent?,
    ): NotificationPayload? {

        val raw = intent?.getStringExtra(
            NotificationContract.Extra.PAYLOAD,
        )

        return NotificationCodec.decode(raw)
    }

    fun clear(
        intent: Intent?,
    ) {

        intent?.removeExtra(
            NotificationContract.Extra.PAYLOAD,
        )
    }
}