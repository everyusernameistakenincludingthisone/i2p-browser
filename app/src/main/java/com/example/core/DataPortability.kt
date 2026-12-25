package com.example.core

import com.example.data.AddressbookEntry
import com.example.data.BookmarkEntity
import com.example.data.BookmarkFolder
import com.example.data.ReadingListItem
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImportedDataBundle(
    val bookmarks: List<Pair<String, String>> = emptyList(), // title to url
    val addressbookEntries: List<Pair<String, String>> = emptyList(), // hostname to b32/dest
    val readingList: List<Pair<String, String>> = emptyList(),
)

/**
 * Data portability engine supporting JSON backups, Netscape Bookmark HTML, and I2P hosts.txt.
 */
object DataPortability {
    fun exportBookmarksJson(
        bookmarks: List<BookmarkEntity>,
        folders: List<BookmarkFolder>,
        readingList: List<ReadingListItem>,
        addressbook: List<AddressbookEntry>,
    ): String {
        val root = JSONObject().apply {
            put("app", "i2p Browser")
            put("version", com.example.BuildConfig.VERSION_NAME)
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))

            put("folders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                    })
                }
            })

            put("bookmarks", JSONArray().apply {
                bookmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("title", b.title)
                        put("url", b.url)
                        put("folderId", b.folderId)
                        put("isSpeedDial", b.isSpeedDial)
                    })
                }
            })

            put("readingList", JSONArray().apply {
                readingList.forEach { r ->
                    put(JSONObject().apply {
                        put("title", r.title)
                        put("url", r.url)
                        put("isRead", r.isRead)
                    })
                }
            })

            put("addressbook", JSONArray().apply {
                addressbook.forEach { a ->
                    put(JSONObject().apply {
                        put("hostname", a.hostname)
                        put("destination", a.destination)
                        put("note", a.note)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun exportNetscapeHtml(bookmarks: List<BookmarkEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<!-- Exported by i2p Browser -->")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>i2p Browser Bookmarks</TITLE>")
        sb.appendLine("<H1>i2p Browser Bookmarks</H1>")
        sb.appendLine("<DL><p>")
        bookmarks.forEach { bm ->
            val safeTitle = escapeHtml(bm.title)
            val safeUrl = escapeHtml(bm.url)
            sb.appendLine("    <DT><A HREF=\"$safeUrl\">$safeTitle</A>")
        }
        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    fun exportHostsTxt(entries: List<AddressbookEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("# i2p Browser local addressbook export")
        entries.forEach { entry ->
            sb.appendLine("${entry.hostname}=${entry.destination}")
        }
        return sb.toString()
    }

    fun importAny(raw: String): ImportedDataBundle {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ImportedDataBundle()

        // JSON backup
        if (trimmed.startsWith("{")) {
            return runCatching {
                val obj = JSONObject(trimmed)
                val bookmarks = buildList {
                    val arr = obj.optJSONArray("bookmarks") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val url = item.optString("url")
                        if (I2pUrlPolicy.evaluate(url).kind == UrlDecisionKind.ALLOWED_I2P) {
                            add(item.optString("title", url) to url)
                        }
                    }
                }
                val addressbook = buildList {
                    val arr = obj.optJSONArray("addressbook") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val host = item.optString("hostname").lowercase(Locale.ROOT).trim()
                        val dest = item.optString("destination").trim()
                        if (host.endsWith(".i2p") && dest.length >= 16) {
                            add(host to dest)
                        }
                    }
                }
                val reading = buildList {
                    val arr = obj.optJSONArray("readingList") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val url = item.optString("url")
                        if (I2pUrlPolicy.evaluate(url).kind == UrlDecisionKind.ALLOWED_I2P) {
                            add(item.optString("title", url) to url)
                        }
                    }
                }
                ImportedDataBundle(bookmarks, addressbook, reading)
            }.getOrDefault(ImportedDataBundle())
        }

        // Netscape HTML bookmark file
        if (trimmed.contains("<a ", ignoreCase = true) || trimmed.contains("NETSCAPE-Bookmark", ignoreCase = true)) {
            val regex = Regex("<A[^>]+HREF=\"([^\"]+)\"[^>]*>([^<]*)</A>", RegexOption.IGNORE_CASE)
            val bookmarks = regex.findAll(trimmed).mapNotNull { match ->
                val url = match.groupValues[1].trim()
                val title = match.groupValues[2].trim().ifEmpty { url }
                if (I2pUrlPolicy.evaluate(url).kind == UrlDecisionKind.ALLOWED_I2P) {
                    title to url
                } else null
            }.toList()
            return ImportedDataBundle(bookmarks = bookmarks)
        }

        // I2P hosts.txt lines (example.i2p=BASE64_OR_B32)
        val hosts = trimmed.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains('=') }
            .mapNotNull { line ->
                val host = line.substringBefore('=').trim().lowercase(Locale.ROOT)
                val dest = line.substringAfter('=').trim()
                if (host.endsWith(".i2p") && dest.length >= 16) host to dest else null
            }
            .toList()
        return ImportedDataBundle(addressbookEntries = hosts)
    }

    private fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
