package top.role.android.feature.account.components

import android.Manifest
import android.os.Build

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

import top.role.android.core.notification.NotificationPermission

@Composable
fun AccountNotificationSection() {

    val context = LocalContext.current

    val lifecycleOwner = LocalLifecycleOwner.current

    var notificationsEnabled by remember {
        mutableStateOf(
            NotificationPermission.isEnabled(context)
        )
    }

    // MARK: - Permission Launcher

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.RequestPermission(),
        ) {
            notificationsEnabled =
                NotificationPermission.isEnabled(context)
        }

    // MARK: - Refresh Permission State

    DisposableEffect(lifecycleOwner, context) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_RESUME) {

                notificationsEnabled =
                    NotificationPermission.isEnabled(context)
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // MARK: - UI

    AccountSection(
        title = "系统通知",
    ) {

        AccountInfoRow(
            icon = Icons.Outlined.Notifications,

            label = "通知状态",

            value = if (notificationsEnabled) {
                "已开启"
            } else {
                "未开启"
            },
        )

        SectionDivider()

        AccountNavigationRow(
            icon = Icons.Outlined.Notifications,

            title = if (notificationsEnabled) {
                "系统通知设置"
            } else {
                "开启通知"
            },

            onClick = {

                if (
                    Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.TIRAMISU &&
                    !NotificationPermission.hasRuntimePermission(
                        context
                    )
                ) {

                    permissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                    )

                } else {

                    NotificationPermission.openSettings(context)
                }
            },
        )
    }
}