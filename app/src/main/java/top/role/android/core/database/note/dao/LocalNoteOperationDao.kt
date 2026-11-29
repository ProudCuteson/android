package top.role.android.core.database.note.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import top.role.android.core.database.note.entity.LocalNoteOperationEntity

@Dao
interface LocalNoteOperationDao {

    // MARK: - Create

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(
        operation: LocalNoteOperationEntity,
    )

    // MARK: - Read

    @Query("""
        SELECT * FROM local_note_operations
        WHERE operationId = :operationId
        LIMIT 1
    """)
    suspend fun findById(
        operationId: String,
    ): LocalNoteOperationEntity?

    @Query("""
        SELECT * FROM local_note_operations
        WHERE localRoomId = :localRoomId
          AND status = :pendingState
        ORDER BY createdAt ASC
        LIMIT :limit
    """)
    suspend fun findPending(
        localRoomId: String,
        pendingState: String,
        limit: Int,
    ): List<LocalNoteOperationEntity>

    // MARK: - Unfinished Operations

    /**
     * 查询指定 Note 是否存在尚未完成的生命周期操作。
     *
     * pending / processing / failed 均视为未完成。
     */
    @Query("""
    SELECT EXISTS(
        SELECT 1 FROM local_note_operations
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
          AND status IN (:unfinishedStates)
    )
""")
    suspend fun hasUnfinishedOperations(
        localRoomId: String,
        localNoteId: String,
        unfinishedStates: List<String>,
    ): Boolean

    // MARK: - Update

    @Query("""
        UPDATE local_note_operations
        SET status = :processingState,
            updatedAt = :updatedAt
        WHERE operationId = :operationId
          AND status = :pendingState
    """)
    suspend fun markProcessing(
        operationId: String,
        pendingState: String,
        processingState: String,
        updatedAt: Long,
    ): Int

    // MARK: - Complete

    @Query("""
        UPDATE local_note_operations
        SET status = :completedState,
            updatedAt = :updatedAt,
            lastError = NULL
        WHERE operationId = :operationId
          AND status = :processingState
    """)
    suspend fun markCompleted(
        operationId: String,
        processingState: String,
        completedState: String,
        updatedAt: Long,
    ): Int

    // MARK: - Failed

    @Query("""
        UPDATE local_note_operations
        SET status = :failedState,
            retryCount = retryCount + 1,
            lastError = :error,
            updatedAt = :updatedAt
        WHERE operationId = :operationId
          AND status = :processingState
    """)
    suspend fun markFailed(
        operationId: String,
        processingState: String,
        failedState: String,
        error: String?,
        updatedAt: Long,
    ): Int

    // MARK: - Retry
    @Query("""
    UPDATE local_note_operations
    SET status = :pendingState,
        updatedAt = :updatedAt,
        lastError = NULL
    WHERE operationId = :operationId
      AND status = :failedState
""")
    suspend fun retryFailed(
        operationId: String,
        failedState: String,
        pendingState: String,
        updatedAt: Long,
    ): Int

    // MARK: - Recovery

    @Query("""
        UPDATE local_note_operations
        SET status = :pendingState,
            updatedAt = :updatedAt
        WHERE localRoomId = :localRoomId
          AND status = :processingState
    """)
    suspend fun recoverInterruptedOperations(
        localRoomId: String,
        processingState: String,
        pendingState: String,
        updatedAt: Long,
    ): Int
}