package top.role.android.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt

/**
 * App 创作内容的统一颜色定义及解析。
 *
 * 适用于：
 * - Slate Doc
 * - Note
 * - Doc Table Cell
 * - Slide Text
 * - Slide Table Cell
 *
 * 与 App 品牌颜色、MaterialTheme 相互独立。
 */
object AppContentColors {

    private data class AdaptiveToken(
        val light: Color,
        val dark: Color,
    )

    // MARK: - Text Palette

    private val textColors = mapOf(

        "toolbar-text-color-1" to AdaptiveToken(
            light = Color(0xFF111827),
            dark = Color(0xFFF9FAFB),
        ),

        "toolbar-text-color-2" to AdaptiveToken(
            light = Color(0xFF4B5563),
            dark = Color(0xFFD1D5DB),
        ),

        "toolbar-text-color-3" to AdaptiveToken(
            light = Color(0xFFDC2626),
            dark = Color(0xFFF87171),
        ),

        "toolbar-text-color-4" to AdaptiveToken(
            light = Color(0xFFEA580C),
            dark = Color(0xFFFB923C),
        ),

        "toolbar-text-color-5" to AdaptiveToken(
            light = Color(0xFFCA8A04),
            dark = Color(0xFFFACC15),
        ),

        "toolbar-text-color-6" to AdaptiveToken(
            light = Color(0xFF16A34A),
            dark = Color(0xFF4ADE80),
        ),

        "toolbar-text-color-7" to AdaptiveToken(
            light = Color(0xFF2563EB),
            dark = Color(0xFF60A5FA),
        ),

        "toolbar-text-color-8" to AdaptiveToken(
            light = Color(0xFF7C3AED),
            dark = Color(0xFFA78BFA),
        ),
    )

    // MARK: - Background Palette

    private val backgroundColors = mapOf(

        "toolbar-bg-color-1" to AdaptiveToken(
            light = Color(0xFFF3F4F6),
            dark = Color(0xFF374151),
        ),

        "toolbar-bg-color-2" to AdaptiveToken(
            light = Color(0xFFFEE2E2),
            dark = Color(0xFF7F1D1D),
        ),

        "toolbar-bg-color-3" to AdaptiveToken(
            light = Color(0xFFFFEDD5),
            dark = Color(0xFF7C2D12),
        ),

        "toolbar-bg-color-4" to AdaptiveToken(
            light = Color(0xFFFEF3C7),
            dark = Color(0xFF713F12),
        ),

        "toolbar-bg-color-5" to AdaptiveToken(
            light = Color(0xFFDCFCE7),
            dark = Color(0xFF14532D),
        ),

        "toolbar-bg-color-6" to AdaptiveToken(
            light = Color(0xFFDBEAFE),
            dark = Color(0xFF1E3A8A),
        ),

        "toolbar-bg-color-7" to AdaptiveToken(
            light = Color(0xFFEDE9FE),
            dark = Color(0xFF4C1D95),
        ),

        "toolbar-bg-color-8" to AdaptiveToken(
            light = Color(0xFFFCE7F3),
            dark = Color(0xFF831843),
        ),
    )

    // MARK: - CSS Variable

    private val cssVariableRegex = Regex(
        """^var\(\s*(--[^,\s)]+)(?:\s*,\s*([^)]+))?\s*\)$"""
    )

    // MARK: - Resolve

    /**
     * 根据指定颜色环境解析内容颜色。
     *
     * 不依赖 Compose 环境，
     * 可以在 AnnotatedString 等普通函数中调用。
     */
    fun resolve(
        raw: String?,
        isDark: Boolean,
    ): Color? {

        val value = raw
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        // CSS Variable
        val variableMatch =
            cssVariableRegex.matchEntire(value)

        if (variableMatch != null) {

            val token = variableMatch
                .groupValues[1]
                .removePrefix("--")

            val fallback = variableMatch
                .groupValues[2]
                .trim()

            return resolveToken(
                token = token,
                isDark = isDark,
            ) ?: parseColor(fallback)
        }

        // Plain token or --token
        resolveToken(
            token = value.removePrefix("--"),
            isDark = isDark,
        )?.let {
            return it
        }

        // Literal color
        return parseColor(value)
    }

    // MARK: - Compose Resolve

    /**
     * 使用当前 App 的深浅色环境解析颜色。
     */
    @Composable
    fun resolve(
        raw: String?,
    ): Color? {

        return resolve(
            raw = raw,
            isDark = LocalTopRoleDarkTheme.current,
        )
    }

    // MARK: - Token Resolve

    private fun resolveToken(
        token: String,
        isDark: Boolean,
    ): Color? {

        val normalized = token
            .trim()
            .lowercase()

        val adaptive = textColors[normalized]
            ?: backgroundColors[normalized]
            ?: return null

        return if (isDark) {
            adaptive.dark
        } else {
            adaptive.light
        }
    }

    // MARK: - Literal Color

    private fun parseColor(
        raw: String,
    ): Color? {

        val value = raw.trim()

        if (value.isEmpty()) {
            return null
        }

        // Support #RGB shorthand
        val normalized = if (
            value.startsWith("#") &&
            value.length == 4
        ) {
            "#" + value
                .drop(1)
                .map { "$it$it" }
                .joinToString("")
        } else {
            value
        }

        return try {

            Color(normalized.toColorInt())

        } catch (_: IllegalArgumentException) {

            null
        }
    }
}