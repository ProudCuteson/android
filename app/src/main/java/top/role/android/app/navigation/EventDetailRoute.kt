package top.role.android.app.navigation

object EventDetailRoute {
    const val publishIdArg = "publishId"

    const val route =
        "event-detail/{$publishIdArg}"

    fun create(
        publishId: String,
    ): String {
        return "event-detail/$publishId"
    }
}