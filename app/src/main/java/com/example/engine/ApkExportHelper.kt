package com.example.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Provides Settings APK tools: share the installed APK via Android share sheet
 * and save a copy into user-chosen storage via SAF without broad storage permissions.
 */
object ApkExportHelper {
    suspend fun copyApkToStream(context: Context, output: OutputStream): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(context.applicationInfo.sourceDir)
            require(source.exists() && source.canRead()) { "Installed APK could not be read" }
            FileInputStream(source).use { input ->
                input.copyTo(output)
            }
        }
    }

    suspend fun prepareApkShareIntent(context: Context, versionName: String): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(context.applicationInfo.sourceDir)
            require(source.exists() && source.canRead()) { "Installed APK could not be read" }
            val cacheDir = File(context.cacheDir, "apk_share").apply { if (!exists()) mkdirs() }
            val target = File(cacheDir, "i2p-browser-v$versionName.apk")
            FileInputStream(source).use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "i2p Browser v$versionName")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}
