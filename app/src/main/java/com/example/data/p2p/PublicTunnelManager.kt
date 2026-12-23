package com.example.data.p2p

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import com.jcraft.jsch.ChannelShell
import com.jcraft.jsch.JSch
import com.jcraft.jsch.KeyPair
import com.jcraft.jsch.Session
import com.jcraft.jsch.SocketFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

enum class TunnelStatus {
    OFF,
    CONNECTING,
    ACTIVE,
    ERROR
}

data class TunnelState(
    val status: TunnelStatus = TunnelStatus.OFF,
    val publicUrl: String = "",
    val providerName: String = "",
    val message: String = "Tap Start Room & Link to generate a shareable HTTPS URL",
    val diagnostics: String = "",
    val isReconnecting: Boolean = false
)

private data class TunnelProvider(
    val name: String,
    val user: String,
    val host: String,
    val port: Int,
    val remoteBindPort: Int,
    val urlRegex: Regex,
    val requiresRsaKey: Boolean = false
)

/**
 * Opens a zero-signup encrypted HTTPS/WSS reverse tunnel straight to this Android phone's
 * EmbeddedWebServer (127.0.0.1:<localWebPort>).
 *
 * Real-device hardening:
 * - IPv4-first SSH SocketFactory with TCP_NODELAY & SO_KEEPALIVE (avoids dual-stack IPv6 hangs)
 * - ConnectivityManager.NetworkCallback detects Wi-Fi <-> Cellular handoffs immediately
 * - Never kills a healthy SSH tunnel on carrier DNS lag / loopback hairpin probe timeouts
 * - Cooldowns auth-failing providers (e.g. Serveo anonymous key rejection) to stop UI churn
 * - Gentle keepalive (25s * 6) matching Pinggy guidance for mobile NATs & VoWiFi jitter
 */
