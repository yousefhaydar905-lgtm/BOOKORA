package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.ui.components.BookCoverArt
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StatMetricCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepRoyalNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightNavy
import com.example.ui.viewmodel.AdminUploadDraft
import com.example.ui.viewmodel.BookoraUiState
import com.example.util.PdfFileManager
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    uiState: BookoraUiState,
    uploadDraft: AdminUploadDraft,
    onBack: () -> Unit,
    onPickPdfUri: (android.net.Uri) -> Unit,
    onPickCoverUri: (android.net.Uri) -> Unit,
    onClearDraft: () -> Unit,
    onPublishBook: (
        title: String,
        author: String,
        description: String,
        categoryId: String,
        coverPreset: String,
        isFeatured: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateBook: (
        existing: BookEntity,
        title: String,
        author: String,
        description: String,
        categoryId: String,
        coverPreset: String,
        coverPath: String?,
        isFeatured: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteBook: (BookEntity) -> Unit,
    onCreateCategory: (name: String, description: String, iconKey: String, onDone: () -> Unit) -> Unit,
    onUpdateCategory: (CategoryEntity, name: String, description: String, iconKey: String, onDone: () -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onToggleUserRole: (String) -> Unit
) {
    if (uiState.currentUser?.role != "ADMIN") {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightNavy),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text("Administrator Access Required", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(12.dp))
                GoldPrimaryButton(text = "Back", onClick = onBack)
            }
        }
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showUploadSheet by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<BookEntity?>(null) }
    var deletingBook by remember { mutableStateOf<BookEntity?>(null) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val categoryMap = uiState.categories.associateBy { it.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepRoyalNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text(
                        text = "Admin Dashboard",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AntiqueGold
                    )
                    Text(
                        text = "Library Content & Category Control",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                onClick = {
                    onClearDraft()
                    editingBook = null
                    showUploadSheet = true
                },
                shape = RoundedCornerShape(12.dp),
                color = AntiqueGold,
                modifier = Modifier.testTag("admin_upload_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, tint = MidnightNavy, modifier = Modifier.size(18.dp))
                    Text("Upload PDF", style = MaterialTheme.typography.labelMedium, color = MidnightNavy, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Tabs
        val tabs = listOf("Books (${uiState.totalBooksCount})", "Categories (${uiState.categories.size})", "Users (${uiState.totalUsersCount})")
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DeepRoyalNavy,
            contentColor = AntiqueGold,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                    color = AntiqueGold
                )
            }
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightNavy),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Analytics Banner on Overview/Top
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "Uploaded Books",
                        value = "${uiState.totalBooksCount}",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Registered Users",
                        value = "${uiState.totalUsersCount}",
                        icon = Icons.Filled.Group,
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "Categories",
                        value = "${uiState.categories.size}",
                        icon = Icons.Filled.Category,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Offline Downloads",
                        value = "${uiState.totalDownloadsCount}",
                        icon = Icons.Filled.Download,
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        GoldPrimaryButton(
                            text = "Upload New PDF Book from Storage",
                            icon = Icons.Filled.UploadFile,
                            onClick = {
                                onClearDraft()
                                editingBook = null
                                showUploadSheet = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(uiState.books, key = { it.id }) { book ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BookCoverArt(
                                    book = book,
                                    modifier = Modifier.width(56.dp),
                                    showTitleOverlay = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${book.author} • ${categoryMap[book.categoryId]?.name ?: "General"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${book.pageCount} pages • ${PdfFileManager.formatFileSize(book.fileSizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AntiqueGold
                                    )
                                }
                                IconButton(onClick = {
                                    onClearDraft()
                                    editingBook = book
                                    showUploadSheet = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit book", tint = AntiqueGold)
                                }
                                IconButton(onClick = { deletingBook = book }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete book", tint = CrimsonDanger)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        GoldPrimaryButton(
                            text = "Create New Category",
                            icon = Icons.Filled.Add,
                            onClick = {
                                editingCategory = null
                                showCategoryDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_category_button")
                        )
                    }
                    items(uiState.categories, key = { it.id }) { cat ->
                        val count = uiState.books.count { it.categoryId == cat.id }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(categoryIcon(cat.iconKey), contentDescription = null, tint = AntiqueGold)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "$count books • ${cat.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = {
                                    editingCategory = cat
                                    showCategoryDialog = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit category", tint = AntiqueGold)
                                }
                                IconButton(
                                    onClick = { deletingCategory = cat },
                                    enabled = uiState.categories.size > 1
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete category",
                                        tint = if (uiState.categories.size > 1) CrimsonDanger else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    items(uiState.allUsers, key = { it.id }) { user ->
                        val isUserAdmin = user.role == "ADMIN"
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        user.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onToggleUserRole(user.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isUserAdmin) AntiqueGold else MaterialTheme.colorScheme.outline
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (isUserAdmin) AntiqueGold else MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Text(if (isUserAdmin) "ADMIN" else "READER")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Book Upload / Edit Modal Sheet
    if (showUploadSheet) {
        BookEditorBottomSheet(
            editingBook = editingBook,
            categories = uiState.categories,
            uploadDraft = uploadDraft,
            isBusy = uiState.isBusy,
            onDismiss = { showUploadSheet = false },
            onPickPdfUri = onPickPdfUri,
            onPickCoverUri = onPickCoverUri,
            onSave = { title, author, description, catId, preset, featured ->
                val existing = editingBook
                if (existing == null) {
                    onPublishBook(title, author, description, catId, preset, featured) {
                        showUploadSheet = false
                    }
                } else {
                    val resolvedCoverPath = uploadDraft.coverPath ?: existing.coverPath
                    onUpdateBook(
                        existing,
                        title,
                        author,
                        description,
                        catId,
                        preset,
                        resolvedCoverPath,
                        featured
                    ) {
                        showUploadSheet = false
                    }
                }
            }
        )
    }

    // Delete Book Confirmation
    deletingBook?.let { book ->
        AlertDialog(
            onDismissRequest = { deletingBook = null },
            title = { Text("Delete Book") },
            text = { Text("Are you sure you want to remove '${book.title}' from BOOKORA?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteBook(book)
                    deletingBook = null
                }) {
                    Text("Delete", color = CrimsonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingBook = null }) { Text("Cancel") }
            }
        )
    }

    // Category Create/Edit Dialog
    if (showCategoryDialog) {
        CategoryEditorDialog(
            editingCategory = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { name, desc, iconKey ->
                val existing = editingCategory
                if (existing == null) {
                    onCreateCategory(name, desc, iconKey) { showCategoryDialog = false }
                } else {
                    onUpdateCategory(existing, name, desc, iconKey) { showCategoryDialog = false }
                }
            }
        )
    }

    // Delete Category Confirmation
    deletingCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text("Delete Category") },
            text = { Text("Books in '${cat.name}' will be moved to another category before deleting '${cat.name}'.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCategory(cat.id)
                    deletingCategory = null
                }) {
                    Text("Delete", color = CrimsonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookEditorBottomSheet(
    editingBook: BookEntity?,
    categories: List<CategoryEntity>,
    uploadDraft: AdminUploadDraft,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPickPdfUri: (android.net.Uri) -> Unit,
    onPickCoverUri: (android.net.Uri) -> Unit,
    onSave: (title: String, author: String, description: String, categoryId: String, coverPreset: String, featured: Boolean) -> Unit
) {
    var title by rememberSaveable(editingBook?.id) { mutableStateOf(editingBook?.title ?: "") }
    var author by rememberSaveable(editingBook?.id) { mutableStateOf(editingBook?.author ?: "") }
    var description by rememberSaveable(editingBook?.id) { mutableStateOf(editingBook?.description ?: "") }
    var selectedCategoryId by rememberSaveable(editingBook?.id) {
        mutableStateOf(editingBook?.categoryId ?: categories.firstOrNull()?.id.orEmpty())
    }
    var coverPreset by rememberSaveable(editingBook?.id) {
        mutableStateOf(
            if (editingBook?.coverType in listOf("PRESET_NAVY", "PRESET_ROYAL", "PRESET_EMERALD", "PRESET_BURGUNDY")) {
                editingBook!!.coverType
            } else {
                "PRESET_NAVY"
            }
        )
    }
    var isFeatured by rememberSaveable(editingBook?.id) { mutableStateOf(editingBook?.isFeatured ?: true) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onPickPdfUri(it) }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onPickCoverUri(it) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingBook == null) "Upload PDF Book" else "Edit Book Details",
                style = MaterialTheme.typography.headlineMedium,
                color = AntiqueGold
            )

            if (editingBook == null) {
                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("admin_pick_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                ) {
                    if (uploadDraft.isProcessingFile) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Inspecting PDF...")
                    } else if (uploadDraft.pdfInfo != null) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${uploadDraft.pdfInfo.originalFileName} (${uploadDraft.pdfInfo.pageCount}p)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Select PDF from Phone Storage")
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        coverPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = AntiqueGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (uploadDraft.coverPath != null) "Cover Selected" else "Pick Cover Image")
                }
                val previewPath = uploadDraft.coverPath ?: editingBook?.coverPath
                if (!previewPath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(previewPath),
                        contentDescription = "Selected cover",
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Text("Or choose a luxury cover style:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val presets = listOf(
                    "PRESET_NAVY" to "Midnight Navy",
                    "PRESET_ROYAL" to "Royal Blue",
                    "PRESET_EMERALD" to "Emerald",
                    "PRESET_BURGUNDY" to "Burgundy"
                )
                items(presets) { (key, label) ->
                    FilterChip(
                        selected = coverPreset == key,
                        onClick = { coverPreset = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold,
                            selectedLabelColor = MidnightNavy
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Book Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = author,
                onValueChange = { author = it },
                label = { Text("Author") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Category", style = MaterialTheme.typography.labelMedium, color = AntiqueGold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold,
                            selectedLabelColor = MidnightNavy
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Feature on Home Screen", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = isFeatured,
                    onCheckedChange = { isFeatured = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MidnightNavy,
                        checkedTrackColor = AntiqueGold
                    )
                )
            }

            GoldPrimaryButton(
                text = if (editingBook == null) "Publish Book to Library" else "Save Changes",
                isLoading = isBusy,
                onClick = {
                    onSave(title, author, description, selectedCategoryId, coverPreset, isFeatured)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_publish_book_button")
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CategoryEditorDialog(
    editingCategory: CategoryEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, iconKey: String) -> Unit
) {
    var name by remember { mutableStateOf(editingCategory?.name ?: "") }
    var description by remember { mutableStateOf(editingCategory?.description ?: "") }
    var iconKey by remember { mutableStateOf(editingCategory?.iconKey ?: "GENERAL") }
    val iconKeys = listOf("SCIENCE", "TECHNOLOGY", "MATHEMATICS", "LITERATURE", "HISTORY", "RELIGION", "EDUCATION", "NOVELS", "LANGUAGES", "GENERAL")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editingCategory == null) "Create Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icon Style", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(iconKeys) { key ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(key.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, description, iconKey) }) {
                Text("Save", color = AntiqueGold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
