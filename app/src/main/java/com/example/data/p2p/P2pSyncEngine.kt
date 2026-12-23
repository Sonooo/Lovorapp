package com.example.data.p2p

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

enum class PeerMode {
    SOLO,
    HOSTING,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class DiscoveredPeer(
    val serviceName: String,
    val hostIp: String,
    val port: Int,
    val codeHint: String
)

data class PeerConnectionState(
    val mode: PeerMode = PeerMode.SOLO,
    val localIp: String = "0.0.0.0",
    val hostPort: Int = P2pSyncEngine.DEFAULT_PORT,
    val webPort: Int = EmbeddedWebServer.DEFAULT_WEB_PORT,
    val partnerAddress: String = "",
    val partnerName: String = "",
    val partnerOnline: Boolean = false,
    val isWebPartner: Boolean = false,
    val isDiscovering: Boolean = false,
    val discoveredPeers: List<DiscoveredPeer> = emptyList(),
    val lastSyncTimestamp: Long = 0L,
    val statusMessage: String = "Local-first mode — host or join a partner anytime",
    val webHitStatus: String = ""
)

class P2pSyncEngine(context: Context) {

    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val envelopeAdapter = moshi.adapter(P2pEnvelope::class.java)

    private val _state = MutableStateFlow(PeerConnectionState(localIp = getLocalIpAddress()))
    val state: StateFlow<PeerConnectionState> = _state.asStateFlow()

    private val _incoming = MutableSharedFlow<P2pEnvelope>(extraBufferCapacity = 64)
    val incoming: SharedFlow<P2pEnvelope> = _incoming.asSharedFlow()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var activeSocket: Socket? = null

    @Volatile
    private var writer: BufferedWriter? = null

    private val embeddedWebServer = EmbeddedWebServer(
        context = appContext,
        scope = scope,
        onTextMessage = { rawJson, client -> handleIncomingWebSocketMessage(rawJson, client) },
        onClientDisconnected = { handleWebSocketDisconnected() },
        onHttpHit = { count, summary ->
            _state.update { it.copy(webHitStatus = "$count hit${if (count == 1) "" else "s"} · last $summary") }
        }
    )

    private val tunnelManager = PublicTunnelManager(appContext, scope)
    val tunnelState: StateFlow<TunnelState> = tunnelManager.state

    private val okHttpClient = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    @Volatile
    private var outboundWebSocket: WebSocket? = null

    private val isHostMode = AtomicBoolean(false)
    private var serverJob: Job? = null
    private var clientJob: Job? = null
    private var readerJob: Job? = null
    private var heartbeatJob: Job? = null
    private var wsDisconnectGraceJob: Job? = null

    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private var expectedPairingCode: String = ""
    private var myDeviceId: String = ""
    private var myName: String = "You"
    private var helloPayloadProvider: (() -> String)? = null

    init {
        HostingKeepAliveService.onStopRequested = {
            stopConnection()
        }
    }

    fun configureIdentity(
        deviceId: String,
        name: String,
        pairingCode: String,
        helloProvider: () -> String
    ) {
        myDeviceId = deviceId
        myName = name
        expectedPairingCode = pairingCode.uppercase()
        helloPayloadProvider = helloProvider
        _state.update { it.copy(localIp = getLocalIpAddress()) }
    }

