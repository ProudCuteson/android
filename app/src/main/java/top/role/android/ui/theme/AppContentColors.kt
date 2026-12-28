package top.role.android.ui.theme

import android.graphics.Color as NativeColor

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt

import kotlin.math.roundToInt


/**
 * App 创作内容的统一颜色定义及解析。
 *
 * 适用于：
 *
 * - Slate Doc
 * - Note
 * - Doc Table Cell
 * - Slide Text
 * - Slide Table Cell
 * - Flow
 *
 * 颜色处理原则：
 *
 * 1. 固定颜色保持作者原始设定。
 * 2. 自适应 Token 根据指定的 Light / Dark 环境解析。
 * 3. 缺失颜色由业务组件决定默认值。
 *
 * 与 App 品牌颜色、MaterialTheme 相互独立。
 */
object AppContentColors {

    /*
     * ============================================================
     * Adaptive Color
     * ============================================================
     */

    private data class AdaptiveToken(
        val light: Color,
        val dark: Color,
    )


    /*
     * ============================================================
     * Text Palette
     * ============================================================
     */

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


    /*
     * ============================================================
     * Background Palette
     * ============================================================
     */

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


    /*
     * ============================================================
     * CSS Named Colors
     * ============================================================
     */

    private val namedCssColors = mapOf(

        "black" to "#000000",
        "white" to "#ffffff",

        "red" to "#ff0000",
        "green" to "#008000",
        "blue" to "#0000ff",

        "gray" to "#808080",
        "grey" to "#808080",

        "yellow" to "#ffff00",

        "orange" to "#ffa500",
        "purple" to "#800080",

        "pink" to "#ffc0cb",

        "cyan" to "#00ffff",
        "magenta" to "#ff00ff",
    )


    /*
     * ============================================================
     * CSS Variable
     * ============================================================
     */

    private val cssVariableRegex = Regex(
        """^var\(\s*(--[^,\s)]+)(?:\s*,\s*(.+?))?\s*\)$"""
    )

    private val cssRgbSeparatorRegex = Regex(
        "[,\\s/]+"
    )


    /*
     * ============================================================
     * Public Resolve — Legacy
     * ============================================================
     */

    /**
     * 原有内容颜色解析入口。
     *
     * 保留已有颜色兼容行为。
     *
     * 不依赖 Compose 环境，
     * 可以在 AnnotatedString 等普通函数中调用。
     */
    fun resolve(
        raw: String?,
        isDark: Boolean,
    ): Color? {

        return resolveInternal(
            raw = raw,

            isDark = isDark,

            parseLiteral = ::parseLegacyColor,
        )
    }


    /**
     * 使用当前 App 的深浅色主题。
     *
     * 保留原有 Compose 调用方式。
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


    /*
     * ============================================================
     * Public Resolve — CSS
     * ============================================================
     */

    /**
     * 标准 CSS 内容颜色解析入口。
     *
     * 支持：
     *
     * - 自适应颜色 Token
     * - CSS Variable
     * - CSS 固定颜色
     *
     * 固定颜色不进行主题补偿。
     *
     * Flow 等新的渲染模块优先使用此方法。
     */
    fun resolveCss(
        raw: String?,
        isDark: Boolean,
    ): Color? {

        return resolveInternal(
            raw = raw,

            isDark = isDark,

            parseLiteral = ::resolveLiteral,
        )
    }


    /**
     * 使用当前 App 主题解析 CSS 内容颜色。
     */
    @Composable
    fun resolveCss(
        raw: String?,
    ): Color? {

        return resolveCss(
            raw = raw,

            isDark = LocalTopRoleDarkTheme.current,
        )
    }


    /*
     * ============================================================
     * Public Resolve — Literal
     * ============================================================
     */

    /**
     * 解析 CSS 字面量颜色。
     *
     * 不解析自适应 Token。
     * 不依赖主题环境。
     * 不进行颜色反转或补偿。
     *
     * 支持：
     *
     * - #RGB
     * - #RGBA
     * - #RRGGBB
     * - #RRGGBBAA
     * - rgb()
     * - rgba()
     * - 常见命名颜色
     * - transparent
     */
    fun resolveLiteral(
        raw: String?,
    ): Color? {

        val value = raw
            ?.trim()
            ?.lowercase()
            ?.takeIf {
                it.isNotEmpty()
            }
            ?: return null

        if (value == "transparent") {
            return Color.Transparent
        }

        // Named Color

        namedCssColors[value]?.let { hex ->

            return parseCssHex(hex)
        }

        // HEX

        if (value.startsWith("#")) {

            return parseCssHex(value)
        }

        // RGB / RGBA

        if (
            value.startsWith("rgb(") ||
            value.startsWith("rgba(")
        ) {

            return parseCssRgb(value)
        }

        return null
    }


    /*
     * ============================================================
     * Internal Resolve
     * ============================================================
     */

