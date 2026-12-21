package com.example.downloads

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.entity.DownloadEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Handles ONLY explicit, user-confirmed exports from Ayush Khoj Private Internal Storage
 * (`context.filesDir/AyushKhojDownloads/`) to Android Gallery (`MediaStore`), public Downloads,
 * user-selected Storage Access Framework (SAF) URIs, or FileProvider share/open intents.
 *
 * NEVER called automatically during background or long-press downloads.
 */
class PrivateExportManager(private val context: Context) {

    suspend fun saveToGallery(download: DownloadEntity): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(download.savePath)
            require(sourceFile.exists() && sourceFile.isFile) { "Downloaded file no longer exists on disk" }
            val mime = download.mimeType.lowercase()
            val isVideo = mime.startsWith("video/") || download.category == "video"
            val isImage = mime.startsWith("image/") || download.category == "image" || download.category == "gif"
            require(isImage || isVideo) { "Only image, GIF, and video files can be saved to Gallery" }

            val resolver = context.contentResolver
            val collection = if (isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, download.fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, download.mimeType.ifBlank { if (isVideo) "video/mp4" else "image/jpeg" })
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val relDir = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "$relDir/AyushKhoj")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val itemUri = resolver.insert(collection, values)
                ?: error("Could not create MediaStore entry")
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out, 32 * 1024) }
                } ?: error("Could not open gallery output stream")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                }
            } catch (t: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                throw t
            }
            "Saved '${download.fileName}' to Gallery"
        }
    }

    suspend fun exportToPublicDownloads(download: DownloadEntity): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(download.savePath)
            require(sourceFile.exists() && sourceFile.isFile) { "Downloaded file no longer exists on disk" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, download.fileName)
                    put(MediaStore.Downloads.MIME_TYPE, download.mimeType.ifBlank { "application/octet-stream" })
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/AyushKhoj")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Failed to create public Downloads entry")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out, 32 * 1024) }
                    } ?: error("Could not write to public Downloads")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (t: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw t
                }
                "Exported '${download.fileName}' to Downloads/AyushKhoj"
            } else {
                error("Use 'Export to Folder' on Android 9 and below")
            }
        }
    }

    suspend fun exportToSafUri(download: DownloadEntity, destinationUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceFile = File(download.savePath)
            require(sourceFile.exists() && sourceFile.isFile) { "Downloaded file no longer exists on disk" }
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out, 32 * 1024) }
            } ?: error("Could not open selected destination")
            "Exported '${download.fileName}'"
        }
    }

    fun getFileProviderUri(download: DownloadEntity): Uri? {
        val file = File(download.savePath)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    fun buildShareIntent(download: DownloadEntity): Intent? {
        val uri = getFileProviderUri(download) ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = download.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }.let { Intent.createChooser(it, "Share ${download.fileName}") }
    }

    fun buildOpenWithIntent(download: DownloadEntity): Intent? {
        val uri = getFileProviderUri(download) ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, download.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
