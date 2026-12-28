package top.role.android.feature.reading.components.code

/**
 * 阅读器轻量代码语法着色。
 *
 * 仅进行词法识别，不修改原始代码。
 * 不支持的语言直接使用普通文本。
 */
object CodeSyntaxHighlighter {

    enum class Kind {
        Plain,
        Keyword,
        String,
        Number,
        Comment,
    }

    data class Token(
        val text: kotlin.String,
        val kind: Kind,
    )

    private data class Rules(
        val keywords: Set<String> = emptySet(),
        val lineComment: String? = null,
        val blockComment: Pair<String, String>? = null,
        val caseInsensitive: Boolean = false,
        val specialKeyword: String? = null,
    )

    private fun words(value: String): Set<String> =
        value.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .toSet()

    private fun rules(language: String?): Rules? {

        return when (language?.trim()?.lowercase()) {

            // JavaScript / TypeScript

            "js", "jsx", "ts", "tsx",
            "javascript", "typescript" -> Rules(
                keywords = words(
                    """
                    const let var function return if else
                    switch case default for while do
                    break continue import export from as
                    async await try catch finally throw
                    new class extends super this interface
                    type enum implements public private
                    protected readonly string number
                    boolean void any unknown never
                    true false null undefined typeof
                    instanceof in of yield static get set
                    """
                ),
                lineComment = """//.*""",
                blockComment = "/*" to "*/",
            )

            // JSON

            "json" -> Rules(
                keywords = words("true false null"),
            )

            // SQL

            "sql" -> Rules(
                keywords = words(
                    """
                    SELECT FROM WHERE JOIN LEFT RIGHT
                    INNER OUTER FULL CROSS ON AS
                    INSERT INTO VALUES UPDATE SET DELETE
                    CREATE TABLE ALTER DROP ORDER BY
                    GROUP HAVING LIMIT OFFSET AND OR
                    NOT NULL IS DISTINCT ASC DESC UNION
                    COUNT SUM AVG MAX MIN WITH CASE
                    WHEN THEN ELSE END EXISTS IN BETWEEN
                    LIKE TRUE FALSE
                    """
                ),
                lineComment = """--.*""",
                blockComment = "/*" to "*/",
                caseInsensitive = true,
            )

            // Shell

            "bash", "sh", "shell", "zsh" -> Rules(
                keywords = words(
                    """
                    if then else elif fi for while do
                    done case esac function export local
                    return in select until
                    """
                ),
                lineComment = """#.*""",
            )

            // Swift

            "swift" -> Rules(
                keywords = words(
                    """
                    import let var func struct class enum
                    protocol extension init deinit
                    return if else guard switch case
                    default for while repeat in where
                    break continue throw throws rethrows
                    try catch do async await actor
                    nonisolated isolated public private
                    internal fileprivate open static
                    final override mutating nonmutating
                    self Self super nil true false as is
                    some any associatedtype typealias
                    """
                ),
                lineComment = """//.*""",
                blockComment = "/*" to "*/",
            )

            // Kotlin

            "kotlin", "kt", "kts" -> Rules(
                keywords = words(
                    """
                    package import class interface object
                    companion enum data sealed annotation
                    fun val var typealias constructor init
                    return if else when for while do
                    break continue try catch finally throw
                    public private protected internal
                    override abstract open final
                    suspend inline reified operator
                    infix lateinit const by
                    this super is as in out
                    true false null
                    """
                ),
                lineComment = """//.*""",
                blockComment = "/*" to "*/",
            )

            // Python

            "python", "py" -> Rules(
                keywords = words(
                    """
                    def class return if elif else for
                    while break continue import from as
                    try except finally raise with lambda
                    yield async await pass True False None
                    and or not in is global nonlocal
                    assert del
                    """
                ),
                lineComment = """#.*""",
            )

            // HTML / XML

            "html", "xml" -> Rules(
                blockComment = "<!--" to "-->",
                specialKeyword =
                    """</?[\p{L}][\p{L}\p{N}:-]*|/?>|[\p{L}_][\p{L}\p{N}_:-]*(?=\s*=)""",
            )

            // CSS

            "css" -> Rules(
                blockComment = "/*" to "*/",
                specialKeyword =
                    """(?:--)?[A-Za-z_][\w-]*(?=\s*:)""",
            )

            else -> null
        }
    }

    // MARK: - Highlight

    fun highlight(
        lines: List<String>,
        language: String?,
    ): List<List<Token>> {

        val rules = rules(language)
            ?: return lines.map {
                listOf(Token(it, Kind.Plain))
            }

        val patterns = buildList {

            rules.lineComment?.let {
                add("(?<lineComment>$it)")
            }

            rules.blockComment?.let { (start, end) ->

                val open = Regex.escape(start)
                val close = Regex.escape(end)

                add(
                    "(?<blockComment>$open.*?(?:$close|$))"
                )
            }

            add(
                """(?<string>"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`)"""
            )

            add(
                """(?<number>\b(?:0[xX][0-9a-fA-F]+|0[bB][01]+|\d+(?:\.\d+)?(?:[eE][+-]?\d+)?)\b)"""
            )

            rules.specialKeyword?.let {
                add("(?<specialKeyword>$it)")
            }

            add(
                """(?<word>[\p{L}_$][\p{L}\p{N}_$]*)"""
            )
        }

        val regex = Regex(patterns.joinToString("|"))

        var insideBlockComment = false

        return lines.map { line ->

            val tokens = mutableListOf<Token>()

            var cursor = 0

            // 延续上一行尚未结束的块注释。

            if (insideBlockComment) {

                val close = rules.blockComment!!.second

                val end = line.indexOf(close)

                if (end < 0) {
                    return@map listOf(
                        Token(line, Kind.Comment)
                    )
                }

                cursor = end + close.length

                tokens.add(
                    Token(
                        line.substring(0, cursor),
                        Kind.Comment,
                    )
                )

                insideBlockComment = false
            }

            // 识别当前行，保留匹配之间的原始文字。

            for (match in regex.findAll(line, cursor)) {

                val start = match.range.first

                if (start > cursor) {
                    tokens.add(
                        Token(
                            line.substring(cursor, start),
                            Kind.Plain,
                        )
                    )
                }

                val value = match.value

                val kind = when {

                    rules.lineComment != null &&
                            match.groups["lineComment"] != null ->
                        Kind.Comment

                    rules.blockComment != null &&
                            match.groups["blockComment"] != null -> {

                        val (open, close) =
                            rules.blockComment

                        insideBlockComment =
                            !value.removePrefix(open)
                                .endsWith(close)

                        Kind.Comment
                    }

                    match.groups["string"] != null ->
                        Kind.String

                    match.groups["number"] != null ->
                        Kind.Number

                    rules.specialKeyword != null &&
                            match.groups["specialKeyword"] != null ->
                        Kind.Keyword

                    else -> {

                        val word =
                            if (rules.caseInsensitive) {
                                value.uppercase()
                            } else {
                                value
                            }

                        if (word in rules.keywords) {
                            Kind.Keyword
                        } else {
                            Kind.Plain
                        }
                    }
                }

                tokens.add(Token(value, kind))

                cursor = match.range.last + 1
            }

            if (cursor < line.length) {
                tokens.add(
                    Token(
                        line.substring(cursor),
                        Kind.Plain,
                    )
                )
            }

            tokens.ifEmpty {
                listOf(Token(line, Kind.Plain))
            }
        }
    }
}