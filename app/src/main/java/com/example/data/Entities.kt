package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class BrowserProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorKey: String = "CYAN",
    val isHistoryEnabled: Boolean = false,
    val lockEnabled: Boolean = false,
    val lockPinSerialized: String = "",
    val biometricAllowed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tab_groups")
data class TabGroupRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long = 1L,
    val name: String,
    val colorKey: String = "CYAN",
    val isCollapsed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tabs")
data class TabRecord(
    @PrimaryKey val id: String,
    val profileId: Long = 1L,
    val url: String,
    val title: String,
    val isPinned: Boolean = false,
    val groupId: Long? = null,
    val isDesktopMode: Boolean = false,
    val isReaderMode: Boolean = false,
    val isForceDark: Boolean = true,
    val zoomPercent: Int = 100,
    val position: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "closed_tabs")
data class ClosedTabEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long = 1L,
    val url: String,
    val title: String,
    val closedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bookmark_folders")
data class BookmarkFolder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long = 1L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long = 1L,
    val title: String,
    val url: String,
    val folderId: Long? = null,
    val isSpeedDial: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "history")
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long = 1L,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reading_list")
data class ReadingListItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long = 1L,
    val title: String,
    val url: String,
    val excerpt: String = "",
    val isRead: Boolean = false,
    val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "offline_pages")
data class OfflinePage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long = 1L,
    val title: String,
    val url: String,
    val localFilePath: String,
    val sizeBytes: Long,
    val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "addressbook")
data class AddressbookEntry(
    @PrimaryKey val hostname: String,
    val destination: String,
    val note: String = "",
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "site_permissions")
data class SitePermission(
    @PrimaryKey val host: String,
    val securityPreset: String = "INHERIT", // INHERIT, STANDARD, SAFER, STRICTEST
    val allowJavaScript: Boolean = true,
    val allowImages: Boolean = true,
    val allowCookies: Boolean = true,
    val allowPopups: Boolean = false,
    val blockTrackers: Boolean = true,
    val blockThirdParty: Boolean = true,
    val forceDark: Boolean = true,
    val zoomPercent: Int = 100,
)

@Entity(tableName = "downloads")
data class DownloadEntry(
    @PrimaryKey val id: String,
    val profileId: Long = 1L,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val localPath: String,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String = "QUEUED", // QUEUED, RUNNING, PAUSED, COMPLETED, FAILED, CANCELLED
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)
