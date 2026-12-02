package top.role.android.core.notification.fcm

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object FcmTokenManager {

    private const val TAG = "TopRoleFCM"

    private val _token =
        MutableStateFlow<String?>(null)

    val token = _token.asStateFlow()

    fun refresh() {

        try {

            FirebaseMessaging
                .getInstance()
                .token
                .addOnCompleteListener { task ->

                    if (!task.isSuccessful) {

                        Log.w(
                            TAG,
                            "FCM token unavailable",
                            task.exception,
                        )

                        return@addOnCompleteListener
                    }

                    updateToken(task.result)
                }

        } catch (error: Exception) {

            Log.d(
                TAG,
                "FCM token ready",
            )
        }
    }

    fun updateToken(
        token: String,
    ) {

        if (token.isBlank()) return

        _token.value = token

        if (top.role.android.BuildConfig.DEBUG) {
            Log.d(
                TAG,
                "FCM token: $token",
            )
        }
    }
}