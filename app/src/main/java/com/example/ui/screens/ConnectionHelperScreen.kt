package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.core.RouterProbeResult
import com.example.core.RouterStatus
import com.example.data.BrowserSettings
import com.example.engine.ProxyApplyState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyberDanger
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.CyberSurface1
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionHelperScreen(
    settings: BrowserSettings,
    probe: RouterProbeResult,
    proxyState: ProxyApplyState,
    onBack: () -> Unit,
    onCheckNow: () -> Unit,
    onSaveConfig: (host: String, httpPort: Int, socksPort: Int, consolePort: Int, secondaryConsolePort: Int, allowConsole: Boolean) -> Unit,
) {
    BackHandler(onBack = onBack)

    var host by remember(settings.routerHost) { mutableStateOf(settings.routerHost) }
    var httpPort by remember(settings.routerHttpPort) { mutableStateOf(settings.routerHttpPort.toString()) }
    var socksPort by remember(settings.routerSocksPort) { mutableStateOf(settings.routerSocksPort.toString()) }
    var consolePort by remember(settings.routerConsolePort) { mutableStateOf(settings.routerConsolePort.toString()) }
    var i2pdPort by remember(settings.routerSecondaryConsolePort) { mutableStateOf(settings.routerSecondaryConsolePort.toString()) }
    var allowConsole by remember(settings.allowRouterConsole) { mutableStateOf(settings.allowRouterConsole) }

    val accent = MaterialTheme.colorScheme.primary
    val statusColor = when (probe.status) {
        RouterStatus.CONNECTED -> CyberSuccess
        RouterStatus.CHECKING -> CyberWarning
        RouterStatus.DISCONNECTED, RouterStatus.KILLED -> CyberDanger
    }

    Scaffold(
        containerColor = AmoledBlack,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AmoledBlack),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("helper_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CyberTextPrimary)
                    }
                },
                title = { Text("Router Connection Helper", style = MaterialTheme.typography.titleLarge, color = CyberTextPrimary) },
                actions = {
                    IconButton(onClick = onCheckNow, modifier = Modifier.testTag("helper_recheck_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Check router again", tint = accent)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                border = BorderStroke(1.dp, statusColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(statusColor))
                        Spacer(Modifier.width(10.dp))
                        Text(probe.detectedRouterLabel, style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    ProbeRow("HTTP Proxy (port ${settings.routerHttpPort})", probe.httpProxyReachable)
                    ProbeRow("SOCKS5 Proxy (port ${settings.routerSocksPort})", probe.socksProxyReachable)
                    ProbeRow("Java I2P / I2P+ Console (${settings.routerConsolePort})", probe.javaConsoleReachable)
                    ProbeRow("i2pd Web Console (${settings.routerSecondaryConsolePort})", probe.i2pdConsoleReachable)
                    Spacer(Modifier.height(8.dp))
                    Text("Engine Lock: ${proxyState.message}", style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Router, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Quick Setup (Plain English)", style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
                    }
                    Text("1. Install a separate I2P router app on your phone (like i2pd, Java I2P, or I2pk).", style = MaterialTheme.typography.bodyMedium, color = CyberTextSecondary)
                    Text("2. Open it and wait until it says it is running and connected.", style = MaterialTheme.typography.bodyMedium, color = CyberTextSecondary)
                    Text("3. Come back here and tap Check Again. i2p Browser never embeds its own router and never falls back to regular internet.", style = MaterialTheme.typography.bodyMedium, color = CyberTextSecondary)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = CyberSurface1),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("External Router Ports", style = MaterialTheme.typography.titleMedium, color = CyberTextPrimary)
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Loopback Host (127.0.0.1)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = httpPort, onValueChange = { httpPort = it }, label = { Text("HTTP Proxy") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = socksPort, onValueChange = { socksPort = it }, label = { Text("SOCKS5") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = consolePort, onValueChange = { consolePort = it }, label = { Text("Java Console") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = i2pdPort, onValueChange = { i2pdPort = it }, label = { Text("i2pd Console") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Local Router Console", style = MaterialTheme.typography.bodyMedium, color = CyberTextPrimary)
                            Text("Permit viewing 127.0.0.1 console pages inside the browser", style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
                        }
                        Switch(checked = allowConsole, onCheckedChange = { allowConsole = it })
                    }
                    Button(
                        onClick = {
                            onSaveConfig(
                                host,
                                httpPort.toIntOrNull() ?: 4444,
                                socksPort.toIntOrNull() ?: 4447,
                                consolePort.toIntOrNull() ?: 7657,
                                i2pdPort.toIntOrNull() ?: 7070,
                                allowConsole,
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("helper_save_button"),
                    ) {
                        Text("Save & Reconnect", color = AmoledBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ProbeRow(label: String, reachable: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CyberTextSecondary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (reachable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (reachable) CyberSuccess else CyberDanger,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                if (reachable) "Ready" else "Offline",
                style = MaterialTheme.typography.labelSmall,
                color = if (reachable) CyberSuccess else CyberDanger,
            )
        }
    }
}
