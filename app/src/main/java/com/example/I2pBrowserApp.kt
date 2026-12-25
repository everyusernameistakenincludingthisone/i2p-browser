package com.example

import android.app.Application
import com.example.data.BrowserDatabase
import com.example.data.BrowserPreferences
import com.example.data.BrowserRepository
import java.io.File

class I2pBrowserApp : Application() {
    lateinit var database: BrowserDatabase
        private set
    lateinit var repository: BrowserRepository
        private set
    lateinit var preferences: BrowserPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        clearStaleWebViewVariationsSeed()
        database = BrowserDatabase.getInstance(this)
        repository = BrowserRepository(database.browserDao())
        preferences = BrowserPreferences(this)
    }

    /**
     * Prevents Chromium's harmless-but-noisy "Seed missing signature" error when an
     * empty or unsigned variations_seed file is left over from a stripped/offline WebView.
     */
    private fun clearStaleWebViewVariationsSeed() {
        runCatching {
            val webViewDir = File(applicationInfo.dataDir, "app_webview")
            if (!webViewDir.isDirectory) return
            listOf("variations_seed", "variations_seed_new", "variations_stamp").forEach { name ->
                val f = File(webViewDir, name)
                if (f.exists() && f.isFile) {
                    f.delete()
                }
            }
        }
    }
}
