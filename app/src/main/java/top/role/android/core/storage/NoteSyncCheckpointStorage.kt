/**
 * 保存 Note 增量同步进度。
 * 首次全量拉取的本地数据写入必须成功完成，才能提交 pulledAt
 * 只保存已经完整处理并提交的 checkpoint。
 * snapshotAt 和 cursor 属于单次同步任务状态，
 * 不在这里持久化。
 */

package top.role.android.core.storage

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.noteSyncDataStore by preferencesDataStore(
    name = "toprole_note_sync",
)

class NoteSyncCheckpointStorage(
    private val context: Context,
) {

    // MARK: - Read

    suspend fun getCheckpoint(
        localOwnerUserId: String,
    ): Double? {

        require(localOwnerUserId.isNotBlank()) {
            "LOCAL_OWNER_USER_ID_REQUIRED"
        }

        val key = checkpointKey(localOwnerUserId)

        return context.noteSyncDataStore
            .data
            .first()[key]
    }

    // MARK: - Commit

    suspend fun saveCheckpoint(
        localOwnerUserId: String,
        checkpoint: Double,
    ) {

        require(localOwnerUserId.isNotBlank()) {
            "LOCAL_OWNER_USER_ID_REQUIRED"
        }

        require(checkpoint.isFinite() && checkpoint >= 0.0) {
            "NOTE_CHECKPOINT_INVALID"
        }

        val key = checkpointKey(localOwnerUserId)

        context.noteSyncDataStore.edit { preferences ->

            val current = preferences[key]

            // 防止较早的同步任务覆盖更新的 checkpoint。
            preferences[key] = maxOf(
                current ?: 0.0,
                checkpoint,
            )
        }
    }

    // MARK: - Clear

    suspend fun clearCheckpoint(
        localOwnerUserId: String,
    ) {

        require(localOwnerUserId.isNotBlank()) {
            "LOCAL_OWNER_USER_ID_REQUIRED"
        }

        val key = checkpointKey(localOwnerUserId)

        context.noteSyncDataStore.edit { preferences ->
            preferences.remove(key)
        }
    }

    // MARK: - Keys

    private fun checkpointKey(
        localOwnerUserId: String,
    ) = doublePreferencesKey(
        "note_checkpoint_$localOwnerUserId"
    )
}