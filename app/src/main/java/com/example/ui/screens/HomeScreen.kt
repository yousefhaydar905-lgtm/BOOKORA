package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.ui.components.BookCoverArt
import com.example.ui.components.BookListRowCard
import com.example.ui.components.BookoraLogoMark
import com.example.ui.components.CategoryChip
import com.example.ui.components.FeaturedBookCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightNavy
import com.example.ui.viewmodel.BookoraUiState

@Composable
fun HomeScreen(
    uiState: BookoraUiState,
    onOpenBookDetails: (String) -> Unit,
    onOpenReader: (String, Int) -> Unit,
    onOpenAllBooks: (String?) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAdmin: () -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val categoryMap = uiState.categories.associateBy { it.id }
    val featuredBooks = uiState.books.filter { it.isFeatured }.ifEmpty { uiState.books.take(4) }
    val recentBooks = uiState.books.take(6)

    // Latest reading progress entry
    val latestProgress = uiState.progressByBookId.values.maxByOrNull { it.lastReadAt }
    val continueBook: BookEntity? = latestProgress?.let { prog ->
        uiState.books.firstOrNull { it.id == prog.bookId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BookoraLogoMark(size = 44.dp)
                    Column {
                        Text(
                            text = "BOOKORA",
                            style = MaterialTheme.typography.titleLarge,
                            color = AntiqueGold
                        )
                        Text(
                            text = "Welcome, ${uiState.currentUser?.fullName?.substringBefore(" ") ?: "Reader"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("home_history_button")
                    ) {
                        Icon(
                            Icons.Filled.History,
                            contentDescription = "Reading History",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (uiState.currentUser?.role == "ADMIN") {
                        IconButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AntiqueGold.copy(alpha = 0.16f))
                                .testTag("home_admin_button")
                        ) {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin Dashboard",
                                tint = AntiqueGold
                            )
                        }
                    }
                }
            }
        }

        // Quick Search Bar trigger
        item {
            Surface(
                onClick = { onOpenAllBooks(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_bar"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = AntiqueGold)
                    Text(
                        text = "Search books by title or author...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero Banner
        item {
            Card(
                onClick = { onOpenAllBooks(null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(174.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "BOOKORA Sanctuary",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MidnightNavy.copy(alpha = 0.94f),
                                        MidnightNavy.copy(alpha = 0.72f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = AntiqueGold,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${uiState.books.size} PDF EDITIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MidnightNavy,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Curated Digital Shelf",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = IvoryText
                                )
                                Text(
                                    text = "Read online or download books for offline study",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Continue Reading Card (when user has history)
        if (continueBook != null && latestProgress != null) {
            item {
                val ratio = ((latestProgress.currentPage + 1).toFloat() / latestProgress.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f)
                Card(
                    onClick = { onOpenReader(continueBook.id, latestProgress.currentPage) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BookCoverArt(
                            book = continueBook,
                            modifier = Modifier.width(60.dp),
                            showTitleOverlay = false
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONTINUE READING",
                                style = MaterialTheme.typography.labelSmall,
                                color = AntiqueGold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = continueBook.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Page ${latestProgress.currentPage + 1} of ${latestProgress.totalPages}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = AntiqueGold,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Resume",
                            tint = AntiqueGold
                        )
                    }
                }
            }
        }

        // Categories Row
        item {
            Column {
                SectionHeader(
                    title = "Explore Categories",
                    actionLabel = "All Books",
                    onAction = { onOpenAllBooks(null) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.categories, key = { it.id }) { category: CategoryEntity ->
                        CategoryChip(
                            label = category.name,
                            icon = categoryIcon(category.iconKey),
                            selected = false,
                            onClick = { onOpenAllBooks(category.id) }
                        )
                    }
                }
            }
        }

        // Featured Books Carousel
        item {
            Column {
                SectionHeader(
                    title = "Featured Editions",
                    actionLabel = "See All",
                    onAction = { onOpenAllBooks(null) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(featuredBooks, key = { it.id }) { book ->
                        FeaturedBookCard(
                            book = book,
                            categoryName = categoryMap[book.categoryId]?.name ?: "Library",
                            isFavorite = uiState.favoriteBookIds.contains(book.id),
                            isDownloaded = uiState.downloadsByBookId.containsKey(book.id),
                            onClick = { onOpenBookDetails(book.id) },
                            onToggleFavorite = { onToggleFavorite(book.id) }
                        )
                    }
                }
            }
        }

        // Recently Added Section
        item {
            SectionHeader(
                title = "Recently Added",
                actionLabel = "Browse Library",
                onAction = { onOpenAllBooks(null) }
            )
        }

        items(recentBooks, key = { "recent_${it.id}" }) { book ->
            BookListRowCard(
                book = book,
                category = categoryMap[book.categoryId],
                isFavorite = uiState.favoriteBookIds.contains(book.id),
                isDownloaded = uiState.downloadsByBookId.containsKey(book.id),
                progress = uiState.progressByBookId[book.id],
                onClick = { onOpenBookDetails(book.id) },
                onToggleFavorite = { onToggleFavorite(book.id) }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = AntiqueGold
            )
        }
    }
}
