package com.example.ui

import android.app.Application
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.I2pBrowserApp
import com.example.core.DataPortability
import com.example.core.I2pUrlPolicy
import com.example.core.JumpLinkInfo
import com.example.core.PinHashRecord
import com.example.core.PowerMode
import com.example.core.RouterConfig
import com.example.core.RouterConnector
import com.example.core.RouterProbeResult
import com.example.core.RouterStatus
import com.example.core.SecureVault
import com.example.core.UrlDecisionKind
import com.example.data.AccentColorOption
import com.example.data.AddressbookEntry
import com.example.data.AutoRelockTimeout
import com.example.data.BookmarkEntity
import com.example.data.BookmarkFolder
import com.example.data.BrowserProfile
import com.example.data.BrowserSettings
import com.example.data.ClosedTabEntry
import com.example.data.DownloadEntry
import com.example.data.HistoryEntry
import com.example.data.OfflinePage
import com.example.data.OrientationMode
import com.example.data.ReadingListItem
import com.example.data.SecurityPreset
import com.example.data.SitePermission
import com.example.data.TabGroupRecord
import com.example.data.TabRecord
import com.example.engine.DownloadManagerEngine
import com.example.engine.HardeningScripts
import com.example.engine.ProxyApplyState
import com.example.engine.WebProxyEnforcer
import com.example.service.KillSwitchController
import com.example.service.KillSwitchService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class BrowserTabState(
    val id: String = UUID.randomUUID().toString(),
    val url: String = I2pUrlPolicy.INTERNAL_HOME,
    val title: String = "New Tab",
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val groupId: Long? = null,
    val isDesktopMode: Boolean = false,
    val isReaderMode: Boolean = false,
    val isForceDark: Boolean = true,
    val zoomPercent: Int = 100,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val lastBlockedReason: String? = null,
    val lastBlockedUrl: String? = null,
    val readerTitle: String = "",
    val readerText: String = "",
)

enum class AppScreen {
    BROWSER,
    TABS,
    LIBRARY,
    DOWNLOADS,
    SETTINGS,
    GUIDE,
    CONNECTION_HELPER,
}

enum class LibrarySection {
    BOOKMARKS,
    READING_LIST,
    OFFLINE_PAGES,
    HISTORY,
    ADDRESSBOOK,
}

data class ReaderDocument(
    val title: String,
    val url: String,
    val body: String,
)

data class ViewerTarget(
    val title: String,
    val localPath: String,
    val mimeType: String,
)

sealed interface WebCommand {
    data class Load(val tabId: String, val url: String) : WebCommand
    data class Back(val tabId: String) : WebCommand
    data class Forward(val tabId: String) : WebCommand
    data class Reload(val tabId: String) : WebCommand
    data class Stop(val tabId: String) : WebCommand
    data class Find(val tabId: String, val query: String) : WebCommand
    data class FindStep(val tabId: String, val forward: Boolean) : WebCommand
    data class ClearFind(val tabId: String) : WebCommand
    data class ExtractReader(val tabId: String, val saveOffline: Boolean) : WebCommand
    data class ApplyForceDark(val tabId: String, val enabled: Boolean) : WebCommand
    data object WipeAllWebViews : WebCommand
}

data class FindState(
    val isActive: Boolean = false,
    val query: String = "",
    val activeIndex: Int = 0,
    val totalMatches: Int = 0,
)

