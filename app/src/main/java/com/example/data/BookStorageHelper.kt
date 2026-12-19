package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "BookStorageHelper"
private const val BOOKS_DIR = "uploaded_books"

data class SavedBookFile(
    val absolutePath: String,
    val originalFileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val pageCount: Int
)

object BookStorageHelper {

    private fun ensureDir(context: Context): File {
        val dir = File(context.filesDir, BOOKS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun copyPdfToInternalStorage(context: Context, uri: Uri): SavedBookFile =
        withContext(Dispatchers.IO) {
            val dir = ensureDir(context)
            val originalName = resolveDisplayName(context, uri) ?: "book_${System.currentTimeMillis()}.pdf"
            val safeFile = File(dir, "${UUID.randomUUID()}.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(safeFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("PDF फाईल वाचता आली नाही.")

            val pageCount = countPdfPagesInternal(safeFile)
            SavedBookFile(
                absolutePath = safeFile.absolutePath,
                originalFileName = originalName,
                mimeType = "application/pdf",
                fileSizeBytes = safeFile.length(),
                pageCount = pageCount.coerceAtLeast(1)
            )
        }

    suspend fun copyImageUriToInternalStorage(context: Context, uri: Uri): SavedBookFile =
        withContext(Dispatchers.IO) {
            val dir = ensureDir(context)
            val originalName = resolveDisplayName(context, uri) ?: "page_${System.currentTimeMillis()}.jpg"
            val decoded = decodeScaledBitmapFromUri(context, uri, 1440)
                ?: throw IllegalStateException("इमेज वाचता आली नाही.")
            val safeFile = File(dir, "${UUID.randomUUID()}.jpg")
            FileOutputStream(safeFile).use { output ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, output)
            }
            SavedBookFile(
                absolutePath = safeFile.absolutePath,
                originalFileName = originalName,
                mimeType = "image/jpeg",
                fileSizeBytes = safeFile.length(),
                pageCount = 1
            )
        }

    suspend fun saveBitmapToInternalStorage(
        context: Context,
        bitmap: Bitmap,
        displayName: String = "photo_${System.currentTimeMillis()}.jpg"
    ): SavedBookFile = withContext(Dispatchers.IO) {
        val dir = ensureDir(context)
        val safeFile = File(dir, "${UUID.randomUUID()}.jpg")
        val scaled = scaleBitmap(bitmap, 1440)
        FileOutputStream(safeFile).use { output ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, output)
        }
        SavedBookFile(
            absolutePath = safeFile.absolutePath,
            originalFileName = displayName,
            mimeType = "image/jpeg",
            fileSizeBytes = safeFile.length(),
            pageCount = 1
        )
    }

    suspend fun renderPageOrImage(
        filePath: String,
        mimeType: String,
        pageIndex: Int,
        maxDimension: Int = 1280
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null

        if (mimeType.startsWith("image/")) {
            return@withContext decodeScaledBitmapFromFile(file, maxDimension)
        }

        renderPdfPage(file, pageIndex, maxDimension)
    }

    suspend fun renderInitialPagesForToc(
        filePath: String,
        mimeType: String,
        maxPages: Int = 3
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext emptyList()
        if (mimeType.startsWith("image/")) {
            return@withContext listOfNotNull(decodeScaledBitmapFromFile(file, 1024))
        }
        val count = countPdfPagesInternal(file)
        val pagesToRead = minOf(count, maxPages)
        (0 until pagesToRead).mapNotNull { idx ->
            renderPdfPage(file, idx, 1024)
        }
    }

    fun deleteFileSafely(filePath: String) {
        try {
            val file = File(filePath)
            if (file.exists()) file.delete()
        } catch (e: Exception) {
            Log.w(TAG, "Could not delete file: $filePath", e)
        }
    }

    private fun countPdfPagesInternal(file: File): Int {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to count PDF pages for ${file.name}", e)
            1
        }
    }

    private fun renderPdfPage(file: File, pageIndex: Int, maxDimension: Int): Bitmap? {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount == 0) return null
                    val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val scale = minOf(
                            maxDimension.toFloat() / page.width.coerceAtLeast(1),
                            maxDimension.toFloat() / page.height.coerceAtLeast(1),
                            2.0f
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to render PDF page $pageIndex of ${file.name}", e)
            null
        }
    }

    private fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            scaleBitmap(raw, maxDim)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from URI", e)
            null
        }
    }

    private fun decodeScaledBitmapFromFile(file: File, maxDim: Int): Bitmap? {
        return try {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            scaleBitmap(raw, maxDim)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from file", e)
            null
        }
    }

    private fun scaleBitmap(raw: Bitmap, maxDim: Int): Bitmap {
        val ratio = minOf(maxDim.toFloat() / raw.width.coerceAtLeast(1), maxDim.toFloat() / raw.height.coerceAtLeast(1), 1f)
        return if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * ratio).toInt().coerceAtLeast(1),
                (raw.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else raw
    }

    fun formatFileSize(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
