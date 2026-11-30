package top.role.android.core.data.note.sync

import java.util.UUID
import kotlinx.coroutines.CancellationException
import top.role.android.core.data.note.NoteRemoteDataSource
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.repository.LocalNoteRepository
import top.role.android.core.model.note.NoteSyncState
import top.role.android.core.database.note.entity.LocalNoteOperationEntity
import top.role.android.core.database.note.repository.LocalNoteOperationRepository

class NoteLifecycleOperationService(
    private val noteRepository: LocalNoteRepository,
    private val operationRepository: LocalNoteOperationRepository,
    private val remoteDataSource: NoteRemoteDataSource,
) {

    companion object {
        const val TYPE_ARCHIVE = "archive"
        const val TYPE_RESTORE = "restore"
        const val TYPE_DELETE = "softDelete"
    }

    // MARK: - Lifecycle Actions

    suspend fun archiveNote(
        localRoomId: String,
        localNoteId: String,
    ) {
        val note = requireCurrentNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )

        require(note.status == "active") {
            "NOTE_NOT_ACTIVE"
        }

        val remoteNoteId = note.remoteNoteId

        if (remoteNoteId == null) {

            noteRepository.archiveLocal(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

        } else {

            enqueueArchive(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
                remoteNoteId = remoteNoteId,
            )
        }
    }

    suspend fun restoreNote(
        localRoomId: String,
        localNoteId: String,
    ) {
        val note = requireCurrentNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )

        require(note.status == "archived") {
            "NOTE_NOT_ARCHIVED"
        }

        val remoteNoteId = note.remoteNoteId

        if (remoteNoteId == null) {

            noteRepository.restoreLocal(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

        } else {

            enqueueRestore(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
                remoteNoteId = remoteNoteId,
            )
        }
    }

    suspend fun deleteNote(
        localRoomId: String,
        localNoteId: String,
    ) {
        val note = requireCurrentNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )

        require(note.status != "deleted") {
            "NOTE_ALREADY_DELETED"
        }

        val remoteNoteId = note.remoteNoteId

        if (remoteNoteId == null) {

            noteRepository.deleteLocal(note)

        } else {

            enqueueDelete(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
                remoteNoteId = remoteNoteId,
            )
        }
    }

    // MARK: - Validation

    private suspend fun requireCurrentNote(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity {

        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        require(localNoteId.isNotBlank()) {
            "LOCAL_NOTE_ID_REQUIRED"
        }

        val note = noteRepository.findNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        ) ?: error("LOCAL_NOTE_NOT_FOUND")

        require(note.syncState != NoteSyncState.Conflict.rawValue) {
            "NOTE_SYNC_CONFLICT_UNRESOLVED"
        }

        return note
    }

    // MARK: - Enqueue

    suspend fun enqueueArchive(
        localRoomId: String,
        localNoteId: String,
        remoteNoteId: String,
    ) {
        enqueue(
            localRoomId,
            localNoteId,
            remoteNoteId,
            TYPE_ARCHIVE,
        )
    }

    suspend fun enqueueRestore(
        localRoomId: String,
        localNoteId: String,
        remoteNoteId: String,
    ) {
        enqueue(
            localRoomId,
            localNoteId,
            remoteNoteId,
            TYPE_RESTORE,
        )
    }

    suspend fun enqueueDelete(
        localRoomId: String,
        localNoteId: String,
        remoteNoteId: String,
    ) {
        enqueue(
            localRoomId,
            localNoteId,
            remoteNoteId,
            TYPE_DELETE,
        )
    }

    private suspend fun enqueue(
        localRoomId: String,
        localNoteId: String,
        remoteNoteId: String,
        type: String,
    ) {
        val now = System.currentTimeMillis()

        operationRepository.enqueue(
            LocalNoteOperationEntity(
                operationId = UUID.randomUUID().toString(),
                localRoomId = localRoomId,
                localNoteId = localNoteId,
                remoteNoteId = remoteNoteId,
                type = type,
                status = LocalNoteOperationRepository.PENDING,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    // MARK: - Process Room

    suspend fun processRoom(
        localRoomId: String,
        limit: Int = 50,
    ) {
        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        require(limit > 0) {
            "NOTE_OPERATION_LIMIT_INVALID"
        }

        // 1. 恢复进程中断的操作。
        operationRepository.recoverInterruptedOperations(
            localRoomId = localRoomId,
        )

        // 2. 获取待执行操作。
        val pending = operationRepository.findPending(
            localRoomId = localRoomId,
            limit = limit,
        )

        // 3. 逐条执行。
        pending.forEach { operation ->

            try {
                processOne(operation.operationId)

            } catch (error: CancellationException) {
                throw error

            } catch (_: Exception) {
                // 单个操作失败不阻断其他操作。
            }
        }
    }

    // MARK: - Process One

    private suspend fun processOne(
        operationId: String,
    ) {

        // 1. 原子领取任务。
        val claimed = operationRepository.markProcessing(
            operationId = operationId,
        )

        if (!claimed) return

        val operation = operationRepository.findById(
            operationId = operationId,
        ) ?: return

        try {

            // 2. 调用对应 Lifecycle API。
            val response = when (operation.type) {

                TYPE_ARCHIVE -> {
                    remoteDataSource.archiveNote(
                        noteId = operation.remoteNoteId,
                    ).getOrThrow()
                }

                TYPE_RESTORE -> {
                    remoteDataSource.restoreNote(
                        noteId = operation.remoteNoteId,
                    ).getOrThrow()
                }

                TYPE_DELETE -> {
                    remoteDataSource.softDeleteNote(
                        noteId = operation.remoteNoteId,
                    ).getOrThrow()
                }

                else -> error(
                    "NOTE_OPERATION_TYPE_UNSUPPORTED: ${operation.type}"
                )
            }

            // 3. 验证远端返回身份。
            val remote = response.note

            require(remote.id == operation.remoteNoteId) {
                "NOTE_OPERATION_REMOTE_ID_MISMATCH"
            }

            // 4. 本地 Note 与 Operation 原子提交。
            operationRepository.completeWithNote(
                operationId = operationId,
                remoteNoteId = remote.id,
                remoteVersion = remote.version.toLong(),
                remoteUpdatedAt = remote.updatedAt.toLong(),
                remoteStatus = remote.status,
                archivedAt = remote.archivedAt?.toLong(),
                deletedAt = remote.deletedAt?.toLong(),
            )

        } catch (error: CancellationException) {
            throw error

        } catch (error: Exception) {

            // 保留操作记录，等待后续重试。
            operationRepository.markFailed(
                operationId = operationId,
                error = error.message,
            )

            throw error
        }
    }

    // MARK: - Unfinished Operations

    /**
     * 判断指定 Note 是否仍有未完成的生命周期操作。
     *
     * pending / processing / failed 均视为未完成。
     */
    suspend fun hasUnfinishedOperations(
        localRoomId: String,
        localNoteId: String,
    ): Boolean {
        return operationRepository.hasUnfinishedOperations(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    // MARK: - Retry

    suspend fun retry(
        operationId: String,
    ): Boolean {
        return operationRepository.retryFailed(
            operationId = operationId,
        )
    }
}