class PublicTunnelManager(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private val _state = MutableStateFlow(TunnelState())
    val state: StateFlow<TunnelState> = _state.asStateFlow()

    @Volatile
    private var session: Session? = null

    @Volatile
    private var channel: ChannelShell? = null

    private var tunnelJob: Job? = null
    private var lastKnownProviderIndex: Int = 0
    private val providerCooldownUntil = ConcurrentHashMap<String, Long>()

    private val networkChangedFlag = AtomicBoolean(false)
    private val activeNetworkHandle = AtomicLong(-1L)
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Prioritize long-lived anonymous relays first:
    // - Pinggy (port 443): works behind strict mobile carriers, up to 60 min free session
    // - localhost.run (port 22): anonymous nokey relay with zero auth setup
    // - Serveo (port 443 / 22): fallback using ED25519 device key (cooled down on auth fail)
    private val providers = listOf(
        TunnelProvider(
            name = "Pinggy",
            user = "anonymous",
            host = "free.pinggy.io",
            port = 443,
            remoteBindPort = 0,
            urlRegex = Regex("""https://[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.(?:pinggy(?:-free)?\.link|free\.pinggy\.online)""")
        ),
        TunnelProvider(
            name = "Pinggy (Alt)",
            user = "anonymous",
            host = "a.pinggy.io",
            port = 443,
            remoteBindPort = 0,
            urlRegex = Regex("""https://[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.(?:pinggy(?:-free)?\.link|free\.pinggy\.online)""")
        ),
        TunnelProvider(
            name = "localhost.run",
            user = "nokey",
            host = "localhost.run",
            port = 22,
            remoteBindPort = 80,
            urlRegex = Regex("""https://[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.(?:lhr\.life|lhrtunnel\.link)""")
        ),
        TunnelProvider(
            name = "Serveo (443)",
            user = "anonymous",
            host = "serveo.net",
            port = 443,
            remoteBindPort = 80,
            urlRegex = Regex("""https://[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.(?:serveo\.net|serveousercontent\.com)"""),
            requiresRsaKey = true
        ),
        TunnelProvider(
            name = "Serveo",
            user = "anonymous",
            host = "serveo.net",
            port = 22,
            remoteBindPort = 80,
            urlRegex = Regex("""https://[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.(?:serveo\.net|serveousercontent\.com)"""),
            requiresRsaKey = true
        )
    )

    fun start(
        localWebPort: Int,
        hasRecentClientTraffic: () -> Boolean = { false },
        onTunnelActive: (String, String) -> Unit = { _, _ -> }
    ) {
        // Avoid tearing down an already running tunnel or reconnect loop if start() is called redundantly
        if (tunnelJob?.isActive == true && _state.value.status != TunnelStatus.ERROR) {
            return
        }
        stop()
        providerCooldownUntil.clear()
        registerNetworkCallback()

        _state.value = TunnelState(
            status = TunnelStatus.CONNECTING,
            publicUrl = "",
            providerName = "",
            message = "Generating your public HTTPS link…",
            isReconnecting = false
        )

        tunnelJob = scope.launch(Dispatchers.IO) {
            if (!isLocalServerReachable(localWebPort)) {
                _state.value = TunnelState(
                    status = TunnelStatus.ERROR,
                    publicUrl = "",
                    providerName = "",
                    message = "Local host server is not responding on port $localWebPort. Tap Retry."
                )
                unregisterNetworkCallback()
                return@launch
            }

            var backoffMs = INITIAL_BACKOFF_MS
            var reconnectCycle = 0
            var nextStartIndex = lastKnownProviderIndex.coerceIn(providers.indices)

            try {
                while (isActive) {
                    if (!hasInternetConnection()) {
                        _state.update {
                            it.copy(
                                status = if (it.publicUrl.isNotBlank()) TunnelStatus.ACTIVE else TunnelStatus.CONNECTING,
                                isReconnecting = true,
                                message = "Waiting for internet connection…",
                                diagnostics = "Offline — keeping host running locally"
                            )
                        }
                        delay(3_000L)
                        continue
                    }

                    networkChangedFlag.set(false)
                    val now = System.currentTimeMillis()
                    val notes = mutableListOf<String>()
                    var lastError = "Relay unavailable"
                    var droppedAfterActive = false
                    var wasStableSession = false

                    val orderedProviders = buildList {
                        val startIdx = nextStartIndex.coerceIn(providers.indices)
                        for (offset in providers.indices) {
                            val idx = (startIdx + offset) % providers.size
                            val provider = providers[idx]
                            val cooldown = providerCooldownUntil[provider.name] ?: 0L
                            if (now >= cooldown) {
                                add(provider to idx)
                            }
                        }
                    }.ifEmpty {
                        // If every provider is on cooldown, retry the preferred ones cleanly
                        providers.take(3).mapIndexed { idx, p -> p to idx }
                    }

                    for ((provider, originalIndex) in orderedProviders) {
                        if (!isActive) return@launch
                        val hasExistingUrl = _state.value.publicUrl.isNotBlank()
                        // Keep UI calm during reconnects — don't spam state flips across every fallback
                        if (!hasExistingUrl || reconnectCycle == 0) {
                            _state.update {
                                it.copy(
                                    status = if (hasExistingUrl) TunnelStatus.ACTIVE else TunnelStatus.CONNECTING,
                                    isReconnecting = hasExistingUrl,
                                    providerName = provider.name,
                                    message = if (!hasExistingUrl) {
                                        "Connecting via ${provider.name}…"
                                    } else {
                                        "Restoring public link via ${provider.name}…"
                                    },
                                    diagnostics = notes.takeLast(1).joinToString(" · ")
                                )
                            }
                        } else {
                            _state.update {
                                it.copy(
                                    isReconnecting = true,
                                    message = "Restoring public link via ${provider.name}…",
                                    diagnostics = notes.takeLast(1).joinToString(" · ")
                                )
                            }
                        }

                        val outcome = tryProvider(
                            provider = provider,
                            localWebPort = localWebPort,
                            notes = notes,
                            hadPreviousUrl = hasExistingUrl,
                            onActive = { url ->
                                onTunnelActive(url, provider.name)
                            },
                            isCancelled = { !isActive }
                        ) { err ->
                            val friendly = friendlyError(err)
                            lastError = friendly
                            notes.add("${provider.name}: $friendly")
                            if (friendly == "key rejected") {
                                providerCooldownUntil[provider.name] = System.currentTimeMillis() + AUTH_COOLDOWN_MS
                            }
                        }
                        cleanupHandles()

                        if (outcome.status == ProviderOutcomeStatus.DROPPED_AFTER_ACTIVE) {
                            droppedAfterActive = true
                            reconnectCycle++
                            val uptimeSec = (outcome.activeDurationMs / 1000L).coerceAtLeast(0L)
                            val dropNote = "${provider.name} dropped after ${uptimeSec}s (${friendlyError(outcome.reason)})"
                            Log.w(TAG, dropNote)
                            notes.add(dropNote)
                            if (outcome.activeDurationMs >= MIN_STABLE_SESSION_MS) {
                                lastKnownProviderIndex = originalIndex
                                nextStartIndex = originalIndex
                                wasStableSession = true
                            } else if (provider.name.startsWith("Pinggy")) {
                                // Stay on Pinggy family (free.pinggy.io <-> a.pinggy.io) before falling back to port 22
                                nextStartIndex = if (originalIndex == 0) 1 else 0
                            } else {
                                nextStartIndex = (originalIndex + 1) % providers.size
                            }
                            break
                        }
                    }

                    if (!isActive) return@launch

                    if (droppedAfterActive) {
                        val waitMs = if (wasStableSession || networkChangedFlag.getAndSet(false)) {
                            backoffMs = INITIAL_BACKOFF_MS
                            INITIAL_BACKOFF_MS
                        } else {
                            val current = backoffMs
                            backoffMs = (backoffMs * 2).coerceAtMost(MAX_BACKOFF_MS)
                            current
                        }
                        delay(waitMs)
                    } else {
                        _state.value = TunnelState(
                            status = TunnelStatus.ERROR,
                            publicUrl = "",
                            providerName = "",
                            message = "Public relay unavailable ($lastError). Tap Retry or connect over Same Wi-Fi.",
                            diagnostics = notes.takeLast(1).joinToString(" · "),
                            isReconnecting = false
                        )
                        return@launch
                    }
                }
            } finally {
                unregisterNetworkCallback()
            }
        }
    }

    private enum class ProviderOutcomeStatus {
        FAILED,
        DROPPED_AFTER_ACTIVE
    }

    private data class ProviderOutcome(
        val status: ProviderOutcomeStatus,
        val activeDurationMs: Long = 0L,
        val reason: String = ""
    )

    private fun tryProvider(
        provider: TunnelProvider,
        localWebPort: Int,
        notes: MutableList<String>,
        hadPreviousUrl: Boolean,
        onActive: (String) -> Unit,
        isCancelled: () -> Boolean,
        onError: (String) -> Unit
    ): ProviderOutcome {
        var activeUrl = ""
        var activeStartedAt = 0L
        return try {
            val jsch = JSch()
            if (provider.requiresRsaKey) {
                val (privFile, pubFile) = ensureDeviceKeyPairFiles()
                jsch.addIdentity(privFile.absolutePath, pubFile.absolutePath, null)
            }
            val s = jsch.getSession(provider.user, provider.host, provider.port)
            session = s
            s.setPassword("")
            s.userInfo = AnonymousUserInfo
            s.setSocketFactory(FastIpv4SocketFactory)
            s.setConfig(Properties().apply {
                put("StrictHostKeyChecking", "no")
                put(
                    "PreferredAuthentications",
                    if (provider.requiresRsaKey) {
                        "publickey,keyboard-interactive,password,none"
                    } else {
                        "none,password,keyboard-interactive"
                    }
                )
                put("PubkeyAcceptedAlgorithms", "ssh-ed25519,rsa-sha2-256,rsa-sha2-512,ecdsa-sha2-nistp256")
                put("MaxAuthTries", "3")
                put("TCPKeepAlive", "yes")
                put("Compression", "no")
            })
            // In JSch, setServerAliveInterval() also configures SO_TIMEOUT so the reader loop
            // wakes up periodically to emit SSH keepalive packets. Do NOT overwrite timeout to 0.
            // 25s * 6 = tolerates 150s of transient mobile radio jitter while keeping carrier NAT open.
            s.setServerAliveInterval(25_000)
            s.setServerAliveCountMax(6)
            s.connect(15_000)

            // Match OpenSSH `-R <remotePort>:127.0.0.1:<localWebPort>` wire format
            s.setPortForwardingR("", provider.remoteBindPort, "127.0.0.1", localWebPort)
            Log.d(TAG, "${provider.name}: remote forward ${provider.remoteBindPort} -> 127.0.0.1:$localWebPort")

            val ch = s.openChannel("shell") as ChannelShell
            channel = ch
            ch.setPty(true)
            ch.setPtyType("dumb")
            val input = ch.inputStream
            val errInput = ch.extInputStream
            ch.connect(15_000)

            val buffer = ByteArray(1024)
            val collected = ByteArrayOutputStream()
            val rejectedUrls = mutableSetOf<String>()
            val startedAt = System.currentTimeMillis()
            val maxWaitMs = 20_000L
            var dropReason = "relay closed connection"

            while (s.isConnected && !isCancelled()) {
                val shellOpen = !ch.isClosed
                if (!shellOpen && activeUrl.isEmpty()) {
                    dropReason = "shell closed early"
                    break
                }

                // Always drain PTY stdout/stderr so the SSH channel buffer never fills and stalls
                var readAny = false
                if (shellOpen) {
                    try {
                        while (input.available() > 0) {
                            val n = input.read(buffer)
                            if (n > 0) {
                                if (activeUrl.isEmpty() && collected.size() < 16_384) {
                                    collected.write(buffer, 0, n)
                                }
                                readAny = true
                            }
                        }
                        while (errInput.available() > 0) {
                            val n = errInput.read(buffer)
                            if (n > 0) {
                                if (activeUrl.isEmpty() && collected.size() < 16_384) {
                                    collected.write(buffer, 0, n)
                                }
                                readAny = true
                            }
                        }
                    } catch (io: IOException) {
                        if (activeUrl.isEmpty()) {
                            dropReason = io.message ?: "stream closed"
                            break
                        }
                    }
                }

                if (readAny && activeUrl.isEmpty()) {
                    val clean = stripAnsi(collected.toString(Charsets.UTF_8.name()))
                    Log.d(TAG, "${provider.name} banner: ${clean.takeLast(320)}")
                    val candidate = provider.urlRegex
                        .findAll(clean)
                        .map { it.value.trimEnd('/') }
                        .firstOrNull { !isExcludedUrl(it) && it !in rejectedUrls }

                    if (candidate != null) {
                        val checkResult = verifyPublicTunnel(candidate, isCancelled)
                        when (checkResult) {
                            is ProbeResult.Verified, is ProbeResult.Inconclusive -> {
                                if (!s.isConnected || isCancelled()) {
                                    dropReason = "relay closed during verify"
                                    break
                                }
                                activeUrl = candidate
                                activeStartedAt = System.currentTimeMillis()
                                collected.reset()
                                val note = when {
                                    hadPreviousUrl -> "${provider.name}: refreshed link"
                                    checkResult is ProbeResult.Inconclusive -> "${provider.name}: tunnel open (DNS warming)"
                                    else -> "${provider.name}: connected"
                                }
                                _state.value = TunnelState(
                                    status = TunnelStatus.ACTIVE,
                                    publicUrl = candidate,
                                    providerName = provider.name,
                                    message = if (hadPreviousUrl) {
                                        "Link refreshed via ${provider.name} — share updated link"
                                    } else {
                                        "Live via ${provider.name}"
                                    },
                                    diagnostics = note,
                                    isReconnecting = false
                                )
                                onActive(candidate)
                            }
                            is ProbeResult.Rejected -> {
                                Log.w(TAG, "${provider.name} URL $candidate rejected: ${checkResult.reason}")
                                rejectedUrls.add(candidate)
                                onError(checkResult.reason)
                                return ProviderOutcome(ProviderOutcomeStatus.FAILED, reason = checkResult.reason)
                            }
                        }
                    }
                }

                if (activeUrl.isEmpty() && System.currentTimeMillis() - startedAt > maxWaitMs) {
                    onError("timeout")
                    return ProviderOutcome(ProviderOutcomeStatus.FAILED, reason = "timeout")
                }

                Thread.sleep(if (activeUrl.isNotEmpty()) 500L else 120L)
            }

            if (activeUrl.isNotEmpty() && !isCancelled()) {
                ProviderOutcome(
                    status = ProviderOutcomeStatus.DROPPED_AFTER_ACTIVE,
                    activeDurationMs = System.currentTimeMillis() - activeStartedAt,
                    reason = dropReason
                )
            } else if (!isCancelled()) {
                onError(dropReason)
                ProviderOutcome(ProviderOutcomeStatus.FAILED, reason = dropReason)
            } else {
                ProviderOutcome(ProviderOutcomeStatus.FAILED, reason = "cancelled")
            }
        } catch (e: Exception) {
            val err = e.message ?: "connection failed"
            Log.w(TAG, "${provider.name} failed: $err")
            if (activeUrl.isNotEmpty() && !isCancelled()) {
                ProviderOutcome(
                    status = ProviderOutcomeStatus.DROPPED_AFTER_ACTIVE,
                    activeDurationMs = System.currentTimeMillis() - activeStartedAt,
                    reason = err
                )
            } else {
                onError(err)
                ProviderOutcome(ProviderOutcomeStatus.FAILED, reason = err)
            }
        }
    }

    /**
     * SocketFactory for JSch with TCP_NODELAY and SO_KEEPALIVE enabled while letting
     * Android's OS network stack choose IPv4 or IPv6/NAT64 (required on IPv6-only mobile carriers).
     */
    private object FastIpv4SocketFactory : SocketFactory {
        override fun createSocket(host: String, port: Int): Socket {
            return Socket().apply {
                tcpNoDelay = true
                keepAlive = true
                connect(InetSocketAddress(host, port), 15_000)
            }
        }

        override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()
        override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()
    }

    private object AnonymousUserInfo : com.jcraft.jsch.UserInfo {
        override fun getPassphrase(): String = ""
        override fun getPassword(): String = ""
        override fun promptPassword(message: String?): Boolean = true
        override fun promptPassphrase(message: String?): Boolean = true
        override fun promptYesNo(message: String?): Boolean = true
        override fun showMessage(message: String?) {}
    }

    private fun ensureDeviceKeyPairFiles(): Pair<File, File> {
        val privFile = File(context.filesDir, "lovora_host_ed25519")
        val pubFile = File(context.filesDir, "lovora_host_ed25519.pub")
        if (!privFile.exists() || !pubFile.exists() || privFile.length() == 0L) {
            val kpair = runCatching {
                KeyPair.genKeyPair(JSch(), KeyPair.ED25519)
            }.getOrElse {
                KeyPair.genKeyPair(JSch(), KeyPair.RSA, 2048)
            }
            kpair.writePrivateKey(privFile.absolutePath)
            kpair.writePublicKey(pubFile.absolutePath, "lovora-host")
            kpair.dispose()
        }
        return privFile to pubFile
    }

    private sealed interface ProbeResult {
        data object Verified : ProbeResult
        data class Inconclusive(val reason: String) : ProbeResult
        data class Rejected(val reason: String) : ProbeResult
    }

    private fun verifyPublicTunnel(baseUrl: String, isCancelled: () -> Boolean): ProbeResult {
        runCatching { Thread.sleep(900L) }
        var lastHttpError: Int? = null
        var lastNetworkErr: String? = null

        val delays = longArrayOf(1_200L, 2_000L)
        repeat(3) { attempt ->
            if (isCancelled()) return ProbeResult.Rejected("cancelled")
            val (code, errName) = probeSingle(baseUrl, "/api/ping", "\"Lovora\"")
            when {
                code == 200 && errName == null -> {
                    Log.d(TAG, "Verified $baseUrl (/api/ping) -> HTTP 200")
                    return ProbeResult.Verified
                }
                code != null -> {
                    lastHttpError = code
                }
                else -> {
                    lastNetworkErr = errName ?: "network"
                }
            }
            if (attempt < delays.size) {
                runCatching { Thread.sleep(delays[attempt]) }
            }
        }

        // Only reject on definitive client/auth HTTP errors (400-404, 500).
        // Carrier DNS lag, hairpin NAT timeouts, and transient 502/503/504 edge warmup
        // responses must NOT kill a live, authenticated SSH tunnel.
        val http = lastHttpError
        return if (http != null && http in 400..500 && http != 408 && http != 429) {
            ProbeResult.Rejected("HTTP $http")
        } else {
            val detail = http?.let { "HTTP $it" } ?: lastNetworkErr ?: "timeout"
            Log.w(TAG, "Probe inconclusive for $baseUrl ($detail) — keeping live SSH tunnel")
            ProbeResult.Inconclusive(detail)
        }
    }

    private fun probeSingle(baseUrl: String, path: String, expectedBodySnippet: String): Pair<Int?, String?> {
        val target = "${baseUrl.trimEnd('/')}$path"
        val req = Request.Builder()
            .url(target)
            .get()
            .addHeader("ngrok-skip-browser-warning", "true")
            .addHeader("X-Pinggy-No-Screen", "1")
            .addHeader("Cache-Control", "no-cache")
            .build()

        return try {
            probeClient.newCall(req).execute().use { resp ->
                val code = resp.code
                val body = resp.body?.string().orEmpty()
                if (code == 200 && body.contains(expectedBodySnippet)) {
                    200 to null
                } else {
                    code to "HTTP $code"
                }
            }
        } catch (e: Exception) {
            null to e.javaClass.simpleName
        }
    }

    private fun registerNetworkCallback() {
        unregisterNetworkCallback()
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            activeNetworkHandle.set(cm.activeNetwork?.networkHandle ?: -1L)
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    activeNetworkHandle.set(network.networkHandle)
                    // Never disconnect a live SSH session on onAvailable — Android fires this
                    // during harmless Wi-Fi/VoWiFi/Private-DNS transitions even when the socket is healthy.
                }

                override fun onLost(network: Network) {
                    if (activeNetworkHandle.get() == network.networkHandle) {
                        activeNetworkHandle.set(-1L)
                        networkChangedFlag.set(true)
                    }
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        }
    }

    private fun unregisterNetworkCallback() {
        val cb = networkCallback ?: return
        networkCallback = null
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            cm.unregisterNetworkCallback(cb)
        }
    }

    private fun hasInternetConnection(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    private fun friendlyError(raw: String): String {
        val lower = raw.lowercase()
        return when {
            "auth fail" in lower || "publickey" in lower -> "key rejected"
            "timeout" in lower || "timed out" in lower -> "timed out"
            "unknownhost" in lower -> "offline"
            "refused" in lower -> "port blocked"
            "reset" in lower || "closed" in lower -> "disconnected"
            else -> raw.take(28)
        }
    }

    private fun isLocalServerReachable(port: Int): Boolean {
        return runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress("127.0.0.1", port), 1_500)
                true
            }
        }.getOrDefault(false)
    }

    fun stop() {
        tunnelJob?.cancel()
        tunnelJob = null
        unregisterNetworkCallback()
        cleanupHandles()
        _state.value = TunnelState(
            status = TunnelStatus.OFF,
            publicUrl = "",
            providerName = "",
            message = "Tap Start Room & Link to generate a shareable HTTPS URL",
            diagnostics = "",
            isReconnecting = false
        )
    }

    private fun cleanupHandles() {
        runCatching { channel?.disconnect() }
        runCatching { session?.disconnect() }
        channel = null
        session = null
    }

    private fun isExcludedUrl(url: String): Boolean {
        val host = url
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .lowercase()
        if (host in EXCLUDED_APEX_DOMAINS) return true
        return EXCLUDED_HOST_SUBSTRINGS.any { host.startsWith(it) || host.contains(".$it") }
    }

    private fun stripAnsi(text: String): String =
        text.replace(ANSI_REGEX, "")

    companion object {
        private const val TAG = "LovoraTunnel"
        private const val INITIAL_BACKOFF_MS = 3_000L
        private const val MAX_BACKOFF_MS = 30_000L
        private const val MIN_STABLE_SESSION_MS = 30_000L
        private const val AUTH_COOLDOWN_MS = 5 * 60_000L
        private val ANSI_REGEX = Regex("""\u001B\[[0-9;?]*[ -/]*[@-~]""")
        private val EXCLUDED_APEX_DOMAINS = setOf(
            "localhost.run",
            "lhr.life",
            "lhrtunnel.link",
            "pinggy.io",
            "pinggy.link",
            "pinggy-free.link",
            "pinggy.online",
            "free.pinggy.online",
            "serveo.net",
            "serveousercontent.com"
        )
        private val EXCLUDED_HOST_SUBSTRINGS = listOf(
            "dashboard.",
            "admin.",
            "docs.",
            "login.",
            "signup.",
            "register.",
            "www.",
            "blog.",
            "twitter.",
            "status.",
            "api."
        )
    }
}