    fun startHosting(pairingCode: String) {
        // Guard against accidental double-taps tearing down an already-live hosting session & changing the URL
        if (isHostMode.get() && serverSocket?.isClosed == false) {
            if (tunnelManager.state.value.status == TunnelStatus.OFF ||
                tunnelManager.state.value.status == TunnelStatus.ERROR
            ) {
                startPublicTunnel(pairingCode)
            }
            return
        }
        stopConnection()
        expectedPairingCode = pairingCode.uppercase()
        isHostMode.set(true)
        val ip = getLocalIpAddress()

        serverJob = scope.launch {
            try {
                val socket = runCatching {
                    ServerSocket().apply {
                        reuseAddress = true
                        bind(InetSocketAddress("0.0.0.0", DEFAULT_PORT), 16)
                    }
                }.getOrElse {
                    ServerSocket().apply {
                        reuseAddress = true
                        bind(InetSocketAddress("0.0.0.0", 0), 16)
                    }
                }
                serverSocket = socket
                val port = socket.localPort
                val webPort = embeddedWebServer.start(EmbeddedWebServer.DEFAULT_WEB_PORT)
                _state.update {
                    it.copy(
                        mode = PeerMode.HOSTING,
                        localIp = ip,
                        hostPort = port,
                        webPort = webPort,
                        partnerOnline = false,
                        statusMessage = "Creating your public HTTPS link…",
                        webHitStatus = "Link starting"
                    )
                }
                registerNsdService(pairingCode, port)
                HostingKeepAliveService.start(appContext, "Room code: ${pairingCode.uppercase()} · Creating link…")
                // Automatically create the encrypted HTTPS/WSS tunnel with traffic-aware stability
                tunnelManager.start(
                    localWebPort = webPort,
                    hasRecentClientTraffic = { embeddedWebServer.hasRecentClientTraffic() },
                    onTunnelActive = { _, provider ->
                        val label = if (_state.value.partnerOnline) {
                            "Paired live with ${_state.value.partnerName}"
                        } else {
                            "Link live ($provider) · Waiting for partner"
                        }
                        HostingKeepAliveService.updateStatus(appContext, label)
                    }
                )

                while (isActive && !socket.isClosed) {
                    val client = socket.accept()
                    handleSocketConnected(client, asHost = true)
                }
            } catch (e: Exception) {
                if (isActive && isHostMode.get()) {
                    Log.w(TAG, "Host server stopped: ${e.message}")
                    _state.update {
                        it.copy(
                            mode = PeerMode.ERROR,
                            partnerOnline = false,
                            statusMessage = "Could not host: ${e.message ?: "Network unavailable"}"
                        )
                    }
                }
            }
        }
    }

