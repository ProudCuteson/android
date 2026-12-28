package top.role.android.ui.typography

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.role.android.core.preferences.DocReadingPreset

/**
 * Doc 动态阅读排版配置。
 *
 * 根据用户阅读预设生成实际使用的文字样式及布局参数。
 *
 * 不影响表格、图表及图片本身的布局。
 */
data class DocReadingTypography(
    val preset: DocReadingPreset,
) {

    companion object {

        val Standard = DocReadingTypography(
            preset = DocReadingPreset.Standard,
        )
    }

    // MARK: - Font Scale

    val fontScale: Float
        get() = when (preset) {

            DocReadingPreset.Compact -> 0.85f

            DocReadingPreset.Standard -> 1.0f

            DocReadingPreset.Relaxed -> 1.15f
        }

    // MARK: - Body

    val body: TextStyle
        @Composable
        get() = MaterialTheme.typography.bodyLarge
            .merge(
                scaledStyle(
                    style = DocReaderStyle.body,
                    lineHeightRatio = bodyLineHeight,
                )
            )
            .copy(
                color = MaterialTheme.colorScheme.onSurface,
            )

    // MARK: - Document Header

    val documentTitle: TextStyle
        @Composable
        get() {

            val style = when (preset) {

                DocReadingPreset.Compact ->
                    DocReaderStyle.compactDocumentTitle

                DocReadingPreset.Standard,
                DocReadingPreset.Relaxed ->
                    DocReaderStyle.documentTitle
            }

            return MaterialTheme.typography.headlineMedium
                .merge(style)
                .copy(
                    color = MaterialTheme.colorScheme.onBackground,
                )
        }

    val documentDescription: TextStyle
        @Composable
        get() {

            val style = when (preset) {

                DocReadingPreset.Compact ->
                    DocReaderStyle.compactDocumentDescription

                DocReadingPreset.Standard,
                DocReadingPreset.Relaxed ->
                    DocReaderStyle.documentDescription
            }

            return MaterialTheme.typography.bodyMedium
                .merge(style)
                .copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
        }

    // MARK: - Content Heading

    @Composable
    fun heading(level: Int): TextStyle {

        val baseStyle = when (level) {

            1 -> MaterialTheme.typography.headlineMedium

            2 -> MaterialTheme.typography.headlineSmall

            3 -> MaterialTheme.typography.titleLarge

            else -> MaterialTheme.typography.titleMedium
        }

        return baseStyle
            .merge(
                scaledStyle(
                    style = DocReaderStyle.heading(level),
                    lineHeightRatio = headingLineHeight,
                )
            )
            .copy(
                color = MaterialTheme.colorScheme.onSurface,
            )
    }

    // MARK: - Code Block

    val code: TextStyle
        @Composable
        get() {

            val style = when (preset) {

                DocReadingPreset.Compact ->
                    DocReaderStyle.compactCode

                DocReadingPreset.Standard,
                DocReadingPreset.Relaxed ->
                    DocReaderStyle.code
            }

            return MaterialTheme.typography.bodyMedium
                .merge(style)
                .copy(
                    color = MaterialTheme.colorScheme.onSurface,
                )
        }

    // MARK: - Caption

    val caption: TextStyle
        @Composable
        get() = MaterialTheme.typography.bodySmall
            .merge(
                scaledStyle(
                    style = DocReaderStyle.caption,
                    lineHeightRatio = captionLineHeight,
                )
            )
            .copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

    // MARK: - Quote

    val quote: TextStyle
        @Composable
        get() = MaterialTheme.typography.bodyMedium
            .merge(
                scaledStyle(
                    style = DocReaderStyle.quote,
                    lineHeightRatio = bodyLineHeight,
                )
            )
            .copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

    // MARK: - List

    val list: TextStyle
        @Composable
        get() = body

    // MARK: - Disclosure

    val disclosureTitle: TextStyle
        @Composable
        get() = MaterialTheme.typography.bodyLarge
            .merge(
                scaledStyle(
                    style = DocReaderStyle.disclosureTitle,
                    lineHeightRatio = bodyLineHeight,
                )
            )
            .copy(
                color = MaterialTheme.colorScheme.onSurface,
            )

    // MARK: - Line Height

    val bodyLineHeight: Float
        get() = when (preset) {

            DocReadingPreset.Compact ->
                DocReaderStyle.bodyLineHeight - 0.10f

            DocReadingPreset.Standard ->
                DocReaderStyle.bodyLineHeight

            DocReadingPreset.Relaxed ->
                DocReaderStyle.bodyLineHeight + 0.10f
        }

    val headingLineHeight: Float
        get() = DocReaderStyle.headingLineHeight

    val captionLineHeight: Float
        get() = DocReaderStyle.captionLineHeight

    // MARK: - Block Layout

    val blockSpacing: Dp
        get() = when (preset) {

            DocReadingPreset.Compact ->
                DocReaderStyle.blockSpacing - 4.dp

            DocReadingPreset.Standard,
            DocReadingPreset.Relaxed ->
                DocReaderStyle.blockSpacing
        }

    // MARK: - Disclosure Layout

    val disclosureContentSpacing: Dp
        get() = when (preset) {

            DocReadingPreset.Compact ->
                DocReaderStyle.disclosureContentSpacing - 4.dp

            DocReadingPreset.Standard,
            DocReadingPreset.Relaxed ->
                DocReaderStyle.disclosureContentSpacing
        }

    // MARK: - Style Scaling

    private fun scaledStyle(
        style: TextStyle,
        lineHeightRatio: Float,
    ): TextStyle {

        val fontSize = style.fontSize * fontScale

        return style.copy(
            fontSize = fontSize,
            lineHeight = fontSize * lineHeightRatio,
        )
    }
}

/**
 * 当前 Doc 阅读场景的动态排版配置。
 *
 * 仅由 Doc 阅读入口提供。
 */
val LocalDocReadingTypography = compositionLocalOf {
    DocReadingTypography.Standard
}