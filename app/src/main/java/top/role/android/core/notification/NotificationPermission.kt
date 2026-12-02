package top.role.android.core.notification

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationPermission {

    fun requiresRuntimePermission(): Boolean {
        return Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU
    }

    fun hasRuntimePermission(
        context: Context,
    ): Boolean {
        if (!requiresRuntimePermission()) {
            return true
        }

        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isEnabled(
        context: Context,
    ): Boolean {
        return hasRuntimePermission(context) &&
                NotificationManagerCompat
                    .from(context)
                    .areNotificationsEnabled()
    }

    fun openSettings(
        context: Context,
    ) {
        val intent = Intent(
            Settings.ACTION_APP_NOTIFICATION_SETTINGS
        ).apply {
            putExtra(
                Settings.EXTRA_APP_PACKAGE,
                context.packageName,
            )

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    }
}