package top.role.android.feature.reading.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign

import top.role.android.core.model.content.MobileCodeBlock

import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography

/**
 * Doc Code Block。
 *
 * 使用独立的代码排版标准。
 *
 * Compact 使用紧凑字号，
 * Standard 和 Relaxed 共用标准字号。
 */
@Composable
fun MobileCodeBlockView(
    block: MobileCodeBlock,
    modifier: Modifier = Modifier,
) {

    val typography = LocalDocReadingTypography.current

    val wrap = block.wrap == true

    val showLineNumbers =
        block.showLineNumbers != false

    val startLine =
        block.startLine?.toInt() ?: 1

    val scrollState = rememberScrollState()

    // MARK: - Typography

    val codeStyle = typography.code

    val lineNumberStyle = codeStyle.copy(
        color = MaterialTheme.colorScheme
            .onSurfaceVariant
            .copy(
                alpha = DocReaderStyle.codeLineNumberAlpha,
            ),
    )

    // MARK: - Line Number Width

    val lastLine =
        startLine + (block.lines.size - 1)
            .coerceAtLeast(0)

    val numberDigits = maxOf(
        startLine.toString().length,
        lastLine.toString().length,
    )

    val textMeasurer = rememberTextMeasurer()

    val density = LocalDensity.current

    val lineNumberWidth = if (showLineNumbers) {

        val measuredWidth = textMeasurer.measure(
            text = "0".repeat(numberDigits),
            style = lineNumberStyle,
            softWrap = false,
            maxLines = 1,
        ).size.width

        val width = with(density) {
            measuredWidth.toDp()
        }

        (
                width + DocReaderStyle.codeLineNumberExtraWidth
                ).coerceAtLeast(
                DocReaderStyle.codeLineNumberMinWidth,
            )

    } else {

        DocReaderStyle.codeLineNumberMinWidth
    }

    // MARK: - Container

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(
                    DocReaderStyle.codeCornerRadius,
                ),
            )
            .padding(
                vertical = DocReaderStyle.codeVerticalPadding,
            ),
    ) {

        // MARK: - Language

        block.language
            ?.takeIf { it.isNotBlank() }
            ?.let { language ->

                Text(
                    text = language,
                    modifier = Modifier.padding(
                        start = DocReaderStyle.codeHorizontalPadding,
                        end = DocReaderStyle.codeHorizontalPadding,
                        bottom = DocReaderStyle.codeLanguageSpacing,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

        // MARK: - Code Content

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (wrap) {
                        Modifier
                    } else {
                        Modifier.horizontalScroll(
                            scrollState,
                        )
                    }
                )
                .padding(
                    start = DocReaderStyle.codeContentStartPadding,

                    end = DocReaderStyle.codeHorizontalPadding,
                ),
        ) {

            block.lines.forEachIndexed { index, line ->

                key(line.id) {

                    Row(
                        modifier = if (wrap) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier
                        },
                    ) {

                        // Line Number

                        if (showLineNumbers) {

                            Text(
                                text = (startLine + index)
                                    .toString(),
                                modifier = Modifier.width(
                                    lineNumberWidth,
                                ),
                                style = lineNumberStyle,
                                textAlign = TextAlign.End,
                                softWrap = false,
                            )
                        }

                        // Code Line

                        val lineModifier = Modifier
                            .then(
                                if (wrap) {
                                    Modifier.weight(1f)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(
                                start = if (showLineNumbers) {
                                    DocReaderStyle.codeLineNumberSpacing
                                } else {
                                    DocReaderStyle.codeWithoutLineNumberSpacing
                                },
                            )

                        // 保留空白代码行。

                        if (
                            line.inlines.isEmpty() ||
                            line.inlines.all {
                                it.text.isEmpty()
                            }
                        ) {

                            Text(
                                text = " ",
                                modifier = lineModifier,
                                style = codeStyle,
                                softWrap = wrap,
                            )

                        } else {

                            MobileInlineText(
                                inlines = line.inlines,
                                modifier = lineModifier,
                                baseStyle = codeStyle,
                                textAlign = TextAlign.Left,
                                softWrap = wrap,
                                normalizePunctuation = false,
                            )
                        }
                    }
                }
            }
        }
    }
}