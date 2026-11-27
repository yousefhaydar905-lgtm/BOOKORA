package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        BookEntity::class,
        FavoriteEntity::class,
        DownloadEntity::class,
        ReadingProgressEntity::class,
        BookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BookoraDatabase : RoomDatabase() {
    abstract fun bookoraDao(): BookoraDao

    companion object {
        @Volatile
        private var INSTANCE: BookoraDatabase? = null

        fun getInstance(context: Context): BookoraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BookoraDatabase::class.java,
                    "bookora_library.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
