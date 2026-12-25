package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BrowserProfile::class,
        TabGroupRecord::class,
        TabRecord::class,
        ClosedTabEntry::class,
        BookmarkFolder::class,
        BookmarkEntity::class,
        HistoryEntry::class,
        ReadingListItem::class,
        OfflinePage::class,
        AddressbookEntry::class,
        SitePermission::class,
        DownloadEntry::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class BrowserDatabase : RoomDatabase() {
    abstract fun browserDao(): BrowserDao

    companion object {
        @Volatile
        private var INSTANCE: BrowserDatabase? = null

        fun getInstance(context: Context): BrowserDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrowserDatabase::class.java,
                    "i2p_browser_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
