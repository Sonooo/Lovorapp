package com.example.data.p2p

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.GZIPOutputStream

/**
 * Lightweight, zero-dependency HTTP + RFC 6455 WebSocket server embedded directly
 * on the Android device so a partner on ANY web browser (desktop or mobile) can
 * open http://<device-ip>:45822 and sync live with the Android app — zero cloud servers.
 */
class EmbeddedWebServer(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTextMessage: suspend (rawJson: String, client: WebSocketClient) -> Unit,
    private val onClientDisconnected: (client: WebSocketClient) -> Unit,
    private val onHttpHit: (count: Int, summary: String) -> Unit = { _, _ -> }
) {

    class WebSocketClient(
        private val socket: Socket,
        private val output: OutputStream,
        val remoteIp: String
    ) {
        @Volatile
        var alive: Boolean = true
        @Volatile
        var authenticated: Boolean = false
        var deviceId: String = ""
        var displayName: String = "Web Partner"

        val isOpen: Boolean
            get() = alive && !socket.isClosed && socket.isConnected

        fun sendText(text: String): Boolean {
            if (!isOpen) return false
            val payload = text.toByteArray(Charsets.UTF_8)
            synchronized(output) {
                return runCatching {
                    writeWebSocketFrame(output, opcode = 0x1, payload = payload)
                    output.flush()
                    true
                }.getOrElse {
                    alive = false
                    runCatching { socket.close() }
                    false
                }
            }
        }

        fun sendPing(): Boolean {
            if (!isOpen) return false
            synchronized(output) {
                return runCatching {
                    writeWebSocketFrame(output, opcode = 0x9, payload = ByteArray(0))
                    output.flush()
                    true
                }.getOrElse {
                    alive = false
                    runCatching { socket.close() }
                    false
                }
            }
        }

        fun sendPong(payload: ByteArray) {
            if (!isOpen) return
            synchronized(output) {
                runCatching {
                    writeWebSocketFrame(output, opcode = 0xA, payload = payload)
                    output.flush()
                }.onFailure {
                    alive = false
                    runCatching { socket.close() }
                }
            }
        }

        fun close() {
            alive = false
            runCatching {
                synchronized(output) {
                    writeWebSocketFrame(output, opcode = 0x8, payload = ByteArray(0))
                    output.flush()
                }
            }
            runCatching { socket.close() }
        }
    }

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private data class CachedAsset(val raw: ByteArray, val gzipped: ByteArray?)

    private val wsClients = CopyOnWriteArrayList<WebSocketClient>()
    private val assetCache = ConcurrentHashMap<String, CachedAsset>()
    private val hitCounter = AtomicInteger(0)
    private val lastClientTrafficAt = AtomicLong(0L)

    @Volatile
    var listeningPort: Int = DEFAULT_WEB_PORT
        private set

    fun hasRecentClientTraffic(windowMs: Long = 45_000L): Boolean {
        val last = lastClientTrafficAt.get()
        return last > 0L && hasOpenClients() && (System.currentTimeMillis() - last) <= windowMs
    }

    fun closeDuplicatesForDevice(deviceId: String, keep: WebSocketClient) {
        if (deviceId.isBlank()) return
        val dupes = wsClients.filter { it !== keep && it.deviceId == deviceId }
        dupes.forEach { it.close() }
        wsClients.removeAll(dupes.toSet())
    }

    fun start(preferredPort: Int = DEFAULT_WEB_PORT): Int {
        stop()
        val socket = runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(java.net.InetSocketAddress("0.0.0.0", preferredPort), 64)
            }
        }.getOrElse {
            ServerSocket().apply {
                reuseAddress = true
                bind(java.net.InetSocketAddress("0.0.0.0", 0), 64)
            }
        }
        serverSocket = socket
        listeningPort = socket.localPort
        hitCounter.set(0)
        Log.d(TAG, "EmbeddedWebServer listening on 0.0.0.0:$listeningPort")

        acceptJob = scope.launch(Dispatchers.IO) {
            try {
                while (isActive && !socket.isClosed) {
                    val conn = socket.accept()
                    launch(Dispatchers.IO) {
                        handleConnection(conn)
                    }
                }
            } catch (e: Exception) {
                if (isActive) Log.d(TAG, "Web server loop ended: ${e.message}")
            }
        }
        return listeningPort
    }

    fun broadcastText(json: String) {
        val dead = mutableListOf<WebSocketClient>()
        for (client in wsClients) {
            if (client.isOpen) {
                if (client.authenticated && !client.sendText(json)) {
                    dead.add(client)
                }
            } else {
                dead.add(client)
            }
        }
        if (dead.isNotEmpty()) {
            wsClients.removeAll(dead.toSet())
        }
    }

    fun hasOpenClients(): Boolean = wsClients.any { it.isOpen && it.authenticated }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        wsClients.forEach { it.close() }
        wsClients.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private suspend fun handleConnection(socket: Socket) {
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = 15_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())

            val headerText = readHttpHeader(input)
            if (headerText.isBlank()) {
                socket.close()
                return
            }

            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull().orEmpty()
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0).orEmpty().uppercase()
            val rawPath = parts.getOrNull(1).orEmpty().substringBefore("?")
            val isHead = method == "HEAD"

            val headers = mutableMapOf<String, String>()
            for (i in 1 until lines.size) {
                val line = lines[i]
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase()] =
                        line.substring(colon + 1).trim()
                }
            }

            // CORS preflight
            if (method == "OPTIONS") {
                sendHttpResponse(output, "204 No Content", "text/plain", ByteArray(0), sendBody = false)
                gracefulClose(socket)
                return
            }

            val isUpgrade = headers["upgrade"]?.contains("websocket", ignoreCase = true) == true
            val wsKey = headers["sec-websocket-key"]
            if (isUpgrade && !wsKey.isNullOrBlank() && (rawPath == "/ws" || rawPath == "/")) {
                // Keep upgraded WebSocket sockets open without read timeout
                socket.soTimeout = 0
                val accept = computeWebSocketAccept(wsKey)
                val handshake = buildString {
                    append("HTTP/1.1 101 Switching Protocols\r\n")
                    append("Upgrade: websocket\r\n")
                    append("Connection: Upgrade\r\n")
                    append("Sec-WebSocket-Accept: $accept\r\n")
                    append("\r\n")
                }
                output.write(handshake.toByteArray(Charsets.UTF_8))
                output.flush()
                onHttpHit(hitCounter.incrementAndGet(), "WS $rawPath (101)")

                val remoteIp = socket.inetAddress?.hostAddress ?: "web"
                val client = WebSocketClient(socket, output, remoteIp)
                wsClients.add(client)
                // Send RFC 6455 Ping frames every 15s to keep reverse proxies & mobile NATs alive
                val pingJob = scope.launch(Dispatchers.IO) {
                    while (isActive && client.isOpen) {
                        delay(15_000L)
                        if (!client.sendPing()) break
                    }
                }
                try {
                    runWebSocketLoop(input, client)
                } finally {
                    pingJob.cancel()
                    client.alive = false
                    wsClients.remove(client)
                    onClientDisconnected(client)
                    runCatching { socket.close() }
                }
                return
            }

            // Health check endpoint (used by tunnel self-verification)
            if (rawPath == "/api/ping") {
                val body = """{"ok":true,"app":"Lovora","wsPort":$listeningPort}""".toByteArray(Charsets.UTF_8)
                sendHttpResponse(output, "200 OK", "application/json; charset=utf-8", body, sendBody = !isHead)
                onHttpHit(hitCounter.incrementAndGet(), "$method /api/ping (200)")
                gracefulClose(socket)
                return
            }

            // Serve bundled Lovora Web PWA from assets/web/
            val assetPath = when (rawPath) {
                "", "/", "/index.html" -> "web/index.html"
                "/styles.css" -> "web/styles.css"
                "/app.js" -> "web/app.js"
                "/manifest.json" -> "web/manifest.json"
                "/sw.js" -> "web/sw.js"
                "/icon.svg", "/favicon.ico" -> "web/icon.svg"
                else -> {
                    val lastSegment = rawPath.substringAfterLast("/")
                    if (lastSegment.contains(".")) null else "web/index.html"
                }
            }

            if (assetPath == null) {
                sendHttpResponse(output, "404 Not Found", "text/plain", "Not found".toByteArray(), sendBody = !isHead)
                onHttpHit(hitCounter.incrementAndGet(), "$method $rawPath (404)")
                gracefulClose(socket)
                return
            }

            val contentType = when {
                assetPath.endsWith(".html") -> "text/html; charset=utf-8"
                assetPath.endsWith(".css") -> "text/css; charset=utf-8"
                assetPath.endsWith(".js") -> "application/javascript; charset=utf-8"
                assetPath.endsWith(".json") -> "application/manifest+json; charset=utf-8"
                assetPath.endsWith(".svg") -> "image/svg+xml"
                else -> "application/octet-stream"
            }

            val cached = assetCache.getOrPut(assetPath) {
                val raw = runCatching {
                    context.assets.open(assetPath).use { it.readBytes() }
                }.getOrNull() ?: ByteArray(0)
                val gz = if (raw.size >= 1024) {
                    runCatching {
                        ByteArrayOutputStream().use { out ->
                            GZIPOutputStream(out).use { it.write(raw) }
                            out.toByteArray()
                        }
                    }.getOrNull()
                } else null
                CachedAsset(raw, gz)
            }

            if (cached.raw.isNotEmpty()) {
                val acceptsGzip = headers["accept-encoding"]?.contains("gzip", ignoreCase = true) == true
                val useGzip = acceptsGzip && cached.gzipped != null
                val body = if (useGzip) cached.gzipped!! else cached.raw
                Log.d(TAG, "HTTP $method $rawPath -> $assetPath (${body.size}b${if (useGzip) " gzip" else ""})")
                sendHttpResponse(
                    output = output,
                    status = "200 OK",
                    contentType = contentType,
                    body = body,
                    sendBody = !isHead,
                    contentEncoding = if (useGzip) "gzip" else null
                )
                onHttpHit(hitCounter.incrementAndGet(), "$method ${rawPath.ifBlank { "/" }} (200)")
            } else {
                sendHttpResponse(output, "404 Not Found", "text/plain", "Not found".toByteArray(), sendBody = !isHead)
                onHttpHit(hitCounter.incrementAndGet(), "$method ${rawPath.ifBlank { "/" }} (404)")
            }
            gracefulClose(socket)
        } catch (e: Exception) {
            Log.d(TAG, "HTTP/WS conn error: ${e.message}")
            runCatching { socket.close() }
        }
    }

    private fun gracefulClose(socket: Socket) {
        // Half-close write stream first so reverse proxies read the full body instead of seeing a TCP RST -> 502.
        runCatching { socket.shutdownOutput() }
        runCatching { socket.close() }
    }

    private suspend fun runWebSocketLoop(input: InputStream, client: WebSocketClient) {
        var fragmentedBuffer = ByteArrayOutputStream()
        var fragmentedOpcode = -1

        while (client.isOpen) {
            val b0 = input.read()
            if (b0 == -1) break
            val b1 = input.read()
            if (b1 == -1) break

            val fin = (b0 and 0x80) != 0
            val opcode = b0 and 0x0F
            val masked = (b1 and 0x80) != 0
            var length = (b1 and 0x7F).toLong()

            when (length) {
                126L -> {
                    val hi = input.read()
                    val lo = input.read()
                    if (hi == -1 || lo == -1) break
                    length = ((hi shl 8) or lo).toLong()
                }
                127L -> {
                    var extended = 0L
                    for (i in 0 until 8) {
                        val b = input.read()
                        if (b == -1) return
                        extended = (extended shl 8) or (b.toLong() and 0xFF)
                    }
                    length = extended
                }
            }

            // Safety cap: 8 MB max frame (plenty for base64 photos & drawings)
            if (length < 0 || length > 8 * 1024 * 1024) break

            val maskKey = if (masked) ByteArray(4) {
                val r = input.read()
                if (r == -1) return
                r.toByte()
            } else null

            val payload = ByteArray(length.toInt())
            var readTotal = 0
            while (readTotal < payload.size) {
                val n = input.read(payload, readTotal, payload.size - readTotal)
                if (n == -1) return
                readTotal += n
            }

            if (maskKey != null) {
                for (i in payload.indices) {
                    payload[i] = (payload[i].toInt() xor maskKey[i % 4].toInt()).toByte()
                }
            }

            lastClientTrafficAt.set(System.currentTimeMillis())

            when (opcode) {
                0x8 -> break // Close frame
                0x9 -> client.sendPong(payload) // Ping -> Pong
                0xA -> Unit // Pong keeps connection alive
                0x1 -> {
                    if (fin) {
                        val text = payload.toString(Charsets.UTF_8)
                        onTextMessage(text, client)
                    } else {
                        fragmentedOpcode = 0x1
                        fragmentedBuffer = ByteArrayOutputStream()
                        fragmentedBuffer.write(payload)
                    }
                }
                0x0 -> {
                    if (fragmentedOpcode == 0x1) {
                        fragmentedBuffer.write(payload)
                        if (fin) {
                            val text = fragmentedBuffer.toByteArray().toString(Charsets.UTF_8)
                            fragmentedOpcode = -1
                            fragmentedBuffer = ByteArrayOutputStream()
                            onTextMessage(text, client)
                        }
                    }
                }
            }
        }
    }

    private fun readHttpHeader(input: InputStream): String {
        val out = ByteArrayOutputStream()
        var matched = 0
        val delimiter = byteArrayOf('\r'.code.toByte(), '\n'.code.toByte(), '\r'.code.toByte(), '\n'.code.toByte())
        var count = 0
        while (count < 16384) {
            val b = input.read()
            if (b == -1) break
            out.write(b)
            count++
            if (b.toByte() == delimiter[matched]) {
                matched++
                if (matched == 4) break
            } else {
                matched = if (b.toByte() == delimiter[0]) 1 else 0
            }
        }
        return out.toByteArray().toString(Charsets.UTF_8)
    }

    private fun sendHttpResponse(
        output: OutputStream,
        status: String,
        contentType: String,
        body: ByteArray,
        sendBody: Boolean = true,
        contentEncoding: String? = null
    ) {
        val header = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            if (contentEncoding != null) {
                append("Content-Encoding: $contentEncoding\r\n")
                append("Vary: Accept-Encoding\r\n")
            }
            append("Content-Length: ${body.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: *\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        output.write(header.toByteArray(Charsets.UTF_8))
        if (sendBody && body.isNotEmpty()) output.write(body)
        output.flush()
    }

    private fun computeWebSocketAccept(key: String): String {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest((key + WS_GUID).toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    companion object {
        private const val TAG = "LovoraWebServer"
        const val DEFAULT_WEB_PORT = 45822
        private const val WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"

        private fun writeWebSocketFrame(output: OutputStream, opcode: Int, payload: ByteArray) {
            output.write(0x80 or (opcode and 0x0F))
            val len = payload.size
            when {
                len < 126 -> output.write(len)
                len <= 65535 -> {
                    output.write(126)
                    output.write((len shr 8) and 0xFF)
                    output.write(len and 0xFF)
                }
                else -> {
                    output.write(127)
                    val l = len.toLong()
                    for (shift in 56 downTo 0 step 8) {
                        output.write(((l shr shift) and 0xFF).toInt())
                    }
                }
            }
            if (payload.isNotEmpty()) output.write(payload)
        }
    }
}
