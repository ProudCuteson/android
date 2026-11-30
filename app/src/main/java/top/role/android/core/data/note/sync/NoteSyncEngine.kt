// Service 负责决定如何处理，
// Repository 负责保证本地事务的正确性，
// SyncEngine 负责实际执行远端任务。

package top.role.android.core.data.note.sync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

import top.role.android.core.data.note.NoteRemoteDataSource
import top.role.android.core.data.note.NotePullMerger
import top.role.android.core.database.note.repository.LocalNoteRepository
import top.role.android.core.model.note.PersistedNoteSyncSnapshot
import top.role.android.core.storage.NoteSyncCheckpointStorage

class NoteSyncEngine(
    private val noteRepository: LocalNoteRepository,
    private val remoteDataSource: NoteRemoteDataSource,
    private val snapshotBuilder: NoteSyncSnapshotBuilder,
    private val pullMerger: NotePullMerger,
    private val checkpointStorage: NoteSyncCheckpointStorage,
    private val lifecycleService: NoteLifecycleOperationService,
    private val json: Json,
) {

    private val syncMutex = Mutex()

    // MARK: - Public Sync

    /**
     * 统一 Room 同步入口。
     *
     * 1. Pull
     * 2. Lifecycle
     * 3. Push
     */
    suspend fun syncRoom(
        localRoomId: String,
        localOwnerUserId: String,
        limit: Int = 50,
    ) = syncMutex.withLock {

        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        require(localOwnerUserId.isNotBlank()) {
            "LOCAL_OWNER_USER_ID_REQUIRED"
        }

        require(limit in 1..100) {
            "NOTE_SYNC_LIMIT_INVALID"
        }

        // 1. Pull 远端变化。
        pullRoom(
            localRoomId = localRoomId,
            localOwnerUserId = localOwnerUserId,
            limit = limit,
        )

        // 2. 执行生命周期操作。
        lifecycleService.processRoom(
            localRoomId = localRoomId,
            limit = limit,
        )

        // 3. Push 本地变化。
        pushRoomInternal(
            localRoomId = localRoomId,
            limit = limit,
        )
    }

    // MARK: - Pull

    /**
     * 首次同步使用全量 Pull。
     * 后续使用增量 Pull。
     */
    private suspend fun pullRoom(
        localRoomId: String,
        localOwnerUserId: String,
        limit: Int,
    ) {

        val checkpoint = checkpointStorage.getCheckpoint(
            localOwnerUserId = localOwnerUserId,
        )

        if (checkpoint == null) {

            pullInitial(
                localRoomId = localRoomId,
                localOwnerUserId = localOwnerUserId,
            )

        } else {

            pullIncremental(
                localRoomId = localRoomId,
                localOwnerUserId = localOwnerUserId,
                checkpoint = checkpoint,
                limit = limit,
            )
        }
    }

    // MARK: - Initial Full Pull

    /**
     * 首次全量 Pull。
     *
     * 只有完整获取并合并成功后，
     * 才初始化 Checkpoint。
     */

    private suspend fun pullInitial(
        localRoomId: String,
        localOwnerUserId: String,
    ) {
        // 1. 获取远端全量快照。
        val response = remoteDataSource.pullNotes()
            .getOrThrow()

        // 2. 先完成本地数据写入。
        pullMerger.mergePage(
            localRoomId = localRoomId,
            remoteNotes = response.notes,
        )

        // 3. 本地合并成功后，才能提交 pulledAt。
        checkpointStorage.saveCheckpoint(
            localOwnerUserId = localOwnerUserId,
            checkpoint = response.pulledAt,
        )
    }

    // MARK: - Incremental Pull

    /**
     * 增量 Pull。
     *
     * 固定 snapshotAt，
     * 使用 cursor 获取完整分页。
     *
     * Checkpoint 仅在全部页面成功后提交。
     */

    private suspend fun pullIncremental(
        localRoomId: String,
        localOwnerUserId: String,
        checkpoint: Double,
        limit: Int,
    ) {
        var cursor: String? = null
        var snapshotAt: Double? = null

        var completedCheckpoint: Double? = null

        while (true) {

            val response = remoteDataSource.pullNoteChanges(
                checkpoint = checkpoint,
                snapshotAt = snapshotAt,
                cursor = cursor,
                limit = limit,
            ).getOrThrow()

            // 固定本次任务的 snapshotAt。
            if (snapshotAt == null) {
                snapshotAt = response.snapshotAt
            } else {
                require(response.snapshotAt == snapshotAt) {
                    "NOTE_PULL_SNAPSHOT_CHANGED"
                }
            }

            // 合并当前页。
            pullMerger.mergePage(
                localRoomId = localRoomId,
                remoteNotes = response.changes,
            )

            // 全部分页完成后，记录最终 checkpoint。
            if (response.isDone) {
                completedCheckpoint = response.nextCheckpoint
                break
            }

            val nextCursor = requireNotNull(
                response.continueCursor
            ) {
                "NOTE_PULL_CURSOR_MISSING"
            }

            require(nextCursor.isNotBlank()) {
                "NOTE_PULL_CURSOR_EMPTY"
            }

            require(nextCursor != cursor) {
                "NOTE_PULL_CURSOR_NOT_ADVANCING"
            }

            cursor = nextCursor
        }

        // 只有完整处理成功，才提交进度。
        val finalCheckpoint = requireNotNull(
            completedCheckpoint
        ) {
            "NOTE_PULL_CHECKPOINT_MISSING"
        }

        checkpointStorage.saveCheckpoint(
            localOwnerUserId = localOwnerUserId,
            checkpoint = finalCheckpoint,
        )
    }

    // MARK: - Push

    private suspend fun pushRoomInternal(
        localRoomId: String,
        limit: Int,
    ) {

        // 1. 恢复中断的 Push。
        noteRepository.recoverInterruptedSyncs(
            localRoomId = localRoomId,
        )

        // 2. 获取待同步 Note。
        val pendingNotes = noteRepository.findNotesToSync(
            localRoomId = localRoomId,
            limit = limit,
        )

        // 3. 逐条提交。
        pendingNotes.forEach { note ->

            try {

                // 生命周期操作未完成时，
                // 暂不提交正文。
                if (
                    lifecycleService.hasUnfinishedOperations(
                        localRoomId = localRoomId,
                        localNoteId = note.localNoteId,
                    )
                ) {
                    return@forEach
                }

                pushNote(
                    localRoomId = localRoomId,
                    localNoteId = note.localNoteId,
                )

            } catch (error: CancellationException) {
                throw error

            } catch (_: Exception) {
                // 单条 Note 失败不影响其他 Note。
            }
        }
    }

    // MARK: - Push One

    private suspend fun pushNote(
        localRoomId: String,
        localNoteId: String,
    ) {

        // 1. 重新读取最新本地状态。
        val current = noteRepository.findNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        ) ?: return

        var submittedRevision: Long? = null

        try {

            // 2. 恢复已有快照，或构建新快照。
            val snapshot: PersistedNoteSyncSnapshot

            if (!current.pendingSnapshotJson.isNullOrBlank()) {

                snapshot = json.decodeFromString(
                    current.pendingSnapshotJson
                )

                submittedRevision = requireNotNull(
                    current.submittedRevision
                ) {
                    "NOTE_SUBMITTED_REVISION_MISSING"
                }

            } else {

                val prepared = snapshotBuilder.build(current)

                val snapshotJson = json.encodeToString(
                    prepared
                )

                // 3. 持久化提交快照。
                val submitted = noteRepository.markSubmitted(
                    localRoomId = localRoomId,
                    localNoteId = localNoteId,
                    expectedRevision = current.localRevision,
                    snapshotJson = snapshotJson,
                )

                submittedRevision = submitted.submittedRevision
                    ?: error("NOTE_SUBMITTED_REVISION_MISSING")

                snapshot = prepared
            }

            // 4. 调用远端 Push。
            val response = remoteDataSource.upsertNote(
                snapshot = snapshot,
            ).getOrThrow()

            val remote = response.note

            // 5. 确认提交 Revision。
            val revision = requireNotNull(
                submittedRevision
            ) {
                "NOTE_SUBMITTED_REVISION_MISSING"
            }

            // 6. 更新本地同步状态。
            noteRepository.markSyncSucceeded(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
                remoteNoteId = remote.id,
                remoteVersion = remote.version.toLong(),
                remoteUpdatedAt = remote.updatedAt.toLong(),
                submittedRevision = revision,
            )

        } catch (error: CancellationException) {
            throw error

        } catch (error: Exception) {

            // 保留持久化快照，
            // 下次恢复时继续提交同一份快照。
            submittedRevision?.let { revision ->

                noteRepository.markSyncFailed(
                    localRoomId = localRoomId,
                    localNoteId = localNoteId,
                    submittedRevision = revision,
                    errorMessage = error.message,
                )
            }

            throw error
        }
    }
}