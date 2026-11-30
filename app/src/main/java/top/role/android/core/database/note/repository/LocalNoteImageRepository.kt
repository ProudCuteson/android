package top.role.android.core.database.note.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import top.role.android.core.database.NoteDatabase
import top.role.android.core.database.note.entity.LocalNoteImageEntity
import top.role.android.core.model.image.NoteImageUploadState

class LocalNoteImageRepository(
    private val database: NoteDatabase,
) {

    private val noteDao = database.localNoteDao()
    private val imageDao = database.localNoteImageDao()

    // MARK: - Create

    suspend fun addImage(
        image: LocalNoteImageEntity,
    ) {
        database.withTransaction {

            requireRoomAndNote(
                localRoomId = image.localRoomId,
                localNoteId = image.localNoteId,
            )

            require(image.localPath.isNotBlank()) {
                "IMAGE_LOCAL_PATH_REQUIRED"
            }

            require(image.mime.isNotBlank()) {
                "IMAGE_MIME_REQUIRED"
            }

            require(image.bytes >= 0) {
                "IMAGE_BYTES_INVALID"
            }

            imageDao.insert(image)
        }
    }

    // MARK: - Read

    fun observeImages(
        localRoomId: String,
        localNoteId: String,
    ): Flow<List<LocalNoteImageEntity>> {
        return imageDao.observeByNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    suspend fun listImages(
        localRoomId: String,
        localNoteId: String,
    ): List<LocalNoteImageEntity> {
        return imageDao.listByNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    suspend fun findImage(
        localRoomId: String,
        localImageId: String,
    ): LocalNoteImageEntity? {
        return imageDao.findById(
            localRoomId = localRoomId,
            localImageId = localImageId,
        )
    }

    suspend fun nextPosition(
        localRoomId: String,
        localNoteId: String,
    ): Int {
        return imageDao.nextPosition(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    // MARK: - Upload Queue

    /**
     * 查询指定 Note 中需要上传的图片。
     *
     * pending / failed 均可进入上传队列。
     */
    suspend fun findImagesToUpload(
        localRoomId: String,
        localNoteId: String,
    ): List<LocalNoteImageEntity> {
        return imageDao.findImagesToUpload(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
            pendingState = NoteImageUploadState.Pending.rawValue,
            failedState = NoteImageUploadState.Failed.rawValue,
            remoteReadyState = NoteImageUploadState.RemoteReady.rawValue,
        )
    }

    /**
     * 查询整个 Room 中需要上传的图片。
     */
    suspend fun findImagesToUploadByRoom(
        localRoomId: String,
        limit: Int,
    ): List<LocalNoteImageEntity> {

        require(limit > 0) {
            "IMAGE_UPLOAD_LIMIT_INVALID"
        }

        return imageDao.findImagesToUploadByRoom(
            localRoomId = localRoomId,
            limit = limit,
            pendingState = NoteImageUploadState.Pending.rawValue,
            failedState = NoteImageUploadState.Failed.rawValue,
            remoteReadyState = NoteImageUploadState.RemoteReady.rawValue,
        )
    }

    // MARK: - Uploaded Media

    /**
     * 获取已经上传成功的图片。
     *
     * 用于构建 Note 同步快照中的 media。
     */
    suspend fun findUploadedImagesByNote(
        localRoomId: String,
        localNoteId: String,
    ): List<LocalNoteImageEntity> {
        return imageDao.findUploadedImagesByNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
            uploadedState = NoteImageUploadState.Uploaded.rawValue,
        )
    }

    // MARK: - Upload Queue

    fun observePendingImagesByRoom(
        localRoomId: String,
    ): Flow<List<LocalNoteImageEntity>> {

        return imageDao.observePendingImagesByRoom(
            localRoomId = localRoomId,
            pendingState = NoteImageUploadState.Pending.rawValue,
            remoteReadyState = NoteImageUploadState.RemoteReady.rawValue,
        )
    }

    suspend fun requeueImage(
        localRoomId: String,
        localImageId: String,
    ) {
        imageDao.requeueImage(
            localRoomId = localRoomId,
            localImageId = localImageId,
            failedState = NoteImageUploadState.Failed.rawValue,
            pendingState = NoteImageUploadState.Pending.rawValue,
            remoteReadyState = NoteImageUploadState.RemoteReady.rawValue,
            updatedAt = System.currentTimeMillis(),
        )
    }

    // MARK: - Update

    suspend fun updateImage(
        image: LocalNoteImageEntity,
    ) {
        database.withTransaction {

            val existing = imageDao.findById(
                localRoomId = image.localRoomId,
                localImageId = image.localImageId,
            ) ?: error("LOCAL_NOTE_IMAGE_NOT_FOUND")

            require(
                existing.localNoteId == image.localNoteId
            ) {
                "LOCAL_NOTE_IMAGE_IDENTITY_CHANGED"
            }

            imageDao.update(image)
        }
    }

    suspend fun updatePosition(
        localRoomId: String,
        localImageId: String,
        position: Int,
    ) {
        require(position >= 0) {
            "IMAGE_POSITION_INVALID"
        }

        val existing = imageDao.findById(
            localRoomId = localRoomId,
            localImageId = localImageId,
        ) ?: return

        imageDao.updatePosition(
            localRoomId = localRoomId,
            localImageId = localImageId,
            position = position,
            updatedAt = System.currentTimeMillis(),
        )
    }

    suspend fun tryMarkUploading(
        localRoomId: String,
        localImageId: String,
    ): Boolean {

        return imageDao.tryMarkUploading(
            localRoomId = localRoomId,
            localImageId = localImageId,
            pendingState = NoteImageUploadState.Pending.rawValue,
            failedState = NoteImageUploadState.Failed.rawValue,
            uploadingState = NoteImageUploadState.Uploading.rawValue,
            updatedAt = System.currentTimeMillis(),
        ) == 1
    }

    // MARK: - Upload State

    suspend fun markUploading(
        localRoomId: String,
        localImageId: String,
    ) {
        updateUploadState(
            localRoomId = localRoomId,
            localImageId = localImageId,
            uploadState = NoteImageUploadState.Uploading,
            uploadError = null,
        )
    }

    suspend fun markUploaded(
        localRoomId: String,
        localImageId: String,
        imageId: String,
    ) {
        require(imageId.isNotBlank()) {
            "REMOTE_IMAGE_ID_REQUIRED"
        }

        updateUploadState(
            localRoomId = localRoomId,
            localImageId = localImageId,
            uploadState = NoteImageUploadState.Uploaded,
            uploadError = null,
            imageId = imageId,
        )
    }

    suspend fun markUploadFailed(
        localRoomId: String,
        localImageId: String,
        errorMessage: String?,
    ) {
        updateUploadState(
            localRoomId = localRoomId,
            localImageId = localImageId,
            uploadState = NoteImageUploadState.Failed,
            uploadError = errorMessage?.take(500),
        )
    }

    private suspend fun updateUploadState(
        localRoomId: String,
        localImageId: String,
        uploadState: NoteImageUploadState,
        uploadError: String?,
        imageId: String? = null,
    ) {
        val existing = imageDao.findById(
            localRoomId = localRoomId,
            localImageId = localImageId,
        ) ?: return

        imageDao.updateUploadResult(
            localRoomId = localRoomId,
            localImageId = localImageId,
            uploadState = uploadState.rawValue,
            uploadError = uploadError,
            imageId = imageId ?: existing.imageId,
            updatedAt = System.currentTimeMillis(),
        )
    }

    // MARK: - Recovery

    suspend fun resetInterruptedUploads(
        localRoomId: String,
    ) {
        imageDao.resetInterruptedUploads(
            localRoomId = localRoomId,
            pendingState = NoteImageUploadState.Pending.rawValue,
            uploadingState = NoteImageUploadState.Uploading.rawValue,
            updatedAt = System.currentTimeMillis(),
        )
    }

    // MARK: - Delete

    suspend fun deleteImage(
        localRoomId: String,
        localImageId: String,
    ): LocalNoteImageEntity? {

        return database.withTransaction {

            val existing = imageDao.findById(
                localRoomId = localRoomId,
                localImageId = localImageId,
            ) ?: return@withTransaction null

            imageDao.deleteById(
                localRoomId = localRoomId,
                localImageId = localImageId,
            )

            existing
        }
    }

    suspend fun deleteImagesForNote(
        localRoomId: String,
        localNoteId: String,
    ): List<LocalNoteImageEntity> {

        return database.withTransaction {

            val images = imageDao.listByNote(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

            imageDao.deleteByNote(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

            images
        }
    }

    // MARK: - Internal

    private suspend fun requireRoomAndNote(
        localRoomId: String,
        localNoteId: String,
    ) {
        require(
            database.localRoomDao().findById(localRoomId) != null
        ) {
            "LOCAL_ROOM_NOT_FOUND"
        }

        require(
            noteDao.findById(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ) != null
        ) {
            "LOCAL_NOTE_NOT_FOUND"
        }
    }

    suspend fun markRemoteReady(
        localRoomId: String,
        localImageId: String,
        imageId: String,
    ) {

        require(imageId.isNotBlank()) {
            "REMOTE_IMAGE_ID_REQUIRED"
        }

        val updated = imageDao.markRemoteReady(
            localRoomId = localRoomId,
            localImageId = localImageId,
            imageId = imageId,
            uploadState = NoteImageUploadState.RemoteReady.rawValue,
            expectedState = NoteImageUploadState.Uploading.rawValue,
            updatedAt = System.currentTimeMillis(),
        )

        check(updated == 1) {
            "LOCAL_IMAGE_REMOTE_READY_UPDATE_FAILED"
        }
    }

}
