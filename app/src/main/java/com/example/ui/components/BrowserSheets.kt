package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.I2pUrlPolicy
import com.example.core.JumpLinkInfo
import com.example.data.OrientationMode
import com.example.data.SecurityPreset
import com.example.data.SitePermission
import com.example.ui.BrowserTabState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberSurface2
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    tab: BrowserTabState,
    isBookmarked: Boolean,
    orientationMode: OrientationMode,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddReadingList: () -> Unit,
    onSaveOffline: () -> Unit,
    onReaderMode: () -> Unit,
    onFindInPage: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleForceDark: () -> Unit,
    onZoomChange: (Int) -> Unit,
    onToggleOrientation: () -> Unit,
    onShareQr: () -> Unit,
    onScanQr: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit,
    onBurnSession: () -> Unit,
    onKillSwitch: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface1,
        contentColor = CyberTextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MenuQuickBtn(Icons.Rounded.Add, "New Tab", Modifier.weight(1f)) { onDismiss(); onNewTab() }
                MenuQuickBtn(Icons.Rounded.VisibilityOff, "Private", Modifier.weight(1f)) { onDismiss(); onNewPrivateTab() }
                MenuQuickBtn(
                    if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    if (isBookmarked) "Saved" else "Bookmark",
                    Modifier.weight(1f),
                ) { onDismiss(); onToggleBookmark() }
                MenuQuickBtn(Icons.Rounded.LocalFireDepartment, "Burn", Modifier.weight(1f), tint = CyberDanger) {
                    onDismiss(); onBurnSession()
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(8.dp))

            MenuRow(Icons.Rounded.AutoStories, "Reader Mode", "Clean clutter-free text view") { onDismiss(); onReaderMode() }
            MenuRow(Icons.AutoMirrored.Rounded.MenuBook, "Add to Reading List", "Read this .i2p page later") { onDismiss(); onAddReadingList() }
            MenuRow(Icons.Rounded.SaveAlt, "Save Offline Copy", "Read without an active router") { onDismiss(); onSaveOffline() }
            MenuRow(Icons.Rounded.FindInPage, "Find in Page", "Search words on this page") { onDismiss(); onFindInPage() }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Desktop Site", style = MaterialTheme.typography.bodyLarge, color = CyberTextPrimary)
                }
                Switch(checked = tab.isDesktopMode, onCheckedChange = { onToggleDesktop() })
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Force Dark Mode", style = MaterialTheme.typography.bodyLarge, color = CyberTextPrimary)
                }
                Switch(checked = tab.isForceDark, onCheckedChange = { onToggleForceDark() })
            }

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Page Zoom", style = MaterialTheme.typography.bodyMedium, color = CyberTextSecondary)
                Text("${tab.zoomPercent}%", style = MaterialTheme.typography.labelMedium, color = accent)
            }
            Slider(
                value = tab.zoomPercent.toFloat(),
                onValueChange = { onZoomChange(it.roundToInt()) },
                valueRange = 75f..200f,
                steps = 4,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(6.dp))

            MenuRow(
                Icons.Rounded.ScreenRotation,
                "Switch Orientation (${orientationMode.label})",
                "Flip quickly between landscape and portrait",
            ) { onDismiss(); onToggleOrientation() }
            MenuRow(Icons.Rounded.QrCode2, "Share Link as QR Code", "Works fully offline") { onDismiss(); onShareQr() }
            MenuRow(Icons.Rounded.QrCodeScanner, "Scan .i2p QR Code", "Open an address from camera") { onDismiss(); onScanQr() }
            MenuRow(Icons.Rounded.Bookmarks, "Library & Addressbook", "Bookmarks, reading list, offline, history") { onDismiss(); onOpenLibrary() }
            MenuRow(Icons.Rounded.Download, "Downloads", "Files fetched over I2P") { onDismiss(); onOpenDownloads() }
            MenuRow(Icons.Rounded.Settings, "Settings & Specs", "Themes, router, lock, backups, APK tools") { onDismiss(); onOpenSettings() }
            MenuRow(Icons.Rounded.AutoStories, "User Guide", "Plain-English help") { onDismiss(); onOpenGuide() }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onDismiss(); onKillSwitch() },
                colors = ButtonDefaults.buttonColors(containerColor = CyberDanger),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("menu_kill_switch_button"),
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("EMERGENCY KILL SWITCH", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MenuQuickBtn(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = CyberSurface2,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.height(64.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = CyberTextPrimary)
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = CyberTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteShieldSheet(
    tab: BrowserTabState,
    globalPreset: SecurityPreset,
    existingPermission: SitePermission?,
    onDismiss: () -> Unit,
    onSavePermission: (SitePermission) -> Unit,
    onResetPermission: (String) -> Unit,
    onGlobalPresetChange: (SecurityPreset) -> Unit,
    onBurnSession: () -> Unit,
) {
    val host = remember(tab.url) { I2pUrlPolicy.extractHost(tab.url) }
    val hasSiteHost = host.isNotBlank() && tab.url.startsWith("http")
    var selectedPreset by remember(existingPermission) {
        mutableStateOf(existingPermission?.securityPreset ?: "INHERIT")
    }
    var allowJs by remember(existingPermission, globalPreset) {
        mutableStateOf(existingPermission?.allowJavaScript ?: globalPreset.allowJs)
    }
    var allowImages by remember(existingPermission) { mutableStateOf(existingPermission?.allowImages ?: true) }
    var allowCookies by remember(existingPermission) { mutableStateOf(existingPermission?.allowCookies ?: true) }
    var allowPopups by remember(existingPermission) { mutableStateOf(existingPermission?.allowPopups ?: false) }
    var blockTrackers by remember(existingPermission) { mutableStateOf(existingPermission?.blockTrackers ?: true) }
    var blockThirdParty by remember(existingPermission, globalPreset) {
        mutableStateOf(existingPermission?.blockThirdParty ?: globalPreset.blockThirdParty)
    }
    var forceDark by remember(existingPermission, tab.isForceDark) {
        mutableStateOf(existingPermission?.forceDark ?: tab.isForceDark)
    }
    var zoom by remember(existingPermission, tab.zoomPercent) {
        mutableStateOf(existingPermission?.zoomPercent ?: tab.zoomPercent)
    }

    val accent = MaterialTheme.colorScheme.primary
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface1,
        contentColor = CyberTextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy Shield", style = MaterialTheme.typography.titleLarge, color = CyberTextPrimary)
                    Text(
                        text = if (hasSiteHost) host else "Global browser defaults",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${tab.blockedCount} blocked",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberDanger,
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("Security Level", style = MaterialTheme.typography.labelLarge, color = CyberTextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecurityPreset.entries.forEach { preset ->
                    val isSelected = if (hasSiteHost) {
                        selectedPreset == preset.name
                    } else {
                        globalPreset == preset
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (hasSiteHost) {
                                selectedPreset = preset.name
                                allowJs = preset.allowJs
                                blockThirdParty = preset.blockThirdParty
                                blockTrackers = preset.blockTrackers
                            } else {
                                onGlobalPresetChange(preset)
                            }
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                text = globalPreset.summary,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary,
                modifier = Modifier.padding(top = 6.dp),
            )

            if (hasSiteHost) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(8.dp))
                ShieldToggleRow("Allow JavaScript", allowJs) { allowJs = it }
                ShieldToggleRow("Load Images", allowImages) { allowImages = it }
                ShieldToggleRow("Allow Site Cookies", allowCookies) { allowCookies = it }
                ShieldToggleRow("Allow Popups", allowPopups) { allowPopups = it }
                ShieldToggleRow("Block Trackers & External CDNs", blockTrackers) { blockTrackers = it }
                ShieldToggleRow("Block Third-Party Subresources", blockThirdParty) { blockThirdParty = it }
                ShieldToggleRow("Force Dark Mode", forceDark) { forceDark = it }

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Site Zoom", style = MaterialTheme.typography.bodyMedium, color = CyberTextSecondary)
                    Text("$zoom%", style = MaterialTheme.typography.labelMedium, color = accent)
                }
                Slider(value = zoom.toFloat(), onValueChange = { zoom = it.roundToInt() }, valueRange = 75f..200f, steps = 4)

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onResetPermission(host); onDismiss() },
                        modifier = Modifier.weight(1f),
                    ) { Text("Reset") }
                    Button(
                        onClick = {
                            onSavePermission(
                                SitePermission(
                                    host = host,
                                    securityPreset = selectedPreset,
                                    allowJavaScript = allowJs,
                                    allowImages = allowImages,
                                    allowCookies = allowCookies,
                                    allowPopups = allowPopups,
                                    blockTrackers = blockTrackers,
                                    blockThirdParty = blockThirdParty,
                                    forceDark = forceDark,
                                    zoomPercent = zoom,
                                ),
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Save Shield", color = AmoledBlack, fontWeight = FontWeight.Bold) }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { onDismiss(); onBurnSession() },
                border = BorderStroke(1.dp, CyberDanger),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = CyberDanger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Burn Session & Wipe Cookies", color = CyberDanger)
            }
        }
    }
}

@Composable
private fun ShieldToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CyberTextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun JumpLinkConfirmDialog(
    info: JumpLinkInfo,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberSurface1,
        title = { Text("Save I2P Address?", color = CyberTextPrimary) },
        text = {
            Column {
                Text(
                    "This jump link wants to add a new site to your local Addressbook before opening it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Text(info.hostname, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(
                    info.base64Destination.take(64) + if (info.base64Destination.length > 64) "…" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberTextSecondary,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Save & Open", color = AmoledBlack, fontWeight = FontWeight.Bold) }
        },
    )
}
