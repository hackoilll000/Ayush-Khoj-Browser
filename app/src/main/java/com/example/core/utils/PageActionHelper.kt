package com.example.core.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.webkit.WebView
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import com.example.R
import com.example.privacy.UrlTrackingStripper
import java.io.File

/**
 * Real Android page actions: clean URL sharing, PDF printing, Scoped Storage screenshot capture,
 * offline MHTML archival, and PWA home-screen shortcut installation.
 */
object PageActionHelper {

    fun shareCleanUrl(context: Context, title: String, rawUrl: String) {
        val cleanUrl = UrlTrackingStripper.strip(rawUrl)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n$cleanUrl")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Clean URL").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun printOrSavePdf(context: Context, webView: WebView, title: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = title.ifBlank { "AyushKhoj_Page" }.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
        val adapter = webView.createPrintDocumentAdapter(jobName)
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun saveOfflineMhtml(context: Context, webView: WebView, title: String, onComplete: (String?) -> Unit) {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir, "offline_pages")
        if (!dir.exists()) dir.mkdirs()
        val safeName = title.ifBlank { "page" }.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.mht")
        webView.saveWebArchive(file.absolutePath, false) { savedPath ->
            onComplete(savedPath)
        }
    }

    fun captureAndSaveScreenshot(context: Context, webView: WebView, title: String): Boolean {
        return runCatching {
            val width = webView.width.takeIf { it > 0 } ?: return false
            val height = webView.contentHeight.takeIf { it > 0 }?.let { (it * context.resources.displayMetrics.density).toInt() }
                ?.coerceIn(webView.height.coerceAtLeast(1), 6000)
                ?: webView.height.coerceAtLeast(1)

            val bitmap = createBitmap(width, height)
            val canvas = Canvas(bitmap)
            webView.draw(canvas)

            val fileName = "AyushKhoj_${title.replace(Regex("[^a-zA-Z0-9]"), "_").take(20)}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AyushKhoj")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            bitmap.recycle()
            true
        }.getOrDefault(false)
    }

    fun pinWebAppShortcut(context: Context, title: String, url: String): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            `package` = context.packageName
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "pwa_${url.hashCode()}")
            .setShortLabel(title.ifBlank { "Web App" }.take(20))
            .setLongLabel(title.ifBlank { url }.take(40))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(intent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }
}
