package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.DownloadEntry
import com.example.ui.ReaderDocument
import com.example.ui.ViewerTarget
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntry>,
    onBack: () -> Unit,
    onPause: (DownloadEntry) -> Unit,
    onCancel: (DownloadEntry) -> Unit,
    onRetry: (DownloadEntry) -> Unit,
    onDelete: (DownloadEntry) -> Unit,
    onOpen: (DownloadEntry) -> Unit,
) {
    BackHandler(onBack = onBack)
    val accent = MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("downloads_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                title = { Text("Downloads", style = MaterialTheme.typography.titleLarge, color = CyberTextPrimary) },
            )
        },
    ) { padding ->
        if (downloads.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = accent, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No Downloads Yet", style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Files you download from .i2p sites run strictly through your I2P router and open safely inside the built-in viewer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextSecondary,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(downloads, key = { it.id }) { entry ->
                    val statusColor = when (entry.status) {
                        "COMPLETED" -> CyberSuccess
                        "RUNNING", "QUEUED" -> accent
                        "PAUSED" -> CyberWarning
                        else -> CyberDanger
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.fileName, style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${entry.status} • ${formatBytes(entry.downloadedBytes)}${if (entry.totalBytes > 0) " / ${formatBytes(entry.totalBytes)}" else ""}", style = MaterialTheme.typography.labelSmall, color = statusColor)
                                }
                                when (entry.status) {
                                    "RUNNING" -> {
                                        IconButton(onClick = { onPause(entry) }) {
                                            Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = CyberWarning)
                                        }
                                        IconButton(onClick = { onCancel(entry) }) {
                                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel", tint = CyberDanger)
                                        }
                                    }
                                    "PAUSED" -> {
                                        IconButton(onClick = { onRetry(entry) }) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = accent)
                                        }
                                        IconButton(onClick = { onDelete(entry) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CyberDanger)
                                        }
                                    }
                                    "COMPLETED" -> {
                                        IconButton(onClick = { onOpen(entry) }) {
                                            Icon(Icons.Rounded.FolderOpen, contentDescription = "Open in viewer", tint = CyberSuccess)
                                        }
                                        IconButton(onClick = { onDelete(entry) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CyberDanger)
                                        }
                                    }
                                    else -> {
                                        IconButton(onClick = { onRetry(entry) }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Retry", tint = accent)
                                        }
                                        IconButton(onClick = { onDelete(entry) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CyberDanger)
                                        }
                                    }
                                }
                            }
                            if (entry.status == "RUNNING") {
                                Spacer(Modifier.height(8.dp))
                                if (entry.totalBytes > 0) {
                                    LinearProgressIndicator(
                                        progress = { (entry.downloadedBytes.toFloat() / entry.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                        color = accent,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    LinearProgressIndicator(color = accent, modifier = Modifier.fillMaxWidth())
                                }
                            }
                            if (entry.errorMessage.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(entry.errorMessage, style = MaterialTheme.typography.bodySmall, color = CyberDanger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderModeOverlay(
    doc: ReaderDocument,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var sepiaMode by remember { mutableStateOf(false) }
    val bg = if (sepiaMode) androidx.compose.ui.graphics.Color(0xFF1A1610) else AmoledBlack
    val fg = if (sepiaMode) androidx.compose.ui.graphics.Color(0xFFECE0CA) else CyberTextPrimary

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bg),
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("reader_close_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close reader mode", tint = fg)
                    }
                },
                title = { Text("Reader Mode", style = MaterialTheme.typography.titleMedium, color = fg) },
                actions = {
                    androidx.compose.material3.TextButton(onClick = { sepiaMode = !sepiaMode }) {
                        Text(if (sepiaMode) "AMOLED" else "Warm", color = MaterialTheme.colorScheme.primary)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(doc.title, style = MaterialTheme.typography.headlineSmall, color = fg)
            Spacer(Modifier.height(6.dp))
            Text(doc.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(18.dp))
            Text(doc.body, style = MaterialTheme.typography.bodyLarge, color = fg)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppFileViewerOverlay(
    target: ViewerTarget,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val file = remember(target.localPath) { File(target.localPath) }
    val lowerMime = target.mimeType.lowercase()

    Scaffold(
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack),
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("viewer_close_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close viewer", tint = CyberTextPrimary)
                    }
                },
                title = { Text(target.title, style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(AmoledBlack)) {
            when {
                lowerMime.contains("pdf") || target.localPath.endsWith(".pdf", true) -> {
                    PdfDocumentViewer(file)
                }
                lowerMime.startsWith("image/") -> {
                    var bmp by remember(file) { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(file) {
                        bmp = withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() }
                    }
                    bmp?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = target.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                        )
                    } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Unable to decode image", color = CyberTextSecondary)
                    }
                }
                lowerMime.contains("html") || target.localPath.endsWith(".html", true) -> {
                    var html by remember(file) { mutableStateOf("") }
                    LaunchedEffect(file) {
                        html = withContext(Dispatchers.IO) { runCatching { file.readText() }.getOrDefault("") }
                    }
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(android.graphics.Color.BLACK)
                                settings.javaScriptEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.loadsImagesAutomatically = false
                                settings.blockNetworkLoads = true
                            }
                        },
                        update = { wv -> wv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    var text by remember(file) { mutableStateOf("") }
                    LaunchedEffect(file) {
                        text = withContext(Dispatchers.IO) { runCatching { file.readText().take(80_000) }.getOrDefault("Binary file saved locally.") }
                    }
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        Text(text, style = MaterialTheme.typography.labelMedium, color = CyberTextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfDocumentViewer(file: File) {
    var pages by remember(file) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var errorMsg by remember(file) { mutableStateOf<String?>(null) }

    LaunchedEffect(file) {
        withContext(Dispatchers.IO) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                val count = renderer.pageCount.coerceAtMost(20)
                val rendered = (0 until count).map { idx ->
                    val page = renderer.openPage(idx)
                    val maxDim = 1440
                    val scale = minOf(1f, maxDim.toFloat() / maxOf(page.width, page.height).coerceAtLeast(1))
                    val targetW = (page.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (page.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    bmp
                }
                renderer.close()
                pfd.close()
                rendered
            }.onSuccess { pages = it }.onFailure { errorMsg = it.message ?: "Failed to open PDF" }
        }
    }

    DisposableEffect(Unit) {
        onDispose { pages.forEach { if (!it.isRecycled) it.recycle() } }
    }

    if (errorMsg != null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(errorMsg.orEmpty(), color = CyberDanger)
        }
    } else {
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(pages.size) { idx ->
                Image(
                    bitmap = pages[idx].asImageBitmap(),
                    contentDescription = "PDF page ${idx + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    return String.format("%.2f MB", kb / 1024.0)
}
