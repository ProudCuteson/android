package top.role.android.core.data.note.sync

data class NoteSyncResult(

    // MARK: - Initial Pull

    val initialPullCount: Int = 0,

    // MARK: - Incremental Pull

    val incrementalPullCount: Int = 0,

    // MARK: - Push

    val pushAttemptedCount: Int = 0,
    val pushSucceededCount: Int = 0,
    val pushFailedCount: Int = 0,

    // MARK: - Completion

    val checkpointCommitted: Boolean = false,

    val errors: List<NoteSyncError> = emptyList(),
)

data class NoteSyncError(
    val operation: NoteSyncOperation,
    val message: String,
)

enum class NoteSyncOperation {
    InitialPull,
    IncrementalPull,
    Push,
}