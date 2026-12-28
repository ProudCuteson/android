package top.role.android.feature.note.editor.richtext

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.ExpandPolicy
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.insert

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity

import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RichTextEditorField(
    editor: RichTextEditorState,
    readOnly: Boolean = false,
    minHeight: Dp = 240.dp,
) {

    val colors = MaterialTheme.colorScheme

    val density = LocalDensity.current

    val textMeasurer = rememberTextMeasurer()

    // MARK: - Base Typography

    val baseStyle = RichTextTypography.resolve(
        variant = "paragraph",
        base = MaterialTheme.typography.bodyLarge,
    ).copy(
        color = colors.onSurface,
    )

    val markerColor = colors.onSurfaceVariant

    val metaSnapshot = editor.lines.toList()

    // MARK: - Output Transformation

    val display = remember(
        metaSnapshot,
        baseStyle,
        markerColor,
        density,
        textMeasurer,
    ) {

        OutputTransformation {

            // ----------------------------------------
            // 1. 获取原始文字及段落位置
            // ----------------------------------------

            val lines = asCharSequence()
                .toString()
                .split('\n')

            var offset = 0

            val positions = lines.map { line ->

                val start = offset

                offset += line.length + 1

                start
            }

            // ----------------------------------------
            // 2. 构建显示用列表标记
            // ----------------------------------------

            val markers = mutableListOf<String>()

            var sequence = 0

            var previousNumbered = false

            lines.forEachIndexed { index, _ ->

                val list =
                    metaSnapshot.getOrNull(index)?.list

                val isNumbered =
                    list?.type == "numbered"

                val marker = when (list?.type) {

                    "bullet" -> "•"

                    "numbered" -> {

                        sequence = if (previousNumbered) {

                            if (sequence < Int.MAX_VALUE) {
                                sequence + 1
                            } else {
                                sequence
                            }

                        } else {

                            (list.start ?: 1.0).toInt()
                        }

                        "$sequence."
                    }

                    "checkbox" -> {

                        if (list.checked == true) {
                            "☑"
                        } else {
                            "☐"
                        }
                    }

                    else -> ""
                }

                previousNumbered = isNumbered

                if (!isNumbered) {
                    sequence = 0
                }

                markers += RichTextTypography.markerPrefix(
                    marker
                )
            }

            // ----------------------------------------
            // 3. 插入显示前缀
            // ----------------------------------------

            // 从后向前插入，避免原位置失效。
            // 不修改原始 TextFieldState。

            for (index in lines.indices.reversed()) {

                val prefix = markers[index]

                if (prefix.isNotEmpty()) {

                    insert(
                        positions[index],
                        prefix,
                    )
                }
            }

            // ----------------------------------------
            // 4. 应用显示文字排版
            // ----------------------------------------

            var displayStart = 0

            lines.forEachIndexed { index, line ->

                val meta = metaSnapshot.getOrNull(index)

                val prefix = markers[index]

                val bodyStart =
                    displayStart + prefix.length

                val bodyEnd =
                    bodyStart + line.length

                // ParagraphStyle 覆盖完整段落，
                // 包括存在的换行符。

                val paragraphEnd = bodyEnd +
                        if (index < lines.lastIndex) 1 else 0

                val lineStyle =
                    RichTextTypography.resolve(
                        variant = meta?.variant,
                        lineHeight = meta?.lineHeight,
                        base = baseStyle,
                    )

                // ------------------------------------
                // 5. Paragraph Alignment
                // ------------------------------------

                val align = when (meta?.align) {

                    "center" ->
                        TextAlign.Center

                    "right" ->
                        TextAlign.Right

                    "justify" ->
                        TextAlign.Justify

                    "left" ->
                        TextAlign.Left

                    else ->
                        TextAlign.Unspecified
                }

                // ------------------------------------
                // 6. List Hanging Indent
                // ------------------------------------

                val textIndent = if (prefix.isNotEmpty()) {

                    val depth = (
                            meta?.list?.indent?.toInt()
                                ?: 0
                            ).coerceIn(
                            0,
                            RichTextTypography.listMaxIndent,
                        )

                    val indentPx = with(density) {

                        (
                                RichTextTypography.listIndentWidth *
                                        depth.toFloat()
                                ).toPx()
                    }

                    val markerWidthPx =
                        RichTextTypography.markerWidthPx(
                            prefix = prefix,
                            style = lineStyle,
                            textMeasurer = textMeasurer,
                        )

                    with(density) {

                        TextIndent(
                            firstLine = indentPx.toSp(),

                            restLine = (
                                    indentPx + markerWidthPx
                                    ).toSp(),
                        )
                    }

                } else {

                    null
                }

                // ------------------------------------
                // 7. Paragraph Style
                // ------------------------------------

                if (paragraphEnd > displayStart) {

                    addStyle(
                        ParagraphStyle(
                            textAlign = align,

                            lineHeight =
                                lineStyle.lineHeight,

                            textIndent =
                                textIndent,
                        ),

                        TextRange(
                            displayStart,
                            paragraphEnd,
                        ),

                        ExpandPolicy.InsideOnly,
                    )
                }

                // ------------------------------------
                // 8. Variant Text Style
                // ------------------------------------

                val variantStyle = when (meta?.variant) {

                    "title", "h1", "h2", "h3" -> {

                        SpanStyle(
                            fontSize = lineStyle.fontSize,

                            fontWeight = lineStyle.fontWeight,
                        )
                    }

                    "small", "caption" -> {

                        SpanStyle(
                            fontSize = lineStyle.fontSize,
                        )
                    }

                    else -> null
                }

                if (
                    variantStyle != null &&
                    bodyEnd > bodyStart
                ) {

                    addStyle(
                        variantStyle,

                        TextRange(
                            bodyStart,
                            bodyEnd,
                        ),

                        ExpandPolicy.InsideOnly,
                    )
                }

                // ------------------------------------
                // 9. List Marker Style
                // ------------------------------------

                if (prefix.isNotEmpty()) {

                    addStyle(
                        lineStyle.toSpanStyle().copy(
                            color = markerColor,
                        ),

                        TextRange(
                            displayStart,
                            bodyStart,
                        ),

                        ExpandPolicy.InsideOnly,
                    )
                }

                // 下一段显示位置。

                displayStart = paragraphEnd
            }
        }
    }

    // MARK: - Editor

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
    ) {

        BasicTextField(
            state = editor.field,

            readOnly = readOnly,

            outputTransformation = display,

            modifier = Modifier
                .fillMaxWidth()
                .heightIn(
                    min = minHeight,
                )
                .focusRequester(
                    editor.focusRequester,
                ),

            textStyle = baseStyle,

            cursorBrush = SolidColor(
                colors.primary,
            ),

            lineLimits =
                TextFieldLineLimits.MultiLine(),

            decorator = { inner ->

                Box(
                    Modifier.fillMaxWidth()
                ) {

                    if (editor.field.text.isEmpty()) {

                        Text(
                            text = "开始输入……",

                            style = baseStyle,

                            color = colors.onSurfaceVariant,
                        )
                    }

                    inner()
                }
            },
        )
    }
}