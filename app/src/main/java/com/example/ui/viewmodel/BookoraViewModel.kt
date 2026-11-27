package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettings
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.ReaderThemeMode
import com.example.data.local.ReadingProgressEntity
import com.example.data.local.UserEntity
import com.example.data.repository.BookoraRepository
import com.example.util.ImportedPdfInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class BookSortOrder(val label: String) {
    NEWEST("Newest"),
    TITLE_AZ("Title A–Z"),
    MOST_PAGES("Longest")
}

data class BookoraUiState(
    val isReady: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val currentUser: UserEntity? = null,
    val adminExists: Boolean = false,
    val categories: List<CategoryEntity> = emptyList(),
    val books: List<BookEntity> = emptyList(),
    val filteredBooks: List<BookEntity> = emptyList(),
    val favoriteBookIds: Set<String> = emptySet(),
    val downloadsByBookId: Map<String, DownloadEntity> = emptyMap(),
    val progressByBookId: Map<String, ReadingProgressEntity> = emptyMap(),
    val userBookmarks: List<BookmarkEntity> = emptyList(),
    val allUsers: List<UserEntity> = emptyList(),
    val totalBooksCount: Int = 0,
    val totalUsersCount: Int = 0,
    val totalDownloadsCount: Int = 0,
    val searchQuery: String = "",
    val selectedCategoryId: String? = null,
    val sortOrder: BookSortOrder = BookSortOrder.NEWEST,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val isBusy: Boolean = false,
    val downloadingBookIds: Set<String> = emptySet()
)

