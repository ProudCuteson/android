package top.role.android.core.data.note.remote

import top.role.android.core.model.note.PersistedNoteSyncSnapshot
import top.role.android.core.model.note.NoteSyncMedia

/**
 * 将本地持久化的 Note 同步快照
 * 转换为远端 Push 请求模型。
 *
 * 不负责：
 * - 生成富文本
 * - 读取本地数据库
 * - 查询图片记录
 * - 上传图片
 *
 * 只负责模型转换。
 */

fun PersistedNoteSyncSnapshot.toRemoteRequest(): RemoteNotePushRequest {

    val richContent = requireNotNull(content) {
        "NOTE_CONTENT_REQUIRED"
    }

    return RemoteNotePushRequest(
        requestId = requestId,

        // Remote Identity
        noteId = noteId,
        clientKey = clientKey,
        baseVersion = baseVersion,

        // Placement
        dayKey = dayKey,
        onlyDay = onlyDay,

        // Content
        title = title,
        content = richContent,

        // Media
        media = media.map { it.toRemoteMedia() },

        // Properties
        pinned = pinned,
    )
}

private fun NoteSyncMedia.toRemoteMedia(): RemoteNoteMedia {

    return RemoteNoteMedia(
        type = type,
        imageId = imageId,
        order = order,
    )
}