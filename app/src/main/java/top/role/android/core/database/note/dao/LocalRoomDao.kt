
package top.role.android.core.database.note.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import top.role.android.core.database.note.entity.LocalRoomEntity

@Dao
interface LocalRoomDao {

    @Query("""
        SELECT * FROM local_rooms
        WHERE identityKey = :identityKey
        LIMIT 1
    """)
    suspend fun findByIdentityKey(
        identityKey: String,
    ): LocalRoomEntity?

    @Query("""
        SELECT * FROM local_rooms
        WHERE localRoomId = :localRoomId
        LIMIT 1
    """)
    suspend fun findById(
        localRoomId: String,
    ): LocalRoomEntity?

    @Query("""
        SELECT * FROM local_rooms
        WHERE remoteUserId = :remoteUserId
        LIMIT 1
    """)
    suspend fun findByRemoteUserId(
        remoteUserId: String,
    ): LocalRoomEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(
        room: LocalRoomEntity,
    ): Long

    @Query("""
        UPDATE local_rooms
        SET lastActiveAt = :timestamp
        WHERE localRoomId = :localRoomId
    """)
    suspend fun updateLastActiveAt(
        localRoomId: String,
        timestamp: Long,
    )

    @Query("""
        SELECT * FROM local_rooms
        ORDER BY lastActiveAt DESC
    """)
    suspend fun listAll(): List<LocalRoomEntity>
}
