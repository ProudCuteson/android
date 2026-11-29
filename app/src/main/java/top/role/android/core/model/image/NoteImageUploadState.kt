package top.role.android.core.model.image

enum class NoteImageUploadState(
    val rawValue: String,
) {
    Pending(rawValue = "pending"),
    Uploading(rawValue = "uploading"),
    RemoteReady("remoteReady"),
    Uploaded(rawValue = "uploaded"),
    Failed(rawValue = "failed");

    companion object {
        fun fromRaw(
            value: String?,
        ): NoteImageUploadState? {
            return entries.firstOrNull {
                it.rawValue == value
            }
        }
    }
}