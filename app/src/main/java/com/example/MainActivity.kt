package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.I2pUrlPolicy
import com.example.core.RouterStatus
import com.example.data.OrientationMode
import com.example.engine.ApkExportHelper
import com.example.service.KillSwitchService
import com.example.service.QuickPrivateTabTileService
import com.example.ui.AppScreen
import com.example.ui.BrowserViewModel
import com.example.ui.LibrarySection
import com.example.ui.components.BlockedClearnetView
import com.example.ui.components.BrowserMenuSheet
import com.example.ui.components.HardenedWebViewHost
import com.example.ui.components.JumpLinkConfirmDialog
import com.example.ui.components.RouterOfflineView
import com.example.ui.components.SiteShieldSheet
import com.example.ui.components.StartPageView
import com.example.ui.screens.ConnectionHelperScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.InAppFileViewerOverlay
import com.example.ui.screens.KillSwitchWipedScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LockScreenOverlay
import com.example.ui.screens.QrScannerOverlay
import com.example.ui.screens.QrShareDialog
import com.example.ui.screens.ReaderModeOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TabsScreen
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberSurface2
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberWarning
import com.example.ui.theme.I2pBrowserTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val snapshot by viewModel.uiState.collectAsStateWithLifecycle()
            val screen by viewModel.screen.collectAsStateWithLifecycle()
            val librarySection by viewModel.librarySection.collectAsStateWithLifecycle()
            val routerProbe by viewModel.routerProbe.collectAsStateWithLifecycle()
            val proxyState by viewModel.proxyState.collectAsStateWithLifecycle()
            val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
            val pendingProfileUnlock by viewModel.pendingProfileUnlock.collectAsStateWithLifecycle()
            val pendingJumpLink by viewModel.pendingJumpLink.collectAsStateWithLifecycle()
            val findState by viewModel.findState.collectAsStateWithLifecycle()
            val readerDoc by viewModel.readerDocument.collectAsStateWithLifecycle()
            val viewerTarget by viewModel.viewerTarget.collectAsStateWithLifecycle()
            val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
            val showKillScreen by viewModel.showKillScreen.collectAsStateWithLifecycle()
            val qrShare by viewModel.qrShareContent.collectAsStateWithLifecycle()
            val showQrScanner by viewModel.showQrScanner.collectAsStateWithLifecycle()

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val snackbarHostState = remember { SnackbarHostState() }

            var showMenuSheet by remember { mutableStateOf(false) }
            var showShieldSheet by remember { mutableStateOf(false) }
            var pendingExportKind by remember { mutableStateOf("JSON") }

            // Dynamic screenshot protection (FLAG_SECURE)
            LaunchedEffect(snapshot.settings.blockScreenshots) {
                if (snapshot.settings.blockScreenshots) {
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Dynamic orientation toggle (Auto / Portrait / Landscape)
            LaunchedEffect(snapshot.settings.orientationMode) {
                requestedOrientation = when (snapshot.settings.orientationMode) {
                    OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }
            }

            // Persistent Kill Switch notification permission (Android 13+)
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted && snapshot.settings.killSwitchNotificationEnabled) {
                    KillSwitchService.start(context)
                }
            }
            LaunchedEffect(snapshot.settings.killSwitchNotificationEnabled) {
                if (snapshot.settings.killSwitchNotificationEnabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        KillSwitchService.start(context)
                    }
                }
            }

            // SAF Export / Import / Save APK launchers (zero broad storage permissions)
            val exportDocLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("*/*"),
            ) { uri ->
                if (uri != null) {
                    scope.launch(Dispatchers.IO) {
                        val content = when (pendingExportKind) {
                            "HTML" -> viewModel.exportNetscapeHtml()
                            "HOSTS" -> viewModel.exportHostsTxt()
                            else -> viewModel.exportJsonBackup()
                        }
                        runCatching {
                            contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                        }.onSuccess {
                            withContext(Dispatchers.Main) { viewModel.showToast("Export saved") }
                        }.onFailure {
                            withContext(Dispatchers.Main) { viewModel.showToast("Export failed") }
                        }
                    }
                }
            }

            val importDocLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    scope.launch(Dispatchers.IO) {
                        val text = runCatching {
                            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                        }.getOrDefault("")
                        withContext(Dispatchers.Main) { viewModel.importFromText(text) }
                    }
                }
            }

            val saveApkLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            val out = contentResolver.openOutputStream(uri)
                                ?: return@withContext Result.failure<Long>(IllegalStateException("Could not open destination"))
                            out.use { stream -> ApkExportHelper.copyApkToStream(context, stream) }
                        }
                        result
                            .onSuccess { viewModel.showToast("APK saved to storage") }
                            .onFailure { viewModel.showToast("Failed to save APK") }
                    }
                }
            }

            LaunchedEffect(statusBanner) {
                statusBanner?.let {
                    snackbarHostState.showSnackbar(it)
                    viewModel.clearToast()
                }
            }

            val activeTab = snapshot.activeTab

            I2pBrowserTheme(
                accent = snapshot.settings.accent,
                isPrivateMode = activeTab.isPrivate,
            ) {
                BackHandler(enabled = screen != AppScreen.BROWSER || activeTab.canGoBack || findState.isActive || readerDoc != null || viewerTarget != null || activeTab.url != I2pUrlPolicy.INTERNAL_HOME) {
                    viewModel.handleBack()
                }

                Scaffold(
                    containerColor = AmoledBlack,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding()) },
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize().background(AmoledBlack)) {
                        when {
                            showKillScreen -> KillSwitchWipedScreen(onResumeBrowser = { viewModel.resumeAfterKillSwitch() })

                            isLocked -> LockScreenOverlay(
                                title = "i2p Browser Locked",
                                subtitle = "Enter your PIN or use biometrics to unlock",
                                biometricEnabled = snapshot.settings.appLockBiometric,
                                onUnlockPin = { viewModel.unlockAppWithPin(it) },
                                onUnlockBiometricSuccess = { viewModel.unlockAppWithBiometric() },
                            )

                            pendingProfileUnlock != null -> {
                                val lockedProfile = pendingProfileUnlock
                                if (lockedProfile != null) {
                                    LockScreenOverlay(
                                        title = "Unlock '${lockedProfile.name}'",
                                        subtitle = "This profile has its own lock",
                                        biometricEnabled = lockedProfile.biometricAllowed,
                                        onUnlockPin = { pin ->
                                            if (viewModel.confirmProfileUnlock(pin)) null else "Wrong profile PIN"
                                        },
                                        onUnlockBiometricSuccess = { viewModel.confirmProfileBiometricUnlock() },
                                        onCancel = { viewModel.cancelProfileUnlock() },
                                    )
                                }
                            }

                            viewerTarget != null -> {
                                val viewer = viewerTarget
                                if (viewer != null) {
                                    InAppFileViewerOverlay(
                                        target = viewer,
                                        onClose = { viewModel.handleBack() },
                                    )
                                }
                            }

                            readerDoc != null -> {
                                val doc = readerDoc
                                if (doc != null) {
                                    ReaderModeOverlay(
                                        doc = doc,
                                        onClose = { viewModel.dismissReaderMode() },
                                    )
                                }
                            }

                            showQrScanner -> QrScannerOverlay(
                                onScanned = { viewModel.onQrScanned(it) },
                                onDismiss = { viewModel.closeQrScanner() },
                            )

                            else -> when (screen) {
                                AppScreen.BROWSER -> BrowserWorkspace(
                                    activeTab = activeTab,
                                    totalTabs = snapshot.tabs.size,
                                    routerProbe = routerProbe,
                                    settings = snapshot.settings,
                                    speedDial = snapshot.bookmarks.filter { it.isSpeedDial }.ifEmpty { snapshot.bookmarks.take(6) },
                                    sitePermission = snapshot.sitePermissions.firstOrNull { it.host == I2pUrlPolicy.extractHost(activeTab.url) },
                                    findState = findState,
                                    webCommands = viewModel.webCommands,
                                    onSubmitAddress = { viewModel.submitAddress(it) },
                                    onOpenShield = { showShieldSheet = true },
                                    onOpenConnectionHelper = { viewModel.openScreen(AppScreen.CONNECTION_HELPER) },
                                    onCheckRouter = { viewModel.checkRouterNow() },
                                    onOpenNewPrivateTab = { viewModel.newTab(isPrivate = true) },
                                    onOpenLibrary = { viewModel.openLibrary(LibrarySection.BOOKMARKS) },
                                    onOpenDownloads = { viewModel.openScreen(AppScreen.DOWNLOADS) },
                                    onOpenTabs = { viewModel.openScreen(AppScreen.TABS) },
                                    onOpenMenu = { showMenuSheet = true },
                                    onOpenQrScanner = { viewModel.openQrScanner() },
                                    onBack = { viewModel.goBack() },
                                    onForward = { viewModel.goForward() },
                                    onHome = { viewModel.goHome() },
                                    onReloadOrStop = { viewModel.reloadOrStop() },
                                    onBurn = { viewModel.burnActiveSession() },
                                    onFindQueryChange = { viewModel.updateFindQuery(it) },
                                    onFindStep = { viewModel.stepFind(it) },
                                    onCloseFind = { viewModel.closeFindInPage() },
                                    onPageStarted = { viewModel.onPageStarted(activeTab.id, it) },
                                    onPageProgress = { viewModel.onPageProgress(activeTab.id, it) },
                                    onPageFinished = { u, t, b, f -> viewModel.onPageFinished(activeTab.id, u, t, b, f) },
                                    onHistoryUpdate = { b, f -> viewModel.onNavigationHistoryUpdated(activeTab.id, b, f) },
                                    onSubresourceBlocked = { viewModel.onSubresourceBlocked(activeTab.id) },
                                    onNavigationBlocked = { u, r -> viewModel.onNavigationBlocked(activeTab.id, u, r) },
                                    onRouterOffline = { viewModel.onRouterOfflineLoadError(activeTab.id) },
                                    onJumpLinkDetected = { viewModel.submitAddress(it, activeTab.id) },
                                    onDownloadRequested = { u, cd, mime ->
                                        val suggested = parseContentDispositionFilename(cd)
                                        viewModel.enqueueDownload(u, suggested, mime)
                                    },
                                    onReaderExtracted = { title, text -> viewModel.onReaderExtracted(activeTab.id, title, text) },
                                    onFindResult = { ord, total -> viewModel.onFindResult(ord, total) },
                                )

                                AppScreen.TABS -> TabsScreen(
                                    tabs = snapshot.tabs,
                                    activeTabId = snapshot.activeTabId,
                                    groups = snapshot.tabGroups,
                                    closedTabs = snapshot.closedTabs,
                                    onBack = { viewModel.openScreen(AppScreen.BROWSER) },
                                    onSelectTab = { viewModel.selectTab(it) },
                                    onCloseTab = { viewModel.closeTab(it) },
                                    onNewTab = { priv -> viewModel.newTab(isPrivate = priv) },
                                    onTogglePin = { viewModel.togglePinTab(it) },
                                    onAssignGroup = { t, g -> viewModel.assignTabToGroup(t, g) },
                                    onCreateGroup = { n, c -> viewModel.createTabGroup(n, c) },
                                    onToggleGroupCollapsed = { viewModel.toggleGroupCollapsed(it) },
                                    onDeleteGroup = { viewModel.deleteTabGroup(it) },
                                    onReopenClosed = { viewModel.reopenClosedTab(it) },
                                    onWipePrivateTabs = { viewModel.closeAllPrivateTabs() },
                                )

                                AppScreen.LIBRARY -> LibraryScreen(
                                    initialSection = librarySection,
                                    bookmarks = snapshot.bookmarks,
                                    folders = snapshot.folders,
                                    readingList = snapshot.readingList,
                                    offlinePages = snapshot.offlinePages,
                                    history = snapshot.history,
                                    historyEnabled = snapshot.activeProfile?.isHistoryEnabled ?: false,
                                    addressbook = snapshot.addressbook,
                                    onBack = { viewModel.openScreen(AppScreen.BROWSER) },
                                    onOpenUrl = { viewModel.submitAddress(it) },
                                    onAddBookmark = { t, u, f, s -> viewModel.addBookmark(t, u, f, s) },
                                    onDeleteBookmark = { viewModel.deleteBookmark(it) },
                                    onToggleSpeedDial = { viewModel.toggleBookmarkSpeedDial(it) },
                                    onCreateFolder = { viewModel.createBookmarkFolder(it) },
                                    onToggleReadingRead = { viewModel.toggleReadingItemRead(it) },
                                    onDeleteReadingItem = { viewModel.deleteReadingItem(it) },
                                    onOpenOffline = { viewModel.openOfflinePage(it) },
                                    onDeleteOffline = { viewModel.deleteOfflinePage(it) },
                                    onToggleHistoryEnabled = { viewModel.toggleHistoryEnabled(it) },
                                    onClearHistory = { viewModel.clearHistory(it) },
                                    onDeleteHistoryItem = { viewModel.deleteHistoryItem(it) },
                                    onAddAddressbook = { h, d, n -> viewModel.addAddressbookEntry(h, d, n) },
                                    onDeleteAddressbook = { viewModel.deleteAddressbookEntry(it) },
                                    onShareQr = { viewModel.showQrFor(it) },
                                    onExportJson = {
                                        pendingExportKind = "JSON"
                                        exportDocLauncher.launch("i2p-browser-backup.json")
                                    },
                                    onImportFile = { importDocLauncher.launch(arrayOf("*/*")) },
                                )

                                AppScreen.DOWNLOADS -> DownloadsScreen(
                                    downloads = snapshot.downloads,
                                    onBack = { viewModel.openScreen(AppScreen.BROWSER) },
                                    onPause = { viewModel.pauseDownload(it) },
                                    onCancel = { viewModel.cancelDownload(it) },
                                    onRetry = { viewModel.retryDownload(it) },
                                    onDelete = { viewModel.deleteDownload(it) },
                                    onOpen = { viewModel.openDownloadViewer(it) },
                                )

                                AppScreen.CONNECTION_HELPER -> ConnectionHelperScreen(
                                    settings = snapshot.settings,
                                    probe = routerProbe,
                                    proxyState = proxyState,
                                    onBack = { viewModel.openScreen(AppScreen.BROWSER) },
                                    onCheckNow = { viewModel.checkRouterNow() },
                                    onSaveConfig = { h, http, socks, c1, c2, allow ->
                                        viewModel.setRouterConfig(h, http, socks, c1, c2, allow)
                                    },
                                )

                                AppScreen.SETTINGS -> SettingsScreen(
                                    settings = snapshot.settings,
                                    profiles = snapshot.profiles,
                                    activeProfileId = snapshot.settings.activeProfileId,
                                    versionName = BuildConfig.VERSION_NAME,
                                    onBack = { viewModel.openScreen(AppScreen.BROWSER) },
                                    onAccentChange = { viewModel.setAccent(it) },
                                    onOrientationChange = { viewModel.setOrientationMode(it) },
                                    onPowerModeChange = { viewModel.setPowerMode(it) },
                                    onSecurityPresetChange = { viewModel.setSecurityPreset(it) },
                                    onForceDarkChange = { viewModel.setForceDarkDefault(it) },
                                    onGlobalZoomChange = { viewModel.setGlobalZoom(it) },
                                    onAutoHideToolbarChange = { viewModel.setAutoHideToolbar(it) },
                                    onSearchEngineChange = { viewModel.setSearchEngine(it) },
                                    onCustomHomeChange = { viewModel.setCustomHomeUrl(it) },
                                    onOpenConnectionHelper = { viewModel.openScreen(AppScreen.CONNECTION_HELPER) },
                                    onOpenGuide = { viewModel.openScreen(AppScreen.GUIDE) },
                                    onBlockScreenshotsChange = { viewModel.setBlockScreenshots(it) },
                                    onConfigureAppLock = { e, p, b -> viewModel.configureAppLock(e, p, b) },
                                    onAutoRelockChange = { viewModel.setAutoRelock(it) },
                                    onSwitchProfile = { viewModel.switchProfile(it) },
                                    onCreateProfile = { n, c -> viewModel.createProfile(n, c) },
                                    onSetProfileLock = { p, e, pin, b -> viewModel.setProfileLock(p, e, pin, b) },
                                    onDeleteProfile = { viewModel.deleteProfile(it) },
                                    onKillSwitchClearSavedChange = { viewModel.setKillSwitchClearSaved(it) },
                                    onKillSwitchNotificationChange = { viewModel.setKillSwitchNotification(it) },
                                    onTriggerKillSwitch = { viewModel.executeKillSwitch() },
                                    onExportJson = {
                                        pendingExportKind = "JSON"
                                        exportDocLauncher.launch("i2p-browser-backup.json")
                                    },
                                    onExportHtml = {
                                        pendingExportKind = "HTML"
                                        exportDocLauncher.launch("i2p-bookmarks.html")
                                    },
                                    onExportHosts = {
                                        pendingExportKind = "HOSTS"
                                        exportDocLauncher.launch("hosts.txt")
                                    },
                                    onImportFile = { importDocLauncher.launch(arrayOf("*/*")) },
                                    onShareApk = {
                                        scope.launch {
                                            ApkExportHelper.prepareApkShareIntent(context, BuildConfig.VERSION_NAME)
                                                .onSuccess { shareIntent ->
                                                    startActivity(Intent.createChooser(shareIntent, "Share i2p Browser APK"))
                                                }
                                                .onFailure { viewModel.showToast("Could not share APK") }
                                        }
                                    },
                                    onSaveApk = {
                                        saveApkLauncher.launch("i2p-browser-v${BuildConfig.VERSION_NAME}.apk")
                                    },
                                )

                                AppScreen.GUIDE -> GuideScreen(onBack = { viewModel.openScreen(AppScreen.SETTINGS) })
                            }
                        }

                        if (showMenuSheet) {
                            BrowserMenuSheet(
                                tab = activeTab,
                                isBookmarked = snapshot.bookmarks.any { it.url == activeTab.url },
                                orientationMode = snapshot.settings.orientationMode,
                                onDismiss = { showMenuSheet = false },
                                onNewTab = { viewModel.newTab(isPrivate = false) },
                                onNewPrivateTab = { viewModel.newTab(isPrivate = true) },
                                onToggleBookmark = { viewModel.toggleBookmarkForActiveTab() },
                                onAddReadingList = { viewModel.saveActiveTabToReadingList() },
                                onSaveOffline = { viewModel.requestReaderMode(saveOffline = true) },
                                onReaderMode = { viewModel.requestReaderMode(saveOffline = false) },
                                onFindInPage = { viewModel.openFindInPage() },
                                onToggleDesktop = { viewModel.toggleDesktopSite() },
                                onToggleForceDark = { viewModel.toggleForceDark() },
                                onZoomChange = { viewModel.setTabZoom(it) },
                                onToggleOrientation = { viewModel.toggleOrientationQuick() },
                                onShareQr = { viewModel.showQrFor(activeTab.url.ifBlank { I2pUrlPolicy.INTERNAL_HOME }) },
                                onScanQr = { viewModel.openQrScanner() },
                                onOpenLibrary = { viewModel.openLibrary(LibrarySection.BOOKMARKS) },
                                onOpenDownloads = { viewModel.openScreen(AppScreen.DOWNLOADS) },
                                onOpenSettings = { viewModel.openScreen(AppScreen.SETTINGS) },
                                onOpenGuide = { viewModel.openScreen(AppScreen.GUIDE) },
                                onBurnSession = { viewModel.burnActiveSession() },
                                onKillSwitch = { viewModel.executeKillSwitch() },
                            )
                        }

                        if (showShieldSheet) {
                            val currentHost = I2pUrlPolicy.extractHost(activeTab.url)
                            SiteShieldSheet(
                                tab = activeTab,
                                globalPreset = snapshot.settings.securityPreset,
                                existingPermission = snapshot.sitePermissions.firstOrNull { it.host == currentHost },
                                onDismiss = { showShieldSheet = false },
                                onSavePermission = { viewModel.saveSitePermission(it) },
                                onResetPermission = { viewModel.resetSitePermission(it) },
                                onGlobalPresetChange = { viewModel.setSecurityPreset(it) },
                                onBurnSession = { viewModel.burnActiveSession() },
                            )
                        }

                        pendingJumpLink?.let { info ->
                            JumpLinkConfirmDialog(
                                info = info,
                                onConfirm = { viewModel.confirmJumpLink(info) },
                                onDismiss = { viewModel.dismissJumpLink() },
                            )
                        }

                        qrShare?.let { text ->
                            QrShareDialog(content = text, onDismiss = { viewModel.dismissQrShare() })
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        when (intent?.action) {
            QuickPrivateTabTileService.ACTION_OPEN_PRIVATE_TAB -> viewModel.newTab(isPrivate = true)
            "com.aistudio.i2pbrowser.ACTION_KILL_SWITCH" -> viewModel.executeKillSwitch()
            Intent.ACTION_VIEW -> intent.dataString?.let { viewModel.openExternalI2pIntent(it) }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}

@Composable
private fun BrowserWorkspace(
    activeTab: com.example.ui.BrowserTabState,
    totalTabs: Int,
    routerProbe: com.example.core.RouterProbeResult,
    settings: com.example.data.BrowserSettings,
    speedDial: List<com.example.data.BookmarkEntity>,
    sitePermission: com.example.data.SitePermission?,
    findState: com.example.ui.FindState,
    webCommands: kotlinx.coroutines.flow.SharedFlow<com.example.ui.WebCommand>,
    onSubmitAddress: (String) -> Unit,
    onOpenShield: () -> Unit,
    onOpenConnectionHelper: () -> Unit,
    onCheckRouter: () -> Unit,
    onOpenNewPrivateTab: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onReloadOrStop: () -> Unit,
    onBurn: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindStep: (Boolean) -> Unit,
    onCloseFind: () -> Unit,
    onPageStarted: (String) -> Unit,
    onPageProgress: (Int) -> Unit,
    onPageFinished: (url: String, title: String, canBack: Boolean, canForward: Boolean) -> Unit,
    onHistoryUpdate: (Boolean, Boolean) -> Unit,
    onSubresourceBlocked: () -> Unit,
    onNavigationBlocked: (String, String) -> Unit,
    onRouterOffline: () -> Unit,
    onJumpLinkDetected: (String) -> Unit,
    onDownloadRequested: (String, String?, String?) -> Unit,
    onReaderExtracted: (String, String) -> Unit,
    onFindResult: (Int, Int) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val focusManager = LocalFocusManager.current
    var addressText by remember(activeTab.id, activeTab.url) {
        mutableStateOf(if (activeTab.url.startsWith("i2p://")) "" else activeTab.url)
    }

    val routerDotColor = when (routerProbe.status) {
        RouterStatus.CONNECTED -> CyberSuccess
        RouterStatus.CHECKING -> CyberWarning
        RouterStatus.DISCONNECTED, RouterStatus.KILLED -> CyberDanger
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .statusBarsPadding(),
    ) {
        // Slim non-intrusive top omnibox bar
        Surface(
            color = CyberSurface1,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onOpenConnectionHelper, modifier = Modifier.testTag("omnibox_router_dot")) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(routerDotColor)
                            .border(1.dp, AmoledBlack, CircleShape),
                    )
                }

                // Compact omnibox pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberSurface2)
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (activeTab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                        contentDescription = "Site privacy shield",
                        tint = accent,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onOpenShield)
                            .testTag("omnibox_shield_icon"),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (addressText.isEmpty()) {
                            Text(
                                text = if (activeTab.isPrivate) "Private .i2p or search…" else "Search or enter .i2p…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = addressText,
                            onValueChange = { addressText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = CyberTextPrimary),
                            cursorBrush = SolidColor(accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    focusManager.clearFocus()
                                    if (addressText.isNotBlank()) onSubmitAddress(addressText)
                                },
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("omnibox_address_input"),
                        )
                    }
                    IconButton(onClick = onReloadOrStop, modifier = Modifier.testTag("omnibox_reload_button")) {
                        Icon(
                            imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                            contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                            tint = CyberTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                IconButton(onClick = onBurn, modifier = Modifier.testTag("omnibox_burn_button")) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Burn active session",
                        tint = CyberDanger,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        if (activeTab.isLoading && activeTab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { activeTab.progress / 100f },
                color = accent,
                trackColor = AmoledBlack,
                modifier = Modifier.fillMaxWidth().height(2.dp),
            )
        }

        // Find in Page bar
        AnimatedVisibility(visible = findState.isActive) {
            Surface(color = CyberSurface1, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = findState.query,
                        onValueChange = onFindQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = CyberTextPrimary),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.weight(1f).background(CyberSurface2, RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("${findState.activeIndex}/${findState.totalMatches}", style = MaterialTheme.typography.labelSmall, color = accent)
                    IconButton(onClick = { onFindStep(false) }) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match", tint = CyberTextPrimary) }
                    IconButton(onClick = { onFindStep(true) }) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match", tint = CyberTextPrimary) }
                    IconButton(onClick = onCloseFind) { Icon(Icons.Rounded.Close, contentDescription = "Close find", tint = CyberTextSecondary) }
                }
            }
        }

        // Active Viewport (Start Page / Blocked / Offline / Hardened WebView)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab.url) {
                I2pUrlPolicy.INTERNAL_HOME -> StartPageView(
                    isPrivate = activeTab.isPrivate,
                    routerProbe = routerProbe,
                    securityPreset = settings.securityPreset,
                    speedDial = speedDial,
                    onNavigate = onSubmitAddress,
                    onOpenConnectionHelper = onOpenConnectionHelper,
                    onOpenNewPrivateTab = onOpenNewPrivateTab,
                    onOpenLibrary = onOpenLibrary,
                    onOpenDownloads = onOpenDownloads,
                    onOpenQrScanner = onOpenQrScanner,
                    onCheckRouter = onCheckRouter,
                )
                I2pUrlPolicy.INTERNAL_BLOCKED -> BlockedClearnetView(
                    blockedUrl = activeTab.lastBlockedUrl,
                    reason = activeTab.lastBlockedReason,
                    onGoHome = onHome,
                    onOpenConnectionHelper = onOpenConnectionHelper,
                )
                I2pUrlPolicy.INTERNAL_OFFLINE -> RouterOfflineView(
                    routerProbe = routerProbe,
                    onCheckAgain = onCheckRouter,
                    onOpenConnectionHelper = onOpenConnectionHelper,
                )
                else -> HardenedWebViewHost(
                    tab = activeTab,
                    routerConfig = settings.routerConfig(),
                    globalPreset = settings.securityPreset,
                    sitePermission = sitePermission,
                    webCommands = webCommands,
                    modifier = Modifier.fillMaxSize(),
                    onPageStarted = onPageStarted,
                    onPageProgress = onPageProgress,
                    onPageFinished = onPageFinished,
                    onHistoryUpdate = onHistoryUpdate,
                    onSubresourceBlocked = onSubresourceBlocked,
                    onNavigationBlocked = onNavigationBlocked,
                    onRouterOffline = onRouterOffline,
                    onJumpLinkDetected = onJumpLinkDetected,
                    onDownloadRequested = onDownloadRequested,
                    onReaderExtracted = onReaderExtracted,
                    onFindResult = onFindResult,
                )
            }
        }

        // Slim bottom browser control bar with proper navigationBars inset
        Surface(
            color = CyberSurface1,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                IconButton(onClick = onBack, enabled = activeTab.canGoBack, modifier = Modifier.testTag("nav_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = if (activeTab.canGoBack) CyberTextPrimary else CyberTextSecondary.copy(alpha = 0.4f),
                    )
                }
                IconButton(onClick = onForward, enabled = activeTab.canGoForward, modifier = Modifier.testTag("nav_forward_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Navigate forward",
                        tint = if (activeTab.canGoForward) CyberTextPrimary else CyberTextSecondary.copy(alpha = 0.4f),
                    )
                }
                IconButton(onClick = onHome, modifier = Modifier.testTag("nav_home_button")) {
                    Icon(Icons.Rounded.Home, contentDescription = "Start page", tint = CyberTextPrimary)
                }
                IconButton(onClick = onOpenTabs, modifier = Modifier.testTag("nav_tabs_button")) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(1.5.dp, accent, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (totalTabs > 99) "∞" else totalTabs.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("nav_menu_button")) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Open menu", tint = CyberTextPrimary)
                }
            }
        }
    }
}

private fun parseContentDispositionFilename(contentDisposition: String?): String? {
    if (contentDisposition.isNullOrBlank()) return null
    val utf8Match = Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE)
        .find(contentDisposition)?.groupValues?.getOrNull(1)
    if (!utf8Match.isNullOrBlank()) {
        return runCatching { java.net.URLDecoder.decode(utf8Match.trim(), "UTF-8") }.getOrNull()
    }
    val plainMatch = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE)
        .find(contentDisposition)?.groupValues?.getOrNull(1)
    return plainMatch?.trim()?.substringAfterLast('/')?.substringAfterLast('\\')?.takeIf { it.isNotBlank() }
}

