package top.role.android.feature.reading.components

import android.content.ClipData
import android.content.ClipboardManager

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle

import kotlinx.coroutines.delay

import top.role.android.core.model.content.MobileCodeBlock

import top.role.android.feature.reading.components.code.CodeSyntaxHighlighter
import top.role.android.feature.reading.components.code.CodeSyntaxTheme

import top.role.android.ui.theme.LocalTopRoleDarkTheme
import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography


/**
 * Doc Code Block 阅读组件。
 *
 * - 独立代码排版标准
 * - 轻量语法着色
 * - Light / Dark 颜色适配
 * - 保留原始代码复制
 * - 自动换行或局部横向滚动
 */
@Composable
fun MobileCodeBlockView(
    block: MobileCodeBlock,
    modifier: Modifier = Modifier,
) {

    val context = LocalContext.current

    val typography = LocalDocReadingTypography.current

    val isDark = LocalTopRoleDarkTheme.current

    val colorScheme = MaterialTheme.colorScheme

    val scrollState = rememberScrollState()

    val wrap = block.wrap == true

    val showLineNumbers =
        block.showLineNumbers != false

    // MARK: - Start Line

    val lineCountOffset =
        (block.lines.size - 1).coerceAtLeast(0)

    val startLine = (
            block.startLine
                ?.toDouble()
                ?.takeIf {
                    it.isFinite() &&
                            it >= Int.MIN_VALUE.toDouble() &&
                            it <= Int.MAX_VALUE.toDouble()
                }
                ?.toInt()
                ?: 1
            ).coerceAtMost(
            Int.MAX_VALUE - lineCountOffset
        )

    // MARK: - Source Code

    val sourceLines = remember(block.lines) {

        block.lines.map { line ->

            line.inlines.joinToString("") {
                it.text
            }
        }
    }

    // MARK: - Syntax Tokens

    val tokens = remember(
        sourceLines,
        block.language,
    ) {

        CodeSyntaxHighlighter.highlight(
            lines = sourceLines,
            language = block.language,
        )
    }

    // MARK: - Highlighted Text

    val plainColor = colorScheme.onSurface

    val attributedLines = remember(
        tokens,
        isDark,
        plainColor,
    ) {

        tokens.map { line ->

            buildAnnotatedString {

                for (token in line) {

                    val color =
                        CodeSyntaxTheme.foreground(
                            kind = token.kind,
                            isDark = isDark,
                            plainColor = plainColor,
                        )

                    withStyle(
                        SpanStyle(
                            color = color,
                        )
                    ) {

                        // 仅处理显示，不修改源代码。

                        append(
                            token.text.replace(
                                "\t",
                                "    ",
                            )
                        )
                    }
                }

                // 保留空白代码行。

                if (length == 0) {
                    append(" ")
                }
            }
        }
    }

    // MARK: - Copy State

    var copyVersion by remember(
        block.id,
        sourceLines,
    ) {
        mutableIntStateOf(0)
    }

    val copied = copyVersion > 0

    LaunchedEffect(
        block.id,
        sourceLines,
        copyVersion,
    ) {

        if (copyVersion > 0) {

            delay(
                DocReaderStyle.codeCopyFeedbackDurationMs
            )

            copyVersion = 0
        }
    }

    // MARK: - Typography

    val codeStyle = typography.code

    val lineNumberStyle = codeStyle.copy(
        color = colorScheme
            .onSurfaceVariant
            .copy(
                alpha = DocReaderStyle.codeLineNumberAlpha,
            ),
    )

    // MARK: - Line Number Width

    val lastLine =
        startLine + lineCountOffset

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

    // MARK: - Language Label

    val languageLabel = block.language
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: "Plain text"

    // MARK: - Container

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    DocReaderStyle.codeCornerRadius,
                )
            )
            .background(
                colorScheme.surfaceContainerLow,
            ),
    ) {

        // MARK: - Header

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = DocReaderStyle.codeHorizontalPadding,
                    end = DocReaderStyle.codeHorizontalPadding,
                    top = DocReaderStyle.codeHeaderTopPadding,
                    bottom = DocReaderStyle.codeHeaderBottomPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Text(
                text = languageLabel,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // MARK: - Copy Button

            val copyColor = if (copied) {

                colorScheme.primary

            } else {

                colorScheme.onSurfaceVariant
            }

            Row(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            DocReaderStyle.codeCopyButtonCornerRadius,
                        )
                    )
                    .clickable(
                        role = Role.Button,
                    ) {

                        val clipboard =
                            context.getSystemService(
                                ClipboardManager::class.java
                            )

                        if (clipboard != null) {

                            clipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                    "Code",
                                    sourceLines.joinToString("\n"),
                                )
                            )

                            copyVersion += 1
                        }
                    }
                    .heightIn(
                        min = DocReaderStyle.codeCopyButtonMinHeight,
                    )
                    .padding(
                        horizontal =
                            DocReaderStyle.codeCopyButtonHorizontalPadding,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(
                    DocReaderStyle.codeCopyIconSpacing,
                ),
            ) {

                Icon(
                    imageVector = if (copied) {

                        Icons.Default.Check

                    } else {

                        Icons.Outlined.ContentCopy
                    },
                    contentDescription = null,
                    modifier = Modifier.size(
                        DocReaderStyle.codeCopyIconSize,
                    ),
                    tint = copyColor,
                )

                Text(
                    text = if (copied) {
                        "已复制"
                    } else {
                        "复制"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = copyColor,
                )
            }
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
                    bottom = DocReaderStyle.codeVerticalPadding,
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

                        // MARK: - Line Number

                        if (showLineNumbers) {

                            Text(
                                text = (startLine + index)
                                    .toString(),
                                modifier = Modifier
                                    .width(lineNumberWidth)
                                    .alignByBaseline()
                                    .clearAndSetSemantics { },
                                style = lineNumberStyle,
                                textAlign = TextAlign.End,
                                softWrap = false,
                                maxLines = 1,
                            )
                        }

                        // MARK: - Code Line

                        val lineModifier = Modifier
                            .then(
                                if (wrap) {

                                    Modifier.weight(1f)

                                } else {

                                    Modifier
                                }
                            )
                            .alignByBaseline()
                            .padding(
                                start = if (showLineNumbers) {

                                    DocReaderStyle.codeLineNumberSpacing

                                } else {

                                    DocReaderStyle.codeWithoutLineNumberSpacing
                                },
                            )

                        Text(
                            text = attributedLines[index],
                            modifier = lineModifier,
                            style = codeStyle,
                            textAlign = TextAlign.Left,
                            softWrap = wrap,
                        )
                    }
                }
            }
        }
    }
}