package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.CoupleStateEntity
import com.example.data.p2p.P2pSyncEngine
import com.example.data.p2p.PeerConnectionState
import com.example.data.p2p.PeerMode
import com.example.data.p2p.TunnelState
import com.example.data.p2p.TunnelStatus
import com.example.ui.components.LovoraCard
import com.example.ui.components.PresencePill

private const val PREFS_NAME = "lovora_pairing_prefs"
private const val KEY_CUSTOM_WEB_URL = "custom_web_url"

@Composable
fun ProfilePairingScreen(
    couple: CoupleStateEntity,
    peerState: PeerConnectionState,
    tunnelState: TunnelState,
    onHostSession: () -> Unit,
    onStartPublicTunnel: () -> Unit,
    onStopPublicTunnel: () -> Unit,
    onJoinPeer: (String, Int, String) -> Unit,
    onStartDiscovery: () -> Unit,
    onDisconnect: () -> Unit,
    onRegenerateCode: () -> Unit,
    onRefreshIp: () -> String,
    onUpdateMyProfile: (String, String) -> Unit,
    onUpdatePartnerName: (String) -> Unit,
    onUnlockPremium: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var customWebUrl by remember { mutableStateOf(prefs.getString(KEY_CUSTOM_WEB_URL, "").orEmpty()) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }

    var myName by remember(couple.myName) { mutableStateOf(couple.myName) }
    var myStatus by remember(couple.myStatusText) { mutableStateOf(couple.myStatusText) }
    var partnerName by remember(couple.partnerName) { mutableStateOf(couple.partnerName) }
    var joinInput by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf("") }
    var showUnlockConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Hosting proceeds regardless of notification permission result */ }

    val isHosting = peerState.mode == PeerMode.HOSTING || peerState.mode == PeerMode.CONNECTED
    val activeCode = couple.pairingCode

    val cleanCustomBase = customWebUrl.trim().trimEnd('/')
    val localWebUrl = if (peerState.localIp.isNotBlank() && peerState.localIp != "127.0.0.1" && peerState.localIp != "0.0.0.0") {
        "http://${peerState.localIp}:${peerState.webPort}/?code=$activeCode"
    } else ""
    val tunnelPairUrl = if (tunnelState.publicUrl.isNotBlank() &&
        tunnelState.publicUrl.startsWith("https://", ignoreCase = true)
    ) {
        "${tunnelState.publicUrl.trimEnd('/')}/?code=$activeCode"
    } else ""

    val singleShareUrl = when {
        cleanCustomBase.isNotBlank() -> "$cleanCustomBase/?code=$activeCode"
        tunnelPairUrl.isNotBlank() -> tunnelPairUrl
        else -> ""
    }

    var joinCodeManual by remember { mutableStateOf("") }
    var joinError by remember { mutableStateOf("") }

    val extractedJoinCode = remember(joinInput, joinCodeManual) {
        val raw = joinInput.trim()
        val match = Regex("""[?&]code=([A-Za-z0-9]{6})""").find(raw)
        val manual = joinCodeManual.trim().uppercase().filter { it.isLetterOrDigit() }
        when {
            match != null -> match.groupValues[1].uppercase()
            manual.length == 6 -> manual
            raw.length == 6 && raw.all { it.isLetterOrDigit() } -> raw.uppercase()
            else -> ""
        }
    }
    val looksLikeUrlOrIp = remember(joinInput) {
        val raw = joinInput.trim()
        P2pSyncEngine.isTunnelOrWebUrl(raw) || raw.contains(":")
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profile & Pairing",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "One shareable link with your room code",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PresencePill(
                        mode = peerState.mode,
                        partnerOnline = peerState.partnerOnline,
                        partnerName = couple.partnerName
                    )
                }
            }

            // Hero Watercolor Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_pairing_hero),
                        contentDescription = "Two hearts linked together across devices",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Live Status Strip
            item {
                LovoraCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    peerState.partnerOnline -> "Connected · Direct P2P Live"
                                    isHosting -> "Hosting · Direct P2P Link Ready"
                                    else -> "Private Direct P2P Room"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = peerState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // UNIFIED Single Shareable Link & Room Code Card
            item {
                LovoraCard(
                    containerColor = if (peerState.partnerOnline) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                    } else MaterialTheme.colorScheme.surface
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Link,
                            contentDescription = null,
                            tint = if (peerState.partnerOnline) {
                                MaterialTheme.colorScheme.secondary
                            } else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Shareable Room Link",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (tunnelState.status == TunnelStatus.CONNECTING || tunnelState.isReconnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Send this single direct P2P link with your room code so your partner can connect from any web browser or Android device — no login required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    // Unified Code + Single URL box
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isHosting) "ACTIVE ROOM CODE" else "YOUR ROOM CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = activeCode,
                                        style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 4.sp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row {
                                    if (!isHosting) {
                                        IconButton(onClick = {
                                            onRefreshIp()
                                            onRegenerateCode()
                                        }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "New room code")
                                        }
                                    }
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Lovora Code", activeCode))
                                        copiedNotice = "Copied code $activeCode"
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy room code")
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = if (singleShareUrl.isNotBlank()) {
                                            MaterialTheme.colorScheme.secondary
                                        } else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            singleShareUrl.isNotBlank() -> singleShareUrl
                                            tunnelState.status == TunnelStatus.ERROR ->
                                                "Public HTTPS link unavailable — tap Retry Public Link"
                                            tunnelState.status == TunnelStatus.CONNECTING || isHosting ->
                                                "Creating public HTTPS link for code $activeCode…"
                                            else ->
                                                "Tap Start Room & Link to generate a public HTTPS link"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when {
                                            singleShareUrl.isNotBlank() -> MaterialTheme.colorScheme.primary
                                            tunnelState.status == TunnelStatus.ERROR -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = if (singleShareUrl.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (copiedNotice.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = copiedNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Copy / Open / Share row when single URL exists
                    if (singleShareUrl.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Lovora Invite Link", singleShareUrl))
                                    copiedNotice = "Copied link to clipboard"
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_share_link_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(singleShareUrl)).apply {
                                            addCategory(Intent.CATEGORY_BROWSABLE)
                                        }
                                        context.startActivity(browserIntent)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_share_link_button")
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open link", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join me on Lovora! Open $singleShareUrl (room code: $activeCode)."
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Lovora Invite Link"))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_link_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    // Primary Start / Retry / Stop Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!isHosting) {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    onRefreshIp()
                                    onHostSession()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_room_and_link_button")
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Start Room & Link", maxLines = 1)
                            }
                        } else if (cleanCustomBase.isBlank() && tunnelState.status == TunnelStatus.ERROR) {
                            OutlinedButton(
                                onClick = onStartPublicTunnel,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("retry_tunnel_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry Public Link", maxLines = 1)
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = when {
                                            peerState.partnerOnline -> "Partner Live"
                                            tunnelState.isReconnecting -> "Reconnecting Link…"
                                            cleanCustomBase.isNotBlank() -> "Custom Link Ready"
                                            tunnelState.status == TunnelStatus.ACTIVE -> "Link Live"
                                            else -> "Starting Link…"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        if (isHosting) {
                            OutlinedButton(
                                onClick = {
                                    onDisconnect()
                                    onStopPublicTunnel()
                                },
                                modifier = Modifier.testTag("stop_room_button")
                            ) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = "Stop hosting", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop", maxLines = 1)
                            }
                        }
                    }

                    // Helper note + optional custom relay URL setting
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            cleanCustomBase.isNotBlank() ->
                                "Using your custom HTTPS relay URL. Your partner can connect directly to this phone with code $activeCode while hosting is live."
                            tunnelState.status == TunnelStatus.ERROR ->
                                "Public HTTPS relay couldn't connect right now. Tap Retry Public Link, or connect over the same Wi-Fi."
                            tunnelState.status == TunnelStatus.ACTIVE && tunnelState.providerName.contains("Pinggy", ignoreCase = true) ->
                                "Live public HTTPS link stays active while hosting (free Pinggy sessions run up to ~60 min). Tap Stop only when you're done."
                            singleShareUrl.isBlank() && isHosting ->
                                "Setting up an encrypted public HTTPS link so your partner never needs your IP address."
                            else ->
                                "Direct P2P hosting on this phone with room code $activeCode. Tap Stop only when you're done."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tunnelState.status == TunnelStatus.ERROR && cleanCustomBase.isBlank()) {
                            MaterialTheme.colorScheme.error
                        } else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showCustomUrlDialog = true },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            modifier = Modifier.testTag("custom_web_url_button")
                        ) {
                            Text(
                                text = if (cleanCustomBase.isNotBlank()) "Edit Relay URL" else "Custom Relay URL",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (tunnelState.status == TunnelStatus.ERROR && cleanCustomBase.isBlank() && localWebUrl.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Lovora Same-Wi-Fi Link", localWebUrl))
                                    copiedNotice = "Copied same-Wi-Fi link"
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text("Same-Wi-Fi Copy", style = MaterialTheme.typography.labelMedium)
                            }
                        } else if (isHosting && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                            context.getSystemService(PowerManager::class.java)
                                ?.isIgnoringBatteryOptimizations(context.packageName) == false
                        ) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        )
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("battery_opt_button")
                            ) {
                                Text("Allow Background", style = MaterialTheme.typography.labelMedium)
                            }
                        } else if (tunnelState.diagnostics.isNotBlank() || peerState.webHitStatus.isNotBlank()) {
                            Text(
                                text = listOf(peerState.webHitStatus, tunnelState.diagnostics)
                                    .filter { it.isNotBlank() }
                                    .firstOrNull()
                                    .orEmpty(),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.weight(1f).padding(start = 8.dp)
                            )
                        }
                    }
                }
            }

            // Unified Join Partner Card (accepts full URL with ?code= OR 6-char code)
            item {
                LovoraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Join Partner", style = MaterialTheme.typography.titleLarge)
                        }
                        FilledTonalButton(onClick = onStartDiscovery, modifier = Modifier.testTag("scan_peers_button")) {
                            Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (peerState.isDiscovering) "Scanning" else "Scan")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Paste your partner's full invite link (with ?code=), enter their host address and 6-character code, or scan nearby Wi-Fi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = joinInput,
                            onValueChange = {
                                joinInput = it
                                joinError = ""
                            },
                            label = { Text("Paste link or host:port") },
                            placeholder = { Text("https://…/?code=ABC123") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("join_input")
                        )
                        Button(
                            onClick = {
                                val raw = joinInput.trim()
                                val code = extractedJoinCode
                                if (!looksLikeUrlOrIp) {
                                    joinError = "Paste the full invite link (https://…/?code=ABC123) or tap Scan for nearby Wi-Fi."
                                    return@Button
                                }
                                if (code.length != 6) {
                                    joinError = "Enter the 6-character room code too."
                                    return@Button
                                }
                                val parsed = runCatching { Uri.parse(raw) }.getOrNull()
                                val hostParam = parsed?.getQueryParameter("host").orEmpty()
                                when {
                                    hostParam.isNotBlank() && P2pSyncEngine.isTunnelOrWebUrl(hostParam) ->
                                        onJoinPeer(hostParam, 443, code)
                                    hostParam.contains(":") -> {
                                        val parts = hostParam.split(":")
                                        val ip = parts.getOrNull(0).orEmpty()
                                        val port = parts.getOrNull(1)?.toIntOrNull() ?: 45821
                                        if (ip.isNotBlank()) onJoinPeer(ip, port, code)
                                    }
                                    P2pSyncEngine.isTunnelOrWebUrl(raw) -> {
                                        val base = if (parsed != null && !parsed.host.isNullOrBlank()) {
                                            val p = if (parsed.port > 0) ":${parsed.port}" else ""
                                            "${parsed.scheme ?: "https"}://${parsed.host}$p"
                                        } else raw
                                        onJoinPeer(base, parsed?.port?.takeIf { it > 0 } ?: 443, code)
                                    }
                                    raw.contains(":") -> {
                                        val clean = raw.substringBefore("?").substringAfter("://").substringBefore("/")
                                        val parts = clean.split(":")
                                        val ip = parts.getOrNull(0).orEmpty()
                                        val port = parts.getOrNull(1)?.toIntOrNull() ?: 45821
                                        if (ip.isNotBlank()) onJoinPeer(ip, port, code)
                                    }
                                }
                                joinInput = ""
                                joinCodeManual = ""
                                joinError = ""
                            },
                            enabled = looksLikeUrlOrIp && extractedJoinCode.length == 6,
                            modifier = Modifier.testTag("join_partner_button")
                        ) { Text("Join") }
                    }
                    if (looksLikeUrlOrIp && extractedJoinCode.length != 6) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = joinCodeManual,
                            onValueChange = { joinCodeManual = it.uppercase().take(6) },
                            label = { Text("6-character room code") },
                            placeholder = { Text("ABC123") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("join_code_input")
                        )
                    }
                    if (joinError.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = joinError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (peerState.discoveredPeers.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Nearby Lovora Hosts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        peerState.discoveredPeers.forEach { peer ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(peer.serviceName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${peer.hostIp}:${peer.port}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(onClick = {
                                        val hint = peer.codeHint.ifBlank { activeCode }
                                        onJoinPeer(peer.hostIp, peer.port, hint)
                                    }) { Text("Pair") }
                                }
                            }
                        }
                    }
                }
            }

            // Personal & Couple Profile
            item {
                LovoraCard {
                    Text("Your Profile", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = myName,
                        onValueChange = { myName = it },
                        label = { Text("Your display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = myStatus,
                        onValueChange = { myStatus = it },
                        label = { Text("Live mood / status") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = partnerName,
                        onValueChange = { partnerName = it },
                        label = { Text("Partner nickname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onUpdateMyProfile(myName, myStatus)
                                onUpdatePartnerName(partnerName)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save Profile") }
                        if (!couple.isPremium) {
                            FilledTonalButton(onClick = { showUnlockConfirm = true }) {
                                Text("Unlock Plus (20)")
                            }
                        }
                    }
                }
            }

            // About & Privacy Card
            item {
                LovoraCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("About & Privacy · Lovora v1.0", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Your couple data stays on your devices and syncs directly peer-to-peer over your local Wi-Fi or an encrypted HTTPS tunnel. No cloud database, login, ads, or analytics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCustomUrlDialog) {
        var draftUrl by remember { mutableStateOf(customWebUrl) }
        AlertDialog(
            onDismissRequest = { showCustomUrlDialog = false },
            title = { Text("Custom Relay URL") },
            text = {
                Column {
                    Text(
                        "Optional: if you run your own HTTPS domain or reverse proxy forwarding to this phone's port 45822, paste it below. Lovora appends ?code=$activeCode automatically.\n\nLeave blank to use the built-in automatic public HTTPS link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        label = { Text("https://your-relay.example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cleaned = draftUrl.trim().substringBefore("?").trimEnd('/')
                    val valid = cleaned.isBlank() ||
                        cleaned.startsWith("https://", ignoreCase = true) ||
                        cleaned.startsWith("http://", ignoreCase = true)
                    if (valid) {
                        customWebUrl = cleaned
                        prefs.edit().putString(KEY_CUSTOM_WEB_URL, cleaned).apply()
                    }
                    showCustomUrlDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (customWebUrl.isNotBlank()) {
                        TextButton(onClick = {
                            customWebUrl = ""
                            prefs.edit().remove(KEY_CUSTOM_WEB_URL).apply()
                            showCustomUrlDialog = false
                        }) { Text("Use Auto Link") }
                    }
                    TextButton(onClick = { showCustomUrlDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    if (showUnlockConfirm) {
        val canAfford = couple.gemBalance >= 20
        AlertDialog(
            onDismissRequest = { showUnlockConfirm = false },
            title = { Text("Unlock Plus Decks?") },
            text = {
                Text(
                    if (canAfford) {
                        "Spend 20 gems to unlock Would You Rather & Deep Questions permanently for both partners? (Balance: ${couple.gemBalance} gems)"
                    } else {
                        "You need 20 gems to unlock Plus decks. Answer daily questions together to earn +10 gems (Balance: ${couple.gemBalance} gems)."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnlockConfirm = false
                        onUnlockPremium()
                    },
                    enabled = canAfford,
                    modifier = Modifier.testTag("profile_confirm_unlock_plus_button")
                ) { Text("Unlock (20 gems)") }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
