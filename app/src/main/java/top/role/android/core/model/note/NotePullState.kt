package top.role.android.core.model.note

data class NotePullState(
    val checkpoint: Long? = null,
    val snapshotAt: Long? = null,
    val cursor: String? = null,
    val isDone: Boolean = true,
)