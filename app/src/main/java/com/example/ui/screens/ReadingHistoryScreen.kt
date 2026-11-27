package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.BookListRowCard
import com.example.ui.components.EmptyLibraryState
import com.example.ui.theme.AntiqueGold
import com.example.ui.viewmodel.BookoraUiState

@Composable
fun ReadingHistoryScreen(
    uiState: BookoraUiState,
    onBack: () -> Unit,
    onOpenReader: (String, Int) -> Unit,
    onBrowseLibrary: () -> Unit
) {
    val categoryMap = uiState.categories.associateBy { it.id }
    val historyItems = uiState.progressByBookId.values
        .sortedByDescending { it.lastReadAt }
        .mapNotNull { prog ->
            uiState.books.firstOrNull { it.id == prog.bookId }?.let { book -> book to prog }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text(
                    text = "Reading History",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${historyItems.size} books started • ${uiState.userBookmarks.size} total bookmarks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (historyItems.isEmpty()) {
            EmptyLibraryState(
                icon = Icons.Filled.History,
                title = "No Reading History Yet",
                subtitle = "Open any PDF book to begin tracking your reading progress and bookmarks automatically.",
                actionLabel = "Browse Books",
                onAction = onBrowseLibrary
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(historyItems, key = { it.first.id }) { (book, progress) ->
                    BookListRowCard(
                        book = book,
                        category = categoryMap[book.categoryId],
                        isFavorite = uiState.favoriteBookIds.contains(book.id),
                        isDownloaded = uiState.downloadsByBookId.containsKey(book.id),
                        progress = progress,
                        onClick = { onOpenReader(book.id, progress.currentPage) },
                        trailingAction = {
                            IconButton(onClick = { onOpenReader(book.id, progress.currentPage) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = "Resume reading",
                                    tint = AntiqueGold
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
