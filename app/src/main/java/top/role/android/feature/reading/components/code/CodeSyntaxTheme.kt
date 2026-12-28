package top.role.android.feature.reading.components.code

import androidx.compose.ui.graphics.Color

/**
 * 代码阅读专用语法颜色。
 *
 * 不属于作者内容颜色，
 * 不参与内容保存及编辑。
 */
object CodeSyntaxTheme {

    fun foreground(
        kind: CodeSyntaxHighlighter.Kind,
        isDark: Boolean,
        plainColor: Color,
    ): Color {

        return when (kind) {

            CodeSyntaxHighlighter.Kind.Plain ->
                plainColor

            CodeSyntaxHighlighter.Kind.Keyword ->
                if (isDark) {
                    Color(0xFFD8A7FF)
                } else {
                    Color(0xFF7137A8)
                }

            CodeSyntaxHighlighter.Kind.String ->
                if (isDark) {
                    Color(0xFFA8DC9A)
                } else {
                    Color(0xFF246B36)
                }

            CodeSyntaxHighlighter.Kind.Number ->
                if (isDark) {
                    Color(0xFFF4BF83)
                } else {
                    Color(0xFFA14F0B)
                }

            CodeSyntaxHighlighter.Kind.Comment ->
                if (isDark) {
                    Color(0xFFA0A7B2)
                } else {
                    Color(0xFF606A78)
                }
        }
    }
}