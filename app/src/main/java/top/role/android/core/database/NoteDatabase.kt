package top.role.android.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import top.role.android.core.database.note.dao.LocalNoteDao
import top.role.android.core.database.note.dao.LocalNoteImageDao
import top.role.android.core.database.note.dao.LocalNoteOperationDao
import top.role.android.core.database.note.dao.LocalRoomDao

import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.entity.LocalNoteImageEntity
import top.role.android.core.database.note.entity.LocalRoomEntity
import top.role.android.core.database.note.entity.LocalNoteOperationEntity

@Database(
    entities = [
        LocalRoomEntity::class,
        LocalNoteEntity::class,
        LocalNoteImageEntity::class,
        LocalNoteOperationEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class NoteDatabase : RoomDatabase() {

    abstract fun localRoomDao(): LocalRoomDao

    abstract fun localNoteDao(): LocalNoteDao

    abstract fun localNoteImageDao(): LocalNoteImageDao

    abstract fun localNoteOperationDao(): LocalNoteOperationDao

    companion object {

        fun create(
            context: Context,
        ): NoteDatabase {

            return Room.databaseBuilder(
                context.applicationContext,
                NoteDatabase::class.java,
                "note.db",
            ).build()
        }
    }
}
