package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.BrowserCatalog
import com.example.core.PowerMode
import com.example.data.AccentColorOption
import com.example.data.AutoRelockTimeout
import com.example.data.BrowserProfile
import com.example.data.BrowserSettings
import com.example.data.OrientationMode
import com.example.data.SecurityPreset
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.accentColorFromKey
import com.example.ui.theme.toColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    profiles: List<BrowserProfile>,
    activeProfileId: Long,
    versionName: String,
    onBack: () -> Unit,
    onAccentChange: (AccentColorOption) -> Unit,
    onOrientationChange: (OrientationMode) -> Unit,
    onPowerModeChange: (PowerMode) -> Unit,
    onSecurityPresetChange: (SecurityPreset) -> Unit,
    onForceDarkChange: (Boolean) -> Unit,
    onGlobalZoomChange: (Int) -> Unit,
    onAutoHideToolbarChange: (Boolean) -> Unit,
    onSearchEngineChange: (String) -> Unit,
    onCustomHomeChange: (String) -> Unit,
    onOpenConnectionHelper: () -> Unit,
    onOpenGuide: () -> Unit,
    onBlockScreenshotsChange: (Boolean) -> Unit,
    onConfigureAppLock: (enabled: Boolean, pin: String?, biometric: Boolean) -> Unit,
    onAutoRelockChange: (AutoRelockTimeout) -> Unit,
    onSwitchProfile: (BrowserProfile) -> Unit,
    onCreateProfile: (name: String, colorKey: String) -> Unit,
    onSetProfileLock: (BrowserProfile, Boolean, String?, Boolean) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onKillSwitchClearSavedChange: (Boolean) -> Unit,
    onKillSwitchNotificationChange: (Boolean) -> Unit,
    onTriggerKillSwitch: () -> Unit,
    onExportJson: () -> Unit,
    onExportHtml: () -> Unit,
    onExportHosts: () -> Unit,
    onImportFile: () -> Unit,
    onShareApk: () -> Unit,
    onSaveApk: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val accent = MaterialTheme.colorScheme.primary
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showCreateProfileDialog by remember { mutableStateOf(false) }
    var profileToLock by remember { mutableStateOf<BrowserProfile?>(null) }
    var customHomeDraft by remember(settings.customHomeUrl) { mutableStateOf(settings.customHomeUrl) }
    var customEngineDraft by remember(settings.searchEngineTemplate) { mutableStateOf(settings.searchEngineTemplate) }

    Scaffold(
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge, color = CyberTextPrimary) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Plain-English User Guide Card at top for everyday users
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenGuide),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("User Guide (Plain English)", style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
                        Text("Simple tips for connecting a router, private tabs, safety & backups", style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
                    }
                }
            }

            // Theme & Accent Colors
            SettingsSectionHeader("THEME & DISPLAY")
            SettingsCard {
                Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AccentColorOption.entries.forEach { opt ->
                        val selected = settings.accent == opt
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(opt.toColor())
                                    .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else AmoledBlack, CircleShape)
                                    .clickable { onAccentChange(opt) }
                                    .testTag("accent_${opt.name.lowercase()}"),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(opt.label, style = MaterialTheme.typography.labelSmall, color = if (selected) opt.toColor() else CyberTextSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Screen Orientation", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OrientationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.orientationMode == mode,
                            onClick = { onOrientationChange(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.weight(1f).testTag("orientation_${mode.name.lowercase()}"),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                SettingsToggleRow("Force Dark Mode on Pages", "Invert bright sites into dark mode", settings.forceDarkDefault, onForceDarkChange)
                SettingsToggleRow("Auto-Hide Toolbar on Scroll", "Maximize reading area while browsing", settings.autoHideToolbarOnScroll, onAutoHideToolbarChange)

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Default Page Zoom", style = MaterialTheme.typography.bodyMedium, color = CyberTextPrimary)
                    Text("${settings.globalZoomPercent}%", style = MaterialTheme.typography.labelMedium, color = accent)
                }
                Slider(
                    value = settings.globalZoomPercent.toFloat(),
                    onValueChange = { onGlobalZoomChange(it.roundToInt()) },
                    valueRange = 75f..200f,
                    steps = 4,
                )
            }

            // Battery Saver / Power Mode
            SettingsSectionHeader("POWER MODE")
            SettingsCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PowerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.powerMode == mode,
                            onClick = { onPowerModeChange(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(settings.powerMode.description, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
            }

            // I2P Router & Search Engine
            SettingsSectionHeader("I2P ROUTER & START PAGE")
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenConnectionHelper).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Router, contentDescription = null, tint = accent)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Router Connection Helper", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                        Text("${settings.routerHost}:${settings.routerHttpPort} (external router only)", style = MaterialTheme.typography.labelSmall, color = CyberTextSecondary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(10.dp))
                Text(".i2p Search Engine", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BrowserCatalog.searchEngines.forEach { eng ->
                        FilterChip(
                            selected = settings.searchEngineTemplate == eng.urlTemplate,
                            onClick = { onSearchEngineChange(eng.urlTemplate) },
                            label = { Text(eng.name, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customEngineDraft,
                    onValueChange = { customEngineDraft = it },
                    label = { Text("Custom .i2p Search URL (%s)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { onSearchEngineChange(customEngineDraft) }, modifier = Modifier.align(Alignment.End)) {
                    Text("Save Search URL", color = accent)
                }

                OutlinedTextField(
                    value = customHomeDraft,
                    onValueChange = { customHomeDraft = it },
                    label = { Text("Start Page (i2p://home or .i2p URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { onCustomHomeChange(customHomeDraft) }, modifier = Modifier.align(Alignment.End)) {
                    Text("Save Start Page", color = accent)
                }
            }

            // Security & Privacy Shield
            SettingsSectionHeader("SECURITY & LOCK")
            SettingsCard {
                Text("Default Privacy Level", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SecurityPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.securityPreset == preset,
                            onClick = { onSecurityPresetChange(preset) },
                            label = { Text(preset.label, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(settings.securityPreset.summary, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow("Block Screenshots", "Prevents screenshots and hides app switcher preview", settings.blockScreenshots, onBlockScreenshotsChange)
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optional App Lock (PIN + Biometric)", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                        Text(if (settings.appLockEnabled) "Enabled with progressive lockout" else "Off (optional)", style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
                    }
                    OutlinedButton(onClick = { showAppLockDialog = true }, modifier = Modifier.testTag("settings_app_lock_button")) {
                        Icon(if (settings.appLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (settings.appLockEnabled) "Edit" else "Set")
                    }
                }
                if (settings.appLockEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Text("Auto-Relock After Leaving App", style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        AutoRelockTimeout.entries.forEach { t ->
                            FilterChip(
                                selected = settings.autoRelockTimeout == t,
                                onClick = { onAutoRelockChange(t) },
                                label = { Text(t.label.replace(" minute", "m").replace("Immediately", "Now"), maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Multiple Profiles + Per-Identity Lock
            SettingsSectionHeader("PROFILES & PER-PROFILE LOCK")
            SettingsCard {
                profiles.forEach { profile ->
                    val isActive = profile.id == activeProfileId
                    val pColor = accentColorFromKey(profile.colorKey)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSwitchProfile(profile) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(pColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = pColor, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name + if (isActive) " (Active)" else "",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isActive) pColor else CyberTextPrimary,
                            )
                            Text(
                                text = if (profile.lockEnabled) "Locked with own PIN" else "Unlocked",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberTextSecondary,
                            )
                        }
                        IconButton(onClick = { profileToLock = profile }) {
                            Icon(
                                if (profile.lockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "Configure profile lock",
                                tint = if (profile.lockEnabled) accent else CyberTextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (profile.id != 1L) {
                            IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete profile", tint = CyberDanger, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { showCreateProfileDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Separate Profile")
                }
            }

            // Emergency Kill Switch
            SettingsSectionHeader("EMERGENCY KILL SWITCH")
            SettingsCard(borderColor = CyberDanger.copy(alpha = 0.55f)) {
                SettingsToggleRow(
                    "Show Notification Kill Switch Bar",
                    "Keep a quick panic button in your notification shade",
                    settings.killSwitchNotificationEnabled,
                    onKillSwitchNotificationChange,
                )
                SettingsToggleRow(
                    "Also Clear Offline Pages & Downloads",
                    "Wipes saved files when Kill Switch triggers",
                    settings.killSwitchClearSaved,
                    onKillSwitchClearSavedChange,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onTriggerKillSwitch,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberDanger),
                    modifier = Modifier.fillMaxWidth().testTag("settings_kill_switch_button"),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("TRIGGER KILL SWITCH NOW", fontWeight = FontWeight.Bold)
                }
            }

            // Backup, Import & Export
            SettingsSectionHeader("BACKUP, IMPORT & EXPORT")
            SettingsCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onImportFile, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import")
                    }
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("JSON")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onExportHtml, modifier = Modifier.weight(1f)) { Text("Bookmarks HTML") }
                    OutlinedButton(onClick = onExportHosts, modifier = Modifier.weight(1f)) { Text("hosts.txt") }
                }
            }

            // APK Tools (System baseline requirement #28)
            SettingsSectionHeader("APP APK TOOLS")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Android, contentDescription = null, tint = accent)
                    Spacer(Modifier.width(10.dp))
                    Text("i2p Browser v$versionName (ARMv8+)", style = MaterialTheme.typography.titleSmall, color = CyberTextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onShareApk, modifier = Modifier.weight(1f).testTag("settings_share_apk_button")) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share APK")
                    }
                    OutlinedButton(onClick = onSaveApk, modifier = Modifier.weight(1f).testTag("settings_save_apk_button")) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save APK")
                    }
                }
            }

            // Mandatory Specifications List at the VERY END of Settings
            SettingsSectionHeader("SPECIFICATIONS USED")
            SettingsCard {
                BrowserCatalog.specifications.forEachIndexed { idx, spec ->
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(spec.name, style = MaterialTheme.typography.titleSmall, color = accent)
                        Text(spec.standard, style = MaterialTheme.typography.labelSmall, color = CyberTextPrimary)
                        Text(spec.summary, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
                    }
                    if (idx < BrowserCatalog.specifications.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAppLockDialog) {
        PinSetupDialog(
            title = "App Lock Settings",
            currentlyEnabled = settings.appLockEnabled,
            currentlyBiometric = settings.appLockBiometric,
            onDismiss = { showAppLockDialog = false },
            onSave = { enabled, pin, bio ->
                onConfigureAppLock(enabled, pin, bio)
                showAppLockDialog = false
            },
        )
    }

    profileToLock?.let { profile ->
        PinSetupDialog(
            title = "Lock '${profile.name}' Profile",
            currentlyEnabled = profile.lockEnabled,
            currentlyBiometric = profile.biometricAllowed,
            onDismiss = { profileToLock = null },
            onSave = { enabled, pin, bio ->
                onSetProfileLock(profile, enabled, pin, bio)
                profileToLock = null
            },
        )
    }

    if (showCreateProfileDialog) {
        var name by remember { mutableStateOf("") }
        var colorKey by remember { mutableStateOf("PINK") }
        AlertDialog(
            onDismissRequest = { showCreateProfileDialog = false },
            containerColor = CyberSurface1,
            title = { Text("Create Profile", color = CyberTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentColorOption.entries.forEach { opt ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(opt.toColor())
                                    .border(if (colorKey == opt.name) 2.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { colorKey = opt.name },
                            )
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showCreateProfileDialog = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = { onCreateProfile(name.ifBlank { "Work" }, colorKey); showCreateProfileDialog = false }) {
                    Text("Create", color = AmoledBlack, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SettingsCard(
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CyberSurface1),
        border = BorderStroke(1.dp, borderColor),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = CyberTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PinSetupDialog(
    title: String,
    currentlyEnabled: Boolean,
    currentlyBiometric: Boolean,
    onDismiss: () -> Unit,
    onSave: (enabled: Boolean, pin: String?, biometric: Boolean) -> Unit,
) {
    var enabled by remember { mutableStateOf(currentlyEnabled) }
    var biometric by remember { mutableStateOf(currentlyBiometric) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface1,
        title = { Text(title, color = CyberTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Lock", color = CyberTextPrimary)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (enabled) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                        label = { Text(if (currentlyEnabled) "New PIN (leave blank to keep)" else "PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Allow Fingerprint / Face", color = CyberTextPrimary)
                        Switch(checked = biometric, onCheckedChange = { biometric = it })
                    }
                }
                error?.let { Text(it, color = CyberDanger, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = {
                if (enabled && !currentlyEnabled && pin.length < 4) {
                    error = "Choose a PIN with at least 4 digits."
                } else if (enabled && pin.isNotEmpty() && pin.length < 4) {
                    error = "PIN must be at least 4 digits."
                } else {
                    onSave(enabled, pin.ifBlank { null }, biometric)
                }
            }) { Text("Save", color = AmoledBlack, fontWeight = FontWeight.Bold) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("guide_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                title = { Text("User Guide", style = MaterialTheme.typography.titleLarge, color = CyberTextPrimary) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrowserCatalog.userGuide.forEach { section ->
                SettingsCard {
                    Text(section.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(section.body, style = MaterialTheme.typography.bodyMedium, color = CyberTextPrimary)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
