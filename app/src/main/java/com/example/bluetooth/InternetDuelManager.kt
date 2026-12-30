package com.example.bluetooth

import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.Collections
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

/**
 * Manages real-time 1vs1 duel across the INTERNET using a Simultaneous Multi-Relay Architecture:
 * 1. EMQX Public MQTT-over-WebSocket Broker (wss://broker.emqx.io:8084/mqtt) with Retained Handshake
 * 2. HiveMQ Public MQTT-over-WebSocket Broker (wss://broker.hivemq.com:8884/mqtt) with Retained Handshake
 * 3. ntfy.sh Public WebSocket Relay (wss://ntfy.sh/voca_duel_<code>/ws)
 * 4. Local UDP LAN Broadcast Auto-Bridge (port 8891) for 1ms connection when on the same Wi-Fi/Hotspot
 */
class InternetDuelManager {

    companion object {
        private const val TAG = "InternetDuelManager"
        private const val NTFY_WS_BASE = "wss://ntfy.sh"
        private const val NTFY_HTTP_BASE = "https://ntfy.sh"
        private const val LAN_UDP_PORT = 8891

        private val MQTT_WS_BROKERS = listOf(
            "wss://broker.emqx.io:8084/mqtt",
            "wss://broker.hivemq.com:8884/mqtt"
        )
    }

    // Unique instance ID so two devices with the same display name never drop each other's packets
    private val clientId: String = UUID.randomUUID().toString()

    // Deduplication set for packet IDs across all simultaneous relays
    private val processedPacketIds = Collections.synchronizedSet(LinkedHashSet<String>())

