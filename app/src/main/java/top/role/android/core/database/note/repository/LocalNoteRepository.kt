package top.role.android.core.database.note.repository

import androidx.room.withTransaction
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import top.role.android.core.database.NoteDatabase
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.model.note.NoteSyncState

class LocalNoteRepository(
    private val database: NoteDatabase,
) {

    private val roomDao = database.localRoomDao()
    private val noteDao = database.localNoteDao()
    private val imageDao = database.localNoteImageDao()

    companion object {
        val SYNC_LOCAL_ONLY = NoteSyncState.LocalOnly.rawValue
        val SYNC_PENDING = NoteSyncState.Pending.rawValue
        val SYNC_SYNCING = NoteSyncState.Syncing.rawValue
        val SYNCED = NoteSyncState.Synced.rawValue
        val SYNC_CONFLICT = NoteSyncState.Conflict.rawValue
        val SYNC_FAILED = NoteSyncState.Failed.rawValue
    }

    // MARK: - Create

    suspend fun createNote(
        note: LocalNoteEntity,
    ) {
        database.withTransaction {
            requireRoomExists(note.localRoomId)

            require(note.localRevision >= 0) {
                "LOCAL_REVISION_INVALID"
            }

            noteDao.insert(note)
        }
    }

    suspend fun getOrCreateDayOnlyNote(
        localRoomId: String,
        dayKey: String,
    ): LocalNoteEntity {

        require(localRoomId.isNotBlank())
        require(dayKey.isNotBlank())

        return database.withTransaction {

            val existing = noteDao.findDayOnlyNote(
                localRoomId = localRoomId,
                dayKey = dayKey,
            )

            if (existing != null) {
                return@withTransaction existing
            }

            val now = System.currentTimeMillis()

            val note = newNote(
                localRoomId = localRoomId,
                dayKey = dayKey,
                onlyDay = true,
                now = now,
            )

            noteDao.insert(note)

            note
        }
    }

    suspend fun createDatedNote(
        localRoomId: String,
        dayKey: String,
    ): LocalNoteEntity {

        require(localRoomId.isNotBlank())
        require(dayKey.isNotBlank())

        return database.withTransaction {

            requireRoomExists(localRoomId)

            val note = newNote(
                localRoomId = localRoomId,
                dayKey = dayKey,
                onlyDay = false,
                now = System.currentTimeMillis(),
            )

            noteDao.insert(note)

            note
        }
    }

    suspend fun createNormalNote(
        localRoomId: String,
    ): LocalNoteEntity {

        require(localRoomId.isNotBlank())

        return database.withTransaction {

            requireRoomExists(localRoomId)

            val note = newNote(
                localRoomId = localRoomId,
                dayKey = null,
                onlyDay = false,
                now = System.currentTimeMillis(),
            )

            noteDao.insert(note)

            note
        }
    }

    private fun newNote(
        localRoomId: String,
        dayKey: String?,
        onlyDay: Boolean,
        now: Long,
    ): LocalNoteEntity {

        return LocalNoteEntity(
            localNoteId = UUID.randomUUID().toString(),
            localRoomId = localRoomId,

            remoteNoteId = null,
            clientKey = UUID.randomUUID().toString(),

            dayKey = dayKey,
            onlyDay = onlyDay,

            title = "",
            text = "",
            contentJson = null,
            mediaJson = null,
            pinned = false,

            status = "active",

            localRevision = 0,
            submittedRevision = null,

            remoteVersion = null,
            remoteUpdatedAt = null,

            pendingSnapshotJson = null,
            pendingSnapshotBaseVersion = null,
            conflictSnapshotJson = null,

            syncState = "localOnly",
            lastSyncError = null,

            localUpdatedAt = now,
        )
    }

    // MARK: - Read

    suspend fun findNote(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity? {

        return noteDao.findById(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    suspend fun findDayOnlyNote(
        localRoomId: String,
        dayKey: String,
    ): LocalNoteEntity? {

        return noteDao.findDayOnlyNote(
            localRoomId = localRoomId,
            dayKey = dayKey,
        )
    }

    suspend fun findByRemoteNoteId(
        localRoomId: String,
        remoteNoteId: String,
    ): LocalNoteEntity? {

        return noteDao.findByRemoteNoteId(
            localRoomId = localRoomId,
            remoteNoteId = remoteNoteId,
        )
    }

    suspend fun findByClientKey(
        localRoomId: String,
        clientKey: String,
    ): LocalNoteEntity? {

        return noteDao.findByClientKey(
            localRoomId = localRoomId,
            clientKey = clientKey,
        )
    }

    fun observeNote(
        localRoomId: String,
        localNoteId: String,
    ): Flow<LocalNoteEntity?> {

        return noteDao.observeById(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    fun observeNotesByRoom(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.observeByRoom(localRoomId)
    }

    fun observeLocalRevisions(
        localRoomId: String,
    ): Flow<Map<String, Long>> {

        return observeNotesByRoom(localRoomId)
            .map { notes ->
                notes.associate { note ->
                    note.localNoteId to note.localRevision
                }
            }
            .distinctUntilChanged()
    }

    fun observeNotesByStatus(
        localRoomId: String,
        status: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.observeByRoomAndStatus(
            localRoomId = localRoomId,
            status = status,
        )
    }

    suspend fun countByRoom(
        localRoomId: String,
    ): Int {

        return noteDao.countByRoom(localRoomId)
    }

    // MARK: - Life Cycle Local

    suspend fun archiveLocal(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity {

        return database.withTransaction {

            val note = requireGuestLifecycleNote(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

            require(note.status == "active") {
                "NOTE_NOT_ACTIVE"
            }

            val now = System.currentTimeMillis()

            val updated = note.copy(
                status = "archived",
                archivedAt = now,
                localUpdatedAt = now,
            )

            noteDao.update(updated)

            updated
        }
    }

    suspend fun restoreLocal(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity {

        return database.withTransaction {

            val note = requireGuestLifecycleNote(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

            require(note.status == "archived") {
                "NOTE_NOT_ARCHIVED"
            }

            val updated = note.copy(
                status = "active",
                archivedAt = null,
                localUpdatedAt = System.currentTimeMillis(),
            )

            noteDao.update(updated)

            updated
        }
    }

    suspend fun deleteLocal(
        note: LocalNoteEntity,
    ) {

        database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = note.localRoomId,
                localNoteId = note.localNoteId,
            ) ?: return@withTransaction

            require(
                existing.clientKey == note.clientKey
            ) {
                "LOCAL_NOTE_CLIENT_KEY_CHANGED"
            }

            require(
                existing.remoteNoteId == null &&
                        existing.submittedRevision == null &&
                        existing.pendingSnapshotJson == null &&
                        existing.syncState == SYNC_LOCAL_ONLY
            ) {
                "NOTE_REQUIRES_REMOTE_DELETE"
            }

            // 仅删除尚未提交过的本地 Note 主体。
            // 图片记录及文件由 Image 层处理。

            noteDao.deleteById(
                localRoomId = existing.localRoomId,
                localNoteId = existing.localNoteId,
            )
        }
    }

    // MARK: - Day Home

    fun observeMonthNotesForDayHome(
        localRoomId: String,
        startDayKey: String,
        endDayKeyExclusive: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.observeMonthNotesForDayHome(
            localRoomId = localRoomId,
            startDayKey = startDayKey,
            endDayKeyExclusive = endDayKeyExclusive,
        )
    }

    // MARK: - Library

    fun observeRecentNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.observeRecentNotes(
            localRoomId = localRoomId,
        )
    }

    fun observePinnedNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.observePinnedNotes(
            localRoomId = localRoomId,
        )
    }

    fun observeDiaryNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.observeDiaryNotes(
            localRoomId = localRoomId,
        )
    }

    fun observeArchivedNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.observeArchivedNotes(
            localRoomId = localRoomId,
        )
    }

    // MARK: - Search

    fun searchNotes(
        localRoomId: String,
        query: String,
    ): Flow<List<LocalNoteEntity>> {

        return noteDao.searchNotes(
            localRoomId = localRoomId,
            query = query.trim(),
        )
    }

    // MARK: - Update

    suspend fun updateNote(
        note: LocalNoteEntity,
    ) {

        database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = note.localRoomId,
                localNoteId = note.localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(existing.localRoomId == note.localRoomId) {
                "LOCAL_NOTE_ROOM_IDENTITY_CHANGED"
            }

            require(existing.clientKey == note.clientKey) {
                "LOCAL_NOTE_CLIENT_KEY_CHANGED"
            }

            require(note.localRevision >= existing.localRevision) {
                "LOCAL_REVISION_MOVED_BACKWARDS"
            }

            noteDao.update(note)
        }
    }

    suspend fun updateRichContent(
        note: LocalNoteEntity,
        title: String,
        text: String,
        contentJson: String,
    ): LocalNoteEntity {

        require(contentJson.isNotBlank()) {
            "NOTE_CONTENT_JSON_REQUIRED"
        }

        return updateLocalNote(note) {
            copy(
                title = title,
                text = text,
                contentJson = contentJson,
            )
        }
    }

    suspend fun setPinned(
        note: LocalNoteEntity,
        pinned: Boolean,
    ): LocalNoteEntity {

        return updateLocalNote(note) {
            copy(pinned = pinned)
        }
    }

    suspend fun setPlacement(
        note: LocalNoteEntity,
        dayKey: String?,
        onlyDay: Boolean = false,
    ): LocalNoteEntity {

        require(!onlyDay || dayKey != null) {
            "DAY_ONLY_REQUIRES_DAY_KEY"
        }

        return updateLocalNote(note) {
            copy(
                dayKey = dayKey,
                onlyDay = onlyDay,
            )
        }
    }

    // MARK: - Media Changes

    suspend fun markMediaChanged(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity {

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(existing.syncState != SYNC_CONFLICT) {
                "NOTE_SYNC_CONFLICT_UNRESOLVED"
            }

            val nextSyncState = if (
                existing.remoteNoteId == null
            ) {
                SYNC_LOCAL_ONLY
            } else {
                SYNC_PENDING
            }

            val updated = existing.copy(
                localRevision = existing.localRevision + 1,
                localUpdatedAt = System.currentTimeMillis(),

                syncState = nextSyncState,
                lastSyncError = null,

                pendingSnapshotJson = null,
                pendingSnapshotBaseVersion = existing.remoteVersion,
            )

            noteDao.update(updated)

            updated
        }
    }

    private suspend fun updateLocalNote(
        note: LocalNoteEntity,
        transform: LocalNoteEntity.() -> LocalNoteEntity,
    ): LocalNoteEntity {

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = note.localRoomId,
                localNoteId = note.localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(existing.clientKey == note.clientKey) {
                "LOCAL_NOTE_CLIENT_KEY_CHANGED"
            }

            val nextSyncState = when {
                existing.syncState == SYNC_CONFLICT ->
                    SYNC_CONFLICT

                existing.remoteNoteId == null ->
                    SYNC_LOCAL_ONLY

                else ->
                    SYNC_PENDING
            }

            val updated = existing.transform().copy(
                localRevision = existing.localRevision + 1,
                localUpdatedAt = System.currentTimeMillis(),

                syncState = nextSyncState,
                lastSyncError = null,

                // 旧快照不再代表当前本地内容。
                pendingSnapshotJson = null,
                pendingSnapshotBaseVersion = existing.remoteVersion,
            )


            noteDao.update(updated)

            updated
        }
    }

    // MARK: - Internal

    private suspend fun requireRoomExists(
        localRoomId: String,
    ) {

        require(
            roomDao.findById(localRoomId) != null
        ) {
            "LOCAL_ROOM_NOT_FOUND"
        }
    }

    suspend fun findNotesToSync(
        localRoomId: String,
        limit: Int = 50,
    ): List<LocalNoteEntity> {
        require(limit > 0) {
            "NOTE_SYNC_LIMIT_INVALID"
        }

        return noteDao.findNotesBySyncStates(
            localRoomId = localRoomId,
            syncStates = listOf(
                SYNC_LOCAL_ONLY,
                SYNC_PENDING,
                SYNC_FAILED,
            ),
            limit = limit,
        )
    }

    fun observeCountByRoom(
        localRoomId: String,
    ): Flow<Int> {
        return noteDao.observeCountByRoom(localRoomId)
    }

    private suspend fun requireGuestLifecycleNote(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity {

        val room = roomDao.findById(localRoomId)
            ?: error("LOCAL_ROOM_NOT_FOUND")

        require(room.remoteUserId == null) {
            "LOCAL_LIFECYCLE_REQUIRES_GUEST_ROOM"
        }

        val note = noteDao.findById(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        ) ?: error("LOCAL_NOTE_NOT_FOUND")

        require(
            note.remoteNoteId == null &&
                    note.submittedRevision == null &&
                    note.pendingSnapshotJson == null &&
                    note.syncState == SYNC_LOCAL_ONLY
        ) {
            "NOTE_NOT_LOCAL_ONLY"
        }

        return note
    }

    // MARK: - Sync Recovery

    /**
     * 恢复上次进程中断时尚未完成的 Note Push。
     *
     * syncing -> pending
     *
     * 保留原有持久化快照，
     * 后续重试必须复用原 requestId。
     */
    suspend fun recoverInterruptedSyncs(
        localRoomId: String,
    ): Int {

        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        return database.withTransaction {

            noteDao.recoverInterruptedSyncs(
                localRoomId = localRoomId,
                syncingState = SYNC_SYNCING,
                pendingState = SYNC_PENDING,
            )
        }
    }

    // MARK: - Sync Submission

    suspend fun markSubmitted(
        localRoomId: String,
        localNoteId: String,
        expectedRevision: Long,
        snapshotJson: String,
    ): LocalNoteEntity {

        require(snapshotJson.isNotBlank()) {
            "NOTE_SYNC_SNAPSHOT_REQUIRED"
        }

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(existing.syncState != SYNC_CONFLICT) {
                "NOTE_SYNC_CONFLICT_UNRESOLVED"
            }

            // 确保构建快照期间，本地内容没有发生变化。
            require(existing.localRevision == expectedRevision) {
                "NOTE_REVISION_CHANGED_BEFORE_SUBMISSION"
            }

            val updated = existing.copy(
                submittedRevision = expectedRevision,

                pendingSnapshotJson = snapshotJson,
                pendingSnapshotBaseVersion = existing.remoteVersion,

                syncState = SYNC_SYNCING,
                lastSyncError = null,
            )

            noteDao.update(updated)

            updated
        }
    }

    suspend fun markSyncSucceeded(
        localRoomId: String,
        localNoteId: String,
        remoteNoteId: String,
        remoteVersion: Long,
        remoteUpdatedAt: Long,
        submittedRevision: Long,
    ): LocalNoteEntity {

        require(remoteNoteId.isNotBlank()) {
            "REMOTE_NOTE_ID_REQUIRED"
        }

        require(remoteVersion >= 0) {
            "REMOTE_NOTE_VERSION_INVALID"
        }

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            val noNewerLocalChanges =
                existing.localRevision == submittedRevision

            val updated = existing.copy(
                remoteNoteId = remoteNoteId,
                remoteVersion = remoteVersion,
                remoteUpdatedAt = remoteUpdatedAt,

                submittedRevision = submittedRevision,

                pendingSnapshotJson = null,
                pendingSnapshotBaseVersion = null,

                syncState = if (noNewerLocalChanges) {
                    SYNCED
                } else {
                    SYNC_PENDING
                },

                lastSyncError = null,
            )

            noteDao.update(updated)

            updated
        }
    }

    suspend fun markSyncFailed(
        localRoomId: String,
        localNoteId: String,
        submittedRevision: Long,
        errorMessage: String?,
    ): LocalNoteEntity? {

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) ?: return@withTransaction null

            // 如果失败的是旧 Revision，
            // 但用户已经产生了新 Revision，
            // 应继续保持待同步，而不是标记失败。
            val state = if (
                existing.localRevision == submittedRevision
            ) {
                SYNC_FAILED
            } else {
                SYNC_PENDING
            }

            val updated = existing.copy(
                syncState = state,
                lastSyncError = errorMessage?.take(500),
            )

            noteDao.update(updated)

            updated
        }
    }

    suspend fun markConflict(
        localRoomId: String,
        localNoteId: String,
        remoteVersion: Long,
        remoteUpdatedAt: Long,
        remoteSnapshotJson: String,
    ): LocalNoteEntity {

        require(remoteSnapshotJson.isNotBlank()) {
            "NOTE_CONFLICT_SNAPSHOT_REQUIRED"
        }

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            val updated = existing.copy(
                remoteVersion = remoteVersion,
                remoteUpdatedAt = remoteUpdatedAt,

                conflictSnapshotJson = remoteSnapshotJson,

                syncState = SYNC_CONFLICT,
                lastSyncError = "NOTE_VERSION_CONFLICT",
            )

            noteDao.update(updated)

            updated
        }
    }

    suspend fun resolveConflictUsingRemote(
        localRoomId: String,
        localNoteId: String,
        remote: LocalNoteEntity,
    ): LocalNoteEntity {

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(existing.syncState == SYNC_CONFLICT) {
                "NOTE_NOT_IN_CONFLICT"
            }

            require(remote.remoteNoteId != null) {
                "REMOTE_NOTE_ID_REQUIRED"
            }

            require(remote.remoteVersion != null) {
                "REMOTE_NOTE_VERSION_REQUIRED"
            }

            val updated = existing.copy(
                dayKey = remote.dayKey,
                onlyDay = remote.onlyDay,

                title = remote.title,
                text = remote.text,
                contentJson = remote.contentJson,
                mediaJson = remote.mediaJson,

                pinned = remote.pinned,
                status = remote.status,

                remoteNoteId = remote.remoteNoteId,
                remoteVersion = remote.remoteVersion,
                remoteUpdatedAt = remote.remoteUpdatedAt,

                submittedRevision = existing.localRevision,

                pendingSnapshotJson = null,
                pendingSnapshotBaseVersion = null,
                conflictSnapshotJson = null,

                syncState = SYNCED,
                lastSyncError = null,
            )

            noteDao.update(updated)

            updated
        }
    }

    suspend fun resolveConflictKeepingLocal(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity {

        return database.withTransaction {

            val existing = noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) ?: error("LOCAL_NOTE_NOT_FOUND")

            require(existing.syncState == SYNC_CONFLICT) {
                "NOTE_NOT_IN_CONFLICT"
            }

            val updated = existing.copy(
                localRevision = existing.localRevision + 1,
                localUpdatedAt = System.currentTimeMillis(),

                pendingSnapshotJson = null,
                pendingSnapshotBaseVersion = existing.remoteVersion,
                conflictSnapshotJson = null,

                syncState = SYNC_PENDING,
                lastSyncError = null,
            )

            noteDao.update(updated)

            updated
        }
    }

    // MARK: - Adoption

    /**
     * 将 Guest Room 中的一条纯本地 Note 认领到当前 User Room。
     *
     * 只修改：
     * - Note.localRoomId
     * - Note.syncState
     * - 图片记录的 localRoomId
     *
     * onlyDay 冲突时，由用户指定降级哪一篇。
     */
    suspend fun adoptGuestNote(
        guestRoomId: String,
        targetRoomId: String,
        localNoteId: String,
        downgradeNoteId: String? = null,
    ): LocalNoteEntity {

        require(guestRoomId.isNotBlank()) {
            "GUEST_ROOM_ID_REQUIRED"
        }

        require(targetRoomId.isNotBlank()) {
            "TARGET_ROOM_ID_REQUIRED"
        }

        require(localNoteId.isNotBlank()) {
            "LOCAL_NOTE_ID_REQUIRED"
        }

        require(guestRoomId != targetRoomId) {
            "ADOPTION_ROOM_MUST_BE_DIFFERENT"
        }

        return database.withTransaction {

            // 1. 验证 Guest Room 和 Note。
            val sourceRoom = roomDao.findById(guestRoomId)
                ?: error("GUEST_ROOM_NOT_FOUND")

            require(sourceRoom.remoteUserId == null) {
                "SOURCE_ROOM_IS_NOT_GUEST"
            }

            val targetRoom = roomDao.findById(targetRoomId)
                ?: error("TARGET_ROOM_NOT_FOUND")

            require(!targetRoom.remoteUserId.isNullOrBlank()) {
                "TARGET_ROOM_IS_NOT_USER"
            }

            val sourceNote = requireGuestLifecycleNote(
                localRoomId = guestRoomId,
                localNoteId = localNoteId,
            )

            // 2. 检查 onlyDay 冲突。
            var noteToAdopt = sourceNote

            if (sourceNote.onlyDay) {

                val dayKey = requireNotNull(sourceNote.dayKey) {
                    "DAY_ONLY_REQUIRES_DAY_KEY"
                }

                val existingTargetNote = noteDao.findDayOnlyNote(
                    localRoomId = targetRoomId,
                    dayKey = dayKey,
                )

                if (existingTargetNote != null) {

                    require(
                        downgradeNoteId == sourceNote.localNoteId ||
                                downgradeNoteId == existingTargetNote.localNoteId
                    ) {
                        "DAY_ONLY_CONFLICT_REQUIRES_SELECTION"
                    }

                    // 用户选择降级 Guest Note。
                    if (downgradeNoteId == sourceNote.localNoteId) {

                        noteToAdopt = sourceNote.copy(
                            onlyDay = false,
                        )

                    } else {

                        // 用户选择降级目标 Room 中原有的日记。
                        noteDao.update(
                            existingTargetNote.copy(
                                onlyDay = false,
                                localUpdatedAt = System.currentTimeMillis(),
                            ),
                        )
                    }

                } else {

                    require(downgradeNoteId == null) {
                        "UNEXPECTED_DOWNGRADE_SELECTION"
                    }
                }

            } else {

                require(downgradeNoteId == null) {
                    "UNEXPECTED_DOWNGRADE_SELECTION"
                }
            }

            // 3. 修改 Note 归属和同步状态。
            val adoptedNote = noteToAdopt.copy(
                localRoomId = targetRoomId,
                syncState = SYNC_PENDING,
            )

            noteDao.update(adoptedNote)

            // 4. 迁移关联的本地图片。
            imageDao.moveImagesToRoom(
                sourceRoomId = guestRoomId,
                targetRoomId = targetRoomId,
                localNoteId = localNoteId,
                updatedAt = System.currentTimeMillis(),
            )

            adoptedNote
        }
    }

}
