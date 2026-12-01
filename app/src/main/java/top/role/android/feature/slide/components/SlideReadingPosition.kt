package top.role.android.feature.slide.components

import androidx.compose.foundation.lazy.LazyListState

/**
 * 根据可见页面的实际展示面积，
 * 预估当前正在阅读的 Slide 页码。
 */
internal fun LazyListState.estimateSlidePageIndex(
    pageCount: Int,
): Int {

    if (pageCount <= 0) {
        return 0
    }

    val info = layoutInfo

    val visiblePages = info.visibleItemsInfo
        .mapNotNull { item ->

            val pageIndex = (item.key as? String)
                ?.takeIf {
                    it.startsWith("slide-page:")
                }
                ?.removePrefix("slide-page:")
                ?.toIntOrNull()
                ?: return@mapNotNull null

            if (pageIndex !in 0 until pageCount) {
                return@mapNotNull null
            }

            val visibleStart = maxOf(
                item.offset,
                info.viewportStartOffset,
            )

            val visibleEnd = minOf(
                item.offset + item.size,
                info.viewportEndOffset,
            )

            val visibleHeight = (
                    visibleEnd - visibleStart
                    ).coerceAtLeast(0)

            pageIndex to visibleHeight
        }

    return visiblePages
        .maxByOrNull { it.second }
        ?.first
        ?: 0
}

/**
 * 根据预估页码，生成有限的提问候选页面。
 */
internal fun resolveSlideQuestionPages(
    estimatedPageIndex: Int,
    pageCount: Int,
    extension: Int = 2,
): List<Int> {

    if (pageCount <= 0) {
        return emptyList()
    }

    val center = estimatedPageIndex.coerceIn(
        0,
        pageCount - 1,
    )

    val start = (center - extension)
        .coerceAtLeast(0)

    val end = (center + extension)
        .coerceAtMost(pageCount - 1)

    return (start..end).toList()
}