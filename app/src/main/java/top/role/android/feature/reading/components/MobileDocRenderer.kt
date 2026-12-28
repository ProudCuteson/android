package top.role.android.feature.reading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import top.role.android.core.model.chart.MobileChartRuntime

import top.role.android.core.model.content.MobileRenderDoc
import top.role.android.core.model.content.MobileRenderBlock
import top.role.android.core.model.content.MobileTextBlock
import top.role.android.core.model.content.MobileQuoteBlock
import top.role.android.core.model.content.MobileListBlock
import top.role.android.core.model.content.MobileImageBlock
import top.role.android.core.model.content.MobileImageFigureBlock
import top.role.android.core.model.content.MobileCodeBlock
import top.role.android.core.model.content.MobileTableBlock
import top.role.android.core.model.content.MobileChartBlock
import top.role.android.core.model.content.MobileDisclosureBlock
import top.role.android.core.model.content.MobileDividerBlock
import top.role.android.core.model.content.MobileSoftBreakBlock
import top.role.android.core.model.content.MobileFlowFigureBlock

import top.role.android.feature.reading.components.flow.MobileFlowBlockView
import top.role.android.core.model.content.MobileFormulaBlock
import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography

// MARK: - Document

/**
 * 完整 Doc 正文渲染入口。
 */
@Composable
fun MobileDocRenderer(
    renderDoc: MobileRenderDoc,
    modifier: Modifier = Modifier,
    charts: Map<String, MobileChartRuntime> = emptyMap(),
) {

    val typography = LocalDocReadingTypography.current

    Column(
        modifier = modifier.fillMaxWidth(),

        verticalArrangement = Arrangement.spacedBy(
            typography.blockSpacing,
        ),
    ) {

        renderDoc.blocks.forEach { block ->

            key(block.id) {

                MobileRenderBlockView(
                    block = block,
                    charts = charts,
                )
            }
        }
    }
}

// MARK: - Block Dispatch

/**
 * 单个 Block 的统一渲染入口。
 *
 * 同时供 Doc 正文及 Disclosure 等嵌套内容使用。
 */
@Composable
fun MobileRenderBlockView(
    block: MobileRenderBlock,
    modifier: Modifier = Modifier,
    charts: Map<String, MobileChartRuntime> = emptyMap(),
) {

    Box(
        modifier = modifier.fillMaxWidth(),
    ) {

        when (block) {

            is MobileTextBlock -> {
                MobileTextBlockView(
                    block = block,
                )
            }

            is MobileQuoteBlock -> {
                MobileQuoteBlockView(
                    block = block,
                )
            }

            is MobileListBlock -> {
                MobileListBlockView(
                    block = block,
                )
            }

            is MobileImageBlock -> {
                MobileImageBlockView(
                    block = block,
                )
            }

            is MobileImageFigureBlock -> {
                MobileImageFigureBlockView(
                    block = block,
                )
            }

            is MobileCodeBlock -> {
                MobileCodeBlockView(
                    block = block,
                )
            }

            is MobileTableBlock -> {
                MobileTableBlockView(
                    block = block,
                )
            }

            is MobileChartBlock -> {
                MobileChartBlockView(
                    block = block,
                    runtime = charts[block.chartId],
                )
            }

            is MobileFormulaBlock -> {

                MobileFormulaBlockView(
                    block = block,
                )
            }

            is MobileFlowFigureBlock -> {
                MobileFlowBlockView(
                    block = block,
                )
            }

            is MobileDisclosureBlock -> {
                MobileDisclosureBlockView(
                    block = block,
                    charts = charts,
                )
            }

            is MobileDividerBlock -> {
                MobileDividerBlockView(
                    block = block,
                )
            }

            is MobileSoftBreakBlock -> {
                MobileSoftBreakBlockView(
                    block = block,
                )
            }
        }
    }
}

// MARK: - Text Block

/**
 * Paragraph、Heading、Caption。
 */
@Composable
private fun MobileTextBlockView(
    block: MobileTextBlock,
) {

    val typography = LocalDocReadingTypography.current

    val headingLevel =
        block.level?.toInt() ?: 1

    val style = when (block.role) {

        "heading" ->
            typography.heading(headingLevel)

        "caption" ->
            typography.caption

        else ->
            typography.body
    }

    val topPadding =
        if (block.role == "heading") {

            DocReaderStyle.headingTopSpacing(
                headingLevel,
            )

        } else {

            DocReaderStyle.paragraphTopSpacing
        }

    val modifier = Modifier
        .fillMaxWidth()
        .padding(top = topPadding)

    val textAlign = resolveMobileTextAlign(
        block.align,
    )

    // 保留作者主动创建的空白段落。

    if (
        block.empty == true ||
        block.inlines.isEmpty() ||
        block.inlines.all { it.text.isEmpty() }
    ) {

        Text(
            text = " ",
            modifier = modifier,
            style = style,
            textAlign = textAlign,
        )

        return
    }

    MobileInlineText(
        inlines = block.inlines,
        modifier = modifier,
        baseStyle = style,
        textAlign = textAlign,
        fontScale = typography.fontScale,
    )
}

