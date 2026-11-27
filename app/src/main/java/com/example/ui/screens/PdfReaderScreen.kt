package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ReaderThemeMode
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightNavy
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    book: BookEntity?,
    initialPage: Int,
    readerTheme: ReaderThemeMode,
    verticalScroll: Boolean,
    bookmarks: List<BookmarkEntity>,
    onBack: () -> Unit,
    onLoadPdfFile: suspend (BookEntity) -> Result<File>,
    onRenderPage: suspend (File, Int, Int) -> Bitmap?,
    onSaveProgress: (pageIndex: Int, totalPages: Int) -> Unit,
    onAddBookmark: (pageIndex: Int, note: String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onChangeTheme: (ReaderThemeMode) -> Unit,
    onToggleScrollDirection: (Boolean) -> Unit
) {
    if (book == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightNavy),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Book unavailable", style = MaterialTheme.typography.headlineMedium, color = IvoryText)
                Spacer(modifier = Modifier.height(12.dp))
                GoldPrimaryButton(text = "Back", onClick = onBack)
            }
        }
        return
    }

    var pdfFile by remember(book.id) { mutableStateOf<File?>(null) }
    var loadError by remember(book.id) { mutableStateOf<String?>(null) }
    val totalPages = book.pageCount.coerceAtLeast(1)
    val safeStartPage = initialPage.coerceIn(0, totalPages - 1)
    var currentPage by remember(book.id) { mutableIntStateOf(safeStartPage) }

    var showControls by remember { mutableStateOf(true) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }
    var bookmarkNote by remember { mutableStateOf("") }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val pageBitmapCache = remember(book.id) { mutableStateMapOf<Int, Bitmap>() }
    val scope = rememberCoroutineScope()

    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() }
        .coerceIn(720, 1440)

    LaunchedEffect(book.id) {
        loadError = null
        onLoadPdfFile(book)
            .onSuccess { file -> pdfFile = file }
            .onFailure { err -> loadError = err.message ?: "Failed to open PDF file." }
    }

    // Save reading progress whenever page changes
    LaunchedEffect(currentPage, pdfFile) {
        if (pdfFile != null) {
            onSaveProgress(currentPage, totalPages)
        }
    }

    val pagerState = rememberPagerState(initialPage = safeStartPage, pageCount = { totalPages })
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeStartPage)

    LaunchedEffect(pagerState.currentPage, verticalScroll) {
        if (!verticalScroll) {
            currentPage = pagerState.currentPage
            zoomScale = 1f
            panOffset = Offset.Zero
        }
    }

    LaunchedEffect(listState.firstVisibleItemIndex, verticalScroll) {
        if (verticalScroll) {
            currentPage = listState.firstVisibleItemIndex
        }
    }

    fun jumpToPage(page: Int) {
        val target = page.coerceIn(0, totalPages - 1)
        currentPage = target
        scope.launch {
            if (verticalScroll) {
                listState.animateScrollToItem(target)
            } else {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    val readerBackground = when (readerTheme) {
        ReaderThemeMode.PAPER -> Color(0xFF141824)
        ReaderThemeMode.SEPIA -> Color(0xFF2B2318)
        ReaderThemeMode.NIGHT -> Color(0xFF060A17)
    }

    val pageColorFilter: ColorFilter? = when (readerTheme) {
        ReaderThemeMode.PAPER -> null
        ReaderThemeMode.SEPIA -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.96f, 0f, 0f, 0f, 8f,
                    0f, 0.90f, 0f, 0f, 4f,
                    0f, 0f, 0.78f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReaderThemeMode.NIGHT -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.92f, 0f, 0f, 0f, 240f,
                    0f, -0.92f, 0f, 0f, 242f,
                    0f, 0f, -0.85f, 0f, 248f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(readerBackground)
    ) {
        when {
            loadError != null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = loadError ?: "Unable to load PDF",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonDanger
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GoldPrimaryButton(text = "Back", onClick = onBack)
                }
            }
            pdfFile == null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = AntiqueGold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Opening PDF document...", color = IvoryText)
                }
            }
            else -> {
                val activeFile = pdfFile!!
                if (verticalScroll) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { showControls = !showControls },
                                    onDoubleTap = {
                                        zoomScale = if (zoomScale > 1.2f) 1f else 1.8f
                                        panOffset = Offset.Zero
                                    }
                                )
                            },
                        contentPadding = PaddingValues(top = 80.dp, bottom = 96.dp, start = 12.dp, end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(totalPages) { pageIdx ->
                            PdfPageSurface(
                                file = activeFile,
                                pageIndex = pageIdx,
                                targetWidthPx = screenWidthPx,
                                cachedBitmap = pageBitmapCache[pageIdx],
                                onBitmapRendered = { pageBitmapCache[pageIdx] = it },
                                onRenderPage = onRenderPage,
                                colorFilter = pageColorFilter,
                                zoomScale = zoomScale,
                                panOffset = panOffset,
                                enableTransform = false,
                                onTransform = { _, _ -> }
                            )
                        }
                    }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = zoomScale <= 1.05f,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { showControls = !showControls },
                                    onDoubleTap = {
                                        zoomScale = if (zoomScale > 1.2f) 1f else 2f
                                        panOffset = Offset.Zero
                                    }
                                )
                            }
                    ) { pageIdx ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 74.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PdfPageSurface(
                                file = activeFile,
                                pageIndex = pageIdx,
                                targetWidthPx = screenWidthPx,
                                cachedBitmap = pageBitmapCache[pageIdx],
                                onBitmapRendered = { pageBitmapCache[pageIdx] = it },
                                onRenderPage = onRenderPage,
                                colorFilter = pageColorFilter,
                                zoomScale = zoomScale,
                                panOffset = panOffset,
                                enableTransform = true,
                                onTransform = { scaleChange, panChange ->
                                    val newScale = (zoomScale * scaleChange).coerceIn(1f, 3.2f)
                                    zoomScale = newScale
                                    panOffset = if (newScale > 1.05f) panOffset + panChange else Offset.Zero
                                }
                            )
                        }
                    }
                }
            }
        }

        // Top Floating Reader Toolbar
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = MidnightNavy.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = IvoryText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Page ${currentPage + 1} of $totalPages",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                    IconButton(
                        onClick = {
                            val nextTheme = when (readerTheme) {
                                ReaderThemeMode.PAPER -> ReaderThemeMode.SEPIA
                                ReaderThemeMode.SEPIA -> ReaderThemeMode.NIGHT
                                ReaderThemeMode.NIGHT -> ReaderThemeMode.PAPER
                            }
                            onChangeTheme(nextTheme)
                        },
                        modifier = Modifier.testTag("reader_theme_button")
                    ) {
                        Icon(Icons.Filled.Brightness6, contentDescription = "Switch reader theme", tint = AntiqueGold)
                    }
                    IconButton(
                        onClick = { onToggleScrollDirection(!verticalScroll) },
                        modifier = Modifier.testTag("reader_direction_button")
                    ) {
                        Icon(
                            imageVector = if (verticalScroll) Icons.Filled.SwapHoriz else Icons.Filled.SwapVert,
                            contentDescription = "Toggle scroll mode",
                            tint = IvoryText
                        )
                    }
                    IconButton(
                        onClick = {
                            bookmarkNote = "Page ${currentPage + 1}"
                            showAddBookmarkDialog = true
                        },
                        modifier = Modifier.testTag("reader_add_bookmark_button")
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = "Bookmark page", tint = AntiqueGold)
                    }
                    IconButton(
                        onClick = { showBookmarksSheet = true },
                        modifier = Modifier.testTag("reader_bookmarks_list_button")
                    ) {
                        Icon(Icons.Filled.Bookmarks, contentDescription = "View bookmarks", tint = IvoryText)
                    }
                }
            }
        }

        // Bottom Floating Page Scrubber
        AnimatedVisibility(
            visible = showControls && totalPages > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = MidnightNavy.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { if (currentPage > 0) jumpToPage(currentPage - 1) },
                            enabled = currentPage > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page", tint = AntiqueGold)
                        }
                        if (totalPages > 1) {
                            Slider(
                                value = currentPage.toFloat(),
                                onValueChange = { jumpToPage(it.roundToInt()) },
                                valueRange = 0f..(totalPages - 1).toFloat(),
                                steps = (totalPages - 2).coerceAtLeast(0),
                                colors = SliderDefaults.colors(
                                    thumbColor = AntiqueGold,
                                    activeTrackColor = AntiqueGold,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        IconButton(
                            onClick = { if (currentPage < totalPages - 1) jumpToPage(currentPage + 1) },
                            enabled = currentPage < totalPages - 1
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page", tint = AntiqueGold)
                        }
                        if (zoomScale > 1.05f) {
                            IconButton(onClick = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            }) {
                                Icon(Icons.Filled.ZoomOutMap, contentDescription = "Reset zoom", tint = ChampagneGold)
                            }
                        }
                    }
                    Text(
                        text = "Theme: ${readerTheme.name} • ${if (verticalScroll) "Vertical Scroll" else "Page Swipe"} • Tap page to hide controls",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showAddBookmarkDialog) {
        AlertDialog(
            onDismissRequest = { showAddBookmarkDialog = false },
            title = { Text("Bookmark Page ${currentPage + 1}") },
            text = {
                OutlinedTextField(
                    value = bookmarkNote,
                    onValueChange = { bookmarkNote = it },
                    label = { Text("Bookmark Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddBookmark(currentPage, bookmarkNote)
                    showAddBookmarkDialog = false
                }) {
                    Text("Save", color = AntiqueGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBookmarkDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBookmarksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBookmarksSheet = false },
            containerColor = MidnightNavy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Saved Bookmarks (${bookmarks.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AntiqueGold
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (bookmarks.isEmpty()) {
                    Text(
                        text = "No bookmarks saved for this book yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        items(bookmarks, key = { it.id }) { bm ->
                            Card(
                                onClick = {
                                    jumpToPage(bm.pageNumber)
                                    showBookmarksSheet = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = AntiqueGold)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Page ${bm.pageNumber + 1}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ChampagneGold
                                        )
                                        Text(
                                            text = bm.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = CrimsonDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageSurface(
    file: File,
    pageIndex: Int,
    targetWidthPx: Int,
    cachedBitmap: Bitmap?,
    onBitmapRendered: (Bitmap) -> Unit,
    onRenderPage: suspend (File, Int, Int) -> Bitmap?,
    colorFilter: ColorFilter?,
    zoomScale: Float,
    panOffset: Offset,
    enableTransform: Boolean,
    onTransform: (scaleChange: Float, panChange: Offset) -> Unit
) {
    LaunchedEffect(file.absolutePath, pageIndex) {
        if (cachedBitmap == null) {
            val bmp = onRenderPage(file, pageIndex, targetWidthPx)
            if (bmp != null) onBitmapRendered(bmp)
        }
    }

    val transformMod = if (enableTransform) {
        Modifier.pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                if (zoom != 1f || zoomScale > 1.05f) {
                    onTransform(zoom, pan)
                }
            }
        }
    } else {
        Modifier
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(transformMod)
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panOffset.x
                translationY = panOffset.y
            },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        if (cachedBitmap != null) {
            Image(
                bitmap = cachedBitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.FillWidth,
                colorFilter = colorFilter
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .background(Color(0xFF1A2238)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AntiqueGold, modifier = Modifier.size(28.dp))
            }
        }
    }
}
