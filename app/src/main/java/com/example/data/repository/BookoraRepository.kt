package com.example.data.repository

import android.net.Uri
import com.example.data.local.AppSettings
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.BookoraDao
import com.example.data.local.CategoryEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.ReaderThemeMode
import com.example.data.local.ReadingProgressEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferences
import com.example.util.ImportedPdfInfo
import com.example.util.PasswordHasher
import com.example.util.PdfFileManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.UUID

class BookoraRepository(
    private val dao: BookoraDao,
    private val prefs: UserPreferences,
    private val pdfManager: PdfFileManager
) {
    private val seedMutex = Mutex()

    val appSettings: Flow<AppSettings> = prefs.settingsFlow
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val books: Flow<List<BookEntity>> = dao.observeAllBooks()
    val allUsers: Flow<List<UserEntity>> = dao.observeAllUsers()
    val totalBookCount: Flow<Int> = dao.observeBookCount()
    val totalUserCount: Flow<Int> = dao.observeUserCount()
    val totalAdminCount: Flow<Int> = dao.observeAdminCount()
    val totalDownloadCount: Flow<Int> = dao.observeTotalDownloadsCount()

    fun observeUser(userId: String): Flow<UserEntity?> = dao.observeUserById(userId)
    fun observeBook(bookId: String): Flow<BookEntity?> = dao.observeBookById(bookId)
    fun observeFavorites(userId: String): Flow<List<FavoriteEntity>> = dao.observeFavorites(userId)
    fun observeDownloads(userId: String): Flow<List<DownloadEntity>> = dao.observeDownloads(userId)
    fun observeReadingProgress(userId: String): Flow<List<ReadingProgressEntity>> =
        dao.observeReadingProgress(userId)
    fun observeBookmarksForUser(userId: String): Flow<List<BookmarkEntity>> =
        dao.observeAllBookmarksForUser(userId)
    fun observeBookmarksForBook(userId: String, bookId: String): Flow<List<BookmarkEntity>> =
        dao.observeBookmarksForBook(userId, bookId)

    suspend fun ensureSeeded() = seedMutex.withLock {
        if (dao.getCategoryCountSync() > 0 && dao.getBookCountSync() > 0) return@withLock

        val now = System.currentTimeMillis()
        val seedCategories = listOf(
            CategoryEntity("cat_science", "Science", "Astrophysics, biology, chemistry, and natural discovery.", "SCIENCE", 1, now),
            CategoryEntity("cat_technology", "Technology", "Systems engineering, computing, and architecture.", "TECHNOLOGY", 2, now),
            CategoryEntity("cat_math", "Mathematics", "Pure mathematics, geometry, and analytical theory.", "MATHEMATICS", 3, now),
            CategoryEntity("cat_literature", "Literature", "Classic prose, literary criticism, and timeless essays.", "LITERATURE", 4, now),
            CategoryEntity("cat_history", "History", "World civilizations, archives, and cultural heritage.", "HISTORY", 5, now),
            CategoryEntity("cat_religion", "Religion", "Comparative traditions, ethics, and sacred heritage.", "RELIGION", 6, now),
            CategoryEntity("cat_education", "Education", "Pedagogy, cognitive mastery, and study frameworks.", "EDUCATION", 7, now),
            CategoryEntity("cat_novels", "Novels", "Immersive fiction, contemporary tales, and adventures.", "NOVELS", 8, now),
            CategoryEntity("cat_languages", "Languages", "Linguistics, phonetics, and multilingual fluency.", "LANGUAGES", 9, now),
            CategoryEntity("cat_general", "General Knowledge", "Encyclopedic essays, earth sciences, and civic literacy.", "GENERAL", 10, now)
        )
        if (dao.getCategoryCountSync() == 0) {
            dao.insertCategories(seedCategories)
        }

        if (dao.getBookCountSync() == 0) {
            data class SeedSpec(
                val id: String,
                val title: String,
                val author: String,
                val description: String,
                val categoryId: String,
                val coverType: String,
                val assetPath: String,
                val featured: Boolean,
                val offsetMs: Long
            )

            val specs = listOf(
                SeedSpec(
                    id = "book_cosmic_horizons",
                    title = "Cosmic Horizons & Modern Astrophysics",
                    author = "Dr. Elena Vance",
                    description = "An authoritative journey from stellar nurseries and nucleosynthesis to gravitational waves and exoplanet atmospheres, written for curious minds.",
                    categoryId = "cat_science",
                    coverType = "ASSET_SCIENCE",
                    assetPath = "books/cosmic_horizons.pdf",
                    featured = true,
                    offsetMs = 1000L
                ),
                SeedSpec(
                    id = "book_echoes_antiquity",
                    title = "Echoes of World Literature",
                    author = "Clara Beaumont",
                    description = "Explore the evolution of narrative craft from oral epics and classical verse to modernist prose, metaphor, and critical empathy.",
                    categoryId = "cat_literature",
                    coverType = "ASSET_LITERATURE",
                    assetPath = "books/echoes_of_antiquity.pdf",
                    featured = true,
                    offsetMs = 2000L
                ),
                SeedSpec(
                    id = "book_systems_arch",
                    title = "Clean Systems & Distributed Engineering",
                    author = "Marcus Chen",
                    description = "Practical architectural blueprints for resilient distributed software, consensus protocols, observability, and low-latency data pipelines.",
                    categoryId = "cat_technology",
                    coverType = "PRESET_NAVY",
                    assetPath = "books/systems_architecture.pdf",
                    featured = true,
                    offsetMs = 3000L
                ),
                SeedSpec(
                    id = "book_elegance_numbers",
                    title = "The Elegance of Pure Mathematics",
                    author = "Prof. Julian Mercer",
                    description = "Discover how prime numbers, group symmetry, and continuous calculus illuminate cryptography, physics, and geometric beauty.",
                    categoryId = "cat_math",
                    coverType = "PRESET_ROYAL",
                    assetPath = "books/elegance_of_numbers.pdf",
                    featured = true,
                    offsetMs = 4000L
                ),
                SeedSpec(
                    id = "book_chronicles_civ",
                    title = "Chronicles of Great Civilizations",
                    author = "Dr. Tariq Al-Mansoor",
                    description = "Trace ancient caravan scholarship, the printing revolution, and enduring lessons from history's vibrant crossroads of knowledge.",
                    categoryId = "cat_history",
                    coverType = "PRESET_BURGUNDY",
                    assetPath = "books/chronicles_of_civilizations.pdf",
                    featured = false,
                    offsetMs = 5000L
                ),
                SeedSpec(
                    id = "book_sacred_traditions",
                    title = "Ethics & Sacred Traditions",
                    author = "Dr. Nadia Haddad",
                    description = "A respectful comparative introduction to moral philosophy, contemplative scholarship, and shared ethical values across world traditions.",
                    categoryId = "cat_religion",
                    coverType = "PRESET_EMERALD",
                    assetPath = "books/sacred_traditions.pdf",
                    featured = false,
                    offsetMs = 6000L
                ),
                SeedSpec(
                    id = "book_pedagogy_mastery",
                    title = "Foundations of Active Learning",
                    author = "Sarah Linwood",
                    description = "Evidence-based techniques for deep comprehension, spaced repetition, deliberate focus, and building lifelong intellectual habits.",
                    categoryId = "cat_education",
                    coverType = "PRESET_NAVY",
                    assetPath = "books/pedagogy_of_mastery.pdf",
                    featured = false,
                    offsetMs = 7000L
                ),
                SeedSpec(
                    id = "book_lanterns_harbor",
                    title = "Lanterns at Midnight Harbor",
                    author = "Arthur Pendelton",
                    description = "A luminous maritime novel following a watchmaker's son across misty northern islands in search of an old archive of promises.",
                    categoryId = "cat_novels",
                    coverType = "PRESET_BURGUNDY",
                    assetPath = "books/lanterns_at_harbor.pdf",
                    featured = true,
                    offsetMs = 8000L
                ),
                SeedSpec(
                    id = "book_polyglot_compass",
                    title = "The Polyglot's Compass",
                    author = "Elena Rostova",
                    description = "Master phonetics, living grammar patterns, and bilingual reading strategies designed for rapid, joyful language acquisition.",
                    categoryId = "cat_languages",
                    coverType = "PRESET_EMERALD",
                    assetPath = "books/polyglot_compass.pdf",
                    featured = false,
                    offsetMs = 9000L
                ),
                SeedSpec(
                    id = "book_atlas_curiosities",
                    title = "Atlas of Essential Knowledge",
                    author = "Dr. Samuel Brooks",
                    description = "A concise compendium covering Earth's oceans and atmosphere, pivotal inventions, and critical thinking in the modern era.",
                    categoryId = "cat_general",
                    coverType = "PRESET_ROYAL",
                    assetPath = "books/atlas_of_curiosities.pdf",
                    featured = false,
                    offsetMs = 10000L
                )
            )

            val entities = specs.map { spec ->
                val (pages, size) = runCatching { pdfManager.inspectAssetPdf(spec.assetPath) }
                    .getOrDefault(3 to 12_400L)
                BookEntity(
                    id = spec.id,
                    title = spec.title,
                    author = spec.author,
                    description = spec.description,
                    categoryId = spec.categoryId,
                    coverType = spec.coverType,
                    coverPath = null,
                    pdfSourceType = "ASSET",
                    pdfSourcePath = spec.assetPath,
                    pageCount = pages,
                    fileSizeBytes = size,
                    isFeatured = spec.featured,
                    downloadCount = 0,
                    createdAt = now - spec.offsetMs
                )
            }
            dao.insertBooks(entities)
        }
    }

    // Authentication
    suspend fun registerUser(
        fullName: String,
        email: String,
        password: String,
        claimAdminIfFirst: Boolean
    ): Result<UserEntity> = runCatching {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        require(cleanName.length >= 2) { "Please enter your full name (at least 2 characters)." }
        require(cleanEmail.contains("@") && cleanEmail.contains(".")) { "Please enter a valid email address." }
        require(password.length >= 6) { "Password must be at least 6 characters." }

        if (dao.getUserByEmail(cleanEmail) != null) {
            error("An account with this email already exists.")
        }

        val adminExists = dao.getAdminCountSync() > 0
        val assignedRole = if (!adminExists && claimAdminIfFirst) "ADMIN" else "USER"

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val user = UserEntity(
            id = "user_${UUID.randomUUID()}",
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = hash,
            passwordSalt = salt,
            role = assignedRole,
            createdAt = System.currentTimeMillis()
        )
        dao.insertUser(user)
        prefs.setCurrentUserId(user.id)
        prefs.setHasSeenOnboarding(true)
        user
    }

    suspend fun loginUser(email: String, password: String): Result<UserEntity> = runCatching {
        val cleanEmail = email.trim().lowercase()
        require(cleanEmail.isNotBlank() && password.isNotBlank()) { "Please enter both email and password." }
        val user = dao.getUserByEmail(cleanEmail) ?: error("Invalid email or password.")
        val valid = PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)
        if (!valid) error("Invalid email or password.")
        prefs.setCurrentUserId(user.id)
        prefs.setHasSeenOnboarding(true)
        user
    }

    suspend fun logout() {
        prefs.setCurrentUserId(null)
    }

    suspend fun claimAdminRoleIfNone(userId: String): Result<Unit> = runCatching {
        if (dao.getAdminCountSync() > 0) {
            error("An administrator account already exists.")
        }
        dao.updateUserRole(userId, "ADMIN")
    }

    suspend fun toggleUserRole(targetUserId: String, actingAdminId: String): Result<Unit> = runCatching {
        val acting = dao.getUserByIdSync(actingAdminId) ?: error("User not found.")
        if (acting.role != "ADMIN") error("Only administrators can update user roles.")
        val target = dao.getUserByIdSync(targetUserId) ?: error("Target user not found.")
        if (target.role == "ADMIN") {
            if (dao.getAdminCountSync() <= 1) {
                error("Cannot demote the last remaining administrator.")
            }
            dao.updateUserRole(targetUserId, "USER")
        } else {
            dao.updateUserRole(targetUserId, "ADMIN")
        }
    }

    // Preferences
    suspend fun completeOnboarding() = prefs.setHasSeenOnboarding(true)
    suspend fun reopenOnboarding() = prefs.setHasSeenOnboarding(false)
    suspend fun setReaderTheme(mode: ReaderThemeMode) = prefs.setReaderTheme(mode)
    suspend fun setReaderVerticalScroll(vertical: Boolean) = prefs.setReaderVerticalScroll(vertical)
    suspend fun setUseDarkAppTheme(dark: Boolean) = prefs.setUseDarkAppTheme(dark)

    // PDF Import & Book Management (Admin)
    suspend fun inspectAndStagePdf(uri: Uri): Result<ImportedPdfInfo> = pdfManager.importPdfFromUri(uri)

    suspend fun importCoverImage(uri: Uri): Result<String> = pdfManager.importCoverImageFromUri(uri)

    suspend fun createUploadedBook(
        title: String,
        author: String,
        description: String,
        categoryId: String,
        coverType: String,
        coverPath: String?,
        pdfInfo: ImportedPdfInfo,
        isFeatured: Boolean
    ): Result<BookEntity> = runCatching {
        require(title.trim().isNotEmpty()) { "Book title is required." }
        require(author.trim().isNotEmpty()) { "Author name is required." }
        require(categoryId.isNotBlank()) { "Please select a category." }

        val book = BookEntity(
            id = "book_${UUID.randomUUID()}",
            title = title.trim(),
            author = author.trim(),
            description = description.trim().ifBlank { "Uploaded to BOOKORA Digital Library." },
            categoryId = categoryId,
            coverType = if (!coverPath.isNullOrBlank()) "FILE" else coverType,
            coverPath = coverPath,
            pdfSourceType = "FILE",
            pdfSourcePath = pdfInfo.internalPath,
            pageCount = pdfInfo.pageCount,
            fileSizeBytes = pdfInfo.fileSizeBytes,
            isFeatured = isFeatured,
            downloadCount = 0,
            createdAt = System.currentTimeMillis()
        )
        dao.insertBook(book)
        book
    }

    suspend fun updateBook(
        existing: BookEntity,
        title: String,
        author: String,
        description: String,
        categoryId: String,
        coverType: String,
        coverPath: String?,
        isFeatured: Boolean
    ): Result<Unit> = runCatching {
        require(title.trim().isNotEmpty()) { "Book title cannot be empty." }
        require(author.trim().isNotEmpty()) { "Author name cannot be empty." }
        val updated = existing.copy(
            title = title.trim(),
            author = author.trim(),
            description = description.trim().ifBlank { existing.description },
            categoryId = categoryId,
            coverType = if (!coverPath.isNullOrBlank()) "FILE" else coverType,
            coverPath = coverPath,
            isFeatured = isFeatured
        )
        dao.updateBook(updated)
    }

    suspend fun deleteBook(book: BookEntity): Result<Unit> = runCatching {
        dao.deleteBookmarksForBook(book.id)
        dao.deleteProgressForBook(book.id)
        dao.deleteFavoritesForBook(book.id)
        dao.deleteDownloadsForBook(book.id)
        dao.deleteBookById(book.id)
        if (book.pdfSourceType == "FILE") {
            pdfManager.deleteFileIfExists(book.pdfSourcePath)
        }
        pdfManager.deleteFileIfExists(book.coverPath)
    }

    // Category Management (Admin)
    suspend fun createCategory(name: String, description: String, iconKey: String): Result<Unit> = runCatching {
        val clean = name.trim()
        require(clean.length >= 2) { "Category name must be at least 2 characters." }
        val existing = dao.observeCategories().first()
        if (existing.any { it.name.equals(clean, ignoreCase = true) }) {
            error("A category named '$clean' already exists.")
        }
        val nextSort = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        dao.insertCategory(
            CategoryEntity(
                id = "cat_${UUID.randomUUID()}",
                name = clean,
                description = description.trim().ifBlank { "Curated $clean collection." },
                iconKey = iconKey,
                sortOrder = nextSort,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity, name: String, description: String, iconKey: String): Result<Unit> = runCatching {
        val clean = name.trim()
        require(clean.length >= 2) { "Category name must be at least 2 characters." }
        dao.updateCategory(
            category.copy(
                name = clean,
                description = description.trim().ifBlank { category.description },
                iconKey = iconKey
            )
        )
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> = runCatching {
        val allCats = dao.observeCategories().first()
        if (allCats.size <= 1) error("At least one category must remain in the library.")
        val fallback = allCats.firstOrNull { it.id != categoryId }
            ?: error("No fallback category found.")
        dao.reassignBookCategories(categoryId, fallback.id)
        dao.deleteCategoryById(categoryId)
    }

    // Favorites
    suspend fun toggleFavorite(userId: String, bookId: String, currentlyFavorite: Boolean): Result<Boolean> = runCatching {
        if (currentlyFavorite) {
            dao.deleteFavorite(userId, bookId)
            false
        } else {
            dao.insertFavorite(FavoriteEntity(userId, bookId, System.currentTimeMillis()))
            true
        }
    }

    // Offline Downloads & Export
    suspend fun downloadBookOffline(userId: String, book: BookEntity): Result<DownloadEntity> = runCatching {
        val file = pdfManager.downloadBookOffline(book).getOrThrow()
        val entity = DownloadEntity(
            userId = userId,
            bookId = book.id,
            localFilePath = file.absolutePath,
            fileSizeBytes = file.length(),
            downloadedAt = System.currentTimeMillis()
        )
        dao.insertDownload(entity)
        dao.incrementDownloadCount(book.id)
        entity
    }

    suspend fun removeOfflineDownload(userId: String, download: DownloadEntity): Result<Unit> = runCatching {
        dao.deleteDownload(userId, download.bookId)
        pdfManager.deleteFileIfExists(download.localFilePath)
    }

    suspend fun exportBookToDeviceDownloads(book: BookEntity, offlinePath: String?): Result<String> = runCatching {
        val sourceFile = pdfManager.ensureReadablePdfFile(book, offlinePath).getOrThrow()
        pdfManager.exportToDeviceDownloads(book, sourceFile).getOrThrow()
    }

    // Reading Progress & Bookmarks
    suspend fun saveReadingProgress(userId: String, bookId: String, pageIndex: Int, totalPages: Int) {
        if (userId.isBlank() || totalPages <= 0) return
        dao.upsertReadingProgress(
            ReadingProgressEntity(
                userId = userId,
                bookId = bookId,
                currentPage = pageIndex.coerceIn(0, totalPages - 1),
                totalPages = totalPages,
                lastReadAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addBookmark(userId: String, bookId: String, pageIndex: Int, note: String): Result<Unit> = runCatching {
        dao.insertBookmark(
            BookmarkEntity(
                id = "bm_${UUID.randomUUID()}",
                userId = userId,
                bookId = bookId,
                pageNumber = pageIndex,
                note = note.trim().ifBlank { "Page ${pageIndex + 1} Bookmark" },
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBookmark(userId: String, bookmarkId: String): Result<Unit> = runCatching {
        dao.deleteBookmark(bookmarkId, userId)
    }

    // PDF File access & rendering
    suspend fun getReadablePdfFile(book: BookEntity, offlinePath: String?): Result<File> =
        pdfManager.ensureReadablePdfFile(book, offlinePath)

    suspend fun renderPdfPage(file: File, pageIndex: Int, targetWidthPx: Int) =
        pdfManager.renderPdfPage(file, pageIndex, targetWidthPx)
}
