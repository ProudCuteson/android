package top.role.android.ui.window

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

@Stable
class ImmersiveReadingState {

    var isActive by mutableStateOf(false)
        private set

    fun enter() {
        isActive = true
    }

    fun exit() {
        isActive = false
    }
}

val LocalImmersiveReadingState =
    staticCompositionLocalOf<ImmersiveReadingState?> {
        null
    }

/**
 * 阅读页面进入沉浸式模式时隐藏应用导航。
 * 离开时自动恢复。
 */
@Composable
fun ImmersiveReadingShellEffect() {

    val state = LocalImmersiveReadingState.current

    DisposableEffect(state) {

        state?.enter()

        onDispose {
            state?.exit()
        }
    }
}