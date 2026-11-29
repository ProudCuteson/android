package top.role.android.core.model.note

enum class NoteSyncState(
    val rawValue: String,
) {
    LocalOnly("localOnly"),
    Pending("pending"),
    Syncing("syncing"),
    Synced("synced"),
    Conflict("conflict"),
    Failed("failed");

    companion object {
        fun fromRaw(value: String?): NoteSyncState {
            return entries.firstOrNull {
                it.rawValue == value
            } ?: LocalOnly
        }
    }
}