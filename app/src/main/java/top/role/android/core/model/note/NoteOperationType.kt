package top.role.android.core.model.note

enum class NoteOperationType(val rawValue: String) {
    Archive("archive"),
    Restore("restore"),
    SoftDelete("softDelete"),
}

enum class NoteOperationState(val rawValue: String) {
    Pending("pending"),
    Processing("processing"),
    Failed("failed"),
    Completed("completed"),
}