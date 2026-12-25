package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PublicOff
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.RouterProbeResult
import com.example.core.RouterStatus
import com.example.data.BookmarkEntity
import com.example.data.SecurityPreset
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberSurface2
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberWarning

@Composable
fun StartPageView(
    isPrivate: Boolean,
    routerProbe: RouterProbeResult,
    securityPreset: SecurityPreset,
    speedDial: List<BookmarkEntity>,
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit,
    onOpenConnectionHelper: () -> Unit,
    onOpenNewPrivateTab: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onCheckRouter: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val accent = MaterialTheme.colorScheme.primary
    val statusColor = when (routerProbe.status) {
        RouterStatus.CONNECTED -> CyberSuccess
        RouterStatus.CHECKING -> CyberWarning
        RouterStatus.DISCONNECTED, RouterStatus.KILLED -> CyberDanger
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
    ) {
        // Subtle horizon mesh hero art receding into pure AMOLED black
        Image(
            painter = painterResource(id = R.drawable.hero_i2p_mesh_1798226436696),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.TopCenter)
                .alpha(if (isPrivate) 0.25f else 0.42f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, AmoledBlack.copy(alpha = 0.72f), AmoledBlack),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))

            // Brand Title + Private Badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isPrivate) "PRIVATE .I2P" else "i2p BROWSER",
                    style = MaterialTheme.typography.displaySmall,
                    color = CyberTextPrimary,
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isPrivate) {
                    "Throwaway session • zero history • cleared when closed"
                } else {
                    "Private .i2p browsing • regular internet strictly blocked"
                },
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextSecondary,
            )

            Spacer(Modifier.height(16.dp))

            // Live Router Status Chip (tappable to open plain-English Connection Helper)
            Surface(
                onClick = onOpenConnectionHelper,
                color = CyberSurface1.copy(alpha = 0.92f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("start_router_status_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = routerProbe.detectedRouterLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.SettingsEthernet,
                        contentDescription = "Open connection helper",
                        tint = statusColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Smart .i2p Address & Search Card
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_search_input"),
                placeholder = {
                    Text(
                        text = "Enter .i2p address or search privately…",
                        color = CyberTextSecondary,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = accent)
                },
                trailingIcon = {
                    IconButton(onClick = onOpenQrScanner, modifier = Modifier.testTag("start_qr_scan_button")) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan QR code", tint = accent)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (query.isNotBlank()) onNavigate(query) }),
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = accent.copy(alpha = 0.45f),
                    focusedContainerColor = CyberSurface1,
                    unfocusedContainerColor = CyberSurface1,
                    focusedTextColor = CyberTextPrimary,
                    unfocusedTextColor = CyberTextPrimary,
                ),
            )

            Spacer(Modifier.height(14.dp))

            // Quick Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickStartTile(
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Private",
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("quick_private_button"),
                    onClick = onOpenNewPrivateTab,
                )
                QuickStartTile(
                    icon = Icons.Rounded.Bookmarks,
                    label = "Library",
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("quick_library_button"),
                    onClick = onOpenLibrary,
                )
                QuickStartTile(
                    icon = Icons.Rounded.Download,
                    label = "Downloads",
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("quick_downloads_button"),
                    onClick = onOpenDownloads,
                )
                QuickStartTile(
                    icon = Icons.Rounded.Refresh,
                    label = "Check",
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("quick_check_router_button"),
                    onClick = onCheckRouter,
                )
            }

            Spacer(Modifier.height(24.dp))

            // Protection Summary Strip
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shield: ${securityPreset.label} • Fail-Closed",
                            style = MaterialTheme.typography.titleSmall,
                            color = CyberTextPrimary,
                        )
                        Text(
                            text = "WebRTC off • Anti-fingerprint active • Zero clearnet fallback",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Speed Dial Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SPEED DIAL",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
                Text(
                    text = "${speedDial.size} sites",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberTextSecondary,
                )
            }

            Spacer(Modifier.height(10.dp))

            // Fixed-height grid inside scrollable column for crisp multi-form-factor polish
            val rows = ((speedDial.size + 1) / 2).coerceAtLeast(1)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                userScrollEnabled = false,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height((rows * 88).dp),
            ) {
                items(speedDial, key = { it.id }) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CyberSurface2),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .height(78.dp)
                            .clickable { onNavigate(item.url) }
                            .testTag("speed_dial_${item.id}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.url.removePrefix("http://").removePrefix("https://").trimEnd('/'),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickStartTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = CyberSurface2,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.height(66.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = CyberTextPrimary)
        }
    }
}

@Composable
fun BlockedClearnetView(
    blockedUrl: String?,
    reason: String?,
    modifier: Modifier = Modifier,
    onGoHome: () -> Unit,
    onOpenConnectionHelper: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CyberSurface1),
            border = BorderStroke(1.dp, CyberDanger),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.widthIn(max = 520.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.PublicOff, contentDescription = null, tint = CyberDanger, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("Blocked for Your Privacy", style = MaterialTheme.typography.headlineSmall, color = CyberTextPrimary)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = reason ?: "Only .i2p sites are allowed. Regular internet sites are strictly blocked so your identity never leaks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextSecondary,
                )
                if (!blockedUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = AmoledBlack,
                        border = BorderStroke(1.dp, CyberDanger.copy(alpha = 0.5f)),
                        shape = MaterialTheme.shapes.extraSmall,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = CyberDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = blockedUrl,
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberDanger,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenConnectionHelper, modifier = Modifier.weight(1f)) {
                        Text("Router Help")
                    }
                    Button(
                        onClick = onGoHome,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f).testTag("blocked_back_home_button"),
                    ) {
                        Text("Back Home", color = AmoledBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RouterOfflineView(
    routerProbe: RouterProbeResult,
    modifier: Modifier = Modifier,
    onCheckAgain: () -> Unit,
    onOpenConnectionHelper: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CyberSurface1),
            border = BorderStroke(1.dp, CyberWarning.copy(alpha = 0.8f)),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.widthIn(max = 520.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = CyberWarning, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("I2P Router Not Reachable", style = MaterialTheme.typography.headlineSmall, color = CyberTextPrimary)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "To protect your privacy, i2p Browser paused this page instead of using your normal internet connection. Open your I2P router app (like i2pd, Java I2P, or I2pk) and try again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = routerProbe.detectedRouterLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberWarning,
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenConnectionHelper, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Setup Help")
                    }
                    Button(
                        onClick = onCheckAgain,
                        modifier = Modifier.weight(1f).testTag("offline_retry_button"),
                    ) {
                        Text("Check Again", color = AmoledBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
