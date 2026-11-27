package com.example.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AllBooksScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookDetailsScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ReadingHistoryScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.DeepRoyalNavy
import com.example.ui.theme.MidnightNavy
import com.example.ui.viewmodel.BookoraViewModel
import kotlinx.coroutines.flow.collectLatest

object BookoraRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val FAVORITES = "favorites"
    const val DOWNLOADS = "downloads"
    const val PROFILE = "profile"
    const val HISTORY = "history"
    const val ADMIN = "admin"
    const val BOOK_DETAILS = "book_details/{bookId}"
    const val PDF_READER = "pdf_reader/{bookId}/{startPage}"

    fun bookDetails(bookId: String) = "book_details/$bookId"
    fun pdfReader(bookId: String, startPage: Int = 0) = "pdf_reader/$bookId/$startPage"
}

private data class BottomNavDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    BottomNavDest(BookoraRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavDest(BookoraRoutes.LIBRARY, "Library", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_library"),
    BottomNavDest(BookoraRoutes.FAVORITES, "Favorites", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_favorites"),
    BottomNavDest(BookoraRoutes.DOWNLOADS, "Downloads", Icons.Filled.Download, Icons.Outlined.Download, "nav_downloads"),
    BottomNavDest(BookoraRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun BookoraAppHost(viewModel: BookoraViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uploadDraft by viewModel.uploadDraft.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showMainNav = currentRoute in mainDestinations.map { it.route }

    fun navigateToTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(BookoraRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (showMainNav) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showMainNav && !isWideScreen) {
                    NavigationBar(
                        containerColor = DeepRoyalNavy,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mainDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MidnightNavy,
                                    selectedTextColor = AntiqueGold,
                                    indicatorColor = AntiqueGold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showMainNav && isWideScreen) {
                    NavigationRail(
                        containerColor = DeepRoyalNavy,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        mainDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MidnightNavy,
                                    selectedTextColor = AntiqueGold,
                                    indicatorColor = AntiqueGold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = BookoraRoutes.SPLASH,
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(180)) }
                    ) {
                        composable(BookoraRoutes.SPLASH) {
                            SplashScreen(
                                isReady = uiState.isReady,
                                onSplashFinished = {
                                    val target = when {
                                        uiState.currentUser != null -> BookoraRoutes.HOME
                                        !uiState.settings.hasSeenOnboarding -> BookoraRoutes.ONBOARDING
                                        else -> BookoraRoutes.AUTH
                                    }
                                    navController.navigate(target) {
                                        popUpTo(BookoraRoutes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(BookoraRoutes.ONBOARDING) {
                            OnboardingScreen(
                                onFinished = {
                                    viewModel.completeOnboarding()
                                    val next = if (uiState.currentUser != null) BookoraRoutes.HOME else BookoraRoutes.AUTH
                                    navController.navigate(next) {
                                        popUpTo(BookoraRoutes.ONBOARDING) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(BookoraRoutes.AUTH) {
                            AuthScreen(
                                adminExists = uiState.adminExists,
                                isLoading = uiState.isAuthLoading,
                                errorMessage = uiState.authError,
                                onClearError = viewModel::clearAuthError,
                                onLogin = { email, pass ->
                                    viewModel.login(email, pass) {
                                        navController.navigate(BookoraRoutes.HOME) {
                                            popUpTo(BookoraRoutes.AUTH) { inclusive = true }
                                        }
                                    }
                                },
                                onRegister = { name, email, pass, claimAdmin ->
                                    viewModel.register(name, email, pass, claimAdmin) {
                                        navController.navigate(BookoraRoutes.HOME) {
                                            popUpTo(BookoraRoutes.AUTH) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        composable(BookoraRoutes.HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onOpenBookDetails = { bookId ->
                                    navController.navigate(BookoraRoutes.bookDetails(bookId))
                                },
                                onOpenReader = { bookId, page ->
                                    navController.navigate(BookoraRoutes.pdfReader(bookId, page))
                                },
                                onOpenAllBooks = { categoryId ->
                                    viewModel.selectCategoryFilter(categoryId)
                                    navigateToTopLevel(BookoraRoutes.LIBRARY)
                                },
                                onOpenHistory = {
                                    navController.navigate(BookoraRoutes.HISTORY)
                                },
                                onOpenAdmin = {
                                    navController.navigate(BookoraRoutes.ADMIN)
                                },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }

                        composable(BookoraRoutes.LIBRARY) {
                            AllBooksScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategoryFilter,
                                onSelectSort = viewModel::setSortOrder,
                                onOpenBookDetails = { bookId ->
                                    navController.navigate(BookoraRoutes.bookDetails(bookId))
                                },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }

                        composable(BookoraRoutes.FAVORITES) {
                            FavoritesScreen(
                                uiState = uiState,
                                onOpenBookDetails = { bookId ->
                                    navController.navigate(BookoraRoutes.bookDetails(bookId))
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onBrowseLibrary = {
                                    viewModel.selectCategoryFilter(null)
                                    navigateToTopLevel(BookoraRoutes.LIBRARY)
                                }
                            )
                        }

                        composable(BookoraRoutes.DOWNLOADS) {
                            DownloadsScreen(
                                uiState = uiState,
                                onOpenReader = { bookId, page ->
                                    navController.navigate(BookoraRoutes.pdfReader(bookId, page))
                                },
                                onExportBook = viewModel::exportToDeviceDownloads,
                                onRemoveDownload = viewModel::removeDownload,
                                onBrowseLibrary = {
                                    viewModel.selectCategoryFilter(null)
                                    navigateToTopLevel(BookoraRoutes.LIBRARY)
                                }
                            )
                        }

                        composable(BookoraRoutes.PROFILE) {
                            ProfileSettingsScreen(
                                uiState = uiState,
                                onOpenAdminDashboard = { navController.navigate(BookoraRoutes.ADMIN) },
                                onOpenReadingHistory = { navController.navigate(BookoraRoutes.HISTORY) },
                                onClaimAdmin = viewModel::claimAdminIfNone,
                                onSetReaderTheme = viewModel::setReaderTheme,
                                onSetVerticalScroll = viewModel::setReaderVerticalScroll,
                                onSetDarkAppTheme = viewModel::setDarkAppTheme,
                                onReplayOnboarding = {
                                    viewModel.reopenOnboarding()
                                    navController.navigate(BookoraRoutes.ONBOARDING)
                                },
                                onSignOut = {
                                    viewModel.logout {
                                        navController.navigate(BookoraRoutes.AUTH) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        composable(BookoraRoutes.HISTORY) {
                            ReadingHistoryScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onOpenReader = { bookId, page ->
                                    navController.navigate(BookoraRoutes.pdfReader(bookId, page))
                                },
                                onBrowseLibrary = {
                                    navController.popBackStack()
                                    navigateToTopLevel(BookoraRoutes.LIBRARY)
                                }
                            )
                        }

                        composable(BookoraRoutes.ADMIN) {
                            AdminDashboardScreen(
                                uiState = uiState,
                                uploadDraft = uploadDraft,
                                onBack = { navController.popBackStack() },
                                onPickPdfUri = viewModel::stagePdfFromUri,
                                onPickCoverUri = viewModel::stageCoverFromUri,
                                onClearDraft = viewModel::clearUploadDraft,
                                onPublishBook = viewModel::publishUploadedBook,
                                onUpdateBook = viewModel::updateBook,
                                onDeleteBook = viewModel::deleteBook,
                                onCreateCategory = viewModel::createCategory,
                                onUpdateCategory = viewModel::updateCategory,
                                onDeleteCategory = viewModel::deleteCategory,
                                onToggleUserRole = viewModel::toggleUserRole
                            )
                        }

                        composable(
                            route = BookoraRoutes.BOOK_DETAILS,
                            arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                        ) { entry ->
                            val bookId = entry.arguments?.getString("bookId").orEmpty()
                            val book = uiState.books.firstOrNull { it.id == bookId }
                            val category = book?.let { b -> uiState.categories.firstOrNull { it.id == b.categoryId } }
                            val bookmarks by remember(bookId) {
                                viewModel.observeBookmarksForBook(bookId)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())

                            BookDetailsScreen(
                                book = book,
                                category = category,
                                isFavorite = uiState.favoriteBookIds.contains(bookId),
                                isDownloaded = uiState.downloadsByBookId.containsKey(bookId),
                                isDownloading = uiState.downloadingBookIds.contains(bookId),
                                progress = uiState.progressByBookId[bookId],
                                bookmarks = bookmarks,
                                onBack = { navController.popBackStack() },
                                onReadBook = { startPage ->
                                    navController.navigate(BookoraRoutes.pdfReader(bookId, startPage))
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(bookId) },
                                onDownloadOffline = { book?.let { viewModel.downloadBookOffline(it) } },
                                onRemoveDownload = { viewModel.removeDownload(bookId) },
                                onExportToDeviceDownloads = { book?.let { viewModel.exportToDeviceDownloads(it) } },
                                onDeleteBookmark = viewModel::deleteBookmark
                            )
                        }

                        composable(
                            route = BookoraRoutes.PDF_READER,
                            arguments = listOf(
                                navArgument("bookId") { type = NavType.StringType },
                                navArgument("startPage") { type = NavType.IntType }
                            )
                        ) { entry ->
                            val bookId = entry.arguments?.getString("bookId").orEmpty()
                            val startPage = entry.arguments?.getInt("startPage") ?: 0
                            val book = uiState.books.firstOrNull { it.id == bookId }
                            val bookmarks by remember(bookId) {
                                viewModel.observeBookmarksForBook(bookId)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())

                            PdfReaderScreen(
                                book = book,
                                initialPage = startPage,
                                readerTheme = uiState.settings.readerTheme,
                                verticalScroll = uiState.settings.readerVerticalScroll,
                                bookmarks = bookmarks,
                                onBack = { navController.popBackStack() },
                                onLoadPdfFile = viewModel::openBookPdfFile,
                                onRenderPage = viewModel::renderPdfPage,
                                onSaveProgress = { pageIdx, total ->
                                    viewModel.saveReadingProgress(bookId, pageIdx, total)
                                },
                                onAddBookmark = { pageIdx, note ->
                                    viewModel.addBookmark(bookId, pageIdx, note)
                                },
                                onDeleteBookmark = viewModel::deleteBookmark,
                                onChangeTheme = viewModel::setReaderTheme,
                                onToggleScrollDirection = viewModel::setReaderVerticalScroll
                            )
                        }
                    }
                }
            }
        }
    }
}
