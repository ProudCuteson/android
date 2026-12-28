package top.role.android.feature.note.editor.richtext

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.role.android.core.model.note.content.BlockContent
import top.role.android.core.model.note.content.BlockLine
import top.role.android.core.model.note.content.BlockMark

@Composable
fun RichTextReadingView(
    content: BlockContent,
    modifier: Modifier = Modifier,
    onChecklistChange: ((lineId: String, checked: Boolean) -> Unit)? = null,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    var number = 0
    var previousNumbered = false

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content.lines.forEach { line ->
            val style = readingLineStyle(line, typography.bodyLarge)
            val text = readingAnnotatedText(line)
            val list = line.list
            val isNumbered = list?.type == "numbered"
            val isChecklist = list?.type == "checkbox"

            val marker = when (list?.type) {
                "bullet" -> "•"
                "numbered" -> {
                    number = if (previousNumbered) {
                        number + 1
                    } else {
                        (list.start ?: 1.0).toInt()
                    }
                    "$number."
                }
                else -> null
            }
            previousNumbered = isNumbered
            if (!isNumbered) number = 0

            val align = when (line.align) {
                "center" -> TextAlign.Center
                "right" -> TextAlign.Right
                "justify" -> TextAlign.Justify
                else -> TextAlign.Start
            }

            if (marker != null || isChecklist) {

                val indent = (list?.indent?.toInt() ?: 0)
                    .coerceIn(
                        0,
                        RichTextTypography.listMaxIndent,
                    )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = RichTextTypography.listIndentWidth *
                                    indent.toFloat(),
                        ),
                    verticalAlignment = Alignment.Top,
                ) {

                    if (isChecklist) {

                        // Checklist 暂时沿用原来的布局。

                        Checkbox(
                            checked = list?.checked == true,

                            onCheckedChange = onChecklistChange?.let { callback ->
                                { checked ->
                                    callback(line.id, checked)
                                }
                            },

                            modifier = Modifier.size(40.dp),
                        )

                    } else {

                        // Bullet 使用较窄的标记区域。
                        // Numbered 保留更宽的空间。

                        val prefix = RichTextTypography.markerPrefix(
                            marker.orEmpty()
                        )

                        val markerWidthPx = RichTextTypography.markerWidthPx(
                            prefix = prefix,
                            style = style,
                            textMeasurer = textMeasurer,
                        )

                        val markerWidth = with(density) {
                            markerWidthPx.toDp()
                        }

                        Text(
                            text = marker.orEmpty(),

                            modifier = Modifier
                                .width(markerWidth)
                                .alignByBaseline(),

                            style = style,

                            color = colors.onSurfaceVariant,

                            softWrap = false,
                        )

                    }

                    Text(
                        text = if (text.isEmpty()) {
                            AnnotatedString(" ")
                        } else {
                            text
                        },

                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isChecklist) {
                                    Modifier.padding(top = 7.dp)
                                } else {
                                    Modifier.alignByBaseline()
                                }
                            ),

                        style = style,

                        color = colors.onSurface,

                        textAlign = align,
                    )
                }

            } else if (text.isEmpty()) {

                Spacer(
                    Modifier.height(12.dp)
                )

            } else {

                Text(
                    text = text,
                    modifier = Modifier.fillMaxWidth(),
                    style = style,
                    color = colors.onSurface,
                    textAlign = align,
                )
            }

        }
    }
}

private fun readingLineStyle(
    line: BlockLine,
    base: TextStyle,
): TextStyle {

    return RichTextTypography.resolve(
        variant = line.variant,
        lineHeight = line.lineHeight,
        base = base,
    )
}

private fun readingAnnotatedText(line: BlockLine): AnnotatedString {
    return buildAnnotatedString {
        line.runs.forEach { run ->
            val mark = run.mark

            if (mark == null) {
                append(run.text)
            } else {
                withStyle(readingSpanStyle(mark)) {
                    append(run.text)
                }
            }
        }
    }
}

private fun readingSpanStyle(mark: BlockMark): SpanStyle {
    val decorations = listOfNotNull(
        TextDecoration.Underline.takeIf { mark.underline == true },
        TextDecoration.LineThrough.takeIf { mark.strikethrough == true },
    )

    return SpanStyle(
        fontWeight = FontWeight.Bold.takeIf { mark.bold == true },
        fontStyle = FontStyle.Italic.takeIf { mark.italic == true },
        textDecoration = decorations
            .takeIf { it.isNotEmpty() }
            ?.let(TextDecoration::combine),

        fontFamily = if (mark.code == true) {
            FontFamily.Monospace
        } else {
            readingFontFamily(mark.fontFamily)
        },

        fontSize = mark.fontSize
            ?.takeIf { it > 0 }
            ?.toFloat()
            ?.sp
            ?: androidx.compose.ui.unit.TextUnit.Unspecified,

        color = readingColor(mark.color) ?: Color.Unspecified,
        background = readingColor(mark.bgColor) ?: Color.Unspecified,

        baselineShift = when {
            mark.subscript == true -> BaselineShift.Subscript
            mark.superscript == true -> BaselineShift.Superscript
            else -> null
        },
    )
}

private fun readingFontFamily(value: String?): FontFamily? {
    return when (value?.lowercase()) {
        "serif" -> FontFamily.Serif
        "sans-serif", "sans" -> FontFamily.SansSerif
        "monospace", "mono" -> FontFamily.Monospace
        "cursive" -> FontFamily.Cursive
        else -> null
    }
}

private fun readingColor(value: String?): Color? {
    if (value.isNullOrBlank()) return null

    return runCatching {
        Color(AndroidColor.parseColor(value))
    }.getOrNull()
}