
package top.role.android.core.database.note.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import top.role.android.core.database.note.entity.LocalNoteImageEntity

@Dao
interface LocalNoteImageDao {

    // MARK: - Create

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(
        image: LocalNoteImageEntity,
    )

    // MARK: - Read

    @Query("""
        SELECT * FROM local_note_images
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
        ORDER BY position ASC
    """)
    fun observeByNote(
        localRoomId: String,
        localNoteId: String,
    ): Flow<List<LocalNoteImageEntity>>

    @Query("""
        SELECT * FROM local_note_images
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
        ORDER BY position ASC
    """)
    suspend fun listByNote(
        localRoomId: String,
        localNoteId: String,
    ): List<LocalNoteImageEntity>

    @Query("""
        SELECT * FROM local_note_images
        WHERE localImageId = :localImageId
          AND localRoomId = :localRoomId
        LIMIT 1
    """)
    suspend fun findById(
        localRoomId: String,
        localImageId: String,
    ): LocalNoteImageEntity?

    // MARK: - Upload Queue

    /**
     * 查询指定 Note 中尚未完成交付的图片。
     *
     * Pending / Failed：需要上传。
     * RemoteReady：只需要交付给 Note。
     */
    @Query("""
    SELECT * FROM local_note_images
    WHERE localRoomId = :localRoomId
      AND localNoteId = :localNoteId
      AND uploadState IN (
          :pendingState,
          :failedState,
          :remoteReadyState
      )
    ORDER BY position ASC
""")
    suspend fun findImagesToUpload(
        localRoomId: String,
        localNoteId: String,
        pendingState: String,
        failedState: String,
        remoteReadyState: String,
    ): List<LocalNoteImageEntity>

    /**
     * 查询指定 Room 中需要上传的图片。
     */
    @Query("""
    SELECT * FROM local_note_images
    WHERE localRoomId = :localRoomId
      AND uploadState IN (
          :pendingState,
          :failedState,
          :remoteReadyState
      )
    ORDER BY createdAt ASC
    LIMIT :limit
""")
    suspend fun findImagesToUploadByRoom(
        localRoomId: String,
        limit: Int,
        pendingState: String,
        failedState: String,
        remoteReadyState: String,
    ): List<LocalNoteImageEntity>

    @Query("""
    SELECT * FROM local_note_images
    WHERE localRoomId = :localRoomId
      AND uploadState IN (:pendingState, :remoteReadyState)
    ORDER BY createdAt ASC
""")
    fun observePendingImagesByRoom(
        localRoomId: String,
        pendingState: String,
        remoteReadyState: String,
    ): Flow<List<LocalNoteImageEntity>>

    @Query("""
    UPDATE local_note_images
    SET uploadState = CASE
            WHEN uploadState = :failedState THEN :pendingState
            ELSE uploadState
        END,
        uploadError = NULL,
        updatedAt = :updatedAt
    WHERE localRoomId = :localRoomId
      AND localImageId = :localImageId
      AND (
          (uploadState = :failedState AND imageId IS NULL)
          OR uploadState = :remoteReadyState
      )
""")
    suspend fun requeueImage(
        localRoomId: String,
        localImageId: String,
        failedState: String,
        pendingState: String,
        remoteReadyState: String,
        updatedAt: Long,
    ): Int
    // MARK: - Uploaded Media

    /**
     * 查询指定 Note 中已经成功上传的图片。
     *
     * 用于构建 Note 同步快照中的 media。
     */
    @Query("""
        SELECT * FROM local_note_images
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
          AND uploadState = :uploadedState
          AND imageId IS NOT NULL
          AND imageId != ''
        ORDER BY position ASC
    """)
    suspend fun findUploadedImagesByNote(
        localRoomId: String,
        localNoteId: String,
        uploadedState: String,
    ): List<LocalNoteImageEntity>

    // MARK: - Position

    @Query("""
        SELECT COALESCE(MAX(position), -1) + 1
        FROM local_note_images
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
    """)
    suspend fun nextPosition(
        localRoomId: String,
        localNoteId: String,
    ): Int

    @Query("""
        UPDATE local_note_images
        SET position = :position,
            updatedAt = :updatedAt
        WHERE localRoomId = :localRoomId
          AND localImageId = :localImageId
    """)
    suspend fun updatePosition(
        localRoomId: String,
        localImageId: String,
        position: Int,
        updatedAt: Long,
    )

    // MARK: - Recovery

    /**
     * 将上次进程中断时处于 uploading 的图片恢复为 pending。
     */
    @Query("""
        UPDATE local_note_images
        SET uploadState = :pendingState,
            uploadError = NULL,
            updatedAt = :updatedAt
        WHERE localRoomId = :localRoomId
          AND uploadState = :uploadingState
    """)
    suspend fun resetInterruptedUploads(
        localRoomId: String,
        pendingState: String,
        uploadingState: String,
        updatedAt: Long,
    )

    // MARK: - Update

    @Update
    suspend fun update(
        image: LocalNoteImageEntity,
    )

    // MARK: - Upload Result

    @Query("""
        UPDATE local_note_images
        SET uploadState = :uploadState,
            uploadError = :uploadError,
            imageId = :imageId,
            updatedAt = :updatedAt
        WHERE localRoomId = :localRoomId
          AND localImageId = :localImageId
    """)
    suspend fun updateUploadResult(
        localRoomId: String,
        localImageId: String,
        uploadState: String,
        uploadError: String?,
        imageId: String?,
        updatedAt: Long,
    )

    @Query("""
    UPDATE local_note_images
    SET uploadState = :uploadingState,
        uploadError = NULL,
        updatedAt = :updatedAt
    WHERE localRoomId = :localRoomId
      AND localImageId = :localImageId
      AND uploadState IN (:pendingState, :failedState)
      AND imageId IS NULL
""")
    suspend fun tryMarkUploading(
        localRoomId: String,
        localImageId: String,
        pendingState: String,
        failedState: String,
        uploadingState: String,
        updatedAt: Long,
    ): Int

    // MARK: - Delete

    @Query("""
        DELETE FROM local_note_images
        WHERE localRoomId = :localRoomId
          AND localImageId = :localImageId
    """)
    suspend fun deleteById(
        localRoomId: String,
        localImageId: String,
    )

    @Query("""
        DELETE FROM local_note_images
        WHERE localRoomId = :localRoomId
          AND localNoteId = :localNoteId
    """)
    suspend fun deleteByNote(
        localRoomId: String,
        localNoteId: String,
    )

    @Query("""
    UPDATE local_note_images
    SET uploadState = :uploadState,
        uploadError = NULL,
        imageId = :imageId,
        updatedAt = :updatedAt
    WHERE localRoomId = :localRoomId
      AND localImageId = :localImageId
      AND uploadState = :expectedState
""")
    suspend fun markRemoteReady(
        localRoomId: String,
        localImageId: String,
        imageId: String,
        uploadState: String,
        expectedState: String,
        updatedAt: Long,
    ): Int

    // MARK: - Adoption

    /**
     * 将指定 Note 的图片记录迁移到目标 Room。
     *
     * 保留 localImageId、localNoteId、localPath、
     * imageId、uploadState 等原有数据。
     */
    @Query("""
    UPDATE local_note_images
    SET localRoomId = :targetRoomId,
        updatedAt = :updatedAt
    WHERE localRoomId = :sourceRoomId
      AND localNoteId = :localNoteId
""")
    suspend fun moveImagesToRoom(
        sourceRoomId: String,
        targetRoomId: String,
        localNoteId: String,
        updatedAt: Long,
    ): Int

}