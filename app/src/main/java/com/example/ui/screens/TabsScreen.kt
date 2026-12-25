package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccentColorOption
import com.example.data.ClosedTabEntry
import com.example.data.TabGroupRecord
import com.example.ui.BrowserTabState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberPrivatePurple
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberSurface2
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.accentColorFromKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabsScreen(
    tabs: List<BrowserTabState>,
    activeTabId: String,
    groups: List<TabGroupRecord>,
    closedTabs: List<ClosedTabEntry>,
    onBack: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (isPrivate: Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onAssignGroup: (tabId: String, groupId: Long?) -> Unit,
    onCreateGroup: (name: String, colorKey: String) -> Unit,
    onToggleGroupCollapsed: (TabGroupRecord) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onReopenClosed: (ClosedTabEntry) -> Unit,
    onWipePrivateTabs: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var showPrivate by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var showCreateGroup by remember { mutableStateOf(false) }

    val filtered = remember(tabs, showPrivate, search) {
        tabs.filter { it.isPrivate == showPrivate }
            .filter {
                search.isBlank() ||
                    it.title.contains(search, ignoreCase = true) ||
                    it.url.contains(search, ignoreCase = true)
            }
    }
    val pinned = filtered.filter { it.isPinned }
    val unpinned = filtered.filterNot { it.isPinned }
    val accent = if (showPrivate) CyberPrivatePurple else MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tabs_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                title = { Text("Tabs", style = MaterialTheme.typography.titleLarge, color = CyberTextPrimary) },
                actions = {
                    if (!showPrivate) {
                        IconButton(onClick = { showCreateGroup = true }, modifier = Modifier.testTag("tabs_new_group_button")) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New tab group", tint = accent)
                        }
                    } else if (filtered.isNotEmpty()) {
                        IconButton(onClick = onWipePrivateTabs, modifier = Modifier.testTag("tabs_wipe_private_button")) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Wipe private tabs", tint = CyberDanger)
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNewTab(showPrivate) },
                containerColor = accent,
                contentColor = AmoledBlack,
                modifier = Modifier.testTag("tabs_fab_new"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = if (showPrivate) "New private tab" else "New tab")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = !showPrivate,
                    onClick = { showPrivate = false },
                    label = { Text("Standard (${tabs.count { !it.isPrivate }})") },
                    modifier = Modifier.weight(1f).testTag("tabs_filter_normal"),
                )
                FilterChip(
                    selected = showPrivate,
                    onClick = { showPrivate = true },
                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Private (${tabs.count { it.isPrivate }})") },
                    modifier = Modifier.weight(1f).testTag("tabs_filter_private"),
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter open tabs…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = accent) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (pinned.isNotEmpty()) {
                    item {
                        Text("PINNED", style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                    items(pinned, key = { "pin_${it.id}" }) { tab ->
                        TabCard(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            groups = groups,
                            accent = accent,
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            onTogglePin = { onTogglePin(tab.id) },
                            onAssignGroup = { gid -> onAssignGroup(tab.id, gid) },
                        )
                    }
                }

                if (!showPrivate) {
                    groups.forEach { group ->
                        val groupTabs = unpinned.filter { it.groupId == group.id }
                        if (groupTabs.isNotEmpty() || search.isBlank()) {
                            item(key = "grp_${group.id}") {
                                val gColor = accentColorFromKey(group.colorKey)
                                Surface(
                                    color = CyberSurface1,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, gColor.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleGroupCollapsed(group) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = gColor, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${group.name} (${groupTabs.size})", style = MaterialTheme.typography.titleSmall, color = gColor, modifier = Modifier.weight(1f))
                                        Icon(
                                            if (group.isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                            contentDescription = "Toggle group",
                                            tint = gColor,
                                        )
                                        IconButton(onClick = { onDeleteGroup(group.id) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Delete group", tint = CyberTextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            if (!group.isCollapsed) {
                                items(groupTabs, key = { "g_${group.id}_${it.id}" }) { tab ->
                                    TabCard(
                                        tab = tab,
                                        isActive = tab.id == activeTabId,
                                        groups = groups,
                                        accent = accentColorFromKey(group.colorKey),
                                        onSelect = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab.id) },
                                        onTogglePin = { onTogglePin(tab.id) },
                                        onAssignGroup = { gid -> onAssignGroup(tab.id, gid) },
                                    )
                                }
                            }
                        }
                    }
                }

                val looseTabs = if (showPrivate) unpinned else unpinned.filter { it.groupId == null }
                if (looseTabs.isNotEmpty()) {
                    item {
                        Text(
                            if (showPrivate) "PRIVATE TABS" else "OPEN TABS",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyberTextSecondary,
                        )
                    }
                    items(looseTabs, key = { it.id }) { tab ->
                        TabCard(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            groups = groups,
                            accent = accent,
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) },
                            onTogglePin = { onTogglePin(tab.id) },
                            onAssignGroup = { gid -> onAssignGroup(tab.id, gid) },
                        )
                    }
                } else if (pinned.isEmpty() && showPrivate) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                            border = BorderStroke(1.dp, CyberPrivatePurple.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        ) {
                            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = CyberPrivatePurple, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("No Private Tabs Open", style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Tap + to browse with separate cookies and zero saved history.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyberTextSecondary,
                                )
                            }
                        }
                    }
                }

                if (!showPrivate && closedTabs.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("RECENTLY CLOSED", style = MaterialTheme.typography.labelLarge, color = CyberTextSecondary)
                    }
                    items(closedTabs.take(5), key = { "closed_${it.id}" }) { entry ->
                        Surface(
                            onClick = { onReopenClosed(entry) },
                            color = CyberSurface1,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.bodyMedium, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.url, style = MaterialTheme.typography.labelSmall, color = CyberTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("Reopen", style = MaterialTheme.typography.labelLarge, color = accent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroup) {
        var name by remember { mutableStateOf("") }
        var colorKey by remember { mutableStateOf("CYAN") }
        AlertDialog(
            onDismissRequest = { showCreateGroup = false },
            containerColor = CyberSurface1,
            title = { Text("New Tab Group", color = CyberTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Group Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentColorOption.entries.forEach { opt ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accentColorFromKey(opt.name))
                                    .clickable { colorKey = opt.name },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (colorKey == opt.name) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(AmoledBlack))
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showCreateGroup = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = {
                    onCreateGroup(name.ifBlank { "Group" }, colorKey)
                    showCreateGroup = false
                }) { Text("Create", color = AmoledBlack, fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun TabCard(
    tab: BrowserTabState,
    isActive: Boolean,
    groups: List<TabGroupRecord>,
    accent: androidx.compose.ui.graphics.Color,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onAssignGroup: (Long?) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = if (isActive) CyberSurface2 else CyberSurface1),
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) accent else MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tab.title, style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (tab.url.startsWith("i2p://")) "Start Page" else tab.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = "Pin or group tab",
                        tint = if (tab.isPinned) accent else CyberTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (tab.isPinned) "Unpin Tab" else "Pin Tab") },
                        onClick = { menuExpanded = false; onTogglePin() },
                    )
                    if (!tab.isPrivate && groups.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Remove from Group") },
                            onClick = { menuExpanded = false; onAssignGroup(null) },
                        )
                        groups.forEach { g ->
                            DropdownMenuItem(
                                text = { Text("Move to ${g.name}") },
                                onClick = { menuExpanded = false; onAssignGroup(g.id) },
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close tab", tint = CyberTextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
