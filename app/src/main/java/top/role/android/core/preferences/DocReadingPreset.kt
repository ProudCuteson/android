package top.role.android.core.preferences

/**
 * Doc 阅读排版预设。
 *
 * 具体排版参数由 DocReadingTypography 管理。
 */
enum class DocReadingPreset(
    val storageValue: String,
    val title: String,
    val description: String,
) {

    Compact(
        storageValue = "compact",
        title = "紧凑",
        description = "较小的字号与间距，适合快速浏览。",
    ),

    Standard(
        storageValue = "standard",
        title = "标准",
        description = "均衡的字号与间距，适合日常阅读。",
    ),

    Relaxed(
        storageValue = "relaxed",
        title = "舒展",
        description = "更大的正文文字，阅读更加轻松。",
    );

    companion object {

        fun fromStorage(
            value: String?,
        ): DocReadingPreset {

            return entries.firstOrNull {
                it.storageValue == value
            } ?: Standard
        }
    }
}