data class AdminUploadDraft(
    val pdfInfo: ImportedPdfInfo? = null,
    val coverPath: String? = null,
    val isProcessingFile: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class BookoraViewModel(
    private val repository: BookoraRepository
) : ViewModel() {

    private val _isSeeded = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _sortOrder = MutableStateFlow(BookSortOrder.NEWEST)
    private val _isAuthLoading = MutableStateFlow(false)
    private val _authError = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)
    private val _downloadingIds = MutableStateFlow<Set<String>>(emptySet())

    private val _uploadDraft = MutableStateFlow(AdminUploadDraft())
    val uploadDraft: StateFlow<AdminUploadDraft> = _uploadDraft.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val currentUserIdFlow: Flow<String?> = repository.appSettings.map { it.currentUserId }

    private val currentUserFlow: Flow<UserEntity?> = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(null) else repository.observeUser(uid)
    }

    private val favoritesFlow = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeFavorites(uid)
    }

    private val downloadsFlow = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeDownloads(uid)
    }

    private val progressFlow = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeReadingProgress(uid)
    }

    private val bookmarksFlow = currentUserIdFlow.flatMapLatest { uid ->
        if (uid.isNullOrBlank()) flowOf(emptyList()) else repository.observeBookmarksForUser(uid)
    }

    private val coreDataFlow = combine(
        _isSeeded,
        repository.appSettings,
        currentUserFlow,
        repository.totalAdminCount.map { it > 0 },
        repository.categories
    ) { seeded, settings, user, adminExists, categories ->
        CoreSlice(seeded, settings, user, adminExists, categories)
    }

    private val userCollectionsFlow = combine(
        repository.books,
        favoritesFlow,
        downloadsFlow,
        progressFlow,
        bookmarksFlow
    ) { books, favs, dls, prog, bms ->
        UserSlice(books, favs, dls, prog, bms)
    }

    private val adminStatsFlow = combine(
        repository.allUsers,
        repository.totalBookCount,
        repository.totalUserCount,
        repository.totalDownloadCount
    ) { users, bookCount, userCount, dlCount ->
        AdminSlice(users, bookCount, userCount, dlCount)
    }

    private val filterSliceFlow = combine(
        _searchQuery,
        _selectedCategoryId,
        _sortOrder,
        _isAuthLoading,
        _authError,
        _isBusy,
        _downloadingIds
    ) { arr ->
        FilterSlice(
            searchQuery = arr[0] as String,
            selectedCategoryId = arr[1] as String?,
            sortOrder = arr[2] as BookSortOrder,
            isAuthLoading = arr[3] as Boolean,
            authError = arr[4] as String?,
            isBusy = arr[5] as Boolean,
            downloadingIds = @Suppress("UNCHECKED_CAST") (arr[6] as Set<String>)
        )
    }

    val uiState: StateFlow<BookoraUiState> = combine(
        coreDataFlow,
        userCollectionsFlow,
        adminStatsFlow,
        filterSliceFlow
    ) { core, userCol, admin, filter ->
        val query = filter.searchQuery.trim().lowercase()
        val catId = filter.selectedCategoryId
        val filtered = userCol.books
            .asSequence()
            .filter { book ->
                val matchesCat = catId == null || book.categoryId == catId
                val matchesQuery = query.isEmpty() ||
                    book.title.lowercase().contains(query) ||
                    book.author.lowercase().contains(query)
                matchesCat && matchesQuery
            }
            .let { seq ->
                when (filter.sortOrder) {
                    BookSortOrder.NEWEST -> seq.sortedByDescending { it.createdAt }
                    BookSortOrder.TITLE_AZ -> seq.sortedBy { it.title.lowercase() }
                    BookSortOrder.MOST_PAGES -> seq.sortedByDescending { it.pageCount }
                }
            }
            .toList()

        BookoraUiState(
            isReady = core.seeded,
            settings = core.settings,
            currentUser = core.user,
            adminExists = core.adminExists,
            categories = core.categories,
            books = userCol.books,
            filteredBooks = filtered,
            favoriteBookIds = userCol.favorites.map { it.bookId }.toSet(),
            downloadsByBookId = userCol.downloads.associateBy { it.bookId },
            progressByBookId = userCol.progress.associateBy { it.bookId },
            userBookmarks = userCol.bookmarks,
            allUsers = admin.users,
            totalBooksCount = admin.bookCount,
            totalUsersCount = admin.userCount,
            totalDownloadsCount = admin.downloadCount,
            searchQuery = filter.searchQuery,
            selectedCategoryId = filter.selectedCategoryId,
            sortOrder = filter.sortOrder,
            isAuthLoading = filter.isAuthLoading,
            authError = filter.authError,
            isBusy = filter.isBusy,
            downloadingBookIds = filter.downloadingIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BookoraUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isSeeded.value = true
        }
    }

    // Search & Filters
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategoryFilter(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun setSortOrder(order: BookSortOrder) {
        _sortOrder.value = order
    }

    // Auth
    fun clearAuthError() {
        _authError.value = null
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            repository.loginUser(email, password)
                .onSuccess {
                    _isAuthLoading.value = false
                    _snackbarEvents.tryEmit("Welcome back, ${it.fullName}")
                    onSuccess()
                }
                .onFailure { err ->
                    _isAuthLoading.value = false
                    _authError.value = err.message ?: "Unable to sign in."
                }
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        claimAdminIfFirst: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            repository.registerUser(fullName, email, password, claimAdminIfFirst)
                .onSuccess {
                    _isAuthLoading.value = false
                    val roleLabel = if (it.role == "ADMIN") "Administrator" else "Reader"
                    _snackbarEvents.tryEmit("Account created ($roleLabel)")
                    onSuccess()
                }
                .onFailure { err ->
                    _isAuthLoading.value = false
                    _authError.value = err.message ?: "Unable to register."
                }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            _snackbarEvents.tryEmit("Signed out")
            onLoggedOut()
        }
    }

    fun claimAdminIfNone() {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repository.claimAdminRoleIfNone(uid)
                .onSuccess { _snackbarEvents.tryEmit("Administrator role activated") }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Unable to claim admin role") }
        }
    }

    fun toggleUserRole(targetUserId: String) {
        val actingId = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repository.toggleUserRole(targetUserId, actingId)
                .onSuccess { _snackbarEvents.tryEmit("User role updated") }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Failed to update role") }
        }
    }

    // Onboarding & Settings
    fun completeOnboarding() {
        viewModelScope.launch { repository.completeOnboarding() }
    }

    fun reopenOnboarding() {
        viewModelScope.launch { repository.reopenOnboarding() }
    }

    fun setReaderTheme(mode: ReaderThemeMode) {
        viewModelScope.launch { repository.setReaderTheme(mode) }
    }

    fun setReaderVerticalScroll(vertical: Boolean) {
        viewModelScope.launch { repository.setReaderVerticalScroll(vertical) }
    }

    fun setDarkAppTheme(dark: Boolean) {
        viewModelScope.launch { repository.setUseDarkAppTheme(dark) }
    }

    // Favorites
    fun toggleFavorite(bookId: String) {
        val uid = uiState.value.currentUser?.id ?: return
        val currentlyFav = uiState.value.favoriteBookIds.contains(bookId)
        viewModelScope.launch {
            repository.toggleFavorite(uid, bookId, currentlyFav)
                .onSuccess { added ->
                    _snackbarEvents.tryEmit(if (added) "Added to Favorites" else "Removed from Favorites")
                }
                .onFailure { _snackbarEvents.tryEmit("Failed to update favorite") }
        }
    }

    // Offline Downloads
    fun downloadBookOffline(book: BookEntity) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            _downloadingIds.update { it + book.id }
            repository.downloadBookOffline(uid, book)
                .onSuccess {
                    _snackbarEvents.tryEmit("Downloaded '${book.title}' for offline reading")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Download failed")
                }
            _downloadingIds.update { it - book.id }
        }
    }

    fun removeDownload(bookId: String) {
        val uid = uiState.value.currentUser?.id ?: return
        val download = uiState.value.downloadsByBookId[bookId] ?: return
        viewModelScope.launch {
            repository.removeOfflineDownload(uid, download)
                .onSuccess { _snackbarEvents.tryEmit("Removed offline copy") }
                .onFailure { _snackbarEvents.tryEmit("Could not remove download") }
        }
    }

    fun exportToDeviceDownloads(book: BookEntity) {
        val offlinePath = uiState.value.downloadsByBookId[book.id]?.localFilePath
        viewModelScope.launch {
            _isBusy.value = true
            repository.exportBookToDeviceDownloads(book, offlinePath)
                .onSuccess { msg -> _snackbarEvents.tryEmit(msg) }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Export failed") }
            _isBusy.value = false
        }
    }

    // Admin Book Upload & Management
    fun stagePdfFromUri(uri: Uri) {
        viewModelScope.launch {
            _uploadDraft.update { it.copy(isProcessingFile = true) }
            repository.inspectAndStagePdf(uri)
                .onSuccess { info ->
                    _uploadDraft.update { it.copy(pdfInfo = info, isProcessingFile = false) }
                    _snackbarEvents.tryEmit("PDF loaded (${info.pageCount} pages)")
                }
                .onFailure { err ->
                    _uploadDraft.update { it.copy(isProcessingFile = false) }
                    _snackbarEvents.tryEmit(err.message ?: "Invalid PDF selected")
                }
        }
    }

    fun stageCoverFromUri(uri: Uri) {
        viewModelScope.launch {
            _uploadDraft.update { it.copy(isProcessingFile = true) }
            repository.importCoverImage(uri)
                .onSuccess { path ->
                    _uploadDraft.update { it.copy(coverPath = path, isProcessingFile = false) }
                    _snackbarEvents.tryEmit("Cover image attached")
                }
                .onFailure { err ->
                    _uploadDraft.update { it.copy(isProcessingFile = false) }
                    _snackbarEvents.tryEmit(err.message ?: "Could not load cover image")
                }
        }
    }

    fun clearUploadDraft() {
        _uploadDraft.value = AdminUploadDraft()
    }

    fun publishUploadedBook(
        title: String,
        author: String,
        description: String,
        categoryId: String,
        coverPreset: String,
        isFeatured: Boolean,
        onPublished: () -> Unit
    ) {
        val pdfInfo = _uploadDraft.value.pdfInfo
        if (pdfInfo == null) {
            _snackbarEvents.tryEmit("Please select a PDF file from your device first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.createUploadedBook(
                title = title,
                author = author,
                description = description,
                categoryId = categoryId,
                coverType = coverPreset,
                coverPath = _uploadDraft.value.coverPath,
                pdfInfo = pdfInfo,
                isFeatured = isFeatured
            ).onSuccess {
                _uploadDraft.value = AdminUploadDraft()
                _snackbarEvents.tryEmit("'${it.title}' published to BOOKORA")
                onPublished()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to publish book")
            }
            _isBusy.value = false
        }
    }

    fun updateBook(
        existing: BookEntity,
        title: String,
        author: String,
        description: String,
        categoryId: String,
        coverPreset: String,
        coverPath: String?,
        isFeatured: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateBook(
                existing = existing,
                title = title,
                author = author,
                description = description,
                categoryId = categoryId,
                coverType = coverPreset,
                coverPath = coverPath,
                isFeatured = isFeatured
            ).onSuccess {
                _snackbarEvents.tryEmit("Book updated")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Failed to update book")
            }
            _isBusy.value = false
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteBook(book)
                .onSuccess { _snackbarEvents.tryEmit("'${book.title}' removed") }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Delete failed") }
            _isBusy.value = false
        }
    }

    // Category Management (Admin)
    fun createCategory(name: String, description: String, iconKey: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.createCategory(name, description, iconKey)
                .onSuccess {
                    _snackbarEvents.tryEmit("Category '$name' created")
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Failed to create category") }
        }
    }

    fun updateCategory(category: CategoryEntity, name: String, description: String, iconKey: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.updateCategory(category, name, description, iconKey)
                .onSuccess {
                    _snackbarEvents.tryEmit("Category updated")
                    onDone()
                }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Failed to update category") }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            if (_selectedCategoryId.value == categoryId) {
                _selectedCategoryId.value = null
            }
            repository.deleteCategory(categoryId)
                .onSuccess { _snackbarEvents.tryEmit("Category deleted") }
                .onFailure { _snackbarEvents.tryEmit(it.message ?: "Cannot delete category") }
        }
    }

    // PDF Reader Support
    fun observeBook(bookId: String): Flow<BookEntity?> = repository.observeBook(bookId)

    fun observeBookmarksForBook(bookId: String): Flow<List<BookmarkEntity>> {
        val uid = uiState.value.currentUser?.id ?: return flowOf(emptyList())
        return repository.observeBookmarksForBook(uid, bookId)
    }

    suspend fun openBookPdfFile(book: BookEntity): Result<File> {
        val offlinePath = uiState.value.downloadsByBookId[book.id]?.localFilePath
        return repository.getReadablePdfFile(book, offlinePath)
    }

    suspend fun renderPdfPage(file: File, pageIndex: Int, targetWidthPx: Int): Bitmap? {
        return repository.renderPdfPage(file, pageIndex, targetWidthPx)
    }

    fun saveReadingProgress(bookId: String, pageIndex: Int, totalPages: Int) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repository.saveReadingProgress(uid, bookId, pageIndex, totalPages)
        }
    }

    fun addBookmark(bookId: String, pageIndex: Int, note: String) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repository.addBookmark(uid, bookId, pageIndex, note)
                .onSuccess { _snackbarEvents.tryEmit("Bookmarked page ${pageIndex + 1}") }
                .onFailure { _snackbarEvents.tryEmit("Could not save bookmark") }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repository.deleteBookmark(uid, bookmarkId)
                .onSuccess { _snackbarEvents.tryEmit("Bookmark removed") }
        }
    }

    fun showMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private data class CoreSlice(
        val seeded: Boolean,
        val settings: AppSettings,
        val user: UserEntity?,
        val adminExists: Boolean,
        val categories: List<CategoryEntity>
    )

    private data class UserSlice(
        val books: List<BookEntity>,
        val favorites: List<com.example.data.local.FavoriteEntity>,
        val downloads: List<DownloadEntity>,
        val progress: List<ReadingProgressEntity>,
        val bookmarks: List<BookmarkEntity>
    )

    private data class AdminSlice(
        val users: List<UserEntity>,
        val bookCount: Int,
        val userCount: Int,
        val downloadCount: Int
    )

    private data class FilterSlice(
        val searchQuery: String,
        val selectedCategoryId: String?,
        val sortOrder: BookSortOrder,
        val isAuthLoading: Boolean,
        val authError: String?,
        val isBusy: Boolean,
        val downloadingIds: Set<String>
    )

    class Factory(private val repository: BookoraRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BookoraViewModel(repository) as T
        }
    }
}
