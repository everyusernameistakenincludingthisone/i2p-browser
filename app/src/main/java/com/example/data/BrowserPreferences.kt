package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.BrowserCatalog
import com.example.core.I2pUrlPolicy
import com.example.core.PowerMode
import com.example.core.RouterConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(name = "i2p_browser_prefs")

enum class AccentColorOption(val label: String, val hex: Long) {
    CYAN("Cyan", 0xFF00F0FF),
    RED("Red", 0xFFFF2A4D),
    YELLOW("Yellow", 0xFFFCEE0A),
    PINK("Pink", 0xFFFF2E97),
    GREEN("Green", 0xFF00FF85),
    PURPLE("Purple", 0xFFB829FF),
}

enum class SecurityPreset(
    val label: String,
    val summary: String,
    val allowJs: Boolean,
    val blockThirdParty: Boolean,
    val blockTrackers: Boolean,
    val canvasNoise: Boolean,
    val blockPopups: Boolean,
) {
    STANDARD(
        "Standard",
        "Everyday balance. Blocks clearnet leaks, WebRTC & trackers while keeping most .i2p sites working.",
        allowJs = true,
        blockThirdParty = false,
        blockTrackers = true,
        canvasNoise = true,
        blockPopups = true,
    ),
    SAFER(
        "Safer",
        "Blocks third-party scripts, embeds, fonts, and adds strict anti-fingerprinting.",
        allowJs = true,
        blockThirdParty = true,
        blockTrackers = true,
        canvasNoise = true,
        blockPopups = true,
    ),
    STRICTEST(
        "Strictest",
        "Maximum hardening. Disables JavaScript, third-party assets, and extra browser APIs.",
        allowJs = false,
        blockThirdParty = true,
        blockTrackers = true,
        canvasNoise = true,
        blockPopups = true,
    ),
}

enum class OrientationMode(val label: String) {
    AUTO("Auto-Rotate"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
}

enum class AutoRelockTimeout(val label: String, val timeoutMs: Long) {
    IMMEDIATE("Immediately", 0L),
    ONE_MIN("1 minute", 60_000L),
    FIVE_MIN("5 minutes", 300_000L),
    FIFTEEN_MIN("15 minutes", 900_000L),
}

data class BrowserSettings(
    val accent: AccentColorOption = AccentColorOption.CYAN,
    val powerMode: PowerMode = PowerMode.BALANCED,
    val orientationMode: OrientationMode = OrientationMode.AUTO,
    val securityPreset: SecurityPreset = SecurityPreset.SAFER,
    val routerHost: String = "127.0.0.1",
    val routerHttpPort: Int = 4444,
    val routerSocksPort: Int = 4447,
    val routerConsolePort: Int = 7657,
    val routerSecondaryConsolePort: Int = 7070,
    val allowRouterConsole: Boolean = false,
    val searchEngineTemplate: String = BrowserCatalog.searchEngines.first().urlTemplate,
    val customHomeUrl: String = I2pUrlPolicy.INTERNAL_HOME,
    val forceDarkDefault: Boolean = true,
    val globalZoomPercent: Int = 100,
    val activeProfileId: Long = 1L,
    val blockScreenshots: Boolean = false,
    val appLockEnabled: Boolean = false,
    val appLockPinSerialized: String = "",
    val appLockBiometric: Boolean = false,
    val autoRelockTimeout: AutoRelockTimeout = AutoRelockTimeout.ONE_MIN,
    val killSwitchClearSaved: Boolean = false,
    val killSwitchNotificationEnabled: Boolean = true,
    val autoHideToolbarOnScroll: Boolean = true,
    val failedPinAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L,
) {
    fun routerConfig(): RouterConfig = RouterConfig(
        host = routerHost,
        httpPort = routerHttpPort,
        socksPort = routerSocksPort,
        consolePort = routerConsolePort,
        secondaryConsolePort = routerSecondaryConsolePort,
        allowRouterConsole = allowRouterConsole,
    )
}

class BrowserPreferences(private val context: Context) {
    private object Keys {
        val ACCENT = stringPreferencesKey("accent")
        val POWER_MODE = stringPreferencesKey("power_mode")
        val ORIENTATION = stringPreferencesKey("orientation")
        val SECURITY_PRESET = stringPreferencesKey("security_preset")
        val ROUTER_HOST = stringPreferencesKey("router_host")
        val ROUTER_HTTP_PORT = intPreferencesKey("router_http_port")
        val ROUTER_SOCKS_PORT = intPreferencesKey("router_socks_port")
        val ROUTER_CONSOLE_PORT = intPreferencesKey("router_console_port")
        val ROUTER_SECONDARY_CONSOLE_PORT = intPreferencesKey("router_secondary_console_port")
        val ALLOW_ROUTER_CONSOLE = booleanPreferencesKey("allow_router_console")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val CUSTOM_HOME = stringPreferencesKey("custom_home")
        val FORCE_DARK = booleanPreferencesKey("force_dark")
        val GLOBAL_ZOOM = intPreferencesKey("global_zoom")
        val ACTIVE_PROFILE = longPreferencesKey("active_profile")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val APP_LOCK_BIOMETRIC = booleanPreferencesKey("app_lock_biometric")
        val AUTO_RELOCK = stringPreferencesKey("auto_relock")
        val KILL_SWITCH_CLEAR_SAVED = booleanPreferencesKey("kill_switch_clear_saved")
        val KILL_SWITCH_NOTIF = booleanPreferencesKey("kill_switch_notif")
        val AUTO_HIDE_TOOLBAR = booleanPreferencesKey("auto_hide_toolbar")
        val FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
        val LOCKOUT_UNTIL_MS = longPreferencesKey("lockout_until_ms")
    }