data class BrowserUiSnapshot(
    val settings: BrowserSettings = BrowserSettings(),
    val profiles: List<BrowserProfile> = emptyList(),
    val activeProfile: BrowserProfile? = null,
    val tabs: List<BrowserTabState> = emptyList(),
    val activeTabId: String = "",
    val tabGroups: List<TabGroupRecord> = emptyList(),
    val closedTabs: List<ClosedTabEntry> = emptyList(),
    val folders: List<BookmarkFolder> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val readingList: List<ReadingListItem> = emptyList(),
    val offlinePages: List<OfflinePage> = emptyList(),
    val addressbook: List<AddressbookEntry> = emptyList(),
    val sitePermissions: List<SitePermission> = emptyList(),
    val downloads: List<DownloadEntry> = emptyList(),
) {
    val activeTab: BrowserTabState
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull() ?: BrowserTabState()

    val privateTabCount: Int get() = tabs.count { it.isPrivate }
    val normalTabCount: Int get() = tabs.count { !it.isPrivate }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as I2pBrowserApp
    private val repository = app.repository
    private val preferences = app.preferences
    private val downloadEngine = DownloadManagerEngine(application, repository, viewModelScope)

    private val _screen = MutableStateFlow(AppScreen.BROWSER)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _librarySection = MutableStateFlow(LibrarySection.BOOKMARKS)
    val librarySection: StateFlow<LibrarySection> = _librarySection.asStateFlow()

    private val _tabs = MutableStateFlow<List<BrowserTabState>>(emptyList())
    private val _activeTabId = MutableStateFlow("")
    private val _routerProbe = MutableStateFlow(
        RouterProbeResult(
            status = RouterStatus.CHECKING,
            httpProxyReachable = false,
            socksProxyReachable = false,
            javaConsoleReachable = false,
            i2pdConsoleReachable = false,
            detectedRouterLabel = "Checking local I2P router...",
            latencyMs = 0L,
        ),
    )
    val routerProbe: StateFlow<RouterProbeResult> = _routerProbe.asStateFlow()

    private val _proxyState = MutableStateFlow(
        ProxyApplyState(isSupported = true, isApplied = false, appliedProxy = "", message = "Initializing proxy lock..."),
    )
    val proxyState: StateFlow<ProxyApplyState> = _proxyState.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _pendingProfileUnlock = MutableStateFlow<BrowserProfile?>(null)
    val pendingProfileUnlock: StateFlow<BrowserProfile?> = _pendingProfileUnlock.asStateFlow()

    private val _pendingJumpLink = MutableStateFlow<JumpLinkInfo?>(null)
    val pendingJumpLink: StateFlow<JumpLinkInfo?> = _pendingJumpLink.asStateFlow()

    private val _findState = MutableStateFlow(FindState())
    val findState: StateFlow<FindState> = _findState.asStateFlow()

    private val _readerDocument = MutableStateFlow<ReaderDocument?>(null)
    val readerDocument: StateFlow<ReaderDocument?> = _readerDocument.asStateFlow()

    private val _viewerTarget = MutableStateFlow<ViewerTarget?>(null)
    val viewerTarget: StateFlow<ViewerTarget?> = _viewerTarget.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _showKillScreen = MutableStateFlow(false)
    val showKillScreen: StateFlow<Boolean> = _showKillScreen.asStateFlow()

    private val _qrShareContent = MutableStateFlow<String?>(null)
    val qrShareContent: StateFlow<String?> = _qrShareContent.asStateFlow()

    private val _showQrScanner = MutableStateFlow(false)
    val showQrScanner: StateFlow<Boolean> = _showQrScanner.asStateFlow()

    private val _webCommands = MutableSharedFlow<WebCommand>(extraBufferCapacity = 32)
    val webCommands: SharedFlow<WebCommand> = _webCommands.asSharedFlow()

    private val settingsFlow = preferences.settings.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        BrowserSettings(),
    )

    private val profileCollectionsFlow = settingsFlow.flatMapLatest { s ->
        combine(
            repository.observeTabGroups(s.activeProfileId),
            repository.observeClosedTabs(s.activeProfileId),
            repository.observeBookmarkFolders(s.activeProfileId),
            repository.observeBookmarks(s.activeProfileId),
            repository.observeHistory(s.activeProfileId),
        ) { groups, closed, folders, bookmarks, history ->
            ProfilePartA(groups, closed, folders, bookmarks, history)
        }
    }

    private val profileExtraFlow = settingsFlow.flatMapLatest { s ->
        combine(
            repository.observeReadingList(s.activeProfileId),
            repository.observeOfflinePages(s.activeProfileId),
            repository.observeDownloads(s.activeProfileId),
        ) { reading, offline, downloads ->
            Triple(reading, offline, downloads)
        }
    }

    private val globalCollectionsFlow = combine(
        repository.profiles,
        repository.addressbook,
        repository.sitePermissions,
    ) { profiles, addressbook, perms ->
        Triple(profiles, addressbook, perms)
    }

    private data class ProfilePartA(
        val groups: List<TabGroupRecord>,
        val closed: List<ClosedTabEntry>,
        val folders: List<BookmarkFolder>,
        val bookmarks: List<BookmarkEntity>,
        val history: List<HistoryEntry>,
    )

    val uiState: StateFlow<BrowserUiSnapshot> = combine(
        combine(settingsFlow, _tabs, _activeTabId) { s, t, id -> Triple(s, t, id) },
        profileCollectionsFlow,
        profileExtraFlow,
        globalCollectionsFlow,
    ) { (settings, tabs, activeId), partA, (reading, offline, downloads), (profiles, addressbook, perms) ->
        BrowserUiSnapshot(
            settings = settings,
            profiles = profiles,
            activeProfile = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull(),
            tabs = tabs,
            activeTabId = activeId,
            tabGroups = partA.groups,
            closedTabs = partA.closed,
            folders = partA.folders,
            bookmarks = partA.bookmarks,
            history = partA.history,
            readingList = reading,
            offlinePages = offline,
            addressbook = addressbook,
            sitePermissions = perms,
            downloads = downloads,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BrowserUiSnapshot(),
    )

    private var lastBackgroundedAtMs: Long = 0L
    private var probeJob: Job? = null
    private var pendingSaveOffline = false

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            val s = preferences.settings.first()
            if (s.appLockEnabled && s.appLockPinSerialized.isNotBlank()) {
                _isLocked.value = true
            }
            loadTabsForProfile(s.activeProfileId, s)
            applyProxy(s.routerConfig())
            startRouterProbeLoop()
        }

        KillSwitchController.registerHandler {
            executeKillSwitch(fromExternalTrigger = true)
        }
    }

    private suspend fun loadTabsForProfile(profileId: Long, settings: BrowserSettings) {
        val persisted = repository.observeTabs(profileId).first()
        val loaded = if (persisted.isEmpty()) {
            listOf(
                BrowserTabState(
                    url = settings.customHomeUrl,
                    title = "Start Page",
                    isForceDark = settings.forceDarkDefault,
                    zoomPercent = settings.globalZoomPercent,
                ),
            )
        } else {
            persisted.map {
                BrowserTabState(
                    id = it.id,
                    url = it.url,
                    title = it.title,
                    isPinned = it.isPinned,
                    groupId = it.groupId,
                    isDesktopMode = it.isDesktopMode,
                    isReaderMode = it.isReaderMode,
                    isForceDark = it.isForceDark,
                    zoomPercent = it.zoomPercent,
                )
            }
        }
        _tabs.value = loaded
        _activeTabId.value = loaded.first().id
    }

    private fun startRouterProbeLoop() {
        probeJob?.cancel()
        probeJob = viewModelScope.launch {
            while (isActive) {
                if (!_showKillScreen.value) {
                    val s = settingsFlow.value
                    val res = RouterConnector.probeRouter(s.routerConfig())
                    _routerProbe.value = res
                    delay(s.powerMode.probeIntervalMs)
                } else {
                    delay(5_000L)
                }
            }
        }
    }

    fun checkRouterNow(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _routerProbe.value = _routerProbe.value.copy(status = RouterStatus.CHECKING, detectedRouterLabel = "Checking local I2P router...")
            }
            val s = settingsFlow.value
            applyProxy(s.routerConfig())
            val res = RouterConnector.probeRouter(s.routerConfig())
            _routerProbe.value = res
            if (!silent) showToast(res.detectedRouterLabel)
        }
    }

    private fun applyProxy(config: RouterConfig) {
        WebProxyEnforcer.applyI2pProxy(config) { state ->
            _proxyState.value = state
        }
    }

    fun onAppPaused() {
        lastBackgroundedAtMs = System.currentTimeMillis()
    }

    fun onAppResumed() {
        val s = settingsFlow.value
        if (s.appLockEnabled && s.appLockPinSerialized.isNotBlank() && lastBackgroundedAtMs > 0L) {
            val elapsed = System.currentTimeMillis() - lastBackgroundedAtMs
            if (elapsed >= s.autoRelockTimeout.timeoutMs) {
                _isLocked.value = true
            }
        }
        checkRouterNow(silent = true)
    }

    // Navigation between app screens (consistent step-by-step Back)
    fun openScreen(target: AppScreen) {
        if (target == AppScreen.BROWSER) {
            _viewerTarget.value = null
        }
        _screen.value = target
    }

    fun openLibrary(section: LibrarySection = LibrarySection.BOOKMARKS) {
        _librarySection.value = section
        _screen.value = AppScreen.LIBRARY
    }

    fun handleBack(): Boolean {
        if (_showQrScanner.value) {
            _showQrScanner.value = false
            return true
        }
        if (_qrShareContent.value != null) {
            _qrShareContent.value = null
            return true
        }
        if (_viewerTarget.value != null) {
            _viewerTarget.value = null
            return true
        }
        if (_readerDocument.value != null) {
            _readerDocument.value = null
            return true
        }
        if (_findState.value.isActive) {
            closeFindInPage()
            return true
        }
        if (_pendingJumpLink.value != null) {
            _pendingJumpLink.value = null
            return true
        }
        if (_screen.value != AppScreen.BROWSER) {
            _screen.value = if (_screen.value == AppScreen.GUIDE) AppScreen.SETTINGS else AppScreen.BROWSER
            return true
        }
        val active = uiState.value.activeTab
        if (active.canGoBack) {
            _webCommands.tryEmit(WebCommand.Back(active.id))
            return true
        }
        if (active.url != I2pUrlPolicy.INTERNAL_HOME) {
            updateActiveTab { it.copy(url = I2pUrlPolicy.INTERNAL_HOME, title = "Start Page", lastBlockedReason = null, lastBlockedUrl = null) }
            return true
        }
        return false
    }

    // Omnibox & Strict .i2p Navigation
    fun submitAddress(rawInput: String, targetTabId: String = uiState.value.activeTab.id) {
        val s = settingsFlow.value
        val decision = I2pUrlPolicy.resolveOmniboxInput(rawInput, s.searchEngineTemplate, s.routerConfig().consolePolicy())

        if (!decision.isAllowed) {
            updateTab(targetTabId) {
                it.copy(
                    url = I2pUrlPolicy.INTERNAL_BLOCKED,
                    title = "Blocked for Safety",
                    isLoading = false,
                    lastBlockedReason = decision.reason,
                    lastBlockedUrl = rawInput.trim(),
                )
            }
            _screen.value = AppScreen.BROWSER
            return
        }

        // Intercept I2P addresshelper jump links for explicit user confirmation
        if (decision.jumpLinkParam != null) {
            val info = I2pUrlPolicy.parseJumpLink(decision.normalizedUrl)
            if (info != null) {
                _pendingJumpLink.value = info
                return
            }
        }

        if (_routerProbe.value.status == RouterStatus.KILLED) {
            _showKillScreen.value = true
            return
        }

        _screen.value = AppScreen.BROWSER
        _readerDocument.value = null
        updateTab(targetTabId) {
            it.copy(
                url = decision.normalizedUrl,
                title = decision.host.ifBlank { "Start Page" },
                isLoading = decision.kind != UrlDecisionKind.INTERNAL_PAGE,
                progress = if (decision.kind == UrlDecisionKind.INTERNAL_PAGE) 0 else 10,
                lastBlockedReason = null,
                lastBlockedUrl = null,
            )
        }
        if (decision.kind != UrlDecisionKind.INTERNAL_PAGE) {
            _webCommands.tryEmit(WebCommand.Load(targetTabId, decision.normalizedUrl))
        }
    }

    fun confirmJumpLink(info: JumpLinkInfo) {
        _pendingJumpLink.value = null
        viewModelScope.launch {
            repository.upsertAddressbook(
                AddressbookEntry(
                    hostname = info.hostname,
                    destination = info.base64Destination,
                    note = "Added via jump link",
                ),
            )
            showToast("Saved ${info.hostname} to Addressbook")
            submitAddress(info.cleanUrl)
        }
    }

    fun dismissJumpLink() {
        _pendingJumpLink.value = null
    }

    fun openExternalI2pIntent(url: String) {
        val decision = I2pUrlPolicy.evaluate(url, settingsFlow.value.routerConfig().consolePolicy())
        if (decision.isAllowed) {
            newTab(initialUrl = decision.normalizedUrl, isPrivate = false)
        } else {
            showToast("Blocked non-.i2p external link")
        }
    }

    fun goBack() = _webCommands.tryEmit(WebCommand.Back(uiState.value.activeTab.id))
    fun goForward() = _webCommands.tryEmit(WebCommand.Forward(uiState.value.activeTab.id))
    fun reloadOrStop() {
        val tab = uiState.value.activeTab
        if (tab.isLoading) {
            _webCommands.tryEmit(WebCommand.Stop(tab.id))
            updateTab(tab.id) { it.copy(isLoading = false) }
        } else if (tab.url.startsWith("http")) {
            _webCommands.tryEmit(WebCommand.Reload(tab.id))
        } else {
            checkRouterNow()
        }
    }

    fun goHome() {
        val home = settingsFlow.value.customHomeUrl
        submitAddress(home)
    }

    // WebView callbacks
    fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(url = url, isLoading = true, progress = 12, lastBlockedReason = null, lastBlockedUrl = null)
        }
    }

    fun onPageProgress(tabId: String, progress: Int) {
        updateTab(tabId) {
            it.copy(progress = progress, isLoading = progress < 100)
        }
    }

    fun onPageFinished(tabId: String, url: String, title: String, canBack: Boolean, canForward: Boolean) {
        var persisted: BrowserTabState? = null
        updateTab(tabId) {
            it.copy(
                url = url,
                title = title.ifBlank { I2pUrlPolicy.extractHost(url).ifBlank { "I2P Page" } },
                isLoading = false,
                progress = 100,
                canGoBack = canBack,
                canGoForward = canForward,
            ).also { u -> persisted = u }
        }
        persisted?.let { persistTabIfNormal(it) }
        val tab = persisted
        val profile = uiState.value.activeProfile
        if (tab != null && !tab.isPrivate && profile?.isHistoryEnabled == true && url.startsWith("http")) {
            viewModelScope.launch {
                repository.recordHistory(profile.id, title.ifBlank { url }, url)
            }
        }
    }

    fun onNavigationHistoryUpdated(tabId: String, canBack: Boolean, canForward: Boolean) {
        updateTab(tabId) { it.copy(canGoBack = canBack, canGoForward = canForward) }
    }

    fun onSubresourceBlocked(tabId: String) {
        updateTab(tabId) { it.copy(blockedCount = it.blockedCount + 1) }
    }

    fun onNavigationBlocked(tabId: String, blockedUrl: String, reason: String) {
        updateTab(tabId) {
            it.copy(
                url = I2pUrlPolicy.INTERNAL_BLOCKED,
                title = "Blocked for Safety",
                isLoading = false,
                blockedCount = it.blockedCount + 1,
                lastBlockedUrl = blockedUrl,
                lastBlockedReason = reason,
            )
        }
    }

    fun onRouterOfflineLoadError(tabId: String) {
        updateTab(tabId) {
            it.copy(
                url = I2pUrlPolicy.INTERNAL_OFFLINE,
                title = "I2P Router Offline",
                isLoading = false,
            )
        }
        checkRouterNow()
    }

    // Tabs & Tab Groups
    fun newTab(initialUrl: String = settingsFlow.value.customHomeUrl, isPrivate: Boolean = false, groupId: Long? = null) {
        val s = settingsFlow.value
        val tab = BrowserTabState(
            url = initialUrl,
            title = if (initialUrl == I2pUrlPolicy.INTERNAL_HOME) {
                if (isPrivate) "Private Tab" else "Start Page"
            } else {
                I2pUrlPolicy.extractHost(initialUrl).ifBlank { "I2P Page" }
            },
            isPrivate = isPrivate,
            groupId = groupId,
            isForceDark = s.forceDarkDefault,
            zoomPercent = s.globalZoomPercent,
        )
        _tabs.value = _tabs.value + tab
        _activeTabId.value = tab.id
        persistTabIfNormal(tab)
        _screen.value = AppScreen.BROWSER
        if (initialUrl.startsWith("http")) {
            _webCommands.tryEmit(WebCommand.Load(tab.id, initialUrl))
        }
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
            _screen.value = AppScreen.BROWSER
            _readerDocument.value = null
            closeFindInPage()
        }
    }

    fun closeTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val remaining = _tabs.value.filterNot { it.id == tabId }
        if (!target.isPrivate) {
            viewModelScope.launch {
                repository.deleteTab(tabId)
                repository.recordClosedTab(settingsFlow.value.activeProfileId, target.url, target.title)
            }
        }
        if (remaining.isEmpty()) {
            val fresh = BrowserTabState(
                url = settingsFlow.value.customHomeUrl,
                title = "Start Page",
                isForceDark = settingsFlow.value.forceDarkDefault,
                zoomPercent = settingsFlow.value.globalZoomPercent,
            )
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
            persistTabIfNormal(fresh)
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
    }

    fun reopenClosedTab(entry: ClosedTabEntry) {
        viewModelScope.launch { repository.deleteClosedTab(entry.id) }
        newTab(initialUrl = entry.url, isPrivate = false)
    }

    fun togglePinTab(tabId: String) {
        var updated: BrowserTabState? = null
        updateTab(tabId) { it.copy(isPinned = !it.isPinned).also { u -> updated = u } }
        updated?.let { persistTabIfNormal(it) }
    }

    fun assignTabToGroup(tabId: String, groupId: Long?) {
        var updated: BrowserTabState? = null
        updateTab(tabId) { it.copy(groupId = groupId).also { u -> updated = u } }
        updated?.let { persistTabIfNormal(it) }
    }

    fun createTabGroup(name: String, colorKey: String) {
        viewModelScope.launch {
            repository.createTabGroup(settingsFlow.value.activeProfileId, name.trim().ifEmpty { "Group" }, colorKey)
        }
    }

    fun toggleGroupCollapsed(group: TabGroupRecord) {
        viewModelScope.launch { repository.updateTabGroup(group.copy(isCollapsed = !group.isCollapsed)) }
    }

    fun deleteTabGroup(id: Long) {
        _tabs.value = _tabs.value.map { if (it.groupId == id) it.copy(groupId = null) else it }
        viewModelScope.launch { repository.deleteTabGroup(id) }
    }

    fun closeAllPrivateTabs() {
        val normals = _tabs.value.filterNot { it.isPrivate }
        if (normals.isEmpty()) {
            val fresh = BrowserTabState(url = settingsFlow.value.customHomeUrl, title = "Start Page", isForceDark = settingsFlow.value.forceDarkDefault)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = normals
            if (normals.none { it.id == _activeTabId.value }) {
                _activeTabId.value = normals.last().id
            }
        }
        showToast("Private tabs wiped")
    }

    // Per-tab display tools
    fun toggleDesktopSite() {
        val tab = uiState.value.activeTab
        var updated: BrowserTabState? = null
        updateTab(tab.id) { it.copy(isDesktopMode = !it.isDesktopMode).also { u -> updated = u } }
        updated?.let { persistTabIfNormal(it) }
        if (tab.url.startsWith("http")) _webCommands.tryEmit(WebCommand.Reload(tab.id))
    }

    fun toggleForceDark() {
        val tab = uiState.value.activeTab
        val next = !tab.isForceDark
        var updated: BrowserTabState? = null
        updateTab(tab.id) { it.copy(isForceDark = next).also { u -> updated = u } }
        updated?.let { persistTabIfNormal(it) }
        _webCommands.tryEmit(WebCommand.ApplyForceDark(tab.id, next))
    }

    fun setTabZoom(zoomPercent: Int) {
        val clamped = zoomPercent.coerceIn(75, 200)
        val tab = uiState.value.activeTab
        var updated: BrowserTabState? = null
        updateTab(tab.id) { it.copy(zoomPercent = clamped).also { u -> updated = u } }
        updated?.let { persistTabIfNormal(it) }
    }

    fun requestReaderMode(saveOffline: Boolean = false) {
        val tab = uiState.value.activeTab
        if (!tab.url.startsWith("http")) {
            showToast("Open an .i2p page first")
            return
        }
        pendingSaveOffline = saveOffline
        _webCommands.tryEmit(WebCommand.ExtractReader(tab.id, saveOffline))
    }

    fun onReaderExtracted(tabId: String, title: String, text: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val cleanText = text.ifBlank { "No article text found on this page." }
        if (pendingSaveOffline) {
            pendingSaveOffline = false
            viewModelScope.launch(Dispatchers.IO) {
                val dir = File(app.filesDir, "offline_pages").apply { if (!exists()) mkdirs() }
                val file = File(dir, "offline_${UUID.randomUUID().toString().take(8)}.html")
                val html = HardeningScripts.wrapSanitizedOfflineHtml(title, tab.url, cleanText)
                file.writeText(html)
                repository.saveOfflinePage(
                    OfflinePage(
                        profileId = settingsFlow.value.activeProfileId,
                        title = title.ifBlank { tab.title },
                        url = tab.url,
                        localFilePath = file.absolutePath,
                        sizeBytes = file.length(),
                    ),
                )
                withContext(Dispatchers.Main) { showToast("Saved for offline reading") }
            }
        } else {
            _readerDocument.value = ReaderDocument(title = title.ifBlank { tab.title }, url = tab.url, body = cleanText)
        }
    }

    fun dismissReaderMode() {
        _readerDocument.value = null
    }

    // Find in page
    fun openFindInPage() {
        _findState.value = FindState(isActive = true)
    }

    fun updateFindQuery(query: String) {
        _findState.value = _findState.value.copy(query = query)
        _webCommands.tryEmit(WebCommand.Find(uiState.value.activeTab.id, query))
    }

    fun stepFind(forward: Boolean) {
        _webCommands.tryEmit(WebCommand.FindStep(uiState.value.activeTab.id, forward))
    }

    fun onFindResult(activeOrdinal: Int, total: Int) {
        _findState.value = _findState.value.copy(activeIndex = activeOrdinal, totalMatches = total)
    }

    fun closeFindInPage() {
        if (_findState.value.isActive) {
            _webCommands.tryEmit(WebCommand.ClearFind(uiState.value.activeTab.id))
            _findState.value = FindState()
        }
    }

    // Bookmarks, Reading List, Offline Pages, History, Addressbook
    fun toggleBookmarkForActiveTab() {
        val tab = uiState.value.activeTab
        if (!tab.url.startsWith("http")) {
            showToast("Open an .i2p page to bookmark it")
            return
        }
        val profileId = settingsFlow.value.activeProfileId
        val exists = uiState.value.bookmarks.any { it.url == tab.url }
        viewModelScope.launch {
            if (exists) {
                repository.deleteBookmarkByUrl(profileId, tab.url)
                showToast("Removed bookmark")
            } else {
                repository.addBookmark(BookmarkEntity(profileId = profileId, title = tab.title.ifBlank { tab.url }, url = tab.url))
                showToast("Bookmarked")
            }
        }
    }

    fun addBookmark(title: String, url: String, folderId: Long? = null, speedDial: Boolean = false) {
        val decision = I2pUrlPolicy.evaluate(url, settingsFlow.value.routerConfig().consolePolicy())
        if (!decision.isAllowed || decision.kind == UrlDecisionKind.INTERNAL_PAGE) {
            showToast("Only .i2p addresses can be bookmarked")
            return
        }
        viewModelScope.launch {
            repository.addBookmark(
                BookmarkEntity(
                    profileId = settingsFlow.value.activeProfileId,
                    title = title.trim().ifEmpty { decision.host },
                    url = decision.normalizedUrl,
                    folderId = folderId,
                    isSpeedDial = speedDial,
                ),
            )
            showToast("Bookmark added")
        }
    }

    fun deleteBookmark(id: Long) = viewModelScope.launch { repository.deleteBookmark(id) }
    fun toggleBookmarkSpeedDial(bm: BookmarkEntity) = viewModelScope.launch {
        repository.updateBookmark(bm.copy(isSpeedDial = !bm.isSpeedDial))
    }
    fun createBookmarkFolder(name: String) = viewModelScope.launch {
        repository.createFolder(settingsFlow.value.activeProfileId, name.trim().ifEmpty { "Folder" })
    }
    fun deleteBookmarkFolder(id: Long) = viewModelScope.launch { repository.deleteFolder(id) }

    fun saveActiveTabToReadingList() {
        val tab = uiState.value.activeTab
        if (!tab.url.startsWith("http")) return
        viewModelScope.launch {
            repository.saveToReadingList(
                ReadingListItem(
                    profileId = settingsFlow.value.activeProfileId,
                    title = tab.title.ifBlank { tab.url },
                    url = tab.url,
                ),
            )
            showToast("Added to Reading List")
        }
    }

    fun toggleReadingItemRead(item: ReadingListItem) = viewModelScope.launch {
        repository.updateReadingListItem(item.copy(isRead = !item.isRead))
    }
    fun deleteReadingItem(id: Long) = viewModelScope.launch { repository.deleteReadingListItem(id) }

    fun openOfflinePage(page: OfflinePage) {
        _viewerTarget.value = ViewerTarget(page.title, page.localFilePath, "text/html")
    }
    fun deleteOfflinePage(page: OfflinePage) = viewModelScope.launch { repository.deleteOfflinePage(page) }

    fun toggleHistoryEnabled(enabled: Boolean) {
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch { repository.updateProfile(profile.copy(isHistoryEnabled = enabled)) }
    }
    fun clearHistory(hoursBack: Int? = null) {
        val profileId = settingsFlow.value.activeProfileId
        viewModelScope.launch {
            if (hoursBack == null) {
                repository.clearHistory(profileId)
            } else {
                val since = System.currentTimeMillis() - hoursBack * 3_600_000L
                repository.clearHistorySince(profileId, since)
            }
            showToast("History cleared")
        }
    }
    fun deleteHistoryItem(id: Long) = viewModelScope.launch { repository.deleteHistoryItem(id) }

    fun addAddressbookEntry(host: String, destination: String, note: String) {
        val cleanHost = host.trim().lowercase()
        if (!cleanHost.endsWith(".i2p")) {
            showToast("Hostname must end with .i2p")
            return
        }
        viewModelScope.launch {
            repository.upsertAddressbook(
                AddressbookEntry(hostname = cleanHost, destination = destination.trim(), note = note.trim()),
            )
            showToast("Address saved")
        }
    }
    fun deleteAddressbookEntry(host: String) = viewModelScope.launch { repository.deleteAddressbook(host) }

    // Per-site permissions
    fun saveSitePermission(permission: SitePermission) = viewModelScope.launch {
        repository.upsertSitePermission(permission)
        showToast("Shield updated for ${permission.host}")
    }
    fun resetSitePermission(host: String) = viewModelScope.launch {
        repository.deleteSitePermission(host)
        showToast("Site reset to defaults")
    }

    // Downloads & In-App Viewers
    fun enqueueDownload(url: String, fileName: String? = null, mimeType: String? = null) {
        val s = settingsFlow.value
        val result = downloadEngine.enqueueDownload(s.activeProfileId, url, fileName, mimeType, s.routerConfig(), s.powerMode)
        result.onSuccess { name -> showToast("Downloading $name via I2P") }
            .onFailure { err -> showToast(err.message ?: "Download blocked") }
    }
    fun pauseDownload(entry: DownloadEntry) = downloadEngine.pauseDownload(entry)
    fun cancelDownload(entry: DownloadEntry) = downloadEngine.cancelDownload(entry)
    fun retryDownload(entry: DownloadEntry) = downloadEngine.retryOrResume(entry, settingsFlow.value.routerConfig(), settingsFlow.value.powerMode)
    fun deleteDownload(entry: DownloadEntry) = viewModelScope.launch { repository.deleteDownload(entry) }
    fun openDownloadViewer(entry: DownloadEntry) {
        if (!File(entry.localPath).exists()) {
            showToast("File no longer on device")
            return
        }
        _viewerTarget.value = ViewerTarget(entry.fileName, entry.localPath, entry.mimeType)
    }

    // Profiles & Per-Identity Lock
    fun switchProfile(profile: BrowserProfile) {
        if (profile.id == settingsFlow.value.activeProfileId) return
        if (profile.lockEnabled && profile.lockPinSerialized.isNotBlank()) {
            _pendingProfileUnlock.value = profile
            return
        }
        completeProfileSwitch(profile.id)
    }

    fun confirmProfileUnlock(pin: String): Boolean {
        val target = _pendingProfileUnlock.value ?: return false
        val record = PinHashRecord.parse(target.lockPinSerialized) ?: return false
        return if (SecureVault.verifyPin(pin, record)) {
            _pendingProfileUnlock.value = null
            completeProfileSwitch(target.id)
            true
        } else {
            false
        }
    }

    fun confirmProfileBiometricUnlock() {
        val target = _pendingProfileUnlock.value ?: return
        _pendingProfileUnlock.value = null
        completeProfileSwitch(target.id)
    }

    fun cancelProfileUnlock() {
        _pendingProfileUnlock.value = null
    }

    private fun completeProfileSwitch(profileId: Long) {
        viewModelScope.launch {
            preferences.setActiveProfile(profileId)
            loadTabsForProfile(profileId, settingsFlow.value)
            showToast("Switched profile")
        }
    }

    fun createProfile(name: String, colorKey: String) {
        viewModelScope.launch {
            val id = repository.createProfile(name, colorKey)
            preferences.setActiveProfile(id)
            loadTabsForProfile(id, settingsFlow.value)
            showToast("Created profile '$name'")
        }
    }

    fun setProfileLock(profile: BrowserProfile, enabled: Boolean, pin: String?, biometric: Boolean) {
        viewModelScope.launch {
            val serialized = when {
                !enabled -> ""
                !pin.isNullOrBlank() -> SecureVault.hashPin(pin).serialize()
                else -> profile.lockPinSerialized
            }
            repository.updateProfile(
                profile.copy(lockEnabled = enabled && serialized.isNotBlank(), lockPinSerialized = serialized, biometricAllowed = biometric),
            )
            showToast(if (enabled) "Profile lock enabled" else "Profile lock removed")
        }
    }

    fun deleteProfile(id: Long) {
        viewModelScope.launch {
            repository.deleteProfile(id)
            if (settingsFlow.value.activeProfileId == id) {
                preferences.setActiveProfile(1L)
                loadTabsForProfile(1L, settingsFlow.value)
            }
        }
    }

    // App Lock (optional Biometric + PIN with progressive lockout)
    fun unlockAppWithPin(pin: String): String? {
        val s = settingsFlow.value
        val now = System.currentTimeMillis()
        if (now < s.lockoutUntilMs) {
            val secs = ((s.lockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
            return "Locked for ${secs}s. Try again soon."
        }
        val stored = PinHashRecord.parse(s.appLockPinSerialized) ?: run {
            _isLocked.value = false
            return null
        }
        return if (SecureVault.verifyPin(pin, stored)) {
            viewModelScope.launch { preferences.setPinFailureState(0, 0L) }
            _isLocked.value = false
            null
        } else {
            val attempts = s.failedPinAttempts + 1
            val waitMs = SecureVault.lockoutDurationMs(attempts)
            viewModelScope.launch { preferences.setPinFailureState(attempts, if (waitMs > 0) now + waitMs else 0L) }
            if (waitMs > 0) "Too many attempts. Locked for ${waitMs / 1000}s." else "Wrong PIN ($attempts/3 before cooldown)."
        }
    }

    fun unlockAppWithBiometric() {
        viewModelScope.launch { preferences.setPinFailureState(0, 0L) }
        _isLocked.value = false
    }

    fun configureAppLock(enabled: Boolean, pin: String?, biometric: Boolean) {
        viewModelScope.launch {
            val current = settingsFlow.value
            val serialized = when {
                !enabled -> ""
                !pin.isNullOrBlank() -> SecureVault.hashPin(pin).serialize()
                else -> current.appLockPinSerialized
            }
            preferences.setAppLock(enabled && serialized.isNotBlank(), serialized, biometric)
            showToast(if (enabled) "App Lock enabled" else "App Lock disabled")
        }
    }

    // Settings mutators
    fun setAccent(accent: AccentColorOption) = viewModelScope.launch { preferences.setAccent(accent) }
    fun setPowerMode(mode: PowerMode) = viewModelScope.launch { preferences.setPowerMode(mode) }
    fun setOrientationMode(mode: OrientationMode) = viewModelScope.launch { preferences.setOrientationMode(mode) }
    fun toggleOrientationQuick() {
        val next = when (settingsFlow.value.orientationMode) {
            OrientationMode.LANDSCAPE -> OrientationMode.PORTRAIT
            OrientationMode.PORTRAIT -> OrientationMode.LANDSCAPE
            OrientationMode.AUTO -> OrientationMode.LANDSCAPE
        }
        setOrientationMode(next)
    }
    fun setSecurityPreset(preset: SecurityPreset) = viewModelScope.launch { preferences.setSecurityPreset(preset) }
    fun setRouterConfig(host: String, httpPort: Int, socksPort: Int, consolePort: Int, secondaryConsolePort: Int, allowConsole: Boolean) {
        viewModelScope.launch {
            preferences.setRouterConfig(host, httpPort, socksPort, consolePort, secondaryConsolePort, allowConsole)
            val cfg = RouterConfig(host, httpPort, socksPort, consolePort, secondaryConsolePort, allowConsole)
            applyProxy(cfg)
            _routerProbe.value = RouterConnector.probeRouter(cfg)
            showToast("Router settings saved")
        }
    }
    fun setSearchEngine(template: String) = viewModelScope.launch { preferences.setSearchEngine(template) }
    fun setCustomHomeUrl(url: String) {
        val clean = if (url.isBlank() || url == I2pUrlPolicy.INTERNAL_HOME) {
            I2pUrlPolicy.INTERNAL_HOME
        } else {
            val decision = I2pUrlPolicy.evaluate(url)
            if (decision.kind != UrlDecisionKind.ALLOWED_I2P) {
                showToast("Start page must be an .i2p address")
                return
            }
            decision.normalizedUrl
        }
        viewModelScope.launch {
            preferences.setCustomHomeUrl(clean)
            showToast("Start page updated")
        }
    }
    fun setForceDarkDefault(enabled: Boolean) = viewModelScope.launch { preferences.setForceDark(enabled) }
    fun setGlobalZoom(zoom: Int) = viewModelScope.launch { preferences.setGlobalZoom(zoom) }
    fun setBlockScreenshots(enabled: Boolean) = viewModelScope.launch { preferences.setBlockScreenshots(enabled) }
    fun setAutoRelock(timeout: AutoRelockTimeout) = viewModelScope.launch { preferences.setAutoRelock(timeout) }
    fun setKillSwitchClearSaved(clear: Boolean) = viewModelScope.launch { preferences.setKillSwitchClearSaved(clear) }
    fun setKillSwitchNotification(enabled: Boolean) {
        viewModelScope.launch { preferences.setKillSwitchNotification(enabled) }
        if (enabled) KillSwitchService.start(app) else KillSwitchService.stop(app)
    }
    fun setAutoHideToolbar(enabled: Boolean) = viewModelScope.launch { preferences.setAutoHideToolbar(enabled) }

    // QR Code share / scan
    fun showQrFor(content: String) { _qrShareContent.value = content }
    fun dismissQrShare() { _qrShareContent.value = null }
    fun openQrScanner() { _showQrScanner.value = true }
    fun closeQrScanner() { _showQrScanner.value = false }
    fun onQrScanned(raw: String) {
        _showQrScanner.value = false
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        submitAddress(trimmed)
    }

    // Import / Export
    fun exportJsonBackup(): String {
        val snap = uiState.value
        return DataPortability.exportBookmarksJson(snap.bookmarks, snap.folders, snap.readingList, snap.addressbook)
    }
    fun exportNetscapeHtml(): String = DataPortability.exportNetscapeHtml(uiState.value.bookmarks)
    fun exportHostsTxt(): String = DataPortability.exportHostsTxt(uiState.value.addressbook)

    fun importFromText(raw: String) {
        val bundle = DataPortability.importAny(raw)
        val total = bundle.bookmarks.size + bundle.addressbookEntries.size + bundle.readingList.size
        if (total == 0) {
            showToast("No valid .i2p entries found in file")
            return
        }
        val profileId = settingsFlow.value.activeProfileId
        viewModelScope.launch {
            bundle.bookmarks.forEach { (title, url) ->
                repository.addBookmark(BookmarkEntity(profileId = profileId, title = title, url = url))
            }
            bundle.addressbookEntries.forEach { (host, dest) ->
                repository.upsertAddressbook(AddressbookEntry(hostname = host, destination = dest, note = "Imported"))
            }
            bundle.readingList.forEach { (title, url) ->
                repository.saveToReadingList(ReadingListItem(profileId = profileId, title = title, url = url))
            }
            showToast("Imported $total .i2p items")
        }
    }

    // Burn Session & App-Wide Emergency Kill Switch
    fun burnActiveSession() {
        downloadEngine.cancelAllActive()
        RouterConnector.killAllConnections()
        SecureVault.rotateAndWipeMemoryKeys()
        _webCommands.tryEmit(WebCommand.WipeAllWebViews)
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
        val s = settingsFlow.value
        val fresh = BrowserTabState(url = s.customHomeUrl, title = "Start Page", isForceDark = s.forceDarkDefault)
        _tabs.value = listOf(fresh)
        _activeTabId.value = fresh.id
        _readerDocument.value = null
        _findState.value = FindState()
        viewModelScope.launch {
            repository.clearTabsForProfile(s.activeProfileId)
            repository.clearClosedTabs(s.activeProfileId)
            showToast("Session burned & cookies wiped")
        }
    }

    fun executeKillSwitch(fromExternalTrigger: Boolean = false) {
        downloadEngine.cancelAllActive()
        RouterConnector.killAllConnections()
        SecureVault.rotateAndWipeMemoryKeys()
        WebProxyEnforcer.resetSignatureForKillSwitch()
        _webCommands.tryEmit(WebCommand.WipeAllWebViews)
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
        val s = settingsFlow.value
        _tabs.value = listOf(BrowserTabState(url = I2pUrlPolicy.INTERNAL_HOME, title = "Session Wiped"))
        _activeTabId.value = _tabs.value.first().id
        _readerDocument.value = null
        _viewerTarget.value = null
        _findState.value = FindState()
        _routerProbe.value = _routerProbe.value.copy(
            status = RouterStatus.KILLED,
            httpProxyReachable = false,
            detectedRouterLabel = "Kill Switch activated — all connections severed",
        )
        _showKillScreen.value = true
        viewModelScope.launch {
            repository.wipeVolatileData(clearAllSaved = s.killSwitchClearSaved)
            if (s.appLockEnabled && s.appLockPinSerialized.isNotBlank()) {
                _isLocked.value = true
            }
        }
        if (!fromExternalTrigger) {
            KillSwitchService.stop(app)
        }
    }

    fun resumeAfterKillSwitch() {
        _showKillScreen.value = false
        val s = settingsFlow.value
        applyProxy(s.routerConfig())
        if (s.killSwitchNotificationEnabled) KillSwitchService.start(app)
        checkRouterNow()
    }

    fun showToast(message: String) {
        _statusBanner.value = message
    }

    fun clearToast() {
        _statusBanner.value = null
    }

    private fun updateActiveTab(transform: (BrowserTabState) -> BrowserTabState) {
        updateTab(_activeTabId.value, transform)
    }

    private fun updateTab(tabId: String, transform: (BrowserTabState) -> BrowserTabState) {
        _tabs.value = _tabs.value.map { if (it.id == tabId) transform(it) else it }
    }

    private fun persistTabIfNormal(tab: BrowserTabState) {
        if (tab.isPrivate) return
        val profileId = settingsFlow.value.activeProfileId
        val pos = _tabs.value.indexOfFirst { it.id == tab.id }.coerceAtLeast(0)
        viewModelScope.launch {
            repository.upsertTab(
                TabRecord(
                    id = tab.id,
                    profileId = profileId,
                    url = tab.url,
                    title = tab.title,
                    isPinned = tab.isPinned,
                    groupId = tab.groupId,
                    isDesktopMode = tab.isDesktopMode,
                    isReaderMode = tab.isReaderMode,
                    isForceDark = tab.isForceDark,
                    zoomPercent = tab.zoomPercent,
                    position = pos,
                ),
            )
        }
    }

    override fun onCleared() {
        probeJob?.cancel()
        downloadEngine.cancelAllActive()
        super.onCleared()
    }
}
