package top.role.android.ui.chart

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Chart 颜色主题。
 *
 * 负责：
 * - 基础绘制颜色
 * - 默认系列色板
 * - Web 颜色 Token
 * - HEX 颜色解析
 */
@Immutable
internal data class MobileChartTheme(

    val background: Color,
    val panel: Color,
    val border: Color,

    val axis: Color,
    val grid: Color,

    val label: Color,
    val secondaryLabel: Color,

    val series: List<Color>,

    val tokens: Map<String, Color> = emptyMap(),
)

// MARK: - Theme

@Composable
internal fun rememberMobileChartTheme(): MobileChartTheme {

    val colors = MaterialTheme.colorScheme

    /*
     * 根据当前实际使用的 MaterialTheme 判断。
     *
     * 避免直接依赖系统深色模式，
     * 因为 App 自身可能设置了独立主题。
     */
    val isDark = colors.background.luminance() < 0.5f

    return remember(colors, isDark) {

        MobileChartTheme(

            background = colors.background,

            panel = colors.surfaceVariant,

            border = colors.onSurface.copy(
                alpha = 0.12f
            ),

            axis = colors.onSurface.copy(
                alpha = 0.28f
            ),

            grid = colors.onSurface.copy(
                alpha = 0.12f
            ),

            label = colors.onSurface,

            secondaryLabel = colors.onSurfaceVariant,

            series = defaultChartSeriesColors(
                primary = colors.primary,
                isDark = isDark,
            ),

            tokens = chartColorTokens(
                isDark = isDark,
            ),
        )
    }
}

// MARK: - Default Series Palette

private fun defaultChartSeriesColors(
    primary: Color,
    isDark: Boolean,
): List<Color> {

    return if (isDark) {

        listOf(
            primary,
            Color(0xFFC084FC),
            Color(0xFF2DD4BF),
            Color(0xFFFB923C),
            Color(0xFF818CF8),
            Color(0xFF84CC16),
            Color(0xFFF472B6),
        )

    } else {

        listOf(
            primary,
            Color(0xFF9333EA),
            Color(0xFF0D9488),
            Color(0xFFEA580C),
            Color(0xFF4F46E5),
            Color(0xFF65A30D),
            Color(0xFFDB2777),
        )
    }
}

// MARK: - Color Tokens

private fun chartColorTokens(
    isDark: Boolean,
): Map<String, Color> {

    return mapOf(

        // Chart Tokens

        "chart-1" to Color(0xFF86EFAC),

        "chart-2" to Color(0xFF22C55E),

        "chart-3" to Color(0xFF16A34A),

        "chart-4" to Color(0xFF15803D),

        "chart-5" to Color(0xFF166534),

        "chart-11" to if (isDark) {
            Color(0xFFE88224)
        } else {
            Color(0xFFF58F2D)
        },

        // Background

        "background" to if (isDark) {
            Color(0xFF0A0A0A)
        } else {
            Color.White
        },

        "foreground" to if (isDark) {
            Color(0xFFFAFAFA)
        } else {
            Color(0xFF0A0A0A)
        },

        // Card

        "card" to if (isDark) {
            Color(0xFF171717)
        } else {
            Color.White
        },

        "card-foreground" to if (isDark) {
            Color(0xFFFAFAFA)
        } else {
            Color(0xFF0A0A0A)
        },

        // Muted

        "muted-foreground" to if (isDark) {
            Color(0xFFA3A3A3)
        } else {
            Color(0xFF737373)
        },

        // Border

        "border" to if (isDark) {
            Color.White.copy(alpha = 0.10f)
        } else {
            Color(0xFFE5E5E5)
        },

        // Primary

        "primary" to if (isDark) {
            Color(0xFF166534)
        } else {
            Color(0xFF15803D)
        },
    )
}

// MARK: - Series Color

internal fun MobileChartTheme.seriesColor(
    index: Int,
    override: String? = null,
): Color {

    resolveColor(override)?.let {
        return it
    }

    if (series.isEmpty()) {
        return Color.Gray
    }

    return series[
        index.mod(series.size)
    ]
}

// MARK: - Color Resolution

internal fun MobileChartTheme.resolveColor(
    raw: String?,
): Color? {

    val value = raw
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: return null

    val token = normalizeChartColorToken(value)

    tokens[token]?.let {
        return it
    }

    return parseChartHexColor(value)
}

// MARK: - Token Normalization

private fun normalizeChartColorToken(
    raw: String,
): String {

    var value = raw
        .trim()
        .lowercase()

    if (
        value.startsWith("var(") &&
        value.endsWith(")")
    ) {

        value = value
            .substring(4, value.length - 1)
            .trim()
    }

    value = value.removePrefix("--")

    value = value.removePrefix("color-")

    return value
}

// MARK: - HEX Color

private fun parseChartHexColor(
    raw: String,
): Color? {

    var hex = raw
        .trim()
        .removePrefix("#")

    // RGB shorthand: #ABC -> #AABBCC

    if (hex.length == 3) {

        hex = buildString {

            hex.forEach { character ->

                append(character)
                append(character)
            }
        }
    }

    if (hex.length != 6) {
        return null
    }

    if (hex.any {

            it !in '0'..'9' &&
                    it !in 'a'..'f' &&
                    it !in 'A'..'F'

        }
    ) {
        return null
    }

    val rgb = hex.toLongOrNull(16)
        ?: return null

    return Color(
        0xFF000000L or rgb
    )
}