    val settings: Flow<BrowserSettings> = context.browserDataStore.data.map { p ->
        BrowserSettings(
            accent = runCatching { AccentColorOption.valueOf(p[Keys.ACCENT] ?: "CYAN") }.getOrDefault(AccentColorOption.CYAN),
            powerMode = runCatching { PowerMode.valueOf(p[Keys.POWER_MODE] ?: "BALANCED") }.getOrDefault(PowerMode.BALANCED),
            orientationMode = runCatching { OrientationMode.valueOf(p[Keys.ORIENTATION] ?: "AUTO") }.getOrDefault(OrientationMode.AUTO),
            securityPreset = runCatching { SecurityPreset.valueOf(p[Keys.SECURITY_PRESET] ?: "SAFER") }.getOrDefault(SecurityPreset.SAFER),
            routerHost = p[Keys.ROUTER_HOST] ?: "127.0.0.1",
            routerHttpPort = p[Keys.ROUTER_HTTP_PORT] ?: 4444,
            routerSocksPort = p[Keys.ROUTER_SOCKS_PORT] ?: 4447,
            routerConsolePort = p[Keys.ROUTER_CONSOLE_PORT] ?: 7657,
            routerSecondaryConsolePort = p[Keys.ROUTER_SECONDARY_CONSOLE_PORT] ?: 7070,
            allowRouterConsole = p[Keys.ALLOW_ROUTER_CONSOLE] ?: false,
            searchEngineTemplate = p[Keys.SEARCH_ENGINE] ?: BrowserCatalog.searchEngines.first().urlTemplate,
            customHomeUrl = p[Keys.CUSTOM_HOME] ?: I2pUrlPolicy.INTERNAL_HOME,
            forceDarkDefault = p[Keys.FORCE_DARK] ?: true,
            globalZoomPercent = p[Keys.GLOBAL_ZOOM] ?: 100,
            activeProfileId = p[Keys.ACTIVE_PROFILE] ?: 1L,
            blockScreenshots = p[Keys.BLOCK_SCREENSHOTS] ?: false,
            appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
            appLockPinSerialized = p[Keys.APP_LOCK_PIN] ?: "",
            appLockBiometric = p[Keys.APP_LOCK_BIOMETRIC] ?: false,
            autoRelockTimeout = runCatching { AutoRelockTimeout.valueOf(p[Keys.AUTO_RELOCK] ?: "ONE_MIN") }.getOrDefault(AutoRelockTimeout.ONE_MIN),
            killSwitchClearSaved = p[Keys.KILL_SWITCH_CLEAR_SAVED] ?: false,
            killSwitchNotificationEnabled = p[Keys.KILL_SWITCH_NOTIF] ?: true,
            autoHideToolbarOnScroll = p[Keys.AUTO_HIDE_TOOLBAR] ?: true,
            failedPinAttempts = p[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
            lockoutUntilMs = p[Keys.LOCKOUT_UNTIL_MS] ?: 0L,
        )
    }

    suspend fun update(transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.browserDataStore.edit { transform(it) }
    }

    suspend fun setAccent(accent: AccentColorOption) = update { it[Keys.ACCENT] = accent.name }
    suspend fun setPowerMode(mode: PowerMode) = update { it[Keys.POWER_MODE] = mode.name }
    suspend fun setOrientationMode(mode: OrientationMode) = update { it[Keys.ORIENTATION] = mode.name }
    suspend fun setSecurityPreset(preset: SecurityPreset) = update { it[Keys.SECURITY_PRESET] = preset.name }
    suspend fun setRouterConfig(host: String, httpPort: Int, socksPort: Int, consolePort: Int, secondaryConsolePort: Int, allowConsole: Boolean) = update {
        it[Keys.ROUTER_HOST] = host.trim().ifEmpty { "127.0.0.1" }
        it[Keys.ROUTER_HTTP_PORT] = httpPort.coerceIn(1, 65535)
        it[Keys.ROUTER_SOCKS_PORT] = socksPort.coerceIn(1, 65535)
        it[Keys.ROUTER_CONSOLE_PORT] = consolePort.coerceIn(1, 65535)
        it[Keys.ROUTER_SECONDARY_CONSOLE_PORT] = secondaryConsolePort.coerceIn(1, 65535)
        it[Keys.ALLOW_ROUTER_CONSOLE] = allowConsole
    }
    suspend fun setSearchEngine(template: String) = update { it[Keys.SEARCH_ENGINE] = template }
    suspend fun setCustomHomeUrl(url: String) = update { it[Keys.CUSTOM_HOME] = url }
    suspend fun setForceDark(enabled: Boolean) = update { it[Keys.FORCE_DARK] = enabled }
    suspend fun setGlobalZoom(zoom: Int) = update { it[Keys.GLOBAL_ZOOM] = zoom.coerceIn(75, 200) }
    suspend fun setActiveProfile(profileId: Long) = update { it[Keys.ACTIVE_PROFILE] = profileId }
    suspend fun setBlockScreenshots(enabled: Boolean) = update { it[Keys.BLOCK_SCREENSHOTS] = enabled }
    suspend fun setAppLock(enabled: Boolean, pinSerialized: String, biometric: Boolean) = update {
        it[Keys.APP_LOCK_ENABLED] = enabled
        it[Keys.APP_LOCK_PIN] = pinSerialized
        it[Keys.APP_LOCK_BIOMETRIC] = biometric
        it[Keys.FAILED_PIN_ATTEMPTS] = 0
        it[Keys.LOCKOUT_UNTIL_MS] = 0L
    }
    suspend fun setAutoRelock(timeout: AutoRelockTimeout) = update { it[Keys.AUTO_RELOCK] = timeout.name }
    suspend fun setKillSwitchClearSaved(clear: Boolean) = update { it[Keys.KILL_SWITCH_CLEAR_SAVED] = clear }
    suspend fun setKillSwitchNotification(enabled: Boolean) = update { it[Keys.KILL_SWITCH_NOTIF] = enabled }
    suspend fun setAutoHideToolbar(enabled: Boolean) = update { it[Keys.AUTO_HIDE_TOOLBAR] = enabled }
    suspend fun setPinFailureState(attempts: Int, lockoutUntilMs: Long) = update {
        it[Keys.FAILED_PIN_ATTEMPTS] = attempts
        it[Keys.LOCKOUT_UNTIL_MS] = lockoutUntilMs
    }
}
