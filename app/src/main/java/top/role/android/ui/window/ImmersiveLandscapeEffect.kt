package top.role.android.ui.window

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 沉浸式横屏阅读控制。
 *
 * 进入时：
 * - 请求横屏方向
 * - 隐藏系统栏
 *
 * 离开时：
 * - 恢复原有方向策略
 * - 恢复原有系统栏状态
 */
@Composable
fun ImmersiveLandscapeEffect() {

    val context = LocalContext.current

    val activity = context.findActivity()
        ?: return

    DisposableEffect(activity) {

        val window = activity.window

        val controller =
            WindowCompat.getInsetsController(
                window,
                window.decorView,
            )

        // MARK: Preserve Original State

        val previousOrientation =
            activity.requestedOrientation

        val previousBehavior =
            controller.systemBarsBehavior

        val previousInsets =
            ViewCompat.getRootWindowInsets(
                window.decorView
            )

        val statusBarVisible =
            previousInsets?.isVisible(
                WindowInsetsCompat.Type.statusBars()
            ) ?: true

        val navigationBarVisible =
            previousInsets?.isVisible(
                WindowInsetsCompat.Type.navigationBars()
            ) ?: true

        // MARK: Enter Landscape

        controller.systemBarsBehavior =
            WindowInsetsControllerCompat
                .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        controller.hide(
            WindowInsetsCompat.Type.systemBars()
        )

        activity.requestedOrientation =
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        // MARK: Restore

        onDispose {

            activity.requestedOrientation =
                previousOrientation

            controller.systemBarsBehavior =
                previousBehavior

            if (statusBarVisible) {
                controller.show(
                    WindowInsetsCompat.Type.statusBars()
                )
            } else {
                controller.hide(
                    WindowInsetsCompat.Type.statusBars()
                )
            }

            if (navigationBarVisible) {
                controller.show(
                    WindowInsetsCompat.Type.navigationBars()
                )
            } else {
                controller.hide(
                    WindowInsetsCompat.Type.navigationBars()
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? {

    return when (this) {

        is Activity -> this

        is ContextWrapper ->
            baseContext.findActivity()

        else -> null
    }
}