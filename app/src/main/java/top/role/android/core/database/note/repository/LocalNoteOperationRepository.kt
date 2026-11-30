package top.role.android.core.database.note.repository

import androidx.room.withTransaction
import top.role.android.core.database.NoteDatabase
import top.role.android.core.database.note.entity.LocalNoteOperationEntity
import top.role.android.core.model.note.NoteSyncState

class LocalNoteOperationRepository(
    private val database: NoteDatabase,
) {

    private val operationDao = database.localNoteOperationDao()
    private val noteDao = database.localNoteDao()

    companion object {
        const val PENDING = "pending"
        const val PROCESSING = "processing"
        const val COMPLETED = "completed"
        const val FAILED = "failed"
    }

    // MARK: - Create

    suspend fun enqueue(
        operation: LocalNoteOperationEntity,
    ) {
        require(operation.operationId.isNotBlank()) {
            "NOTE_OPERATION_ID_REQUIRED"
        }

        require(operation.localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        require(operation.localNoteId.isNotBlank()) {
            "LOCAL_NOTE_ID_REQUIRED"
        }

        require(operation.remoteNoteId.isNotBlank()) {
            "REMOTE_NOTE_ID_REQUIRED"
        }

        require(operation.type.isNotBlank()) {
            "NOTE_OPERATION_TYPE_REQUIRED"
        }

        require(operation.status == PENDING) {
            "NOTE_OPERATION_INITIAL_STATE_INVALID"
        }

        database.withTransaction {
            val note = noteDao.findById(
                localRoomId = operation.localRoomId,
                localNoteId = operation.localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(note.remoteNoteId == operation.remoteNoteId) {
                "NOTE_OPERATION_REMOTE_ID_MISMATCH"
            }

            require(
                note.syncState == NoteSyncState.Synced.rawValue &&
                        note.pendingSnapshotJson == null
            ) {
                "NOTE_REQUIRES_SYNC_BEFORE_LIFECYCLE"
            }

            val hasUnfinished =
                operationDao.hasUnfinishedOperations(
                    localRoomId = operation.localRoomId,
                    localNoteId = operation.localNoteId,
                    unfinishedStates = listOf(
                        PENDING,
                        PROCESSING,
                        FAILED,
                    ),
                )

            require(!hasUnfinished) {
                "NOTE_HAS_UNFINISHED_OPERATION"
            }

            operationDao.insert(operation)

        }
    }

    // MARK: - Read

    suspend fun findById(
        operationId: String,
    ): LocalNoteOperationEntity? {
        return operationDao.findById(operationId)
    }

    suspend fun findPending(
        localRoomId: String,
        limit: Int = 50,
    ): List<LocalNoteOperationEntity> {

        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        require(limit > 0) {
            "NOTE_OPERATION_LIMIT_INVALID"
        }

        return operationDao.findPending(
            localRoomId = localRoomId,
            pendingState = PENDING,
            limit = limit,
        )
    }

    suspend fun hasUnfinishedOperations(
        localRoomId: String,
        localNoteId: String,
    ): Boolean {
        return operationDao.hasUnfinishedOperations(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
            unfinishedStates = listOf(
                PENDING,
                PROCESSING,
                FAILED,
            ),
        )
    }

    // MARK: - Processing

    suspend fun markProcessing(
        operationId: String,
    ): Boolean {

        return operationDao.markProcessing(
            operationId = operationId,
            pendingState = PENDING,
            processingState = PROCESSING,
            updatedAt = System.currentTimeMillis(),
        ) == 1
    }

    // MARK: - Complete with Note

    /**
     * 在同一个 Room Transaction 中：
     * 1. 验证 Operation 正在执行。
     * 2. 更新本地 Note 的远端状态。
     * 3. 将 Operation 标记为 completed。
     *
     * 不修改正文、localRevision 和 Snapshot。
     */
    suspend fun completeWithNote(
        operationId: String,
        remoteNoteId: String,
        remoteVersion: Long,
        remoteUpdatedAt: Long,
        remoteStatus: String,
        archivedAt: Long?,
        deletedAt: Long?,
    ) {

        require(remoteNoteId.isNotBlank()) {
            "REMOTE_NOTE_ID_REQUIRED"
        }

        require(remoteVersion >= 0) {
            "REMOTE_NOTE_VERSION_INVALID"
        }

        require(remoteUpdatedAt >= 0) {
            "REMOTE_NOTE_UPDATED_AT_INVALID"
        }

        require(remoteStatus in setOf("active", "archived", "deleted")) {
            "REMOTE_NOTE_STATUS_INVALID"
        }

        database.withTransaction {

            val operation = operationDao.findById(
                operationId = operationId,
            ) ?: error("NOTE_OPERATION_NOT_FOUND")

            require(operation.status == PROCESSING) {
                "NOTE_OPERATION_NOT_PROCESSING"
            }

            require(operation.remoteNoteId == remoteNoteId) {
                "NOTE_OPERATION_REMOTE_ID_MISMATCH"
            }

            val note = noteDao.findById(
                localRoomId = operation.localRoomId,
                localNoteId = operation.localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(note.remoteNoteId == remoteNoteId) {
                "NOTE_REMOTE_ID_MISMATCH"
            }

            noteDao.update(
                note.copy(
                    // Lifecycle
                    status = remoteStatus,
                    archivedAt = archivedAt,
                    deletedAt = deletedAt,

                    // Remote Version
                    remoteVersion = remoteVersion,
                    remoteUpdatedAt = remoteUpdatedAt,

                    localUpdatedAt = System.currentTimeMillis(),
                )
            )

            val completed = operationDao.markCompleted(
                operationId = operationId,
                processingState = PROCESSING,
                completedState = COMPLETED,
                updatedAt = System.currentTimeMillis(),
            )

            check(completed == 1) {
                "NOTE_OPERATION_COMPLETE_FAILED"
            }
        }
    }

    // MARK: - Failure

    suspend fun markFailed(
        operationId: String,
        error: String?,
    ): Boolean {

        return operationDao.markFailed(
            operationId = operationId,
            processingState = PROCESSING,
            failedState = FAILED,
            error = error?.take(500),
            updatedAt = System.currentTimeMillis(),
        ) == 1
    }

    // MARK: - Retry

    suspend fun retryFailed(
        operationId: String,
    ): Boolean {

        return operationDao.retryFailed(
            operationId = operationId,
            failedState = FAILED,
            pendingState = PENDING,
            updatedAt = System.currentTimeMillis(),
        ) == 1
    }

    // MARK: - Recovery

    suspend fun recoverInterruptedOperations(
        localRoomId: String,
    ): Int {

        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        return operationDao.recoverInterruptedOperations(
            localRoomId = localRoomId,
            processingState = PROCESSING,
            pendingState = PENDING,
            updatedAt = System.currentTimeMillis(),
        )
    }
}
