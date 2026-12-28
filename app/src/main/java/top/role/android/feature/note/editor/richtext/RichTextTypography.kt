package top.role.android.feature.note.editor.richtext

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import top.role.android.ui.typography.BlockTypography
import top.role.android.ui.typography.BlockTypographyProfile


/**
 * Note RichText 阅读与编辑的公共排版配置。
 *
 * 基础字号与行高来自 BlockTypography。
 * 不参与内容编辑、保存及同步。
 */
internal object RichTextTypography {

    // MARK: - List Layout

    val listIndentWidth = 16.dp

    const val listMaxIndent = 8

    /**
     * 仅用于展示的列表前缀。
     *
     * 不存储到 BlockContent。
     */
    fun markerPrefix(
        marker: String,
    ): String {

        return if (marker.isEmpty()) {
            ""
        } else {
            "$marker  "
        }
    }

    /**
     * 根据真实字体测量标记及后续间距。
     *
     * 阅读模式用于标记区域宽度。
     * 编辑模式用于悬挂缩进。
     */
    fun markerWidthPx(
        prefix: String,
        style: TextStyle,
        textMeasurer: TextMeasurer,
    ): Float {

        if (prefix.isEmpty()) {
            return 0f
        }

        // 增加测量用字符，避免末尾空格被忽略。
        // 该字符不会出现在实际渲染内容中。

        val layout = textMeasurer.measure(
            text = prefix + "x",
            style = style.copy(
                textAlign = TextAlign.Start,
                textDirection = TextDirection.Ltr,
            ),
            softWrap = false,
            maxLines = 1,
        )

        return layout.getHorizontalPosition(
            offset = prefix.length,
            usePrimaryDirection = true,
        ).coerceAtLeast(0f)
    }

    // MARK: - Line Style

    fun resolve(
        variant: String?,
        lineHeight: Number? = null,
        base: TextStyle,
    ): TextStyle {

        val metrics = BlockTypography.resolve(
            profile = BlockTypographyProfile.Note,
            variant = variant,
        )

        val customLineHeight = lineHeight
            ?.toDouble()
            ?.takeIf {
                it.isFinite() && it > 0
            }
            ?.times(metrics.fontSize)
            ?.toFloat()
            ?.takeIf {
                it.isFinite() && it > 0
            }

        val fontWeight = when (variant) {

            "title", "h1" ->
                FontWeight.Bold

            "h2", "h3" ->
                FontWeight.SemiBold

            else ->
                base.fontWeight
        }

        return base.copy(
            fontSize = metrics.fontSize.toFloat().sp,

            fontWeight = fontWeight,

            lineHeight = (
                    customLineHeight
                        ?: metrics.lineHeight.toFloat()
                    ).sp,
        )
    }
}