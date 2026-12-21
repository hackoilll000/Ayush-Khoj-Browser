package com.example.ui.panels

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.os.ParcelFileDescriptor
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.local.entity.DownloadEntity
import com.example.ui.browser.BrowserViewModel
import com.example.ui.theme.LocalAetherTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

@Composable
fun InternalFileViewerDialog(
    initialItem: DownloadEntity,
    allDownloads: List<DownloadEntity>,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var currentItem by remember(initialItem.id) { mutableStateOf(initialItem) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showExportConfirm by remember { mutableStateOf<String?>(null) }
    var showApkOpenWarning by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val file = remember(currentItem.savePath) { File(currentItem.savePath) }
    val exists = file.exists() && file.length() > 0L
    val lowerName = currentItem.fileName.lowercase()
    val mime = currentItem.mimeType.lowercase()

    val isImage = mime.startsWith("image/") || currentItem.category == "image" || currentItem.category == "gif"
    val isVideo = mime.startsWith("video/") || currentItem.category == "video"
    val isAudio = mime.startsWith("audio/") || currentItem.category == "audio"
    val isPdf = mime.contains("pdf") || lowerName.endsWith(".pdf")
    val isZip = lowerName.endsWith(".zip")
    val isText = mime.startsWith("text/") || lowerName.endsWith(".txt") || lowerName.endsWith(".json") ||
        lowerName.endsWith(".md") || lowerName.endsWith(".csv") || lowerName.endsWith(".html") || lowerName.endsWith(".xml")
    val isApk = lowerName.endsWith(".apk") || currentItem.category == "apk"

    val imageGallery = remember(allDownloads) {
        allDownloads.filter {
            (it.category == "image" || it.category == "gif" || it.mimeType.startsWith("image/")) &&
                File(it.savePath).exists()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("internal_file_viewer"),
        color = tokens.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.surface)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("viewer_close_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close viewer", tint = tokens.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        currentItem.fileName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Private Storage · ${formatFileSize(currentItem.downloadedBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.statusSafe
                    )
                }
                IconButton(onClick = { showInfoSheet = !showInfoSheet }) {
                    Icon(Icons.Outlined.Info, contentDescription = "File Details", tint = tokens.textPrimary)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)

            // Main Viewer Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                if (!exists) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = tokens.statusBlocked, modifier = Modifier.size(48.dp))
                        Text("File is missing or incomplete on disk.", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        OutlinedButton(onClick = { viewModel.resumeDownload(currentItem.id); onDismiss() }) {
                            Text("Retry Download")
                        }
                    }
                } else if (isImage) {
                    ZoomableImageView(
                        file = file,
                        contentDescription = currentItem.fileName,
                        galleryItems = imageGallery,
                        currentId = currentItem.id,
                        onSelectGalleryItem = { currentItem = it }
                    )
                } else if (isVideo) {
                    InternalVideoPlayer(file = file)
                } else if (isAudio) {
                    InternalAudioPlayer(file = file, title = currentItem.fileName)
                } else if (isPdf) {
                    InternalPdfViewer(file = file)
                } else if (isZip) {
                    InternalZipInspector(file = file)
                } else if (isText) {
                    InternalTextViewer(file = file)
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            if (isApk) "Android Package (.apk) stored safely in Private Library." else "Preview unavailable for this file format.",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = {
                                if (isApk) showApkOpenWarning = true else viewModel.openDownloadWithApp(currentItem)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Open With External App")
                        }
                    }
                }
            }

            // Explicit User Export Action Bar (never runs without tap + confirmation)
            Surface(color = tokens.surface, border = BorderStroke(0.5.dp, tokens.hairlineBorder)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isImage || isVideo) {
                        TextButton(
                            onClick = { showExportConfirm = "gallery" },
                            modifier = Modifier.testTag("export_gallery_button")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Gallery")
                        }
                    }
                    TextButton(
                        onClick = { showExportConfirm = "downloads" },
                        modifier = Modifier.testTag("export_downloads_button")
                    ) {
                        Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Downloads")
                    }
                    TextButton(
                        onClick = { viewModel.requestSafExport(currentItem) },
                        modifier = Modifier.testTag("export_folder_button")
                    ) {
                        Text("Folder")
                    }
                    TextButton(
                        onClick = { viewModel.shareDownloadFile(currentItem) },
                        modifier = Modifier.testTag("export_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Share")
                    }
                }
            }
        }
    }

    if (showInfoSheet) {
        AlertDialog(
            onDismissRequest = { showInfoSheet = false },
            title = { Text("File Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${currentItem.fileName}")
                    Text("Type: ${currentItem.mimeType}")
                    Text("Category: ${currentItem.category}")
                    Text("Size: ${formatFileSize(currentItem.downloadedBytes)}")
                    if (currentItem.mediaWidth > 0 && currentItem.mediaHeight > 0) {
                        Text("Resolution: ${currentItem.mediaWidth} × ${currentItem.mediaHeight}")
                    }
                    if (!currentItem.sha256Checksum.isNullOrBlank()) {
                        Text("SHA-256 (prefix): ${currentItem.sha256Checksum}")
                    }
                    Text("Storage: App-Private Vault (hidden from Gallery)")
                    if (currentItem.sourcePageUrl.isNotBlank()) {
                        Text("Source Page: ${currentItem.sourcePageUrl}", maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoSheet = false }) { Text("Close") }
            }
        )
    }

    showExportConfirm?.let { mode ->
        AlertDialog(
            onDismissRequest = { showExportConfirm = null },
            title = {
                Text(if (mode == "gallery") "Save to Device Gallery?" else "Export to Public Downloads?")
            },
            text = {
                Text(
                    if (mode == "gallery") {
                        "This copies '${currentItem.fileName}' from Ayush Khoj Private Storage into your public Gallery folder."
                    } else {
                        "This copies '${currentItem.fileName}' to the public Downloads/AyushKhoj folder visible to other apps."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    showExportConfirm = null
                    if (mode == "gallery") viewModel.exportToGallery(currentItem)
                    else viewModel.exportToPublicDownloads(currentItem)
                }) { Text("Confirm Export") }
            },
            dismissButton = {
                TextButton(onClick = { showExportConfirm = null }) { Text("Cancel") }
            }
        )
    }

    if (showApkOpenWarning) {
        AlertDialog(
            onDismissRequest = { showApkOpenWarning = false },
            title = { Text("Install / Open APK?") },
            text = {
                Text("Only install APK files from websites you completely trust. Proceeding hands '${currentItem.fileName}' to the Android package installer.")
            },
            confirmButton = {
                Button(onClick = {
                    showApkOpenWarning = false
                    viewModel.openDownloadWithApp(currentItem)
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showApkOpenWarning = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ZoomableImageView(
    file: File,
    contentDescription: String,
    galleryItems: List<DownloadEntity>,
    currentId: Long,
    onSelectGalleryItem: (DownloadEntity) -> Unit
) {
    var scale by remember(currentId) { mutableFloatStateOf(1f) }
    var offsetX by remember(currentId) { mutableFloatStateOf(0f) }
    var offsetY by remember(currentId) { mutableFloatStateOf(0f) }
    val idx = galleryItems.indexOfFirst { it.id == currentId }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(currentId) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = nextScale
                    if (nextScale > 1f) {
                        offsetX += pan.x
                        offsetY += pan.y
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = file,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                )
        )
        if (galleryItems.size > 1 && idx >= 0) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(shape = RoundedCornerShape(999.dp), color = Color.Black.copy(alpha = 0.65f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val prev = galleryItems[(idx - 1 + galleryItems.size) % galleryItems.size]
                                onSelectGalleryItem(prev)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous image", tint = Color.White)
                        }
                        Text("${idx + 1} / ${galleryItems.size}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        IconButton(
                            onClick = {
                                val next = galleryItems[(idx + 1) % galleryItems.size]
                                onSelectGalleryItem(next)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next image", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InternalVideoPlayer(file: File) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }

    LaunchedEffect(videoViewRef, isPlaying) {
        while (true) {
            delay(400L)
            videoViewRef?.let { vv ->
                runCatching {
                    durationMs = vv.duration.coerceAtLeast(1)
                    positionMs = vv.currentPosition.coerceIn(0, durationMs)
                    isPlaying = vv.isPlaying
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    videoViewRef = this
                    setVideoPath(file.absolutePath)
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        durationMs = mp.duration.coerceAtLeast(1)
                        start()
                    }
                }
            },
            onRelease = { vv -> runCatching { vv.stopPlayback() } }
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = 0.72f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = {
                    videoViewRef?.let { vv ->
                        if (vv.isPlaying) { vv.pause(); isPlaying = false }
                        else { vv.start(); isPlaying = true }
                    }
                }) {
                    Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play/Pause", tint = Color.White)
                }
                Slider(
                    value = positionMs.toFloat(),
                    onValueChange = { pos ->
                        positionMs = pos.toInt()
                        videoViewRef?.seekTo(positionMs)
                    },
                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                    modifier = Modifier.weight(1f)
                )
                Text("${positionMs / 1000}s / ${durationMs / 1000}s", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}

@Composable
private fun InternalAudioPlayer(file: File, title: String) {
    val tokens = LocalAetherTokens.current
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }

    val player = remember(file.absolutePath) {
        MediaPlayer().apply {
            runCatching {
                setDataSource(file.absolutePath)
                prepare()
                durationMs = duration.coerceAtLeast(1)
            }
        }
    }

    DisposableEffect(player) {
        onDispose { runCatching { player.release() } }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(350L)
            runCatching {
                positionMs = player.currentPosition.coerceIn(0, durationMs)
                isPlaying = player.isPlaying
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        shape = RoundedCornerShape(24.dp),
        color = tokens.surface
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(56.dp))
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 2)
            Slider(
                value = positionMs.toFloat(),
                onValueChange = { pos ->
                    positionMs = pos.toInt()
                    runCatching { player.seekTo(positionMs) }
                },
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${positionMs / 1000}s", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text("${durationMs / 1000}s", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
            Button(
                onClick = {
                    runCatching {
                        if (player.isPlaying) { player.pause(); isPlaying = false }
                        else { player.start(); isPlaying = true }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
            ) {
                Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (isPlaying) "Pause Audio" else "Play Audio")
            }
        }
    }
}

@Composable
private fun InternalPdfViewer(file: File) {
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(file.absolutePath, pageIndex) {
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount
                        if (pageCount > 0) {
                            val idx = pageIndex.coerceIn(0, pageCount - 1)
                            renderer.openPage(idx).use { page ->
                                val bmp = Bitmap.createBitmap(
                                    (page.width * 2).coerceAtMost(2000),
                                    (page.height * 2).coerceAtMost(2800),
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                renderedBitmap = bmp
                            }
                        }
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val bmp = renderedBitmap
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(12.dp)
            )
        } else {
            Text("Rendering PDF…", color = Color.White, modifier = Modifier.align(Alignment.Center))
        }

        if (pageCount > 1) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous page", tint = Color.White)
                    }
                    Text("Page ${pageIndex + 1} / $pageCount", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next page", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun InternalTextViewer(file: File) {
    val tokens = LocalAetherTokens.current
    var textContent by remember { mutableStateOf("Loading file…") }
    LaunchedEffect(file.absolutePath) {
        textContent = withContext(Dispatchers.IO) {
            runCatching { file.readText().take(120_000) }.getOrElse { "Unable to read text file." }
        }
    }
    Surface(modifier = Modifier.fillMaxSize().padding(12.dp), shape = RoundedCornerShape(14.dp), color = tokens.surface) {
        Text(
            text = textContent,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            color = tokens.textPrimary,
            modifier = Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState())
        )
    }
}

@Composable
private fun InternalZipInspector(file: File) {
    val tokens = LocalAetherTokens.current
    var entries by remember { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
    LaunchedEffect(file.absolutePath) {
        entries = withContext(Dispatchers.IO) {
            runCatching {
                ZipFile(file).use { zf ->
                    zf.entries().asSequence().take(250).map { it.name to it.size }.toList()
                }
            }.getOrDefault(emptyList())
        }
    }
    Surface(modifier = Modifier.fillMaxSize().padding(12.dp), shape = RoundedCornerShape(14.dp), color = tokens.surface) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = tokens.primaryAccent)
                Text("Archive Contents (${entries.size} entries)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(entries) { (name, sz) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(name, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(formatFileSize(sz.coerceAtLeast(0)), style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                    }
                }
            }
        }
    }
}

fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> "%.2f GB".format(bytes / 1_073_741_824.0)
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
