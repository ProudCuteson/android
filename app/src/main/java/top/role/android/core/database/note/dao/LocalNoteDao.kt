
package top.role.android.core.database.note.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import top.role.android.core.database.note.entity.LocalNoteEntity

@Dao
interface LocalNoteDao {

    // MARK: - Create

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(
        note: LocalNoteEntity,
    )

    // MARK: - Read

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
        LIMIT 1
    """)
    suspend fun findById(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity?

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
        ORDER BY COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun observeByRoom(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>>

    @Query("""
        SELECT COUNT(*) FROM local_notes
        WHERE localRoomId = :localRoomId
    """)
    fun observeCountByRoom(
        localRoomId: String,
    ): Flow<Int>

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
        LIMIT 1
    """)
    fun observeById(
        localRoomId: String,
        localNoteId: String,
    ): Flow<LocalNoteEntity?>

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND status = :status
        ORDER BY COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun observeByRoomAndStatus(
        localRoomId: String,
        status: String,
    ): Flow<List<LocalNoteEntity>>

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND remoteNoteId = :remoteNoteId
        LIMIT 1
    """)
    suspend fun findByRemoteNoteId(
        localRoomId: String,
        remoteNoteId: String,
    ): LocalNoteEntity?

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND dayKey = :dayKey
          AND onlyDay = 1
        ORDER BY COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
        LIMIT 1
    """)
    suspend fun findDayOnlyNote(
        localRoomId: String,
        dayKey: String,
    ): LocalNoteEntity?

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND clientKey = :clientKey
        LIMIT 1
    """)
    suspend fun findByClientKey(
        localRoomId: String,
        clientKey: String,
    ): LocalNoteEntity?

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND remoteNoteId IN (:remoteNoteIds)
    """)
    suspend fun findByRemoteNoteIds(
        localRoomId: String,
        remoteNoteIds: List<String>,
    ): List<LocalNoteEntity>

    // MARK: - Day Home

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND status = 'active'
          AND onlyDay = 1
          AND dayKey >= :startDayKey
          AND dayKey < :endDayKeyExclusive
        ORDER BY
            dayKey DESC,
            COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun observeMonthNotesForDayHome(
        localRoomId: String,
        startDayKey: String,
        endDayKeyExclusive: String,
    ): Flow<List<LocalNoteEntity>>

    // MARK: - Library

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND status = 'active'
        ORDER BY COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun observeRecentNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>>

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND status = 'active'
          AND pinned = 1
        ORDER BY COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun observePinnedNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>>

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND status = 'active'
          AND onlyDay = 1
        ORDER BY
            dayKey DESC,
            COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun observeDiaryNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>>

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND status = 'archived'
        ORDER BY COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun observeArchivedNotes(
        localRoomId: String,
    ): Flow<List<LocalNoteEntity>>

    // MARK: - Search

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND status = 'active'
          AND (
              INSTR(LOWER(title), LOWER(:query)) > 0
              OR INSTR(LOWER(text), LOWER(:query)) > 0
          )
        ORDER BY COALESCE(remoteUpdatedAt, localUpdatedAt) DESC
    """)
    fun searchNotes(
        localRoomId: String,
        query: String,
    ): Flow<List<LocalNoteEntity>>

    // MARK: - Update

    @Update
    suspend fun update(
        note: LocalNoteEntity,
    )

    // MARK: - Delete

    @Query("""
        DELETE FROM local_notes
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
    """)
    suspend fun deleteById(
        localRoomId: String,
        localNoteId: String,
    )

    @Query("""
        DELETE FROM local_notes
        WHERE localRoomId = :localRoomId
    """)
    suspend fun deleteByRoom(
        localRoomId: String,
    )

    @Query("""
        UPDATE local_notes
        SET remoteNoteId = :remoteNoteId,
            remoteVersion = :remoteVersion,
            submittedRevision = :submittedRevision,
            syncState = :syncState,
            lastSyncError = :lastSyncError
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
    """)
    suspend fun updateSyncResult(
        localRoomId: String,
        localNoteId: String,
        remoteNoteId: String,
        remoteVersion: Long,
        submittedRevision: Long,
        syncState: String,
        lastSyncError: String?,
    ): Int

    // MARK: - Count

    @Query("""
        SELECT COUNT(*) FROM local_notes
        WHERE localRoomId = :localRoomId
    """)
    suspend fun countByRoom(
        localRoomId: String,
    ): Int

    // MARK: - Sync Queue

    @Query("""
        SELECT * FROM local_notes
        WHERE localRoomId = :localRoomId
          AND syncState IN (:syncStates)
        ORDER BY localUpdatedAt ASC
        LIMIT :limit
    """)
    suspend fun findNotesBySyncStates(
        localRoomId: String,
        syncStates: List<String>,
        limit: Int,
    ): List<LocalNoteEntity>

    @Query("""
        UPDATE local_notes
        SET syncState = :pendingState
        WHERE localRoomId = :localRoomId
          AND syncState = :syncingState
    """)
    suspend fun recoverInterruptedSyncs(
        localRoomId: String,
        syncingState: String,
        pendingState: String,
    ): Int
}