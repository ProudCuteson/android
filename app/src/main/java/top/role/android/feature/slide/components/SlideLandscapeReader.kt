package top.role.android.feature.slide.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import top.role.android.core.model.slide.MobileSlidePage
import top.role.android.core.model.slide.MobileSlideSummary
import top.role.android.ui.window.ImmersiveLandscapeEffect
import top.role.android.ui.window.ImmersiveReadingShellEffect

/**
 * 公共 Slide 沉浸式阅读。
 *
 * 仅支持阅读，不承载业务交互。
 */
@Composable
internal fun SlideLandscapeReader(
    modifier: Modifier = Modifier,
    slide: MobileSlideSummary,
    pages: List<MobileSlidePage>,
    initialPageIndex: Int = 0,
    onExit: () -> Unit,
) {

    // MARK: Application Shell

    ImmersiveReadingShellEffect()

    // MARK: System Window

    ImmersiveLandscapeEffect()

    // MARK: Back Navigation

    BackHandler {
        onExit()
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex =
            initialPageIndex.coerceIn(
                0,
                pages.lastIndex.coerceAtLeast(0),
            ),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.background
            ),
    ) {

        // MARK: Continuous Reading

        SlideContinuousReader(
            slide = slide,
            pages = pages,
            listState = listState,
            landscape = true,
            modifier = Modifier.fillMaxSize(),
        )

        // MARK: Exit Landscape

        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),

            shape = MaterialTheme.shapes.large,

            color = MaterialTheme.colorScheme
                .surface
                .copy(alpha = 0.78f),

            tonalElevation = 2.dp,
        ) {

            IconButton(
                onClick = onExit,
            ) {

                Icon(
                    imageVector =
                        Icons.Outlined.FullscreenExit,

                    contentDescription = "退出横屏",
                )
            }
        }
    }
}