    fun connectToPeer(hostOrUrl: String, port: Int, pairingCode: String) {
        val raw = hostOrUrl.trim()
        val lanHost = extractPrivateLanHost(raw)
        if (lanHost != null && (port == EmbeddedWebServer.DEFAULT_WEB_PORT || raw.startsWith("http://", ignoreCase = true))) {
            connectToPeer(lanHost, DEFAULT_PORT, pairingCode)
            return
        }
        if (isTunnelOrWebUrl(raw)) {
            connectToWebSocketTunnel(raw, pairingCode)
            return
        }

        stopConnection()
        expectedPairingCode = pairingCode.uppercase().trim()
        isHostMode.set(false)
        val cleanIp = raw

        _state.update {
            it.copy(
                mode = PeerMode.CONNECTING,
                partnerAddress = "$cleanIp:$port",
                partnerOnline = false,
                statusMessage = "Connecting to $cleanIp:$port…"
            )
        }

        clientJob = scope.launch {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(cleanIp, port), CONNECT_TIMEOUT_MS)
                handleSocketConnected(socket, asHost = false)
            } catch (e: Exception) {
                Log.w(TAG, "Client connect failed: ${e.message}")
                _state.update {
                    it.copy(
                        mode = PeerMode.ERROR,
                        partnerOnline = false,
                        statusMessage = "Could not reach partner at $cleanIp:$port"
                    )
                }
            }
        }
    }

    private fun connectToWebSocketTunnel(rawUrl: String, pairingCode: String) {
        stopConnection()
        expectedPairingCode = pairingCode.uppercase().trim()
        isHostMode.set(false)
        val wsUrl = normalizeToWebSocketUrl(rawUrl)

        _state.update {
            it.copy(
                mode = PeerMode.CONNECTING,
                partnerAddress = wsUrl,
                partnerOnline = false,
                statusMessage = "Connecting via public tunnel…"
            )
        }

        val req = Request.Builder()
            .url(wsUrl)
            .addHeader("ngrok-skip-browser-warning", "true")
            .addHeader("X-Pinggy-No-Screen", "1")
            .build()

        outboundWebSocket = okHttpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val hello = P2pEnvelope(
                    type = P2pTypes.HELLO,
                    senderDeviceId = myDeviceId,
                    senderName = myName,
                    pairingCode = expectedPairingCode,
                    payloadJson = helloPayloadProvider?.invoke().orEmpty()
                )
                webSocket.send(envelopeAdapter.toJson(hello))
                heartbeatJob?.cancel()
                heartbeatJob = scope.launch {
                    while (isActive && outboundWebSocket === webSocket) {
                        delay(HEARTBEAT_INTERVAL_MS)
                        sendEnvelope(P2pTypes.HEARTBEAT, "")
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                scope.launch {
                    val envelope = runCatching { envelopeAdapter.fromJson(text) }.getOrNull() ?: return@launch
                    if (envelope.senderDeviceId == myDeviceId) return@launch
                    when (envelope.type) {
                        P2pTypes.HELLO_ACK -> {
                            markConnected(rawUrl.removePrefix("https://").removePrefix("http://").substringBefore("/"), envelope.senderName)
                            _incoming.emit(envelope)
                        }
                        P2pTypes.PAIR_REJECTED -> {
                            _state.update {
                                it.copy(
                                    mode = PeerMode.ERROR,
                                    partnerOnline = false,
                                    statusMessage = "Pairing code didn't match host device."
                                )
                            }
                            webSocket.close(1000, "Rejected")
                        }
                        P2pTypes.HEARTBEAT -> {
                            _state.update {
                                it.copy(
                                    partnerOnline = true,
                                    partnerName = envelope.senderName.ifBlank { it.partnerName },
                                    lastSyncTimestamp = System.currentTimeMillis()
                                )
                            }
                        }
                        else -> {
                            _state.update { it.copy(lastSyncTimestamp = System.currentTimeMillis()) }
                            _incoming.emit(envelope)
                        }
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                heartbeatJob?.cancel()
                if (outboundWebSocket === webSocket) outboundWebSocket = null
                _state.update {
                    it.copy(
                        mode = PeerMode.SOLO,
                        partnerOnline = false,
                        statusMessage = "Tunnel disconnected · Local changes saved"
                    )
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                heartbeatJob?.cancel()
                if (outboundWebSocket === webSocket) outboundWebSocket = null
                _state.update {
                    it.copy(
                        mode = PeerMode.ERROR,
                        partnerOnline = false,
                        statusMessage = "Tunnel connect failed: ${t.message ?: "Check URL & code"}"
                    )
                }
            }
        })
    }

    fun startPublicTunnel(pairingCode: String) {
        if (!isHostMode.get() || serverSocket?.isClosed != false) {
            startHosting(pairingCode)
            return
        }
        tunnelManager.start(
            localWebPort = embeddedWebServer.listeningPort,
            hasRecentClientTraffic = { embeddedWebServer.hasRecentClientTraffic() },
            onTunnelActive = { _, provider ->
                val label = if (_state.value.partnerOnline) {
                    "Paired live with ${_state.value.partnerName}"
                } else {
                    "Link live ($provider) · Waiting for partner"
                }
                HostingKeepAliveService.updateStatus(appContext, label)
            }
        )
    }

    fun stopPublicTunnel() {
        tunnelManager.stop()
    }

    private fun handleSocketConnected(socket: Socket, asHost: Boolean) {
        readerJob?.cancel()
        heartbeatJob?.cancel()
        runCatching { activeSocket?.close() }

        activeSocket = socket
        socket.tcpNoDelay = true
        writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
        val remoteIp = socket.inetAddress?.hostAddress ?: "peer"

        if (!asHost) {
            sendRawEnvelope(
                P2pEnvelope(
                    type = P2pTypes.HELLO,
                    senderDeviceId = myDeviceId,
                    senderName = myName,
                    pairingCode = expectedPairingCode,
                    payloadJson = helloPayloadProvider?.invoke().orEmpty()
                )
            )
        }

        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    val envelope = runCatching { envelopeAdapter.fromJson(line) }.getOrNull() ?: continue
                    if (envelope.senderDeviceId == myDeviceId) continue

                    when (envelope.type) {
                        P2pTypes.HELLO -> {
                            if (expectedPairingCode.isNotEmpty() &&
                                !envelope.pairingCode.equals(expectedPairingCode, ignoreCase = true)
                            ) {
                                sendRawEnvelope(
                                    P2pEnvelope(
                                        type = P2pTypes.PAIR_REJECTED,
                                        senderDeviceId = myDeviceId,
                                        senderName = myName,
                                        pairingCode = expectedPairingCode,
                                        payloadJson = "Pairing code mismatch"
                                    )
                                )
                                socket.close()
                                break
                            }
                            sendRawEnvelope(
                                P2pEnvelope(
                                    type = P2pTypes.HELLO_ACK,
                                    senderDeviceId = myDeviceId,
                                    senderName = myName,
                                    pairingCode = expectedPairingCode,
                                    payloadJson = helloPayloadProvider?.invoke().orEmpty()
                                )
                            )
                            markConnected(remoteIp, envelope.senderName)
                            _incoming.emit(envelope)
                        }

                        P2pTypes.HELLO_ACK -> {
                            markConnected(remoteIp, envelope.senderName)
                            _incoming.emit(envelope)
                        }

                        P2pTypes.PAIR_REJECTED -> {
                            _state.update {
                                it.copy(
                                    mode = PeerMode.ERROR,
                                    partnerOnline = false,
                                    statusMessage = "Pairing code didn't match host device."
                                )
                            }
                            socket.close()
                            break
                        }

                        P2pTypes.HEARTBEAT -> {
                            _state.update {
                                it.copy(
                                    partnerOnline = true,
                                    partnerName = envelope.senderName.ifBlank { it.partnerName },
                                    lastSyncTimestamp = System.currentTimeMillis()
                                )
                            }
                        }

                        else -> {
                            _state.update { it.copy(lastSyncTimestamp = System.currentTimeMillis()) }
                            _incoming.emit(envelope)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "Peer socket closed: ${e.message}")
            } finally {
                val stillHosting = isHostMode.get() && serverSocket?.isClosed == false
                _state.update {
                    it.copy(
                        mode = if (stillHosting) PeerMode.HOSTING else PeerMode.SOLO,
                        partnerOnline = false,
                        statusMessage = if (stillHosting) {
                            "Partner disconnected · Hosting on ${it.localIp}:${it.hostPort}"
                        } else {
                            "Disconnected · Local changes saved safely"
                        }
                    )
                }
                heartbeatJob?.cancel()
            }
        }

        heartbeatJob = scope.launch {
            while (isActive && activeSocket?.isClosed == false) {
                delay(HEARTBEAT_INTERVAL_MS)
                sendEnvelope(P2pTypes.HEARTBEAT, "")
            }
        }
    }

    private fun markConnected(remoteIp: String, partnerName: String) {
        val cleanPartner = partnerName.ifBlank { "Partner" }
        _state.update {
            it.copy(
                mode = PeerMode.CONNECTED,
                partnerAddress = remoteIp,
                partnerName = cleanPartner,
                partnerOnline = true,
                lastSyncTimestamp = System.currentTimeMillis(),
                statusMessage = "Connected directly to $cleanPartner"
            )
        }
        LovoraNotifier.notifyPaired(appContext, cleanPartner, isWeb = false)
        if (isHostMode.get()) {
            HostingKeepAliveService.updateStatus(appContext, "Paired live with $cleanPartner")
        }
    }

    fun sendEnvelope(type: String, payloadJson: String) {
        val hasTcp = activeSocket != null && activeSocket?.isClosed == false
        val hasWsServer = embeddedWebServer.hasOpenClients()
        val wsClient = outboundWebSocket
        if (!hasTcp && !hasWsServer && wsClient == null) return
        val envelope = P2pEnvelope(
            type = type,
            senderDeviceId = myDeviceId,
            senderName = myName,
            pairingCode = expectedPairingCode,
            payloadJson = payloadJson,
            timestamp = System.currentTimeMillis()
        )
        scope.launch {
            if (hasTcp) sendRawEnvelope(envelope)
            if (hasWsServer || wsClient != null) {
                val json = envelopeAdapter.toJson(envelope)
                if (hasWsServer) embeddedWebServer.broadcastText(json)
                wsClient?.send(json)
                _state.update { it.copy(lastSyncTimestamp = System.currentTimeMillis()) }
            }
        }
    }

    private suspend fun handleIncomingWebSocketMessage(rawJson: String, client: EmbeddedWebServer.WebSocketClient) {
        val envelope = runCatching { envelopeAdapter.fromJson(rawJson) }.getOrNull() ?: return
        if (envelope.senderDeviceId == myDeviceId) return

        when (envelope.type) {
            P2pTypes.HELLO -> {
                if (expectedPairingCode.isNotEmpty() &&
                    !envelope.pairingCode.equals(expectedPairingCode, ignoreCase = true)
                ) {
                    val rej = P2pEnvelope(
                        type = P2pTypes.PAIR_REJECTED,
                        senderDeviceId = myDeviceId,
                        senderName = myName,
                        pairingCode = expectedPairingCode,
                        payloadJson = "Pairing code mismatch"
                    )
                    client.sendText(envelopeAdapter.toJson(rej))
                    client.close()
                    return
                }
                wsDisconnectGraceJob?.cancel()
                val alreadyOnlineForSameDevice = _state.value.partnerOnline &&
                    _state.value.isWebPartner &&
                    _state.value.partnerName == envelope.senderName.ifBlank { "Web Partner" }

                client.authenticated = true
                client.deviceId = envelope.senderDeviceId
                client.displayName = envelope.senderName.ifBlank { "Web Partner" }
                embeddedWebServer.closeDuplicatesForDevice(client.deviceId, client)

                val ack = P2pEnvelope(
                    type = P2pTypes.HELLO_ACK,
                    senderDeviceId = myDeviceId,
                    senderName = myName,
                    pairingCode = expectedPairingCode,
                    payloadJson = helloPayloadProvider?.invoke().orEmpty()
                )
                client.sendText(envelopeAdapter.toJson(ack))
                _state.update {
                    it.copy(
                        mode = PeerMode.CONNECTED,
                        partnerAddress = "${client.remoteIp} (Web)",
                        partnerName = client.displayName,
                        partnerOnline = true,
                        isWebPartner = true,
                        lastSyncTimestamp = System.currentTimeMillis(),
                        statusMessage = "Connected directly to ${client.displayName} (Web)"
                    )
                }
                if (!alreadyOnlineForSameDevice) {
                    LovoraNotifier.notifyPaired(appContext, client.displayName, isWeb = true)
                }
                HostingKeepAliveService.updateStatus(appContext, "Paired live with ${client.displayName} (Web)")
                _incoming.emit(envelope)
            }

            P2pTypes.HEARTBEAT -> {
                if (client.authenticated) {
                    wsDisconnectGraceJob?.cancel()
                    // Echo heartbeat back as a text frame — browser JS onmessage does not fire for RFC 6455 Ping/Pong
                    val hbAck = P2pEnvelope(
                        type = P2pTypes.HEARTBEAT,
                        senderDeviceId = myDeviceId,
                        senderName = myName,
                        pairingCode = expectedPairingCode,
                        payloadJson = "",
                        timestamp = System.currentTimeMillis()
                    )
                    client.sendText(envelopeAdapter.toJson(hbAck))
                    _state.update {
                        it.copy(
                            partnerOnline = true,
                            partnerName = envelope.senderName.ifBlank { it.partnerName },
                            lastSyncTimestamp = System.currentTimeMillis()
                        )
                    }
                }
            }

            else -> {
                if (!client.authenticated) return
                _state.update { it.copy(lastSyncTimestamp = System.currentTimeMillis()) }
                _incoming.emit(envelope)
            }
        }
    }

    private fun handleWebSocketDisconnected() {
        val tcpAlive = activeSocket != null && activeSocket?.isClosed == false
        val wsAlive = embeddedWebServer.hasOpenClients()
        if (tcpAlive || wsAlive) return

        // Wait briefly before flipping offline so quick browser reconnects don't flicker UI
        wsDisconnectGraceJob?.cancel()
        wsDisconnectGraceJob = scope.launch {
            delay(3_000L)
            val stillTcp = activeSocket != null && activeSocket?.isClosed == false
            val stillWs = embeddedWebServer.hasOpenClients()
            if (!stillTcp && !stillWs) {
                val stillHosting = isHostMode.get() && serverSocket?.isClosed == false
                _state.update {
                    it.copy(
                        mode = if (stillHosting) PeerMode.HOSTING else PeerMode.SOLO,
                        partnerOnline = false,
                        isWebPartner = false,
                        statusMessage = if (stillHosting) {
                            "Waiting for web partner to reconnect… · Web :${it.webPort}"
                        } else {
                            "Disconnected · Local changes saved safely"
                        }
                    )
                }
                if (stillHosting) {
                    HostingKeepAliveService.updateStatus(appContext, "Link live · Waiting for partner")
                }
            }
        }
    }

    private fun sendRawEnvelope(envelope: P2pEnvelope) {
        val currentWriter = writer ?: return
        runCatching {
            val json = envelopeAdapter.toJson(envelope)
            synchronized(currentWriter) {
                currentWriter.write(json)
                currentWriter.newLine()
                currentWriter.flush()
            }
            _state.update { it.copy(lastSyncTimestamp = System.currentTimeMillis()) }
        }.onFailure {
            Log.w(TAG, "Failed writing P2P envelope ${envelope.type}: ${it.message}")
        }
    }

    fun startDiscovery() {
        val manager = nsdManager ?: return
        stopDiscovery()
        _state.update { it.copy(isDiscovering = true, discoveredPeers = emptyList()) }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _state.update { it.copy(isDiscovering = true) }
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (!service.serviceType.contains("lovora")) return
                if (service.serviceName.contains(expectedPairingCode) && expectedPairingCode.isNotEmpty() && isHostMode.get()) {
                    return
                }
                runCatching {
                    @Suppress("DEPRECATION")
                    manager.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val ip = serviceInfo.host?.hostAddress ?: return
                            val port = serviceInfo.port
                            val hint = serviceInfo.serviceName.substringAfterLast("-", "")
                            val peer = DiscoveredPeer(
                                serviceName = serviceInfo.serviceName,
                                hostIp = ip,
                                port = port,
                                codeHint = hint
                            )
                            _state.update { st ->
                                val filtered = st.discoveredPeers.filterNot {
                                    it.hostIp == peer.hostIp && it.port == peer.port
                                }
                                st.copy(discoveredPeers = filtered + peer)
                            }
                        }
                    })
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                _state.update { st ->
                    st.copy(discoveredPeers = st.discoveredPeers.filterNot { it.serviceName == service.serviceName })
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _state.update { it.copy(isDiscovering = false) }
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _state.update { it.copy(isDiscovering = false) }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _state.update { it.copy(isDiscovering = false) }
            }
        }

        discoveryListener = listener
        runCatching {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _state.update { it.copy(isDiscovering = false) }
        }
    }

    fun stopDiscovery() {
        val manager = nsdManager ?: return
        discoveryListener?.let {
            runCatching { manager.stopServiceDiscovery(it) }
        }
        discoveryListener = null
        _state.update { it.copy(isDiscovering = false) }
    }

    private fun registerNsdService(pairingCode: String, port: Int) {
        val manager = nsdManager ?: return
        unregisterNsdService()
        val info = NsdServiceInfo().apply {
            serviceName = "Lovora-${pairingCode.uppercase()}"
            serviceType = SERVICE_TYPE
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager ?: return
        registrationListener?.let {
            runCatching { manager.unregisterService(it) }
        }
        registrationListener = null
    }

    fun stopConnection() {
        isHostMode.set(false)
        wsDisconnectGraceJob?.cancel()
        heartbeatJob?.cancel()
        readerJob?.cancel()
        clientJob?.cancel()
        serverJob?.cancel()
        unregisterNsdService()
        tunnelManager.stop()
        embeddedWebServer.stop()
        HostingKeepAliveService.stop(appContext)
        runCatching { outboundWebSocket?.close(1000, "Disconnect") }
        outboundWebSocket = null
        runCatching { activeSocket?.close() }
        runCatching { serverSocket?.close() }
        activeSocket = null
        serverSocket = null
        writer = null
        _state.update {
            it.copy(
                mode = PeerMode.SOLO,
                partnerOnline = false,
                isWebPartner = false,
                statusMessage = "Local-first mode — host or join a partner anytime",
                webHitStatus = ""
            )
        }
    }

    fun release() {
        HostingKeepAliveService.onStopRequested = null
        stopDiscovery()
        stopConnection()
        scope.cancel()
    }

    fun refreshLocalIp(): String {
        val ip = getLocalIpAddress()
        _state.update { it.copy(localIp = ip) }
        return ip
    }

    companion object {
        private const val TAG = "LovoraP2P"
        const val SERVICE_TYPE = "_lovora._tcp."
        const val DEFAULT_PORT = 45821
        private const val CONNECT_TIMEOUT_MS = 6000
        private const val HEARTBEAT_INTERVAL_MS = 8000L

        fun extractPrivateLanHost(input: String): String? {
            val cleaned = input.trim()
                .replace(Regex("""^(https?|wss?)://""", RegexOption.IGNORE_CASE), "")
                .substringBefore("?")
                .substringBefore("/")
            val host = cleaned.substringBefore(":").trim()
            if (host.isEmpty()) return null
            return if (host.startsWith("192.168.") ||
                host.startsWith("10.") ||
                host == "127.0.0.1" ||
                Regex("""^172\.(1[6-9]|2\d|3[0-1])\.""").containsMatchIn(host)
            ) host else null
        }

        fun isTunnelOrWebUrl(input: String): Boolean {
            val lower = input.lowercase().trim()
            return lower.startsWith("https://") ||
                lower.startsWith("http://") ||
                lower.startsWith("wss://") ||
                lower.startsWith("ws://") ||
                lower.contains(".lhr.life") ||
                lower.contains(".lhrtunnel.link") ||
                lower.contains(".pinggy.link") ||
                lower.contains(".pinggy-free.link") ||
                lower.contains(".pinggy.online") ||
                lower.contains(".pinggy.io") ||
                lower.contains(".serveo.net") ||
                lower.contains(".serveousercontent.com") ||
                lower.contains(".ngrok") ||
                lower.contains(".trycloudflare.com") ||
                lower.contains(".loca.lt") ||
                lower.contains(".localhost.run")
        }

        fun normalizeToWebSocketUrl(raw: String): String {
            var s = raw.trim().substringBefore("?").trimEnd('/')
            val isSecure = when {
                s.startsWith("wss://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true) -> true
                s.startsWith("ws://", ignoreCase = true) || s.startsWith("http://", ignoreCase = true) -> false
                s.contains(".lhr.life", ignoreCase = true) ||
                    s.contains(".lhrtunnel.link", ignoreCase = true) ||
                    s.contains(".pinggy", ignoreCase = true) ||
                    s.contains(".serveo", ignoreCase = true) ||
                    s.contains(".ngrok", ignoreCase = true) ||
                    s.contains(".trycloudflare.com", ignoreCase = true) ||
                    s.contains(".loca.lt", ignoreCase = true) ||
                    s.contains(".localhost.run", ignoreCase = true) -> true
                else -> false
            }
            s = s.replace(Regex("""^(https?|wss?)://""", RegexOption.IGNORE_CASE), "")
            val host = s.substringBefore("/")
            val scheme = if (isSecure) "wss" else "ws"
            return "$scheme://$host/ws"
        }

        fun getLocalIpAddress(): String {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
                val candidates = mutableListOf<String>()
                for (intf in interfaces) {
                    if (!intf.isUp || intf.isLoopback) continue
                    for (addr in intf.inetAddresses) {
                        if (!addr.isLoopbackAddress && addr is Inet4Address) {
                            val host = addr.hostAddress ?: continue
                            if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) {
                                candidates.add(0, host)
                            } else {
                                candidates.add(host)
                            }
                        }
                    }
                }
                candidates.firstOrNull() ?: "127.0.0.1"
            }.getOrDefault("127.0.0.1")
        }
    }
}