    private val wsClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var ntfyWebSocket: WebSocket? = null
    private val mqttWebSockets = CopyOnWriteArrayList<WebSocket>()
    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var pingJob: Job? = null
    private var mqttKeepAliveJob: Job? = null
    private var udpListenJob: Job? = null

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.IDLE)
    val connectionStatus = _connectionStatus.asStateFlow()

    private val _roomCode = MutableStateFlow("")
    val roomCode = _roomCode.asStateFlow()

    private val _opponentName = MutableStateFlow("Đối thủ Online")
    val opponentName = _opponentName.asStateFlow()

    private val _connectionErrorMessage = MutableStateFlow<String?>(null)
    val connectionErrorMessage = _connectionErrorMessage.asStateFlow()

    private val _isHost = MutableStateFlow(false)
    val isHost = _isHost.asStateFlow()

    var onPacketReceived: ((type: String, data: JSONObject) -> Unit)? = null
    var onOpponentDisconnected: (() -> Unit)? = null

    private var localPlayerName: String = "Người chơi"
    private var currentTopic: String = ""
    private var currentMqttTopic: String = ""

    fun clearConnectionError() {
        _connectionErrorMessage.value = null
    }

    /**
     * Generates a clean 4-digit room code (e.g., "7392").
     */
    fun generateRandomRoomCode(): String {
        return (1000..9999).random().toString()
    }

    private fun sanitizeRoomCode(raw: String): String {
        return raw.trim()
            .replace("#", "")
            .replace(" ", "")
            .filter { it.isLetterOrDigit() }
            .uppercase()
    }

    /**
     * Host creates an Internet room with a given or auto-generated room code.
     */
    fun createRoom(playerName: String, customCode: String? = null) {
        disconnect()
        clearConnectionError()
        processedPacketIds.clear()

        val baseName = playerName.trim().ifBlank { "Chủ phòng" }
        localPlayerName = if (baseName == "Người chơi" || baseName == "Chủ phòng") {
            "Chủ phòng"
        } else if (!baseName.contains("Chủ phòng")) {
            "$baseName (Chủ phòng)"
        } else {
            baseName
        }

        _isHost.value = true
        val code = if (!customCode.isNullOrBlank()) {
            sanitizeRoomCode(customCode)
        } else {
            generateRandomRoomCode()
        }
        _roomCode.value = code
        _connectionStatus.value = ConnectionStatus.WAITING_FOR_PLAYER
        _opponentName.value = "Đang chờ đối thủ nhập mã $code..."

        startRelaySession(code, isHost = true)
    }

    /**
     * Guest joins an existing Internet room by code.
     */
    fun joinRoom(playerName: String, code: String) {
        val cleanCode = sanitizeRoomCode(code)
        if (cleanCode.isBlank()) {
            _connectionErrorMessage.value = "Vui lòng nhập Mã phòng Online (gồm 4 chữ số)!"
            return
        }

        disconnect()
        clearConnectionError()
        processedPacketIds.clear()

        val baseName = playerName.trim().ifBlank { "Người thách đấu" }
        localPlayerName = if (baseName == "Người chơi" || baseName == "Người thách đấu") {
            "Người thách đấu"
        } else if (!baseName.contains("Thách đấu")) {
            "$baseName (Thách đấu)"
        } else {
            baseName
        }

        _isHost.value = false
        _roomCode.value = cleanCode
        _connectionStatus.value = ConnectionStatus.CONNECTING
        _opponentName.value = "Đang vào phòng mã $cleanCode..."

        startRelaySession(cleanCode, isHost = false)
    }

    private fun startRelaySession(code: String, isHost: Boolean) {
        // Keep exact topic name "voca_duel_<code>" for full backward compatibility
        val topic = "voca_duel_${code.lowercase()}"
        val mqttTopic = "vocaplay/duel/room/${code.lowercase()}"
        currentTopic = topic
        currentMqttTopic = mqttTopic

        // 1. Connect to MQTT-over-WebSocket brokers (EMQX + HiveMQ)
        MQTT_WS_BROKERS.forEachIndexed { idx, brokerUrl ->
            connectMqttBroker(brokerUrl, mqttTopic, code, isHost, idx)
        }
        startMqttKeepAlive()

        // 2. Connect to ntfy.sh WebSocket with ?since=60s
        connectNtfyWebSocket(topic, code, isHost)

        // 3. Start Local UDP Broadcast listener (instant fallback if on same Wi-Fi/Hotspot)
        startLanUdpBridge(code)

        // 4. Send initial handshake across all relays and start periodic handshake
        sendHandshakePacket(isHost)
        startPeriodicHandshake(isHost)
    }

    // =========================================================================
    // RELAY 1 & 2: MQTT 3.1.1 OVER WEBSOCKET (EMQX & HIVEMQ)
    // =========================================================================

    private fun connectMqttBroker(
        brokerUrl: String,
        mqttTopic: String,
        code: String,
        isHost: Boolean,
        brokerIndex: Int
    ) {
        val request = Request.Builder()
            .url(brokerUrl)
            .header("Sec-WebSocket-Protocol", "mqtt")
            .build()

        val mqttClientId = "vp_${code}_${if (isHost) "h" else "g"}_${clientId.take(8)}_$brokerIndex"

        wsClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "MQTT WS open: $brokerUrl")
                mqttWebSockets.add(webSocket)
                // Send MQTT CONNECT packet
                webSocket.send(buildMqttConnectPacket(mqttClientId))
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val arr = bytes.toByteArray()
                if (arr.isEmpty()) return
                val packetType = (arr[0].toInt() and 0xF0)

                when (packetType) {
                    0x20 -> {
                        // CONNACK received -> Subscribe to room topic & publish handshake
                        Log.d(TAG, "MQTT CONNACK from $brokerUrl -> Subscribing to $mqttTopic")
                        webSocket.send(buildMqttSubscribePacket(1, mqttTopic))
                        val handshakeEnvelope = buildPacketEnvelope("HANDSHAKE", buildHandshakeData(isHost))
                        webSocket.send(
                            buildMqttPublishPacket(
                                topic = mqttTopic,
                                payloadUtf8 = handshakeEnvelope,
                                retain = isHost
                            )
                        )
                    }
                    0x30 -> {
                        // PUBLISH received -> Extract UTF-8 JSON payload
                        val payloadStr = decodeMqttPublishPayload(arr)
                        if (!payloadStr.isNullOrBlank()) {
                            parseAndHandlePacket(payloadStr)
                        }
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                mqttWebSockets.remove(webSocket)
                Log.w(TAG, "MQTT WS failure ($brokerUrl): ${t.message}")
                if (currentMqttTopic == mqttTopic) {
                    coroutineScope.launch {
                        delay(3000)
                        if (currentMqttTopic == mqttTopic) {
                            connectMqttBroker(brokerUrl, mqttTopic, code, isHost, brokerIndex)
                        }
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                mqttWebSockets.remove(webSocket)
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                mqttWebSockets.remove(webSocket)
            }
        })
    }

    private fun startMqttKeepAlive() {
        mqttKeepAliveJob?.cancel()
        mqttKeepAliveJob = coroutineScope.launch {
            val pingReq = byteArrayOf(0xC0.toByte(), 0x00.toByte()).toByteString()
            while (isActive && currentMqttTopic.isNotBlank()) {
                delay(25000)
                for (ws in mqttWebSockets) {
                    try {
                        ws.send(pingReq)
                    } catch (e: Exception) {}
                }
            }
        }
    }

    internal fun buildMqttConnectPacket(mqttClientId: String): ByteString {
        val clientIdBytes = mqttClientId.toByteArray(Charsets.UTF_8)
        val varHeaderAndPayload = ByteArrayOutputStream()
        // Protocol Name "MQTT"
        varHeaderAndPayload.write(byteArrayOf(0x00, 0x04, 'M'.code.toByte(), 'Q'.code.toByte(), 'T'.code.toByte(), 'T'.code.toByte()))
        // Protocol Level 4 (MQTT 3.1.1)
        varHeaderAndPayload.write(0x04)
        // Connect Flags: Clean Session (0x02)
        varHeaderAndPayload.write(0x02)
        // Keep Alive: 60 seconds (0x00, 0x3C)
        varHeaderAndPayload.write(byteArrayOf(0x00, 0x3C))
        // Client ID length + bytes
        varHeaderAndPayload.write((clientIdBytes.size shr 8) and 0xFF)
        varHeaderAndPayload.write(clientIdBytes.size and 0xFF)
        varHeaderAndPayload.write(clientIdBytes)

        val body = varHeaderAndPayload.toByteArray()
        return wrapMqttFixedHeader(0x10, body)
    }

    internal fun buildMqttSubscribePacket(packetId: Int, topic: String): ByteString {
        val topicBytes = topic.toByteArray(Charsets.UTF_8)
        val varHeaderAndPayload = ByteArrayOutputStream()
        // Packet Identifier
        varHeaderAndPayload.write((packetId shr 8) and 0xFF)
        varHeaderAndPayload.write(packetId and 0xFF)
        // Topic length + bytes
        varHeaderAndPayload.write((topicBytes.size shr 8) and 0xFF)
        varHeaderAndPayload.write(topicBytes.size and 0xFF)
        varHeaderAndPayload.write(topicBytes)
        // Requested QoS 0
        varHeaderAndPayload.write(0x00)

        val body = varHeaderAndPayload.toByteArray()
        return wrapMqttFixedHeader(0x82, body)
    }

    internal fun buildMqttPublishPacket(topic: String, payloadUtf8: String, retain: Boolean = false): ByteString {
        val topicBytes = topic.toByteArray(Charsets.UTF_8)
        val payloadBytes = payloadUtf8.toByteArray(Charsets.UTF_8)
        val varHeaderAndPayload = ByteArrayOutputStream()
        // Topic length + bytes
        varHeaderAndPayload.write((topicBytes.size shr 8) and 0xFF)
        varHeaderAndPayload.write(topicBytes.size and 0xFF)
        varHeaderAndPayload.write(topicBytes)
        // Payload bytes
        varHeaderAndPayload.write(payloadBytes)

        val headerByte = if (retain) 0x31 else 0x30
        return wrapMqttFixedHeader(headerByte, varHeaderAndPayload.toByteArray())
    }

    private fun wrapMqttFixedHeader(headerByte: Int, body: ByteArray): ByteString {
        val out = ByteArrayOutputStream()
        out.write(headerByte and 0xFF)
        var x = body.size
        do {
            var encodedByte = x % 128
            x /= 128
            if (x > 0) {
                encodedByte = encodedByte or 128
            }
            out.write(encodedByte)
        } while (x > 0)
        out.write(body)
        return out.toByteArray().toByteString()
    }

    internal fun decodeMqttPublishPayload(bytes: ByteArray): String? {
        if (bytes.isEmpty() || (bytes[0].toInt() and 0xF0) != 0x30) return null
        var idx = 1
        var encodedByte: Int
        do {
            if (idx >= bytes.size) return null
            encodedByte = bytes[idx].toInt() and 0xFF
            idx++
        } while ((encodedByte and 128) != 0)

        if (idx + 2 > bytes.size) return null
        val topicLen = ((bytes[idx].toInt() and 0xFF) shl 8) or (bytes[idx + 1].toInt() and 0xFF)
        idx += 2 + topicLen

        val qos = (bytes[0].toInt() shr 1) and 0x03
        if (qos > 0) {
            idx += 2
        }
        if (idx > bytes.size) return null
        return String(bytes, idx, bytes.size - idx, Charsets.UTF_8)
    }

    // =========================================================================
    // RELAY 3: NTFY.SH WEBSOCKET + HTTPS POST
    // =========================================================================

    private fun connectNtfyWebSocket(topic: String, code: String, isHost: Boolean) {
        val wsUrl = "$NTFY_WS_BASE/$topic/ws?since=60s"
        val request = Request.Builder()
            .url(wsUrl)
            .build()

        ntfyWebSocket = wsClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "ntfy WebSocket open for topic: $topic")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val rootJson = JSONObject(text)
                    val event = rootJson.optString("event")
                    if (event == "message") {
                        val messageStr = rootJson.optString("message")
                        if (messageStr.isNotBlank()) {
                            parseAndHandlePacket(messageStr)
                        }
                    } else if (rootJson.has("type")) {
                        parseAndHandlePacket(text)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error parsing ntfy ws text: $text", e)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.w(TAG, "ntfy WebSocket failure: ${t.message}")
                if (currentTopic == topic && _connectionStatus.value != ConnectionStatus.CONNECTED) {
                    coroutineScope.launch {
                        delay(4000)
                        if (currentTopic == topic && _connectionStatus.value != ConnectionStatus.CONNECTED) {
                            connectNtfyWebSocket(topic, code, isHost)
                        }
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }
        })
    }

    // =========================================================================
    // RELAY 4: LOCAL WI-FI / HOTSPOT UDP AUTO-BRIDGE
    // =========================================================================

    private fun startLanUdpBridge(code: String) {
        udpListenJob?.cancel()
        udpListenJob = coroutineScope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(LAN_UDP_PORT))
                    broadcast = true
                    soTimeout = 2000
                }
                val buffer = ByteArray(16384)
                while (isActive && _roomCode.value == code) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket.receive(packet)
                        val jsonStr = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val obj = JSONObject(jsonStr)
                        if (obj.optString("roomCode", code).equals(code, ignoreCase = true)) {
                            parseAndHandlePacket(jsonStr)
                        }
                    } catch (e: Exception) {
                        // timeout or malformed packet
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "LAN UDP bridge listen warning: ${e.message}")
            } finally {
                try { socket?.close() } catch (e: Exception) {}
            }
        }
    }

    private fun sendViaLanUdp(envelopeStr: String) {
        coroutineScope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply { broadcast = true }
                val bytes = envelopeStr.toByteArray(Charsets.UTF_8)
                if (bytes.size < 15000) {
                    val broadcastAddrs = listOf("255.255.255.255", "192.168.1.255", "192.168.0.255", "192.168.43.255")
                    for (addr in broadcastAddrs) {
                        try {
                            val packet = DatagramPacket(bytes, bytes.size, InetAddress.getByName(addr), LAN_UDP_PORT)
                            socket.send(packet)
                        } catch (e: Exception) {}
                    }
                }
            } catch (e: Exception) {
            } finally {
                try { socket?.close() } catch (e: Exception) {}
            }
        }
    }

    // =========================================================================
    // HANDSHAKE & PACKET DISPATCH
    // =========================================================================

    private fun buildHandshakeData(isHost: Boolean): JSONObject {
        return JSONObject().apply {
            put("playerName", localPlayerName)
            put("isHost", isHost)
            put("roomCode", _roomCode.value)
        }
    }

    private fun sendHandshakePacket(isHost: Boolean) {
        sendPacket("HANDSHAKE", buildHandshakeData(isHost), retainOnMqtt = isHost)
    }

    private fun startPeriodicHandshake(isHost: Boolean) {
        pingJob?.cancel()
        pingJob = coroutineScope.launch {
            val intervalMs = if (isHost) 2500L else 1500L
            val maxAttempts = if (isHost) 60 else 20 // ~30s for guest
            var attempt = 0

            while (isActive && _connectionStatus.value != ConnectionStatus.CONNECTED && attempt < maxAttempts) {
                attempt++
                delay(intervalMs)
                if (_connectionStatus.value == ConnectionStatus.CONNECTED) break
                sendHandshakePacket(isHost)
            }

            if (!isHost && _connectionStatus.value != ConnectionStatus.CONNECTED) {
                withContext(Dispatchers.Main) {
                    _connectionErrorMessage.value =
                        "Không tìm thấy phòng mã ${_roomCode.value}. Vui lòng kiểm tra lại 4 số mã phòng và đảm bảo máy chủ phòng đang mở 'Tạo Phòng Online'!"
                    _connectionStatus.value = ConnectionStatus.IDLE
                }
            }
        }
    }

    private fun parseAndHandlePacket(jsonString: String) {
        try {
            val packet = JSONObject(jsonString)

            // 1. Check unique senderId if present; otherwise fallback to sender name
            val senderId = packet.optString("senderId")
            val sender = packet.optString("sender")
            if (senderId.isNotBlank()) {
                if (senderId == clientId) return
            } else if (sender.isNotBlank() && sender == localPlayerName) {
                return
            }

            // 2. Deduplicate packets across MQTT, ntfy, and UDP relays
            val packetId = packet.optString("packetId")
            if (packetId.isNotBlank() && !processedPacketIds.add(packetId)) {
                return
            }

            val type = packet.optString("type")
            val data = packet.optJSONObject("data") ?: JSONObject()

            if (type.isNotBlank()) {
                handleIncomingPacket(type, data, sender)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Invalid packet payload: $jsonString", e)
        }
    }

    private fun handleIncomingPacket(type: String, data: JSONObject, sender: String) {
        coroutineScope.launch(Dispatchers.Main) {
            when (type) {
                "HANDSHAKE" -> {
                    val incomingPlayer = data.optString("playerName", sender).ifBlank { "Đối thủ" }
                    val incomingIsHost = data.optBoolean("isHost", false)

                    if (_isHost.value && !incomingIsHost) {
                        val wasConnected = _connectionStatus.value == ConnectionStatus.CONNECTED
                        _opponentName.value = incomingPlayer
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        pingJob?.cancel()

                        // Reply with HANDSHAKE_ACK so Guest is guaranteed to connect
                        val ackData = JSONObject().apply {
                            put("playerName", localPlayerName)
                            put("isHost", true)
                            put("roomCode", _roomCode.value)
                        }
                        sendPacket("HANDSHAKE_ACK", ackData)
                        if (wasConnected) return@launch
                    } else if (!_isHost.value && incomingIsHost) {
                        val wasConnected = _connectionStatus.value == ConnectionStatus.CONNECTED
                        _opponentName.value = incomingPlayer
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        pingJob?.cancel()

                        // Notify Host immediately that Guest has joined
                        val guestJoinedData = JSONObject().apply {
                            put("playerName", localPlayerName)
                            put("isHost", false)
                            put("roomCode", _roomCode.value)
                        }
                        sendPacket("GUEST_JOINED", guestJoinedData)
                        if (wasConnected) return@launch
                    }
                }
                "HANDSHAKE_ACK" -> {
                    val hostName = data.optString("playerName", sender).ifBlank { "Chủ phòng" }
                    if (!_isHost.value) {
                        val wasConnected = _connectionStatus.value == ConnectionStatus.CONNECTED
                        _opponentName.value = hostName
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        pingJob?.cancel()
                        if (wasConnected) return@launch
                    }
                }
                "GUEST_JOINED" -> {
                    val guestName = data.optString("playerName", sender).ifBlank { "Người thách đấu" }
                    if (_isHost.value) {
                        val wasConnected = _connectionStatus.value == ConnectionStatus.CONNECTED
                        _opponentName.value = guestName
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        pingJob?.cancel()

                        val welcomeData = JSONObject().apply {
                            put("playerName", localPlayerName)
                            put("isHost", true)
                            put("roomCode", _roomCode.value)
                        }
                        sendPacket("HANDSHAKE_ACK", welcomeData)
                        if (wasConnected) return@launch
                    }
                }
                "PLAYER_DISCONNECTED" -> {
                    if (_connectionStatus.value == ConnectionStatus.CONNECTED) {
                        _connectionStatus.value = ConnectionStatus.IDLE
                        onOpponentDisconnected?.invoke()
                    }
                }
            }

            onPacketReceived?.invoke(type, data)
        }
    }

    private fun buildPacketEnvelope(type: String, data: JSONObject): String {
        return JSONObject().apply {
            put("packetId", UUID.randomUUID().toString())
            put("senderId", clientId)
            put("roomCode", _roomCode.value)
            put("type", type)
            put("data", data)
            put("sender", localPlayerName)
            put("timestamp", System.currentTimeMillis())
        }.toString()
    }

    /**
     * Publishes packet across ALL active relays simultaneously:
     * 1. Connected MQTT WebSockets (EMQX + HiveMQ) -> < 25ms, no HTTP rate limit
     * 2. Local LAN UDP Broadcast -> < 2ms if on same Wi-Fi
     * 3. ntfy.sh HTTPS POST -> backward-compatible fallback
     */
    fun sendPacket(type: String, data: JSONObject, retainOnMqtt: Boolean = false) {
        val topic = currentTopic
        val mqttTopic = currentMqttTopic
        if (topic.isBlank()) return

        val payloadStr = buildPacketEnvelope(type, data)

        // 1. Send immediately over all open MQTT WebSockets
        if (mqttTopic.isNotBlank() && mqttWebSockets.isNotEmpty()) {
            val mqttFrame = buildMqttPublishPacket(mqttTopic, payloadStr, retain = retainOnMqtt)
            for (ws in mqttWebSockets) {
                try {
                    ws.send(mqttFrame)
                } catch (e: Exception) {
                    Log.w(TAG, "MQTT send warning: ${e.message}")
                }
            }
        }

        // 2. Send immediately over Local LAN UDP Broadcast
        sendViaLanUdp(payloadStr)

        // 3. Send over ntfy.sh HTTPS POST
        coroutineScope.launch {
            try {
                val mediaType = "text/plain; charset=utf-8".toMediaType()
                val body = payloadStr.toRequestBody(mediaType)
                val postUrl = "$NTFY_HTTP_BASE/$topic"
                val postRequest = Request.Builder()
                    .url(postUrl)
                    .post(body)
                    .build()

                httpClient.newCall(postRequest).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        Log.w(TAG, "ntfy POST warning for '$type': ${e.message}")
                    }

                    override fun onResponse(call: Call, response: Response) {
                        response.close()
                    }
                })
            } catch (e: Exception) {
                Log.w(TAG, "ntfy send error: $type", e)
            }
        }
    }

    fun disconnect() {
        pingJob?.cancel()
        pingJob = null
        mqttKeepAliveJob?.cancel()
        mqttKeepAliveJob = null
        udpListenJob?.cancel()
        udpListenJob = null

        val topic = currentTopic
        if (topic.isNotBlank() && _connectionStatus.value == ConnectionStatus.CONNECTED) {
            try {
                val byeData = JSONObject().apply {
                    put("playerName", localPlayerName)
                }
                sendPacket("PLAYER_DISCONNECTED", byeData)
            } catch (e: Exception) {}
        }

        try {
            ntfyWebSocket?.close(1000, "Leaving room")
        } catch (e: Exception) {}
        ntfyWebSocket = null

        for (ws in mqttWebSockets) {
            try {
                ws.close(1000, "Leaving room")
            } catch (e: Exception) {}
        }
        mqttWebSockets.clear()

        currentTopic = ""
        currentMqttTopic = ""

        _connectionStatus.value = ConnectionStatus.IDLE
        _roomCode.value = ""
    }
}
