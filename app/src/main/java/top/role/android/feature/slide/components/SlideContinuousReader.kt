package top.role.android.feature.slide.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.role.android.core.model.slide.MobileSlidePage
import top.role.android.core.model.slide.MobileSlideSummary
import top.role.android.feature.slide.render.SlidePageCanvas

/**
 * 公共 Slide 连续阅读组件。
 *
 * 不负责网络请求、提问、权限及屏幕方向控制。
 */
@Composable
internal fun SlideContinuousReader(
    slide: MobileSlideSummary,
    pages: List<MobileSlidePage>,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    landscape: Boolean = false,
    header: LazyListScope.() -> Unit = {},
) {

    if (pages.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "暂无演示页面",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,

        contentPadding = PaddingValues(
            horizontal = if (landscape) 0.dp else 16.dp,
            vertical = if (landscape) 0.dp else 12.dp,
        ),

        verticalArrangement = Arrangement.spacedBy(
            if (landscape) 4.dp else 12.dp,
        ),
    ) {

        if (!landscape) {
            header()
        }

        itemsIndexed(
            items = pages,
            key = { index, _ ->
                "slide-page:$index"
            },
        ) { _, page ->

            SlidePageCanvas(
                slide = slide,
                page = page,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}