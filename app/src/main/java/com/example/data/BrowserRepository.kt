package com.example.data

import com.example.core.BrowserCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File

class BrowserRepository(private val dao: BrowserDao) {
    val profiles: Flow<List<BrowserProfile>> = dao.observeProfiles()
    val addressbook: Flow<List<AddressbookEntry>> = dao.observeAddressbook()
    val sitePermissions: Flow<List<SitePermission>> = dao.observeSitePermissions()

    suspend fun ensureDefaultsSeeded() {
        val currentProfiles = dao.observeProfiles().first()
        if (currentProfiles.isEmpty()) {
            val defaultId = dao.insertProfile(
                BrowserProfile(name = "Main", colorKey = "CYAN", isHistoryEnabled = false),
            )
            // Seed starter .i2p speed-dial bookmarks so new users have immediate useful links
            BrowserCatalog.starterSites.forEach { site ->
                dao.insertBookmark(
                    BookmarkEntity(
                        profileId = defaultId,
                        title = site.title,
                        url = site.url,
                        isSpeedDial = true,
                    ),
                )
            }
            dao.upsertAddressbookEntry(
                AddressbookEntry(
                    hostname = "i2p-projekt.i2p",
                    destination = "Resolved automatically by your external I2P router",
                    note = "Official I2P project site",
                ),
            )
        }
    }

    fun observeTabs(profileId: Long) = dao.observeTabs(profileId)
    fun observeTabGroups(profileId: Long) = dao.observeTabGroups(profileId)
    fun observeClosedTabs(profileId: Long) = dao.observeClosedTabs(profileId)
    fun observeBookmarkFolders(profileId: Long) = dao.observeBookmarkFolders(profileId)
    fun observeBookmarks(profileId: Long) = dao.observeBookmarks(profileId)
    fun observeHistory(profileId: Long) = dao.observeHistory(profileId)
    fun observeReadingList(profileId: Long) = dao.observeReadingList(profileId)
    fun observeOfflinePages(profileId: Long) = dao.observeOfflinePages(profileId)
    fun observeDownloads(profileId: Long) = dao.observeDownloads(profileId)

    suspend fun getProfile(id: Long) = dao.getProfile(id)
    suspend fun createProfile(name: String, colorKey: String): Long =
        dao.insertProfile(BrowserProfile(name = name.trim().ifEmpty { "Profile" }, colorKey = colorKey))
    suspend fun updateProfile(profile: BrowserProfile) = dao.updateProfile(profile)
    suspend fun deleteProfile(id: Long) = dao.deleteProfile(id)

    suspend fun upsertTab(tab: TabRecord) = dao.upsertTab(tab)
    suspend fun deleteTab(id: String) = dao.deleteTab(id)
    suspend fun clearTabsForProfile(profileId: Long) = dao.clearTabsForProfile(profileId)

    suspend fun createTabGroup(profileId: Long, name: String, colorKey: String): Long =
        dao.insertTabGroup(TabGroupRecord(profileId = profileId, name = name, colorKey = colorKey))
    suspend fun updateTabGroup(group: TabGroupRecord) = dao.updateTabGroup(group)
    suspend fun deleteTabGroup(id: Long) {
        dao.ungroupTabs(id)
        dao.deleteTabGroup(id)
    }

    suspend fun recordClosedTab(profileId: Long, url: String, title: String) {
        if (url.startsWith("http")) {
            dao.insertClosedTab(ClosedTabEntry(profileId = profileId, url = url, title = title.ifBlank { url }))
        }
    }
    suspend fun deleteClosedTab(id: Long) = dao.deleteClosedTab(id)
    suspend fun clearClosedTabs(profileId: Long) = dao.clearClosedTabs(profileId)

    suspend fun createFolder(profileId: Long, name: String) = dao.insertFolder(BookmarkFolder(profileId = profileId, name = name))
    suspend fun deleteFolder(id: Long) = dao.deleteFolder(id)
    suspend fun addBookmark(bookmark: BookmarkEntity) = dao.insertBookmark(bookmark)
    suspend fun updateBookmark(bookmark: BookmarkEntity) = dao.updateBookmark(bookmark)
    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)
    suspend fun deleteBookmarkByUrl(profileId: Long, url: String) = dao.deleteBookmarkByUrl(profileId, url)

    suspend fun recordHistory(profileId: Long, title: String, url: String) {
        dao.insertHistory(HistoryEntry(profileId = profileId, title = title.ifBlank { url }, url = url))
    }
    suspend fun deleteHistoryItem(id: Long) = dao.deleteHistoryItem(id)
    suspend fun clearHistorySince(profileId: Long, sinceMs: Long) = dao.clearHistorySince(profileId, sinceMs)
    suspend fun clearHistory(profileId: Long) = dao.clearHistoryForProfile(profileId)

    suspend fun saveToReadingList(item: ReadingListItem) = dao.insertReadingListItem(item)
    suspend fun updateReadingListItem(item: ReadingListItem) = dao.updateReadingListItem(item)
    suspend fun deleteReadingListItem(id: Long) = dao.deleteReadingListItem(id)

    suspend fun saveOfflinePage(page: OfflinePage) = dao.insertOfflinePage(page)
    suspend fun deleteOfflinePage(page: OfflinePage) {
        runCatching { File(page.localFilePath).delete() }
        dao.deleteOfflinePage(page.id)
    }

    suspend fun upsertAddressbook(entry: AddressbookEntry) = dao.upsertAddressbookEntry(entry)
    suspend fun deleteAddressbook(hostname: String) = dao.deleteAddressbookEntry(hostname)

    suspend fun getSitePermission(host: String) = dao.getSitePermission(host)
    suspend fun upsertSitePermission(permission: SitePermission) = dao.upsertSitePermission(permission)
    suspend fun deleteSitePermission(host: String) = dao.deleteSitePermission(host)

    suspend fun upsertDownload(entry: DownloadEntry) = dao.upsertDownload(entry)
    suspend fun deleteDownload(entry: DownloadEntry) {
        if (entry.localPath.isNotBlank()) runCatching { File(entry.localPath).delete() }
        dao.deleteDownload(entry.id)
    }

    suspend fun wipeVolatileData(clearAllSaved: Boolean) {
        dao.clearAllHistory()
        dao.clearAllTabs()
        if (clearAllSaved) {
            dao.clearAllOfflinePages()
            dao.clearAllDownloads()
        }
    }
}
