package top.role.android.core.database.note.repository

import androidx.room.withTransaction
import java.util.UUID
import top.role.android.core.database.NoteDatabase
import top.role.android.core.database.note.entity.LocalRoomEntity

class LocalRoomRepository(
    private val database: NoteDatabase,
) {

    private val dao = database.localRoomDao()

    companion object {
        private const val GUEST_IDENTITY_KEY = "guest"

        private fun userIdentityKey(
            remoteUserId: String,
        ): String {
            return "user:$remoteUserId"
        }
    }

    // MARK: - Guest Room

    suspend fun getOrCreateGuestRoom(): LocalRoomEntity {
        return getOrCreateRoom(
            identityKey = GUEST_IDENTITY_KEY,
            remoteUserId = null,
        )
    }

    // MARK: - User Room

    suspend fun getOrCreateUserRoom(
        remoteUserId: String,
    ): LocalRoomEntity {

        val normalizedUserId = remoteUserId.trim()

        require(normalizedUserId.isNotEmpty()) {
            "remoteUserId must not be blank."
        }

        return getOrCreateRoom(
            identityKey = userIdentityKey(normalizedUserId),
            remoteUserId = normalizedUserId,
        )
    }

    // MARK: - Resolve

    private suspend fun getOrCreateRoom(
        identityKey: String,
        remoteUserId: String?,
    ): LocalRoomEntity {

        return database.withTransaction {

            val existing = dao.findByIdentityKey(
                identityKey = identityKey,
            )

            if (existing != null) {
                val now = System.currentTimeMillis()

                dao.updateLastActiveAt(
                    localRoomId = existing.localRoomId,
                    timestamp = now,
                )

                return@withTransaction existing.copy(
                    lastActiveAt = now,
                )
            }

            val now = System.currentTimeMillis()

            val room = LocalRoomEntity(
                localRoomId = UUID.randomUUID().toString(),
                identityKey = identityKey,
                remoteUserId = remoteUserId,
                createdAt = now,
                lastActiveAt = now,
            )

            dao.insert(room)

            // 再次查询，确保返回数据库中实际存在的记录。
            dao.findByIdentityKey(identityKey)
                ?: error("Failed to create LocalRoom.")
        }
    }

    // MARK: - Lookup

    suspend fun findById(
        localRoomId: String,
    ): LocalRoomEntity? {
        return dao.findById(localRoomId)
    }

    suspend fun findByRemoteUserId(
        remoteUserId: String,
    ): LocalRoomEntity? {

        val normalizedUserId = remoteUserId.trim()

        if (normalizedUserId.isEmpty()) {
            return null
        }

        return dao.findByRemoteUserId(normalizedUserId)
    }

    suspend fun listAll(): List<LocalRoomEntity> {
        return dao.listAll()
    }

    // MARK: - Activity

    suspend fun markActive(
        localRoomId: String,
    ) {
        val room = dao.findById(localRoomId)
            ?: error("LocalRoom does not exist.")

        dao.updateLastActiveAt(
            localRoomId = room.localRoomId,
            timestamp = System.currentTimeMillis(),
        )
    }
}
