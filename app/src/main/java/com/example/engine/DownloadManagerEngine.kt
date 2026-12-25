package com.example.engine

import android.content.Context
import android.webkit.MimeTypeMap
import com.example.core.I2pUrlPolicy
import com.example.core.PowerMode
import com.example.core.RouterConfig
import com.example.core.RouterConnector
import com.example.data.BrowserRepository
import com.example.data.DownloadEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Full download manager routed strictly through the external I2P HTTP proxy.
 * Supports queue, progress, cancel, retry, pause/resume (HTTP Range where supported),
 * and safe app-private storage (zero broad storage permissions).
 */
class DownloadManagerEngine(
    private val context: Context,
    private val repository: BrowserRepository,
    private val scope: CoroutineScope,
) {
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private fun downloadsDir(): File {
        return File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }
    }

    fun enqueueDownload(
        profileId: Long,
        url: String,
        suggestedFileName: String?,
        mimeType: String?,
        routerConfig: RouterConfig,
        powerMode: PowerMode,
    ): Result<String> {
        val decision = I2pUrlPolicy.evaluate(url, routerConfig.consolePolicy())
        if (!decision.isAllowed) {
            return Result.failure(IllegalArgumentException(decision.reason))
        }

        val id = UUID.randomUUID().toString()
        val safeName = sanitizeFileName(
            suggestedFileName?.takeIf { it.isNotBlank() }
                ?: url.substringAfterLast('/').substringBefore('?').takeIf { it.isNotBlank() }
                ?: "i2p_download_${id.take(6)}",
        )
        val guessedMime = mimeType?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(safeName.substringAfterLast('.', ""))
            ?: "application/octet-stream"
        val destFile = File(downloadsDir(), "${id.take(8)}_$safeName")

        val entry = DownloadEntry(
            id = id,
            profileId = profileId,
            url = decision.normalizedUrl,
            fileName = safeName,
            mimeType = guessedMime,
            localPath = destFile.absolutePath,
            status = "QUEUED",
        )
        scope.launch(Dispatchers.IO) {
            repository.upsertDownload(entry)
            startDownloadJob(entry, routerConfig, powerMode, resume = false)
        }
        return Result.success(safeName)
    }

    fun pauseDownload(entry: DownloadEntry) {
        activeJobs.remove(entry.id)?.cancel()
        scope.launch(Dispatchers.IO) {
            repository.upsertDownload(entry.copy(status = "PAUSED"))
        }
    }

    fun cancelDownload(entry: DownloadEntry) {
        activeJobs.remove(entry.id)?.cancel()
        scope.launch(Dispatchers.IO) {
            runCatching { File(entry.localPath).delete() }
            repository.upsertDownload(entry.copy(status = "CANCELLED", downloadedBytes = 0L))
        }
    }

    fun retryOrResume(entry: DownloadEntry, routerConfig: RouterConfig, powerMode: PowerMode) {
        val resume = entry.status == "PAUSED" && File(entry.localPath).exists() && entry.downloadedBytes > 0L
        startDownloadJob(entry, routerConfig, powerMode, resume = resume)
    }

    fun cancelAllActive() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
    }

    private fun startDownloadJob(
        entry: DownloadEntry,
        routerConfig: RouterConfig,
        powerMode: PowerMode,
        resume: Boolean,
    ) {
        activeJobs.remove(entry.id)?.cancel()
        val job = scope.launch(Dispatchers.IO) {
            val file = File(entry.localPath)
            val existingBytes = if (resume && file.exists()) file.length() else 0L
            repository.upsertDownload(entry.copy(status = "RUNNING", errorMessage = "", downloadedBytes = existingBytes))

            runCatching {
                val client = RouterConnector.getFailClosedClient(routerConfig, powerMode)
                val reqBuilder = Request.Builder()
                    .url(entry.url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36")
                if (existingBytes > 0L) {
                    reqBuilder.header("Range", "bytes=$existingBytes-")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        error("HTTP ${response.code}: ${response.message}")
                    }
                    val body = response.body ?: error("Empty response body")
                    val appendMode = response.code == 206 && existingBytes > 0L
                    val contentLength = body.contentLength()
                    val total = if (contentLength > 0) contentLength + (if (appendMode) existingBytes else 0L) else entry.totalBytes
                    var downloaded = if (appendMode) existingBytes else 0L
                    var lastReport = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(file, appendMode).use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastReport > 250L) {
                                    lastReport = now
                                    repository.upsertDownload(
                                        entry.copy(
                                            status = "RUNNING",
                                            downloadedBytes = downloaded,
                                            totalBytes = total,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    repository.upsertDownload(
                        entry.copy(
                            status = "COMPLETED",
                            downloadedBytes = downloaded,
                            totalBytes = if (total > 0) total else downloaded,
                            mimeType = response.header("Content-Type")?.substringBefore(';')?.trim() ?: entry.mimeType,
                        ),
                    )
                }
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) return@onFailure
                repository.upsertDownload(
                    entry.copy(
                        status = "FAILED",
                        errorMessage = err.message ?: "Router unreachable (fail-closed)",
                    ),
                )
            }
            activeJobs.remove(entry.id)
        }
        activeJobs[entry.id] = job
    }

    private fun sanitizeFileName(raw: String): String {
        return raw
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trimStart('.', '_', '-')
            .take(80)
            .ifEmpty { "download.bin" }
    }
}
