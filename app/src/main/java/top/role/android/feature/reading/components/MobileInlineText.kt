package top.role.android.feature.reading.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

import top.role.android.core.model.content.MobileInline
import top.role.android.ui.theme.AppContentColors
import top.role.android.ui.theme.LocalTopRoleDarkTheme
import top.role.android.ui.typography.DocReaderStyle

@Composable
fun MobileInlineText(
    inlines: List<MobileInline>,
    modifier: Modifier = Modifier,
    baseStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    textAlign: TextAlign = TextAlign.Left,
    softWrap: Boolean = true,
    fontScale: Float = 1f,
    normalizePunctuation: Boolean = true,
) {

    val contentColor =
        if (baseStyle.color != Color.Unspecified) {
            baseStyle.color
        } else {
            LocalContentColor.current
        }

    val isDark = LocalTopRoleDarkTheme.current

    val annotatedText = buildMobileAnnotatedString(
        inlines = inlines,
        defaultColor = contentColor,
        isDark = isDark,
        fontScale = fontScale,
        normalizePunctuation = normalizePunctuation,
    )

    Text(
        text = annotatedText,
        modifier = modifier,
        style = baseStyle.copy(
            textAlign = textAlign,
        ),
        softWrap = softWrap,
    )
}

// MARK: - Annotated String

private fun buildMobileAnnotatedString(
    inlines: List<MobileInline>,
    defaultColor: Color,
    isDark: Boolean,
    fontScale: Float,
    normalizePunctuation: Boolean,
): AnnotatedString {

    val runs = if (normalizePunctuation) {
        normalizeLeadingPunctuation(inlines)
    } else {
        inlines
    }

    return buildAnnotatedString {

        runs.forEach { inline ->

            if (inline.text.isEmpty()) {
                return@forEach
            }

            val start = length

            append(inline.text)

            val end = length

            if (end <= start) {
                return@forEach
            }

            addStyle(
                style = buildInlineSpanStyle(
                    inline = inline,
                    defaultColor = defaultColor,
                    isDark = isDark,
                    fontScale = fontScale,
                ),
                start = start,
                end = end,
            )

            // Link

            inline.link
                ?.href
                ?.takeIf { it.isNotBlank() }
                ?.let { href ->

                    addStringAnnotation(
                        tag = "URL",
                        annotation = href,
                        start = start,
                        end = end,
                    )
                }

            // Mention

            inline.mention
                ?.let { mention ->

                    addStringAnnotation(
                        tag = "MENTION",
                        annotation =
                            "${mention.targetType}:${mention.targetId}",
                        start = start,
                        end = end,
                    )
                }
        }
    }
}

// MARK: - Inline Span Style

private fun buildInlineSpanStyle(
    inline: MobileInline,
    defaultColor: Color,
    isDark: Boolean,
    fontScale: Float,
): SpanStyle {

    val isCode = inline.code == true

    return SpanStyle(

        fontWeight = when (inline.bold) {
            true -> FontWeight.Bold
            false -> FontWeight.Normal
            null -> null
        },

        fontStyle = when (inline.italic) {
            true -> FontStyle.Italic
            false -> FontStyle.Normal
            null -> null
        },

        fontFamily = if (isCode) {
            FontFamily.Monospace
        } else {
            null
        },

        textDecoration = resolveTextDecoration(
            underline = inline.underline == true,
            strikethrough = inline.strikethrough == true,
        ),

        color = AppContentColors.resolve(
            raw = inline.color,
            isDark = isDark,
        ) ?: defaultColor,

        background = resolveInlineBackground(
            inline = inline,
            isDark = isDark,
        ),

        fontSize = resolveInlineFontSize(
            size = inline.fontSize,
            subscript = inline.subscript == true,
            superscript = inline.superscript == true,
            fontScale = fontScale,
        ),

        baselineShift = resolveBaselineShift(
            subscript = inline.subscript == true,
            superscript = inline.superscript == true,
        ),
    )
}

// MARK: - Background

private fun resolveInlineBackground(
    inline: MobileInline,
    isDark: Boolean,
): Color {

    // 作者显式设置的背景颜色优先。

    AppContentColors.resolve(
        raw = inline.bgColor,
        isDark = isDark,
    )?.let {
        return it
    }

    // Inline Code 默认背景。

    if (inline.code == true) {

        return if (isDark) {

            Color.White.copy(
                alpha = DocReaderStyle
                    .inlineCodeDarkBackgroundAlpha,
            )

        } else {

            Color.Black.copy(
                alpha = DocReaderStyle
                    .inlineCodeLightBackgroundAlpha,
            )
        }
    }

    return Color.Unspecified
}

// MARK: - Text Decoration

private fun resolveTextDecoration(
    underline: Boolean,
    strikethrough: Boolean,
): TextDecoration? {

    return when {

        underline && strikethrough -> {

            TextDecoration.combine(
                listOf(
                    TextDecoration.Underline,
                    TextDecoration.LineThrough,
                )
            )
        }

        underline ->
            TextDecoration.Underline

        strikethrough ->
            TextDecoration.LineThrough

        else -> null
    }
}

// MARK: - Baseline Shift

private fun resolveBaselineShift(
    subscript: Boolean,
    superscript: Boolean,
): BaselineShift? {

    return when {

        superscript ->
            BaselineShift.Superscript

        subscript ->
            BaselineShift.Subscript

        else -> null
    }
}

// MARK: - Font Size

private fun resolveInlineFontSize(
    size: Double?,
    subscript: Boolean,
    superscript: Boolean,
    fontScale: Float,
): TextUnit {

    val isScript = subscript || superscript

    val scriptScale = if (isScript) {
        DocReaderStyle.scriptFontScale
    } else {
        1f
    }

    // 作者显式指定字号。

    if (
        size != null &&
        size.isFinite() &&
        size > 0
    ) {

        return (
                size.toFloat() *
                        fontScale *
                        scriptScale
                ).sp
    }

    // 没有显式字号的上下标，
    // 使用父级实际字号的相对比例。

    if (isScript) {

        return DocReaderStyle.scriptFontScale.em
    }

    // 普通文字继承父级 TextStyle。

    return TextUnit.Unspecified
}

// MARK: - Punctuation Normalization

private val leadingPunctuationRegex = Regex(
    "^[，。！？；：、,.!?;:]+"
)

private fun normalizeLeadingPunctuation(
    source: List<MobileInline>,
): List<MobileInline> {

    if (source.isEmpty()) {
        return emptyList()
    }

    val result = mutableListOf<MobileInline>()

    source.forEach { inline ->

        val text = inline.text

        if (text.isEmpty()) {
            return@forEach
        }

        val previous = result.lastOrNull()

        val match = leadingPunctuationRegex.find(text)

        if (
            previous != null &&
            match != null
        ) {

            val punctuation = match.value

            val remaining = text.substring(
                punctuation.length,
            )

            result[result.lastIndex] = previous.copy(
                text = previous.text + punctuation,
            )

            if (remaining.isNotEmpty()) {

                result.add(
                    inline.copy(
                        text = remaining,
                    )
                )
            }

        } else {

            result.add(inline)
        }
    }

    return result
}