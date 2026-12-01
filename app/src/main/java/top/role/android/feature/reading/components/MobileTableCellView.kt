package top.role.android.feature.reading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset

import top.role.android.core.model.content.MobileTableCell
import top.role.android.core.model.content.MobileTableLine

import top.role.android.ui.typography.BlockTypography
import top.role.android.ui.typography.BlockTypographyProfile
import top.role.android.ui.typography.DocReaderStyle

// MARK: - Table Cell

/**
 * Doc 表格单元格。
 *
 * 使用独立的 BlockTypographyProfile.DocTableCell。
 * 不参与 Doc 阅读模式缩放。
 */
@Composable
internal fun MobileTableCellView(
    cell: MobileTableCell?,
    isHeader: Boolean,
    modifier: Modifier = Modifier,
) {

    val background = if (isHeader) {

        MaterialTheme.colorScheme.surfaceContainerLow

    } else {

        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val typography = BlockTypography.resolve(
        profile = BlockTypographyProfile.DocTableCell,
        variant = "paragraph",
    )

    val baseStyle = MaterialTheme.typography.bodySmall.copy(

        fontSize = typography.fontSize.sp,

        lineHeight = typography.lineHeight.sp,

        color = MaterialTheme.colorScheme.onSurface,

        fontWeight = if (isHeader) {

            FontWeight.SemiBold

        } else {

            FontWeight.Normal
        },
    )

    val borderColor = MaterialTheme.colorScheme
        .outlineVariant
        .copy(alpha = DocReaderStyle.tableBorderAlpha)

    val verticalAlignment = when (cell?.verticalAlign) {

        "middle" -> Alignment.CenterStart

        "bottom" -> Alignment.BottomStart

        else -> Alignment.TopStart
    }

    Box(
        modifier = modifier
            .background(background)
            .drawBehind {

                val stroke =
                    DocReaderStyle.tableBorderWidth.toPx()

                // Right Border

                drawLine(
                    color = borderColor,
                    start = Offset(
                        size.width - stroke / 2,
                        0f,
                    ),
                    end = Offset(
                        size.width - stroke / 2,
                        size.height,
                    ),
                    strokeWidth = stroke,
                )

                // Bottom Border

                drawLine(
                    color = borderColor,
                    start = Offset(
                        0f,
                        size.height - stroke / 2,
                    ),
                    end = Offset(
                        size.width,
                        size.height - stroke / 2,
                    ),
                    strokeWidth = stroke,
                )
            }
            .padding(
                horizontal =
                    DocReaderStyle.tableCellHorizontalPadding,

                vertical =
                    DocReaderStyle.tableCellVerticalPadding,
            ),

        contentAlignment = verticalAlignment,
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),

            verticalArrangement = Arrangement.spacedBy(
                DocReaderStyle.tableCellLineSpacing,
            ),
        ) {

            if (cell == null || cell.lines.isEmpty()) {

                Text(
                    text = " ",
                    style = baseStyle,
                )

            } else {

                cell.lines.forEachIndexed { index, line ->

                    key(line.id) {

                        MobileTableLineView(
                            line = line,

                            cellAlign = cell.align,

                            baseStyle = baseStyle,

                            lineIndex = index,
                        )
                    }
                }
            }
        }
    }
}

// MARK: - Table Line

/**
 * 单元格内部的一行 BlockContent。
 */
@Composable
private fun MobileTableLineView(
    line: MobileTableLine,
    cellAlign: String?,
    baseStyle: TextStyle,
    lineIndex: Int,
) {

    val style = resolveTableLineStyle(
        line = line,
        baseStyle = baseStyle,
    )

    val textAlign = resolveMobileTextAlign(
        line.align ?: cellAlign,
    )

    val isEmpty =
        line.inlines.isEmpty() ||
                line.inlines.all { it.text.isEmpty() }

    val list = line.list

    // MARK: - Normal Line

    if (list == null) {

        if (isEmpty) {

            Text(
                text = " ",

                modifier = Modifier.fillMaxWidth(),

                style = style,

                textAlign = textAlign,
            )

        } else {

            MobileInlineText(
                inlines = line.inlines,

                modifier = Modifier.fillMaxWidth(),

                baseStyle = style,

                textAlign = textAlign,
            )
        }

        return
    }

    // MARK: - List Line

    val visualIndent = (list.indent?.toInt() ?: 0)
        .coerceIn(
            0,
            DocReaderStyle.tableListMaxVisualIndent,
        )

    val marker = when (list.type) {

        "numbered" ->
            "${list.start?.toInt() ?: (lineIndex + 1)}."

        "checkbox" -> {

            if (list.checked == true) {
                "☑"
            } else {
                "☐"
            }
        }

        else -> "•"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start =
                    DocReaderStyle.tableListIndentWidth *
                            visualIndent,
            ),

        verticalAlignment = Alignment.Top,
    ) {

        // Marker

        Text(
            text = marker,

            modifier = Modifier
                .widthIn(
                    min =
                        DocReaderStyle.tableListMarkerMinWidth,
                )
                .padding(
                    end =
                        DocReaderStyle.tableListMarkerSpacing,
                ),

            style = style,
        )

        // Content

        if (isEmpty) {

            Text(
                text = " ",

                modifier = Modifier.weight(1f),

                style = style,
            )

        } else {

            MobileInlineText(
                inlines = line.inlines,

                modifier = Modifier.weight(1f),

                baseStyle = style,

                textAlign = textAlign,
            )
        }
    }
}

// MARK: - Line Typography

/**
 * 根据 BlockContent variant 获取单元格文字样式。
 *
 * 字号及行高由 BlockTypography 统一管理。
 * 字重继续结合 variant 与表头样式决定。
 */
private fun resolveTableLineStyle(
    line: MobileTableLine,
    baseStyle: TextStyle,
): TextStyle {

    val variant = line.variant
        ?.trim()
        ?.lowercase()

    val typography = BlockTypography.resolve(
        profile = BlockTypographyProfile.DocTableCell,
        variant = variant,
    )

    val fontWeight = when (variant) {

        "title",
        "h1" ->
            FontWeight.Bold

        "h2",
        "h3" ->
            FontWeight.SemiBold

        else ->
            baseStyle.fontWeight
    }

    return baseStyle.copy(

        fontSize = typography.fontSize.sp,

        lineHeight = typography.lineHeight.sp,

        fontWeight = fontWeight,
    )
}