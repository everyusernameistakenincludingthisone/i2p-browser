package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AddressbookEntry
import com.example.data.BookmarkEntity
import com.example.data.BookmarkFolder
import com.example.data.HistoryEntry
import com.example.data.OfflinePage
import com.example.data.ReadingListItem
import com.example.ui.LibrarySection
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    initialSection: LibrarySection,
    bookmarks: List<BookmarkEntity>,
    folders: List<BookmarkFolder>,
    readingList: List<ReadingListItem>,
    offlinePages: List<OfflinePage>,
    history: List<HistoryEntry>,
    historyEnabled: Boolean,
    addressbook: List<AddressbookEntry>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (title: String, url: String, folderId: Long?, speedDial: Boolean) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onToggleSpeedDial: (BookmarkEntity) -> Unit,
    onCreateFolder: (String) -> Unit,
    onToggleReadingRead: (ReadingListItem) -> Unit,
    onDeleteReadingItem: (Long) -> Unit,
    onOpenOffline: (OfflinePage) -> Unit,
    onDeleteOffline: (OfflinePage) -> Unit,
    onToggleHistoryEnabled: (Boolean) -> Unit,
    onClearHistory: (Int?) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onAddAddressbook: (host: String, dest: String, note: String) -> Unit,
    onDeleteAddressbook: (String) -> Unit,
    onShareQr: (String) -> Unit,
    onExportJson: () -> Unit,
    onImportFile: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var search by remember { mutableStateOf("") }
    var showAddBookmark by remember { mutableStateOf(false) }
    var showAddFolder by remember { mutableStateOf(false) }
    var showAddAddress by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("library_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                title = { Text("Library", style = MaterialTheme.typography.titleLarge, color = CyberTextPrimary) },
                actions = {
                    IconButton(onClick = onImportFile, modifier = Modifier.testTag("library_import_button")) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = "Import bookmarks or hosts.txt", tint = accent)
                    }
                    IconButton(onClick = onExportJson, modifier = Modifier.testTag("library_export_button")) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "Export backup", tint = accent)
                    }
                },
            )
        },
        floatingActionButton = {
            when (section) {
                LibrarySection.BOOKMARKS -> FloatingActionButton(
                    onClick = { showAddBookmark = true },
                    containerColor = accent,
                    contentColor = AmoledBlack,
                    modifier = Modifier.testTag("library_add_bookmark_fab"),
                ) { Icon(Icons.Rounded.Add, contentDescription = "Add bookmark") }
                LibrarySection.ADDRESSBOOK -> FloatingActionButton(
                    onClick = { showAddAddress = true },
                    containerColor = accent,
                    contentColor = AmoledBlack,
                    modifier = Modifier.testTag("library_add_address_fab"),
                ) { Icon(Icons.Rounded.Add, contentDescription = "Add addressbook entry") }
                else -> Unit
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(
                selectedTabIndex = section.ordinal,
                containerColor = AmoledBlack,
                contentColor = accent,
                edgePadding = 12.dp,
            ) {
                LibrarySection.entries.forEach { sec ->
                    val label = when (sec) {
                        LibrarySection.BOOKMARKS -> "Bookmarks"
                        LibrarySection.READING_LIST -> "Reading"
                        LibrarySection.OFFLINE_PAGES -> "Offline"
                        LibrarySection.HISTORY -> "History"
                        LibrarySection.ADDRESSBOOK -> "Addressbook"
                    }
                    Tab(
                        selected = section == sec,
                        onClick = { section = sec; search = "" },
                        text = { Text(label, maxLines = 1) },
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search ${section.name.lowercase().replace('_', ' ')}…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = accent) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (section) {
                    LibrarySection.BOOKMARKS -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("FOLDERS (${folders.size})", style = MaterialTheme.typography.labelLarge, color = CyberTextSecondary)
                                TextButton(onClick = { showAddFolder = true }) { Text("+ New Folder", color = accent) }
                            }
                        }
                        if (folders.isNotEmpty()) {
                            items(folders, key = { "folder_${it.id}" }) { f ->
                                val count = bookmarks.count { it.folderId == f.id }
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = accent)
                                        Spacer(Modifier.width(10.dp))
                                        Text("${f.name} ($count)", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                                    }
                                }
                            }
                        }
                        val filtered = bookmarks.filter { search.isBlank() || it.title.contains(search, true) || it.url.contains(search, true) }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(Icons.Rounded.Bookmark, "No bookmarks yet. Tap + to save a favorite .i2p site.") }
                        } else {
                            items(filtered, key = { "bm_${it.id}" }) { bm ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(bm.url) },
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bm.title, style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(bm.url, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { onToggleSpeedDial(bm) }) {
                                            Icon(
                                                Icons.Rounded.Speed,
                                                contentDescription = "Pin to start page",
                                                tint = if (bm.isSpeedDial) accent else CyberTextSecondary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        IconButton(onClick = { onShareQr(bm.url) }) {
                                            Icon(Icons.Rounded.QrCode2, contentDescription = "Share QR", tint = CyberTextSecondary, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CyberDanger, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibrarySection.READING_LIST -> {
                        val filtered = readingList.filter { search.isBlank() || it.title.contains(search, true) || it.url.contains(search, true) }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(Icons.AutoMirrored.Rounded.MenuBook, "Your reading list is empty. Save pages from the browser menu.") }
                        } else {
                            items(filtered, key = { "rl_${it.id}" }) { item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(item.url) },
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onToggleReadingRead(item) }) {
                                            Icon(
                                                if (item.isRead) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Toggle read",
                                                tint = if (item.isRead) CyberSuccess else accent,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.url, style = MaterialTheme.typography.labelSmall, color = CyberTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { onDeleteReadingItem(item.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = CyberDanger, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibrarySection.OFFLINE_PAGES -> {
                        val filtered = offlinePages.filter { search.isBlank() || it.title.contains(search, true) }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(Icons.Rounded.OfflinePin, "No saved offline pages. Use 'Save Offline Copy' from the menu while viewing a page.") }
                        } else {
                            items(filtered, key = { "off_${it.id}" }) { page ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenOffline(page) },
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = CyberSuccess)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(page.title, style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${page.sizeBytes / 1024} KB • ${page.url}", style = MaterialTheme.typography.labelSmall, color = CyberTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { onDeleteOffline(page) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete offline page", tint = CyberDanger, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibrarySection.HISTORY -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Save Browsing History", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                                            Text("Off by default for extra privacy.", style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
                                        }
                                        Switch(checked = historyEnabled, onCheckedChange = onToggleHistoryEnabled)
                                    }
                                    if (history.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { onClearHistory(1) }, modifier = Modifier.weight(1f)) { Text("Clear 1h") }
                                            OutlinedButton(onClick = { onClearHistory(24) }, modifier = Modifier.weight(1f)) { Text("Clear 24h") }
                                            OutlinedButton(onClick = { onClearHistory(null) }, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = CyberDanger, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("All", color = CyberDanger)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val filtered = history.filter { search.isBlank() || it.title.contains(search, true) || it.url.contains(search, true) }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(Icons.Rounded.History, if (historyEnabled) "No visited pages recorded yet." else "History saving is currently paused.") }
                        } else {
                            items(filtered, key = { "hist_${it.id}" }) { entry ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(entry.url) },
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.title, style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(entry.url, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { onDeleteHistoryItem(entry.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CyberTextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibrarySection.ADDRESSBOOK -> {
                        val filtered = addressbook.filter { search.isBlank() || it.hostname.contains(search, true) || it.note.contains(search, true) }
                        if (filtered.isEmpty()) {
                            item { EmptyLibraryHint(Icons.Rounded.Bookmark, "No saved addressbook hosts yet. Add .i2p entries or import hosts.txt.") }
                        } else {
                            items(filtered, key = { "ab_${it.hostname}" }) { entry ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenUrl("http://${entry.hostname}/") },
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.hostname, style = MaterialTheme.typography.titleSmall, color = accent)
                                            if (entry.note.isNotBlank()) {
                                                Text(entry.note, style = MaterialTheme.typography.bodySmall, color = CyberTextPrimary)
                                            }
                                            Text(entry.destination.take(56), style = MaterialTheme.typography.labelSmall, color = CyberTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { onShareQr("http://${entry.hostname}/") }) {
                                            Icon(Icons.Rounded.QrCode2, contentDescription = "Share QR", tint = CyberTextSecondary, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { onDeleteAddressbook(entry.hostname) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CyberDanger, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBookmark) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("http://") }
        var speedDial by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddBookmark = false },
            containerColor = CyberSurface1,
            title = { Text("Add .i2p Bookmark", color = CyberTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text(".i2p Address") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Pin to Start Page", color = CyberTextPrimary)
                        Switch(checked = speedDial, onCheckedChange = { speedDial = it })
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showAddBookmark = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = { onAddBookmark(title, url, null, speedDial); showAddBookmark = false }) {
                    Text("Save", color = AmoledBlack, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showAddFolder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFolder = false },
            containerColor = CyberSurface1,
            title = { Text("New Bookmark Folder", color = CyberTextPrimary) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder Name") }, singleLine = true) },
            dismissButton = { TextButton(onClick = { showAddFolder = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = { onCreateFolder(name); showAddFolder = false }) {
                    Text("Create", color = AmoledBlack, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showAddAddress) {
        var host by remember { mutableStateOf("") }
        var dest by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAddress = false },
            containerColor = CyberSurface1,
            title = { Text("Add Addressbook Host", color = CyberTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("site.i2p") }, singleLine = true)
                    OutlinedTextField(value = dest, onValueChange = { dest = it }, label = { Text(".b32.i2p or base64 destination") })
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true)
                }
            },
            dismissButton = { TextButton(onClick = { showAddAddress = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = { onAddAddressbook(host, dest, note); showAddAddress = false }) {
                    Text("Save", color = AmoledBlack, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun EmptyLibraryHint(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CyberSurface1),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    ) {
        Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = CyberTextSecondary)
        }
    }
}
