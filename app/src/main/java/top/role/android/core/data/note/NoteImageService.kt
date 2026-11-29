package top.role.android.core.data.note

import java.io.File
import java.util.UUID
import android.net.Uri
import androidx.core.net.toUri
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

        // 上传失败不影响本地图片保存。
        try {
            upload(
                localRoomId = localRoomId,
                localImageId = localImage.localImageId,
            )
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // 保留本地记录，等待后续重试。
        }

        return localRepository.findImage(
            localRoomId = localRoomId,
            localImageId = localImage.localImageId,
        ) ?: localImage
    }

    // MARK: - Upload

    suspend fun upload(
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

        // 3. 检查本地文件。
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

        // 4. 开始上传。
        localRepository.markUploading(
            localRoomId = localRoomId,
            localImageId = localImageId,
        )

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
        upload(
            localRoomId = localRoomId,
            localImageId = localImageId,
        )
    }

    // MARK: - Upload Recovery

    suspend fun uploadPending(
        localRoomId: String,
        localNoteId: String,
        limit: Int = 20,
    ) {
        require(limit > 0) {
            "IMAGE_UPLOAD_LIMIT_INVALID"
        }

        val pending = localRepository.findImagesToUpload(
            localRoomId = localRoomId,
            localNoteId = localNoteId,
        ).take(limit)

        pending.forEach { image ->
            try {
                upload(
                    localRoomId = localRoomId,
                    localImageId = image.localImageId,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // 单张图片失败不阻断其他图片。
            }
        }
    }

    suspend fun recoverInterruptedUploads(
        localRoomId: String,
    ) {
        localRepository.resetInterruptedUploads(
            localRoomId = localRoomId,
        )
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