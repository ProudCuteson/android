package top.role.android.core.data.note

import java.io.File
import java.util.UUID
import android.net.Uri
import androidx.core.net.toUri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import top.role.android.core.data.image.ImageRepository
import top.role.android.core.data.image.ImageSourceInfo
import top.role.android.core.data.image.ImageSourceInspector
import top.role.android.core.data.image.LocalImageFileStore
import top.role.android.core.database.note.entity.LocalNoteImageEntity
import top.role.android.core.database.note.repository.LocalNoteImageRepository
import top.role.android.core.model.image.MobileImagePreview
import top.role.android.core.model.image.MobileImageScene
import top.role.android.core.model.image.MobileImageVariantKind
import top.role.android.core.model.image.NoteImageUploadState

class NoteImageService(
    private val mediaCoordinator: NoteMediaCoordinator,
    private val localRepository: LocalNoteImageRepository,
    private val fileStore: LocalImageFileStore,
    private val sourceInspector: ImageSourceInspector,
    private val imageRepository: ImageRepository,
) {

    private val uploadMutex = Mutex()

    // MARK: - Read

    fun observeImages(
        localRoomId: String,
        localNoteId: String,
    ): Flow<List<LocalNoteImageEntity>> {
        return localRepository.observeImages(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    suspend fun listImages(
        localRoomId: String,
        localNoteId: String,
    ): List<LocalNoteImageEntity> {
        return localRepository.listImages(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )
    }

    // MARK: - Add

    suspend fun addImage(
        localRoomId: String,
        localNoteId: String,
        sourceUri: Uri,
    ): LocalNoteImageEntity {

        require(localRoomId.isNotBlank()) {
            "LOCAL_ROOM_ID_REQUIRED"
        }

        require(localNoteId.isNotBlank()) {
            "LOCAL_NOTE_ID_REQUIRED"
        }

        val sourceInfo = sourceInspector.inspect(
            sourceUri = sourceUri,
        )

        val localPath = fileStore.importImage(
            sourceUri = sourceUri,
            mime = sourceInfo.mime,
        )

        val now = System.currentTimeMillis()

        val localImage = LocalNoteImageEntity(
            localImageId = UUID.randomUUID().toString(),
            localRoomId = localRoomId,
            localNoteId = localNoteId,
            imageId = null,
            localPath = localPath,
            mime = sourceInfo.mime,
            width = sourceInfo.width,
            height = sourceInfo.height,
            bytes = sourceInfo.bytes,
            uploadState = NoteImageUploadState.Pending.rawValue,
            uploadError = null,
            position = localRepository.nextPosition(
                localRoomId = localRoomId,
                localNoteId = localNoteId,
            ),
            createdAt = now,
            updatedAt = now,
        )

        try {
            localRepository.addImage(localImage)
        } catch (error: Throwable) {
            fileStore.delete(localPath = localPath)
            throw error
        }

        // 本地保存完成。
        // 远端上传由 AppRoot 统一调度。

        return localImage

    }

    // MARK: - Upload

    private suspend fun upload(
        localRoomId: String,
        localImageId: String,
    ) {
        val local = localRepository.findImage(
            localRoomId = localRoomId,
            localImageId = localImageId,
        ) ?: return

        // 1. 已正式提交，不需要重复上传。
        if (
            local.uploadState ==
            NoteImageUploadState.Uploaded.rawValue &&
            !local.imageId.isNullOrBlank()
        ) {
            return
        }

        // 2. 已经上传到远端，但尚未完成 Note 提交。
        // 直接恢复提交，不重复上传图片。
        if (
            local.uploadState ==
            NoteImageUploadState.RemoteReady.rawValue
        ) {
            require(!local.imageId.isNullOrBlank()) {
                "REMOTE_IMAGE_ID_REQUIRED"
            }

            mediaCoordinator.commitUploadedImage(
                localRoomId = localRoomId,
                localImageId = localImageId,
            )

            return
        }

        // 3. 开始上传。
        val acquired = localRepository.tryMarkUploading(
            localRoomId = localRoomId,
            localImageId = localImageId,
        )

        if (!acquired) {
            return
        }

        // 4. 检查本地文件。
        val localFile = File(local.localPath)

        if (!localFile.exists() || !localFile.isFile) {
            localRepository.markUploadFailed(
                localRoomId = localRoomId,
                localImageId = localImageId,
                errorMessage = "LOCAL_IMAGE_FILE_NOT_FOUND",
            )
            return
        }

        if (local.bytes <= 0L) {
            localRepository.markUploadFailed(
                localRoomId = localRoomId,
                localImageId = localImageId,
                errorMessage = "IMAGE_SIZE_INVALID",
            )
            return
        }

        if (local.mime.isBlank()) {
            localRepository.markUploadFailed(
                localRoomId = localRoomId,
                localImageId = localImageId,
                errorMessage = "IMAGE_MIME_MISSING",
            )
            return
        }


        // 5. 第一阶段：远端上传 + RemoteReady 持久化。
        try {
            val sourceInfo = ImageSourceInfo(
                mime = local.mime,
                bytes = local.bytes,
                fileName = localFile.name,
                width = local.width,
                height = local.height,
            )

            val asset = imageRepository.uploadPrivateImage(
                sourceUri = localFile.toUri(),
                sourceInfo = sourceInfo,
                scene = MobileImageScene.Note,
            )

            // 持久化远端 imageId。
            // 此时还不增加 Note Revision。
            localRepository.markRemoteReady(
                localRoomId = localRoomId,
                localImageId = localImageId,
                imageId = asset.id,
            )

        } catch (error: CancellationException) {
            throw error

        } catch (error: Exception) {
            localRepository.markUploadFailed(
                localRoomId = localRoomId,
                localImageId = localImageId,
                errorMessage = normalizeUploadError(error),
            )

            throw error
        }

        // 6. 第二阶段：正式提交 Media 与 Note。
        // 必须放在上面的 try-catch 外面。
        mediaCoordinator.commitUploadedImage(
            localRoomId = localRoomId,
            localImageId = localImageId,
        )
    }

    suspend fun retryUpload(
        localRoomId: String,
        localImageId: String,
    ) {
        localRepository.requeueImage(
            localRoomId = localRoomId,
            localImageId = localImageId,
        )
    }

    // MARK: - Upload Recovery

    // 新增：处理整个 Local Room 的待处理图片。
    suspend fun uploadPendingByRoom(
        localRoomId: String,
        includeFailed: Boolean,
        canContinue: suspend () -> Boolean,
        limit: Int = 20,
    ) {
        require(limit > 0) {
            "IMAGE_UPLOAD_LIMIT_INVALID"
        }

        uploadMutex.withLock {

            if (!canContinue()) {
                return@withLock
            }

            val pending = if (includeFailed) {

                localRepository.findImagesToUploadByRoom(
                    localRoomId = localRoomId,
                    limit = limit,
                )

            } else {

                localRepository.observePendingImagesByRoom(
                    localRoomId = localRoomId,
                ).first().take(limit)
            }

            for (image in pending) {

                // 每处理一张图片前重新检查网络及身份。
                if (!canContinue()) {
                    break
                }

                try {
                    upload(
                        localRoomId = localRoomId,
                        localImageId = image.localImageId,
                    )

                } catch (error: CancellationException) {
                    throw error

                } catch (error: Exception) {
                    android.util.Log.w(
                        "NoteImage",
                        "Process image failed: ${image.localImageId}",
                        error,
                    )
                }
            }
        }
    }

    // 恢复进程中断遗留的 Uploading 状态。
    suspend fun recoverInterruptedUploads(
        localRoomId: String,
    ) {
        uploadMutex.withLock {
            localRepository.resetInterruptedUploads(
                localRoomId = localRoomId,
            )
        }
    }

    // MARK: - Position

    suspend fun updatePosition(
        localRoomId: String,
        localImageId: String,
        position: Int,
    ) {
        mediaCoordinator.updateImagePosition(
            localRoomId = localRoomId,
            localImageId = localImageId,
            position = position,
        )
    }

    // MARK: - Preview

    suspend fun getPreview(
        imageId: String,
        kind: MobileImageVariantKind = MobileImageVariantKind.Preview,
    ): MobileImagePreview {
        return imageRepository.getPreviewUrl(
            imageId = imageId,
            kind = kind,
        )
    }

    // MARK: - Delete

    suspend fun removeImage(
        localRoomId: String,
        localImageId: String,
    ) {
        val removed = mediaCoordinator.deleteImage(
            localRoomId = localRoomId,
            localImageId = localImageId,
        ) ?: return

        fileStore.delete(
            localPath = removed.localPath,
        )
    }

    suspend fun removeAllImagesForNote(
        localRoomId: String,
        localNoteId: String,
    ) {
        val removed = mediaCoordinator.deleteImagesForNote(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        )

        removed.forEach { image ->
            fileStore.delete(
                localPath = image.localPath,
            )
        }
    }

    // MARK: - Internal

    private fun normalizeUploadError(
        error: Throwable,
    ): String {
        return error.message
            ?.takeIf { it.isNotBlank() }
            ?.take(500)
            ?: error.javaClass.simpleName
    }
}