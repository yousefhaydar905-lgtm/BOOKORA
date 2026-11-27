package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.BookEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedPdfInfo(
    val internalPath: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val originalFileName: String
)

class PdfFileManager(private val context: Context) {
    private val renderMutex = Mutex()

    private val libraryBooksDir: File
        get() = File(context.filesDir, "library_books").apply { mkdirs() }

    private val bookCoversDir: File
        get() = File(context.filesDir, "book_covers").apply { mkdirs() }

    private val offlineDownloadsDir: File
        get() = File(context.filesDir, "offline_downloads").apply { mkdirs() }

    private val pdfCacheDir: File
        get() = File(context.cacheDir, "pdf_cache").apply { mkdirs() }

    suspend fun importPdfFromUri(uri: Uri): Result<ImportedPdfInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveDisplayName(uri) ?: "book_${System.currentTimeMillis()}.pdf"
            val destFile = File(libraryBooksDir, "${UUID.randomUUID()}.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected PDF file.")

            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                error("Selected PDF file is empty or unreadable.")
            }

            val pageCount = inspectPageCount(destFile)
            if (pageCount <= 0) {
                destFile.delete()
                error("Invalid PDF file: no readable pages found.")
            }

            ImportedPdfInfo(
                internalPath = destFile.absolutePath,
                pageCount = pageCount,
                fileSizeBytes = destFile.length(),
                originalFileName = fileName
            )
        }
    }

    suspend fun importCoverImageFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(bookCoversDir, "${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to read selected image.")
            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                error("Selected cover image is empty.")
            }
            destFile.absolutePath
        }
    }

    suspend fun inspectAssetPdf(assetPath: String): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val tempFile = File(pdfCacheDir, "inspect_${assetPath.hashCode()}.pdf")
        if (!tempFile.exists()) {
            context.assets.open(assetPath).use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
        }
        val pages = inspectPageCount(tempFile).coerceAtLeast(1)
        pages to tempFile.length()
    }

    suspend fun ensureReadablePdfFile(book: BookEntity, offlinePath: String?): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!offlinePath.isNullOrBlank()) {
                    val offlineFile = File(offlinePath)
                    if (offlineFile.exists() && offlineFile.length() > 0L) {
                        return@runCatching offlineFile
                    }
                }
                if (book.pdfSourceType == "FILE") {
                    val uploaded = File(book.pdfSourcePath)
                    if (uploaded.exists() && uploaded.length() > 0L) {
                        return@runCatching uploaded
                    }
                    error("Uploaded PDF file could not be found on device.")
                } else {
                    val cachedFile = File(pdfCacheDir, "${book.id}.pdf")
                    if (!cachedFile.exists() || cachedFile.length() == 0L) {
                        context.assets.open(book.pdfSourcePath).use { input ->
                            FileOutputStream(cachedFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    cachedFile
                }
            }
        }

    suspend fun downloadBookOffline(book: BookEntity): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val destFile = File(offlineDownloadsDir, "${book.id}.pdf")
            if (book.pdfSourceType == "FILE") {
                val srcFile = File(book.pdfSourcePath)
                if (!srcFile.exists()) error("Source PDF file is unavailable.")
                srcFile.copyTo(destFile, overwrite = true)
            } else {
                context.assets.open(book.pdfSourcePath).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            destFile
        }
    }

    suspend fun exportToDeviceDownloads(book: BookEntity, sourceFile: File): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = book.title
                    .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                    .trim()
                    .ifBlank { "BOOKORA_Book" } + ".pdf"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BOOKORA")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create entry in Downloads.")
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Failed to write PDF to Downloads.")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Saved to Downloads/BOOKORA/$safeName"
                } else {
                    val downloadsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "BOOKORA")
                        .apply { mkdirs() }
                    val outFile = File(downloadsDir, safeName)
                    sourceFile.copyTo(outFile, overwrite = true)
                    "Saved to ${outFile.absolutePath}"
                }
            }
        }

    fun deleteFileIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    suspend fun renderPdfPage(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            var page: PdfRenderer.Page? = null
            try {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                page = renderer.openPage(pageIndex)
                val safeWidth = targetWidthPx.coerceIn(480, 1800)
                val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val targetHeight = (safeWidth * aspect).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(safeWidth, targetHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            } catch (_: Exception) {
                null
            } finally {
                runCatching { page?.close() }
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
            }
        }
    }

    private fun inspectPageCount(file: File): Int {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            renderer.pageCount
        } catch (_: Exception) {
            0
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    companion object {
        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 KB"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            return if (mb >= 1.0) String.format("%.1f MB", mb) else String.format("%.0f KB", kb.coerceAtLeast(1.0))
        }
    }
}