    /**
     * 公共颜色解析流程。
     *
     * Legacy 和 CSS 共用 Token 解析逻辑，
     * 只在字面量颜色解析方式上存在区别。
     */
    private fun resolveInternal(
        raw: String?,

        isDark: Boolean,

        parseLiteral: (String) -> Color?,
    ): Color? {

        val value = raw
            ?.trim()
            ?.takeIf {
                it.isNotEmpty()
            }
            ?: return null

        /*
         * CSS Variable
         *
         * var(--toolbar-text-color-1)
         *
         * var(--toolbar-text-color-1, #111827)
         */

        val variableMatch =
            cssVariableRegex.matchEntire(value)

        if (variableMatch != null) {

            val token = variableMatch
                .groupValues[1]
                .removePrefix("--")

            val fallback = variableMatch
                .groupValues[2]
                .trim()

            val resolved = resolveToken(
                token = token,

                isDark = isDark,
            )

            if (resolved != null) {

                return resolved
            }

            return parseLiteral(fallback)
        }

        /*
         * Plain Token
         *
         * toolbar-text-color-1
         *
         * --toolbar-text-color-1
         */

        resolveToken(
            token = value.removePrefix("--"),

            isDark = isDark,
        )?.let {

            return it
        }

        /*
         * Literal Color
         */

        return parseLiteral(value)
    }


    /*
     * ============================================================
     * Token Resolve
     * ============================================================
     */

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


    /*
     * ============================================================
     * CSS HEX
     * ============================================================
     */

    /**
     * CSS:
     *
     * #RRGGBBAA
     *
     * Android:
     *
     * #AARRGGBB
     *
     * 这里统一按照 CSS 的定义解析。
     */
    private fun parseCssHex(
        value: String,
    ): Color? {

        if (!value.startsWith("#")) {

            return null
        }

        val digits = value.drop(1)

        if (
            digits.length != 3 &&
            digits.length != 4 &&
            digits.length != 6 &&
            digits.length != 8
        ) {

            return null
        }

        val validDigits = digits.all {

            it in '0'..'9' ||
                    it.lowercaseChar() in 'a'..'f'
        }

        if (!validDigits) {

            return null
        }

        /*
         * 展开 CSS 简写。
         *
         * #RGB  -> #RRGGBB
         * #RGBA -> #RRGGBBAA
         */

        val expanded = when (digits.length) {

            3, 4 -> digits
                .map { "$it$it" }
                .joinToString("")

            else -> digits
        }

        val number = expanded.toLongOrNull(16)
            ?: return null

        val hasAlpha = expanded.length == 8

        val red =
            if (hasAlpha) {

                (number shr 24) and 255L

            } else {

                (number shr 16) and 255L
            }

        val green =
            if (hasAlpha) {

                (number shr 16) and 255L

            } else {

                (number shr 8) and 255L
            }

        val blue =
            if (hasAlpha) {

                (number shr 8) and 255L

            } else {

                number and 255L
            }

        val alpha =
            if (hasAlpha) {

                number and 255L

            } else {

                255L
            }

        return Color(
            NativeColor.argb(
                alpha.toInt(),

                red.toInt(),

                green.toInt(),

                blue.toInt(),
            )
        )
    }


    /*
     * ============================================================
     * CSS RGB / RGBA
     * ============================================================
     */

    /**
     * 支持常见 RGB 表达形式：
     *
     * rgb(255, 0, 0)
     *
     * rgba(255, 0, 0, 0.5)
     *
     * rgb(255 0 0 / 50%)
     */
    private fun parseCssRgb(
        value: String,
    ): Color? {

        if (
            (
                    !value.startsWith("rgb(") &&
                            !value.startsWith("rgba(")
                    ) ||
            !value.endsWith(")")
        ) {

            return null
        }

        val parts = value
            .substringAfter('(')
            .dropLast(1)
            .split(cssRgbSeparatorRegex)
            .filter { it.isNotBlank() }

        if (parts.size !in 3..4) {

            return null
        }

        val red = parseCssComponent(
            token = parts[0],

            divisor = 255.0,
        ) ?: return null

        val green = parseCssComponent(
            token = parts[1],

            divisor = 255.0,
        ) ?: return null

        val blue = parseCssComponent(
            token = parts[2],

            divisor = 255.0,
        ) ?: return null

        val alpha =
            if (parts.size == 4) {

                parseCssComponent(
                    token = parts[3],

                    divisor = 1.0,
                ) ?: return null

            } else {

                1.0
            }

        return Color(
            NativeColor.argb(
                (alpha * 255).roundToInt(),

                (red * 255).roundToInt(),

                (green * 255).roundToInt(),

                (blue * 255).roundToInt(),
            )
        )
    }


    private fun parseCssComponent(
        token: String,

        divisor: Double,
    ): Double? {

        val isPercent = token.endsWith("%")

        val number = token
            .removeSuffix("%")
            .toDoubleOrNull()
            ?.takeIf {
                it.isFinite()
            }
            ?: return null

        val actualDivisor =
            if (isPercent) {

                100.0

            } else {

                divisor
            }

        return (number / actualDivisor)
            .coerceIn(0.0, 1.0)
    }


    /*
     * ============================================================
     * Legacy Literal Color
     * ============================================================
     */

    /**
     * 保留旧版颜色解析行为。
     *
     * 历史内容可能存在 Android 原生格式，
     * 特别是 #AARRGGBB。
     *
     * 暂不强制将旧调用切换为 CSS 格式。
     */
    private fun parseLegacyColor(
        raw: String,
    ): Color? {

        val value = raw.trim()

        if (value.isEmpty()) {

            return null
        }

        // Support #RGB shorthand

        val normalized =
            if (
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

            Color(
                normalized.toColorInt(),
            )

        } catch (_: IllegalArgumentException) {

            null
        }
    }
}