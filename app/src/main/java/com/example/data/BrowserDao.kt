package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowserDao {
    // Profiles
    @Query("SELECT * FROM profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<BrowserProfile>>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: Long): BrowserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: BrowserProfile): Long

    @Update
    suspend fun updateProfile(profile: BrowserProfile)

    @Query("DELETE FROM profiles WHERE id = :id AND id != 1")
    suspend fun deleteProfile(id: Long)

    // Tabs & Groups
    @Query("SELECT * FROM tabs WHERE profileId = :profileId ORDER BY isPinned DESC, position ASC, updatedAt ASC")
    fun observeTabs(profileId: Long): Flow<List<TabRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTab(tab: TabRecord)

    @Query("DELETE FROM tabs WHERE id = :id")
    suspend fun deleteTab(id: String)

    @Query("DELETE FROM tabs WHERE profileId = :profileId")
    suspend fun clearTabsForProfile(profileId: Long)

    @Query("DELETE FROM tabs")
    suspend fun clearAllTabs()

    @Query("SELECT * FROM tab_groups WHERE profileId = :profileId ORDER BY createdAt ASC")
    fun observeTabGroups(profileId: Long): Flow<List<TabGroupRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTabGroup(group: TabGroupRecord): Long

    @Update
    suspend fun updateTabGroup(group: TabGroupRecord)

    @Query("DELETE FROM tab_groups WHERE id = :id")
    suspend fun deleteTabGroup(id: Long)

    @Query("UPDATE tabs SET groupId = NULL WHERE groupId = :groupId")
    suspend fun ungroupTabs(groupId: Long)

    // Closed tabs
    @Query("SELECT * FROM closed_tabs WHERE profileId = :profileId ORDER BY closedAt DESC LIMIT 15")
    fun observeClosedTabs(profileId: Long): Flow<List<ClosedTabEntry>>

    @Insert
    suspend fun insertClosedTab(entry: ClosedTabEntry)

    @Query("DELETE FROM closed_tabs WHERE id = :id")
    suspend fun deleteClosedTab(id: Long)

    @Query("DELETE FROM closed_tabs WHERE profileId = :profileId")
    suspend fun clearClosedTabs(profileId: Long)

    // Bookmarks & Folders
    @Query("SELECT * FROM bookmark_folders WHERE profileId = :profileId ORDER BY name ASC")
    fun observeBookmarkFolders(profileId: Long): Flow<List<BookmarkFolder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: BookmarkFolder): Long

    @Query("DELETE FROM bookmark_folders WHERE id = :id")
    suspend fun deleteFolder(id: Long)

    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY isSpeedDial DESC, createdAt DESC")
    fun observeBookmarks(profileId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId AND isSpeedDial = 1 ORDER BY createdAt ASC")
    fun observeSpeedDial(profileId: Long): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Update
    suspend fun updateBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("DELETE FROM bookmarks WHERE url = :url AND profileId = :profileId")
    suspend fun deleteBookmarkByUrl(profileId: Long, url: String)

    // History
    @Query("SELECT * FROM history WHERE profileId = :profileId ORDER BY visitedAt DESC LIMIT 300")
    fun observeHistory(profileId: Long): Flow<List<HistoryEntry>>

    @Insert
    suspend fun insertHistory(entry: HistoryEntry)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    @Query("DELETE FROM history WHERE profileId = :profileId AND visitedAt >= :sinceMs")
    suspend fun clearHistorySince(profileId: Long, sinceMs: Long)

    @Query("DELETE FROM history WHERE profileId = :profileId")
    suspend fun clearHistoryForProfile(profileId: Long)

    @Query("DELETE FROM history")
    suspend fun clearAllHistory()

    // Reading list
    @Query("SELECT * FROM reading_list WHERE profileId = :profileId ORDER BY isRead ASC, savedAt DESC")
    fun observeReadingList(profileId: Long): Flow<List<ReadingListItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingListItem(item: ReadingListItem): Long

    @Update
    suspend fun updateReadingListItem(item: ReadingListItem)

    @Query("DELETE FROM reading_list WHERE id = :id")
    suspend fun deleteReadingListItem(id: Long)

    // Offline pages
    @Query("SELECT * FROM offline_pages WHERE profileId = :profileId ORDER BY savedAt DESC")
    fun observeOfflinePages(profileId: Long): Flow<List<OfflinePage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOfflinePage(page: OfflinePage): Long

    @Query("DELETE FROM offline_pages WHERE id = :id")
    suspend fun deleteOfflinePage(id: Long)

    @Query("DELETE FROM offline_pages")
    suspend fun clearAllOfflinePages()

    // Addressbook
    @Query("SELECT * FROM addressbook ORDER BY hostname ASC")
    fun observeAddressbook(): Flow<List<AddressbookEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAddressbookEntry(entry: AddressbookEntry)

    @Query("DELETE FROM addressbook WHERE hostname = :hostname")
    suspend fun deleteAddressbookEntry(hostname: String)

    // Site permissions
    @Query("SELECT * FROM site_permissions ORDER BY host ASC")
    fun observeSitePermissions(): Flow<List<SitePermission>>

    @Query("SELECT * FROM site_permissions WHERE host = :host LIMIT 1")
    suspend fun getSitePermission(host: String): SitePermission?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSitePermission(permission: SitePermission)

    @Query("DELETE FROM site_permissions WHERE host = :host")
    suspend fun deleteSitePermission(host: String)

    // Downloads
    @Query("SELECT * FROM downloads WHERE profileId = :profileId ORDER BY createdAt DESC")
    fun observeDownloads(profileId: Long): Flow<List<DownloadEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entry: DownloadEntry)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteDownload(id: String)

    @Query("DELETE FROM downloads")
    suspend fun clearAllDownloads()
}
