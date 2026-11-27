package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.BookListRowCard
import com.example.ui.components.EmptyLibraryState
import com.example.ui.viewmodel.BookoraUiState

@Composable
fun FavoritesScreen(
    uiState: BookoraUiState,
    onOpenBookDetails: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onBrowseLibrary: () -> Unit
) {
    val categoryMap = uiState.categories.associateBy { it.id }
    val favoriteBooks = uiState.books.filter { uiState.favoriteBookIds.contains(it.id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "My Favorites",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "${favoriteBooks.size} saved books",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (favoriteBooks.isEmpty()) {
            EmptyLibraryState(
                icon = Icons.Filled.FavoriteBorder,
                title = "No Favorites Yet",
                subtitle = "Tap the heart icon on any book to curate your personal reading wishlist.",
                actionLabel = "Explore Library",
                onAction = onBrowseLibrary
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favoriteBooks, key = { it.id }) { book ->
                    BookListRowCard(
                        book = book,
                        category = categoryMap[book.categoryId],
                        isFavorite = true,
                        isDownloaded = uiState.downloadsByBookId.containsKey(book.id),
                        progress = uiState.progressByBookId[book.id],
                        onClick = { onOpenBookDetails(book.id) },
                        onToggleFavorite = { onToggleFavorite(book.id) }
                    )
                }
            }
        }
    }
}
