
package top.role.android.core.data.note

import androidx.room.withTransaction
import top.role.android.core.database.NoteDatabase
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.entity.LocalNoteImageEntity
import top.role.android.core.database.note.repository.LocalNoteRepository
import top.role.android.core.model.image.NoteImageUploadState
import top.role.android.core.model.note.media.NoteMedia
import top.role.android.core.model.note.media.NoteMediaCodec

/**
 * 协调 Media 与 Note 主体之间的本地持久化关系。
 *
 * Media 负责图片资产生命周期。
 * Note 负责媒体引用关系及 Revision。
 *
 * 所有跨越两者的状态变更在同一个 Room 事务内完成。
 */
class NoteMediaCoordinator(
    private val database: NoteDatabase,
) {

    private val noteDao = database.localNoteDao()
    private val imageDao = database.localNoteImageDao()

    // MARK: - Commit Remote Upload

    /**
     * 将已经 RemoteReady 的图片正式提交。
     */
    suspend fun commitUploadedImage(
        localRoomId: String,
        localImageId: String,
    ): LocalNoteEntity? {

        return database.withTransaction {

            val image = imageDao.findById(
                localRoomId = localRoomId,
                localImageId = localImageId,
            ) ?: return@withTransaction null

            val note = requireNote(
                localRoomId = image.localRoomId,
                localNoteId = image.localNoteId,
            )

            // MARK: - Validate Image

            val imageId = requireNotNull(
                image.imageId
            ).also {
                require(it.isNotBlank()) {
                    "REMOTE_IMAGE_ID_REQUIRED"
                }
            }

            // 已交付，不重复增加 Revision。

            if (
                image.uploadState ==
                NoteImageUploadState.Uploaded.rawValue
            ) {
                return@withTransaction note
            }

            require(
                image.uploadState ==
                        NoteImageUploadState.RemoteReady.rawValue
            ) {
                "LOCAL_IMAGE_NOT_READY"
            }

            // MARK: - Validate Note

            require(note.status == "active") {
                "LOCAL_NOTE_NOT_ACTIVE"
            }

            require(
                note.syncState != LocalNoteRepository.SYNC_CONFLICT
            ) {
                "LOCAL_NOTE_HAS_CONFLICT"
            }

            // MARK: - Read Existing Media

            val existingMedia = NoteMediaCodec.readModel(
                note.mediaJson,
            )

            val alreadyAttached = existingMedia.any {
                it.type == "image" &&
                        it.imageId == imageId
            }

            // MARK: - Attach Media

            val updatedNote = if (alreadyAttached) {

                // 已存在引用，不重复增加 Revision。

                note

            } else {

                val nextOrder = existingMedia
                    .maxOfOrNull { it.order }
                    ?.plus(1.0)
                    ?: 0.0

                val nextMedia = existingMedia + NoteMedia(
                    type = "image",
                    imageId = imageId,
                    order = nextOrder,
                )

                markNoteChangedInTransaction(
                    existing = note.copy(
                        mediaJson = NoteMediaCodec.stringifyModel(
                            nextMedia,
                        ),
                    ),
                )
            }

            // MARK: - Complete Image Delivery

            imageDao.updateUploadResult(
                localRoomId = localRoomId,
                localImageId = localImageId,
                uploadState = NoteImageUploadState.Uploaded.rawValue,
                uploadError = null,
                imageId = imageId,
                updatedAt = System.currentTimeMillis(),
            )

            updatedNote
        }
    }

    // MARK: - Position

    /**
     * 调整图片顺序。
     *
     * 只有已上传的远端图片才影响 Note Revision。
     */
    suspend fun updateImagePosition(
        localRoomId: String,
        localImageId: String,
        position: Int,
    ): LocalNoteEntity? {

        require(position >= 0) {
            "IMAGE_POSITION_INVALID"
        }

        return database.withTransaction {

            val image = imageDao.findById(
                localRoomId = localRoomId,
                localImageId = localImageId,
            ) ?: return@withTransaction null

            if (image.position == position) {
                return@withTransaction null
            }

            imageDao.updatePosition(
                localRoomId = localRoomId,
                localImageId = localImageId,
                position = position,
                updatedAt = System.currentTimeMillis(),
            )

            if (!isRemoteImage(image)) {
                return@withTransaction null
            }

            val note = requireNote(
                localRoomId = image.localRoomId,
                localNoteId = image.localNoteId,
            )

            markNoteChangedInTransaction(note)
        }
    }

    // MARK: - Delete Single Image

    /**
     * 删除图片记录，并同步更新 Note Revision。
     *
     * 返回被删除的图片，文件由 Image Service 删除。
     */
    suspend fun deleteImage(
        localRoomId: String,
        localImageId: String,
    ): LocalNoteImageEntity? {

        return database.withTransaction {

            val image = imageDao.findById(
                localRoomId = localRoomId,
                localImageId = localImageId,
            ) ?: return@withTransaction null

            imageDao.deleteById(
                localRoomId = localRoomId,
                localImageId = localImageId,
            )

            if (isRemoteImage(image)) {
                val note = requireNote(
                    localRoomId = image.localRoomId,
                    localNoteId = image.localNoteId,
                )

                markNoteChangedInTransaction(note)
            }

            image
        }
    }

    // MARK: - Delete All Images

    /**
     * 删除 Note 下全部图片。
     *
     * 只要存在已上传的远端图片，
     * Note Revision 就增加一次。
     */
    suspend fun deleteImagesForNote(
        localRoomId: String,
        localNoteId: String,
    ): List<LocalNoteImageEntity> {

        return database.withTransaction {

            val images = imageDao.listByNote(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

            if (images.isEmpty()) {
                return@withTransaction emptyList()
            }

            val hadRemoteImages = images.any(::isRemoteImage)

            imageDao.deleteByNote(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            )

            if (hadRemoteImages) {
                val note = requireNote(
                    localRoomId = localRoomId,
                    localNoteId = localNoteId,
                )

                markNoteChangedInTransaction(note)
            }

            images
        }
    }

    // MARK: - Shared Note Revision

    /**
     * 必须在 database.withTransaction 内调用。
     */
    private suspend fun markNoteChangedInTransaction(
        existing: LocalNoteEntity,
    ): LocalNoteEntity {

        val nextSyncState = when {
            existing.syncState ==
                    LocalNoteRepository.SYNC_CONFLICT ->
                LocalNoteRepository.SYNC_CONFLICT

            existing.remoteNoteId == null ->
                LocalNoteRepository.SYNC_LOCAL_ONLY

            else ->
                LocalNoteRepository.SYNC_PENDING
        }

        val isConflict =
            existing.syncState ==
                    LocalNoteRepository.SYNC_CONFLICT

        val updated = existing.copy(
            localRevision = existing.localRevision + 1,
            localUpdatedAt = System.currentTimeMillis(),

            syncState = nextSyncState,

            lastSyncError = if (isConflict) {
                existing.lastSyncError
            } else {
                null
            },

            pendingSnapshotJson = null,
            pendingSnapshotBaseVersion = existing.remoteVersion,
        )

        noteDao.update(updated)

        return updated
    }

    // MARK: - Helpers

    private suspend fun requireNote(
        localRoomId: String,
        localNoteId: String,
    ): LocalNoteEntity {

        return noteDao.findById(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        ) ?: error("LOCAL_NOTE_NOT_FOUND")
    }

    private fun isRemoteImage(
        image: LocalNoteImageEntity,
    ): Boolean {

        return image.uploadState ==
                NoteImageUploadState.Uploaded.rawValue &&
                !image.imageId.isNullOrBlank()
    }

}