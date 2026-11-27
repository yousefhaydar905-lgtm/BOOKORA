package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.BookEntity
import com.example.ui.components.BookListRowCard
import com.example.ui.components.EmptyLibraryState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.BookoraUiState
import com.example.util.PdfFileManager

@Composable
fun DownloadsScreen(
    uiState: BookoraUiState,
    onOpenReader: (String, Int) -> Unit,
    onExportBook: (BookEntity) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onBrowseLibrary: () -> Unit
) {
    val categoryMap = uiState.categories.associateBy { it.id }
    val downloadedBooks = uiState.books.filter { uiState.downloadsByBookId.containsKey(it.id) }
    val totalBytes = uiState.downloadsByBookId.values.sumOf { it.fileSizeBytes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "My Downloads",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "${downloadedBooks.size} offline books • ${PdfFileManager.formatFileSize(totalBytes)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (downloadedBooks.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = EmeraldSuccess)
                    Column {
                        Text(
                            text = "Offline Reading Ready",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any book to read offline, or use Share/Save to export to your phone's Downloads folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (downloadedBooks.isEmpty()) {
            EmptyLibraryState(
                icon = Icons.Filled.DownloadForOffline,
                title = "No Offline Downloads",
                subtitle = "Download any PDF book from its details page so you can read anytime without connectivity.",
                actionLabel = "Find Books",
                onAction = onBrowseLibrary
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(downloadedBooks, key = { it.id }) { book ->
                    val resumePage = uiState.progressByBookId[book.id]?.currentPage ?: 0
                    BookListRowCard(
                        book = book,
                        category = categoryMap[book.categoryId],
                        isFavorite = uiState.favoriteBookIds.contains(book.id),
                        isDownloaded = true,
                        progress = uiState.progressByBookId[book.id],
                        onClick = { onOpenReader(book.id, resumePage) },
                        trailingAction = {
                            Row {
                                IconButton(onClick = { onExportBook(book) }) {
                                    Icon(
                                        Icons.Filled.IosShare,
                                        contentDescription = "Save to device Downloads",
                                        tint = AntiqueGold
                                    )
                                }
                                IconButton(onClick = { onRemoveDownload(book.id) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove offline copy",
                                        tint = CrimsonDanger
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
