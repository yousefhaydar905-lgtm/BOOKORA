package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String, // "ADMIN" or "USER"
    val createdAt: Long
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val sortOrder: Int,
    val createdAt: Long
)

@Entity(
    tableName = "books",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_DEFAULT
        )
    ],
    indices = [Index("categoryId")]
)
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val description: String,
    val categoryId: String,
    val coverType: String, // "ASSET_SCIENCE", "ASSET_LITERATURE", "PRESET_NAVY", "PRESET_ROYAL", "PRESET_EMERALD", "PRESET_BURGUNDY", "FILE"
    val coverPath: String? = null,
    val pdfSourceType: String, // "ASSET" or "FILE"
    val pdfSourcePath: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val isFeatured: Boolean = false,
    val downloadCount: Int = 0,
    val createdAt: Long
)

@Entity(
    tableName = "favorites",
    primaryKeys = ["userId", "bookId"],
    indices = [Index("bookId")]
)
data class FavoriteEntity(
    val userId: String,
    val bookId: String,
    val createdAt: Long
)

@Entity(
    tableName = "downloads",
    primaryKeys = ["userId", "bookId"],
    indices = [Index("bookId")]
)
data class DownloadEntity(
    val userId: String,
    val bookId: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long
)

@Entity(
    tableName = "reading_progress",
    primaryKeys = ["userId", "bookId"],
    indices = [Index("bookId")]
)
data class ReadingProgressEntity(
    val userId: String,
    val bookId: String,
    val currentPage: Int, // 0-indexed page
    val totalPages: Int,
    val lastReadAt: Long
)

@Entity(
    tableName = "bookmarks",
    indices = [Index("userId"), Index("bookId")]
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bookId: String,
    val pageNumber: Int, // 0-indexed page
    val note: String,
    val createdAt: Long
)