// MARK: - Quote

@Composable
private fun MobileQuoteBlockView(
    block: MobileQuoteBlock,
) {

    val typography = LocalDocReadingTypography.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(
                vertical = DocReaderStyle.quotePaddingVertical,
            ),
        verticalAlignment = Alignment.Top,
    ) {

        // Quote Indicator

        Box(
            modifier = Modifier
                .width(
                    DocReaderStyle.quoteIndicatorWidth,
                )
                .fillMaxHeight()
                .background(
                    color = MaterialTheme.colorScheme
                        .primary
                        .copy(
                            alpha = DocReaderStyle.quoteIndicatorAlpha,
                        ),
                    shape = RoundedCornerShape(
                        DocReaderStyle.quoteIndicatorCornerRadius,
                    ),
                ),
        )

        Spacer(
            modifier = Modifier.width(
                DocReaderStyle.quoteContentSpacing,
            ),
        )

        // Quote Content

        MobileInlineText(
            inlines = block.inlines,
            modifier = Modifier.weight(1f),
            baseStyle = typography.quote,
            textAlign = resolveMobileTextAlign(
                block.align,
            ),
            fontScale = typography.fontScale,
        )
    }
}

// MARK: - List

/**
 * 支持 bulleted、numbered、todo 及缩进。
 */
@Composable
private fun MobileListBlockView(
    block: MobileListBlock,
) {

    val typography = LocalDocReadingTypography.current

    val style = typography.list

    val counters = mutableMapOf<Int, Int>()

    Column(
        modifier = Modifier.fillMaxWidth(),

        verticalArrangement = Arrangement.spacedBy(
            DocReaderStyle.listItemSpacing,
        ),
    ) {

        block.items.forEach { item ->

            val indent = (item.indent ?: 0)
                .toInt()
                .coerceAtLeast(0)

            val marker = when (block.listKind) {

                "todo" -> {

                    if (item.checked == true) {
                        "☑"
                    } else {
                        "☐"
                    }
                }

                "numbered" -> {

                    counters.keys
                        .filter { it > indent }
                        .forEach {
                            counters.remove(it)
                        }

                    val number =
                        (counters[indent] ?: 0) + 1

                    counters[indent] = number

                    "$number."
                }

                else -> "•"
            }

            // 限制视觉缩进，保留正文显示空间。

            val visualIndent = indent.coerceAtMost(
                DocReaderStyle.listMaxVisualIndent,
            )

            key(item.id) {

                val markerWidth =
                    if (block.listKind == "bulleted") {

                        DocReaderStyle.listBulletMarkerMinWidth

                    } else {

                        DocReaderStyle.listMarkerMinWidth
                    }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = DocReaderStyle
                                .listIndentWidth * visualIndent,
                        ),

                    verticalAlignment = Alignment.Top,
                ) {

                    Text(
                        text = marker,

                        modifier = Modifier

                            .alignByBaseline()

                            .widthIn(
                                min = markerWidth,
                            )

                            .padding(
                                end = DocReaderStyle
                                    .listMarkerSpacing,
                            ),

                        style = style,

                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )

                    if (
                        item.inlines.isEmpty() ||
                        item.inlines.all {
                            it.text.isEmpty()
                        }
                    ) {

                        Text(
                            text = " ",

                            modifier = Modifier
                                .weight(1f)
                                .alignByBaseline(),

                            style = style,
                        )

                    } else {

                        MobileInlineText(
                            inlines = item.inlines,

                            modifier = Modifier
                                .weight(1f)
                                .alignByBaseline(),

                            baseStyle = style,

                            textAlign = resolveMobileTextAlign(
                                block.align,
                            ),

                            fontScale = typography.fontScale,
                        )
                    }
                }
            }

        }
    }
}

// MARK: - Divider

@Composable
private fun MobileDividerBlockView(
    block: MobileDividerBlock,
) {

    val spacingBefore = block.spacingBefore
        ?.takeIf {
            it.isFinite() && it >= 0
        }
        ?.coerceAtMost(
            DocReaderStyle.dividerMaxSpacing,
        )
        ?.dp
        ?: 0.dp

    val spacingAfter = block.spacingAfter
        ?.takeIf {
            it.isFinite() && it >= 0
        }
        ?.coerceAtMost(
            DocReaderStyle.dividerMaxSpacing,
        )
        ?.dp
        ?: 0.dp

    HorizontalDivider(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = spacingBefore,
                bottom = spacingAfter,
            ),

        thickness = DocReaderStyle.dividerThickness,

        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

// MARK: - SoftBreak

/**
 * 独立 SoftBreak Block 表现为垂直留白。
 */
@Composable
private fun MobileSoftBreakBlockView(
    block: MobileSoftBreakBlock,
) {

    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(
                if (block.isInline == true) {

                    DocReaderStyle.inlineSoftBreakHeight

                } else {

                    DocReaderStyle.softBreakHeight
                }
            ),
    )
}