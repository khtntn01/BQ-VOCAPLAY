package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.*
import java.util.Collections
import java.util.UUID

data class BluetoothDeviceItem(
    val name: String,
    val address: String,
    val isBonded: Boolean = false
)

data class WifiRoomItem(
    val hostName: String,
    val ip: String,
    val port: Int = 8888,
    val roomCode: String = ""
)

data class IncomingBluetoothChallenge(
    val challengerName: String,
    val mode: String,
    val rounds: Int,
    val deviceAddress: String
)

enum class ConnectionMedium {
    BLUETOOTH,     // Offline 1vs1 via direct Bluetooth
    WIFI_LAN,      // Offline 1vs1 via local Wi-Fi or Personal Hotspot (No Internet needed)
    INTERNET       // Online 1vs1 via Internet (Anywhere, 4G/5G, Different Wi-Fi networks)
}

enum class ConnectionStatus {
    IDLE,
    WAITING_FOR_PLAYER, // Host waiting
    CONNECTING,         // Client connecting
    CONNECTED,          // Connected over Bluetooth, Wi-Fi LAN or Internet
    BOT_CONNECTED       // AI Bot practice mode
}

class BluetoothDuelManager(private val context: Context) {

    companion object {
        private const val TAG = "DuelManager"
        private const val APP_NAME = "EnglishDuel1v1"
        // Standard dedicated UUID for English Duel RFCOMM communication
        val DUEL_UUID: UUID = UUID.fromString("fa87c0d0-afac-11de-8a39-0800200c9a66")
        const val TCP_PORT = 8888
        const val UDP_DISCOVERY_PORT = 8889
    }

    private val bluetoothManager = try {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    } catch (e: Throwable) {
        null
    }
    val bluetoothAdapter: BluetoothAdapter? = try {
        bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
    } catch (e: Throwable) {
        null
    }

    // Dedicated manager for real-time Internet room relay
    val internetManager = InternetDuelManager()

    // Medium state: Bluetooth, Wi-Fi LAN, or Internet
    private val _connectionMedium = MutableStateFlow(ConnectionMedium.INTERNET)
    val connectionMedium = _connectionMedium.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.IDLE)
    val connectionStatus = _connectionStatus.asStateFlow()

    private val _opponentName = MutableStateFlow("Đối thủ")
    val opponentName = _opponentName.asStateFlow()

    private val _connectionErrorMessage = MutableStateFlow<String?>(null)
    val connectionErrorMessage = _connectionErrorMessage.asStateFlow()

    // Bluetooth Devices & Scan State
    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val discoveredDevices = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning = _isScanning.asStateFlow()

    // Incoming Bluetooth Challenge Invitation
    private val _incomingChallenge = MutableStateFlow<IncomingBluetoothChallenge?>(null)
    val incomingChallenge = _incomingChallenge.asStateFlow()

    // Pending socket for incoming challenge
    private var pendingChallengeSocket: BluetoothSocket? = null

    // Wi-Fi Rooms & Scan State
    private val _discoveredWifiRooms = MutableStateFlow<List<WifiRoomItem>>(emptyList())
    val discoveredWifiRooms = _discoveredWifiRooms.asStateFlow()

    private val _isScanningWifi = MutableStateFlow(false)
    val isScanningWifi = _isScanningWifi.asStateFlow()

    private val _localWifiIp = MutableStateFlow("127.0.0.1")
    val localWifiIp = _localWifiIp.asStateFlow()

    private val _wifiRoomCode = MutableStateFlow("")
    val wifiRoomCode = _wifiRoomCode.asStateFlow()

    // Incoming packet callbacks
    var onPacketReceived: ((type: String, data: JSONObject) -> Unit)? = null
    var onOpponentDisconnected: (() -> Unit)? = null

    // Bluetooth sockets
    private var lobbyServerSocket: BluetoothServerSocket? = null
    private var serverSocket: BluetoothServerSocket? = null
    private var activeSocket: BluetoothSocket? = null

    // Wi-Fi TCP sockets
    private var tcpServerSocket: ServerSocket? = null
    private var tcpActiveSocket: Socket? = null

    // Common IO streams
    private var writer: PrintWriter? = null
    private var readerJob: Job? = null
    private var acceptJob: Job? = null
    private var connectJob: Job? = null
    private var lobbyListenerJob: Job? = null
    private var udpBroadcastJob: Job? = null
    private var udpListenJob: Job? = null
    private var subnetProbeJob: Job? = null

    // Wi-Fi Multicast Lock for receiving UDP broadcasts reliably on Android
    private var multicastLock: WifiManager.MulticastLock? = null

    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    init {
        // Wire InternetDuelManager callbacks
        internetManager.onPacketReceived = { type, data ->
            if (_connectionMedium.value == ConnectionMedium.INTERNET) {
                onPacketReceived?.invoke(type, data)
            }
        }
        internetManager.onOpponentDisconnected = {
            if (_connectionMedium.value == ConnectionMedium.INTERNET) {
                _connectionStatus.value = ConnectionStatus.IDLE
                onOpponentDisconnected?.invoke()
            }
        }

        coroutineScope.launch {
            internetManager.connectionStatus.collect { status ->
                if (_connectionMedium.value == ConnectionMedium.INTERNET) {
                    _connectionStatus.value = status
                }
            }
        }
        coroutineScope.launch {
            internetManager.opponentName.collect { name ->
                if (_connectionMedium.value == ConnectionMedium.INTERNET) {
                    _opponentName.value = name
                }
            }
        }
        coroutineScope.launch {
            internetManager.connectionErrorMessage.collect { err ->
                if (_connectionMedium.value == ConnectionMedium.INTERNET) {
                    _connectionErrorMessage.value = err
                }
            }
        }
    }

    // Broadcast receiver for Bluetooth discovery
    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.let {
                        val name = try { it.name } catch (e: Exception) { null } ?: "Thiết bị Bluetooth"
                        val address = it.address
                        val current = _discoveredDevices.value.toMutableList()
                        if (current.none { d -> d.address == address }) {
                            current.add(BluetoothDeviceItem(name, address, false))
                            _discoveredDevices.value = current
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                }
            }
        }
    }

    private var isReceiverRegistered = false

    fun clearConnectionError() {
        _connectionErrorMessage.value = null
        internetManager.clearConnectionError()
    }

    fun setConnectionMedium(medium: ConnectionMedium) {
        _connectionMedium.value = medium
        clearConnectionError()
        if (medium != ConnectionMedium.INTERNET) {
            internetManager.disconnect()
        }
    }

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceItem> {
        return try {
            bluetoothAdapter?.bondedDevices?.map {
                BluetoothDeviceItem(it.name ?: "Thiết bị đã ghép đôi", it.address, true)
            } ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching paired devices", e)
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        if (!isBluetoothEnabled()) return
        clearConnectionError()
        registerReceiver()
        _discoveredDevices.value = emptyList()
        _isScanning.value = true
        try {
            bluetoothAdapter?.cancelDiscovery()
            val started = bluetoothAdapter?.startDiscovery() ?: false
            if (!started) {
                _isScanning.value = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start discovery", e)
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        try {
            bluetoothAdapter?.cancelDiscovery()
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling discovery", e)
        }
        _isScanning.value = false
    }

    private fun registerReceiver() {
        if (!isReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(discoveryReceiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    context.registerReceiver(discoveryReceiver, filter)
                }
                isReceiverRegistered = true
            } catch (e: Exception) {
                Log.e(TAG, "Error registering receiver", e)
            }
        }
    }

    private fun unregisterReceiver() {
        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(discoveryReceiver)
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering receiver", e)
            }
            isReceiverRegistered = false
        }
    }

    fun requestBluetoothDiscoverable(activityContext: Context, durationSec: Int = 300) {
        try {
            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, durationSec)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activityContext.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to request discoverable", e)
        }
    }

    // ==========================================
    // 1. BLUETOOTH BACKGROUND LOBBY LISTENER & CHALLENGE PROTOCOL
    // ==========================================

    /**
     * Starts listening in the lobby so this device can receive incoming challenges
     * from nearby players even without tapping "Tạo Phòng" first!
     */
    @SuppressLint("MissingPermission")
    fun startBluetoothLobbyListener(localPlayerName: String) {
        if (!isBluetoothEnabled()) return
        if (lobbyListenerJob?.isActive == true) return

        lobbyListenerJob = coroutineScope.launch {
            try {
                lobbyServerSocket = try {
                    bluetoothAdapter?.listenUsingInsecureRfcommWithServiceRecord(APP_NAME, DUEL_UUID)
                } catch (e: Exception) {
                    bluetoothAdapter?.listenUsingRfcommWithServiceRecord(APP_NAME, DUEL_UUID)
                }

                while (isActive && _connectionStatus.value == ConnectionStatus.IDLE) {
                    val socket = try {
                        lobbyServerSocket?.accept()
                    } catch (e: Exception) {
                        null
                    } ?: break

                    // An incoming connection occurred! Read initial challenge packet with 8s timeout
                    val reader = BufferedReader(InputStreamReader(socket.inputStream, "UTF-8"))
                    val line = withTimeoutOrNull(8000L) {
                        try { reader.readLine() } catch (e: Exception) { null }
                    }

                    if (line != null && line.contains("CHALLENGE_INVITE")) {
                        val json = JSONObject(line)
                        val data = json.optJSONObject("data") ?: JSONObject()
                        val challenger = data.optString("challengerName", "Đối thủ")
                        val mode = data.optString("mode", "FAST_CHOICE")
                        val rounds = data.optInt("rounds", 5)
                        val address = socket.remoteDevice?.address ?: ""

                        pendingChallengeSocket = socket
                        withContext(Dispatchers.Main) {
                            _incomingChallenge.value = IncomingBluetoothChallenge(challenger, mode, rounds, address)
                        }
                        // Stop accept loop while challenge is pending or accepted
                        break
                    } else if (line != null && line.contains("HANDSHAKE")) {
                        // Direct connection without challenge popup
                        activeSocket = socket
                        val remoteName = try { socket.remoteDevice?.name } catch (e: Exception) { null } ?: "Chủ phòng Bluetooth"
                        withContext(Dispatchers.Main) {
                            _opponentName.value = remoteName
                            _connectionMedium.value = ConnectionMedium.BLUETOOTH
                            _connectionStatus.value = ConnectionStatus.CONNECTED
                        }
                        startIoStreamsWithInitialLine(socket.inputStream, socket.outputStream, localPlayerName, isHost = false, initialLine = line)
                        break
                    } else {
                        try { socket.close() } catch (e: Exception) {}
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "Bluetooth lobby listener ended: ${e.message}")
            }
        }
    }

    fun stopBluetoothLobbyListener() {
        lobbyListenerJob?.cancel()
        try {
            lobbyServerSocket?.close()
        } catch (e: Exception) {}
        lobbyServerSocket = null
    }

    /**
     * Accepts an incoming challenge from another player.
     */
    fun acceptChallenge(localPlayerName: String) {
        val socket = pendingChallengeSocket ?: return
        val challenge = _incomingChallenge.value ?: return

        coroutineScope.launch {
            try {
                val acceptResp = JSONObject().apply {
                    put("type", "CHALLENGE_ACCEPT")
                    put("data", JSONObject().apply {
                        put("playerName", localPlayerName)
                    })
                }
                val pWriter = PrintWriter(OutputStreamWriter(socket.outputStream, "UTF-8"), true)
                pWriter.println(acceptResp.toString())
                pWriter.flush()

                activeSocket = socket
                withContext(Dispatchers.Main) {
                    _incomingChallenge.value = null
                    _connectionMedium.value = ConnectionMedium.BLUETOOTH
                    _opponentName.value = challenge.challengerName
                    _connectionStatus.value = ConnectionStatus.CONNECTED
                }
                startIoStreams(socket.inputStream, socket.outputStream, localPlayerName, isHost = false)
            } catch (e: Exception) {
                Log.e(TAG, "Error accepting challenge", e)
                withContext(Dispatchers.Main) {
                    _incomingChallenge.value = null
                    _connectionErrorMessage.value = "Chấp nhận thách đấu thất bại: ${e.message}"
                }
                try { socket.close() } catch (ex: Exception) {}
            }
        }
    }

    /**
     * Declines an incoming challenge from another player.
     */
    fun rejectChallenge() {
        val socket = pendingChallengeSocket
        coroutineScope.launch {
            try {
                if (socket != null && socket.isConnected) {
                    val rejectResp = JSONObject().apply {
                        put("type", "CHALLENGE_REJECT")
                        put("data", JSONObject().apply { put("reason", "Đối thủ đã từ chối lời thách đấu.") })
                    }
                    val pWriter = PrintWriter(OutputStreamWriter(socket.outputStream, "UTF-8"), true)
                    pWriter.println(rejectResp.toString())
                    pWriter.flush()
                }
            } catch (e: Exception) {
                // ignore
            } finally {
                try { socket?.close() } catch (e: Exception) {}
                pendingChallengeSocket = null
                withContext(Dispatchers.Main) {
                    _incomingChallenge.value = null
                }
            }
        }
    }

    /**
     * Multi-strategy RFCOMM connect with fallback to insecure RFCOMM and reflection.
     */
    @SuppressLint("MissingPermission")
    private suspend fun createAndConnectRfcommSocket(device: BluetoothDevice): BluetoothSocket? = withContext(Dispatchers.IO) {
        val strategies = listOf<() -> BluetoothSocket?>(
            // Strategy 1: Insecure RFCOMM service record (Most reliable across Android 9-15 without pre-pairing)
            { device.createInsecureRfcommSocketToServiceRecord(DUEL_UUID) },
            // Strategy 2: Standard Secure RFCOMM service record (Standard paired devices)
            { device.createRfcommSocketToServiceRecord(DUEL_UUID) },
            // Strategy 3: Reflection insecure RFCOMM channel 1
            {
                try {
                    val m = device.javaClass.getMethod("createInsecureRfcommSocket", Int::class.javaPrimitiveType)
                    m.invoke(device, 1) as? BluetoothSocket
                } catch (e: Exception) { null }
            },
            // Strategy 4: Reflection secure RFCOMM channel 1
            {
                try {
                    val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    m.invoke(device, 1) as? BluetoothSocket
                } catch (e: Exception) { null }
            }
        )

        for (strategy in strategies) {
            try {
                val socket = strategy.invoke() ?: continue
                withTimeout(4500L) {
                    socket.connect()
                }
                if (socket.isConnected) {
                    return@withContext socket
                } else {
                    try { socket.close() } catch (e: Exception) {}
                }
            } catch (e: Exception) {
                // try next strategy
            }
        }
        null
    }

    /**
     * Actively challenge a discovered Bluetooth device.
     */
    @SuppressLint("MissingPermission")
    fun sendChallengeInvite(
        deviceAddress: String,
        localPlayerName: String,
        mode: String,
        rounds: Int,
        onStatusUpdate: (String) -> Unit,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        disconnect()
        clearConnectionError()
        _connectionMedium.value = ConnectionMedium.BLUETOOTH
        _connectionStatus.value = ConnectionStatus.CONNECTING

        connectJob = coroutineScope.launch {
            try {
                onStatusUpdate("Đang dừng quét để chuẩn bị kết nối...")
                stopDiscovery()
                delay(120) // Ensure radio finishes cancelling discovery

                val device = bluetoothAdapter?.getRemoteDevice(deviceAddress)
                val targetName = try { device?.name } catch (e: Exception) { null } ?: "Đối thủ Bluetooth"
                _opponentName.value = targetName

                onStatusUpdate("Đang bắt tay Bluetooth với $targetName...")
                val socket = if (device != null) createAndConnectRfcommSocket(device) else null

                if (socket != null && socket.isConnected) {
                    onStatusUpdate("Đã kết nối! Đang gửi lời khiêu chiến...")

                    val invitePacket = JSONObject().apply {
                        put("type", "CHALLENGE_INVITE")
                        put("data", JSONObject().apply {
                            put("challengerName", localPlayerName)
                            put("mode", mode)
                            put("rounds", rounds)
                        })
                    }

                    val pWriter = PrintWriter(OutputStreamWriter(socket.outputStream, "UTF-8"), true)
                    val pReader = BufferedReader(InputStreamReader(socket.inputStream, "UTF-8"))
                    pWriter.println(invitePacket.toString())
                    pWriter.flush()

                    onStatusUpdate("⏳ Đang đợi $targetName bấm Chấp Nhận...")

                    // Await response from opponent with 25s timeout for opponent to click Accept
                    val respLine = withTimeoutOrNull(25000L) {
                        try { pReader.readLine() } catch (e: Exception) { null }
                    }

                    if (respLine != null && respLine.contains("CHALLENGE_ACCEPT")) {
                        activeSocket = socket
                        withContext(Dispatchers.Main) {
                            _connectionStatus.value = ConnectionStatus.CONNECTED
                            onResult(true, null)
                        }
                        startIoStreams(socket.inputStream, socket.outputStream, localPlayerName, isHost = true)
                    } else if (respLine != null && respLine.contains("CHALLENGE_REJECT")) {
                        try { socket.close() } catch (e: Exception) {}
                        withContext(Dispatchers.Main) {
                            _connectionStatus.value = ConnectionStatus.IDLE
                            onResult(false, "$targetName đã từ chối lời thách đấu!")
                        }
                    } else {
                        try { socket.close() } catch (e: Exception) {}
                        withContext(Dispatchers.Main) {
                            _connectionStatus.value = ConnectionStatus.IDLE
                            onResult(false, "$targetName không phản hồi lời thách đấu.")
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        _connectionStatus.value = ConnectionStatus.IDLE
                        onResult(
                            false,
                            "Không thể kết nối tới $targetName.\n\n💡 Cách khắc phục nhanh:\n1. Nhắc đối thủ mở ứng dụng vào mục 'Đấu Trường 1vs1' tab Bluetooth.\n2. Bật Bluetooth trên cả 2 máy.\n3. Ghép đôi 2 máy trong Cài đặt Bluetooth một lần để kết nối ngay tức thì!"
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Challenge error", e)
                withContext(Dispatchers.Main) {
                    _connectionStatus.value = ConnectionStatus.IDLE
                    onResult(
                        false,
                        "Lỗi kết nối Bluetooth: ${e.localizedMessage ?: "Hãy đảm bảo máy đối thủ đang mở sảnh Bluetooth!"}"
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startHosting(localPlayerName: String) {
        disconnect()
        clearConnectionError()
        _connectionMedium.value = ConnectionMedium.BLUETOOTH
        _connectionStatus.value = ConnectionStatus.WAITING_FOR_PLAYER
        _opponentName.value = "Đang chờ đối thủ..."

        acceptJob = coroutineScope.launch {
            try {
                serverSocket = try {
                    bluetoothAdapter?.listenUsingInsecureRfcommWithServiceRecord(APP_NAME, DUEL_UUID)
                } catch (e: Exception) {
                    bluetoothAdapter?.listenUsingRfcommWithServiceRecord(APP_NAME, DUEL_UUID)
                }
                val socket = serverSocket?.accept()
                serverSocket?.close()
                serverSocket = null

                if (socket != null && socket.isConnected) {
                    activeSocket = socket
                    val remoteDevice = socket.remoteDevice
                    val remoteName = try { remoteDevice.name } catch (e: Exception) { null } ?: "Đối thủ Bluetooth"
                    _opponentName.value = remoteName
                    _connectionStatus.value = ConnectionStatus.CONNECTED

                    startIoStreams(socket.inputStream, socket.outputStream, localPlayerName, isHost = true)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Bluetooth Hosting failed or cancelled", e)
                if (_connectionStatus.value == ConnectionStatus.WAITING_FOR_PLAYER) {
                    _connectionStatus.value = ConnectionStatus.IDLE
                    _connectionErrorMessage.value = "Hủy phòng Bluetooth hoặc lỗi kết nối. Hãy thử lại!"
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(deviceAddress: String, localPlayerName: String) {
        disconnect()
        clearConnectionError()
        _connectionMedium.value = ConnectionMedium.BLUETOOTH
        _connectionStatus.value = ConnectionStatus.CONNECTING
        _opponentName.value = "Đang kết nối Bluetooth..."

        connectJob = coroutineScope.launch {
            try {
                stopDiscovery()
                delay(100)
                val device = bluetoothAdapter?.getRemoteDevice(deviceAddress)
                val socket = if (device != null) createAndConnectRfcommSocket(device) else null

                if (socket != null && socket.isConnected) {
                    activeSocket = socket
                    val remoteName = try { device?.name } catch (e: Exception) { null } ?: "Chủ phòng Bluetooth"
                    _opponentName.value = remoteName
                    _connectionStatus.value = ConnectionStatus.CONNECTED

                    startIoStreams(socket.inputStream, socket.outputStream, localPlayerName, isHost = false)
                } else {
                    _connectionStatus.value = ConnectionStatus.IDLE
                    _connectionErrorMessage.value = "Không thể kết nối tới thiết bị Bluetooth. Hãy chắc chắn máy đối thủ đang mở mục Đấu Trường 1vs1!"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Bluetooth connection failed", e)
                _connectionStatus.value = ConnectionStatus.IDLE
                _connectionErrorMessage.value = "Kết nối Bluetooth thất bại. Hãy kiểm tra 2 máy đã ghép đôi trong Cài đặt và chủ phòng đã mở phòng!"
            }
        }
    }

    // ==========================================
    // 2. WI-FI / HOTSPOT LOCAL OFFLINE MODE (HOST & CLIENT)
    // ==========================================

    private fun acquireMulticastLock() {
        try {
            if (multicastLock == null) {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wifiManager?.createMulticastLock("VocaPlayDuelMulticastLock")?.apply {
                    setReferenceCounted(true)
                }
            }
            multicastLock?.acquire()
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring MulticastLock", e)
        }
    }

    private fun releaseMulticastLock() {
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing MulticastLock", e)
        }
    }

    fun getLocalIpAddress(): String {
        try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val addrs = Collections.list(intf.inetAddresses)
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val ip = addr.hostAddress ?: continue
                        if (!ip.startsWith("127.")) {
                            return ip
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting IP", e)
        }
        return "127.0.0.1"
    }

    private fun getBroadcastAddresses(): List<InetAddress> {
        val broadcastList = mutableListOf<InetAddress>()
        try {
            broadcastList.add(InetAddress.getByName("255.255.255.255"))
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                for (ia in intf.interfaceAddresses) {
                    ia.broadcast?.let {
                        if (!broadcastList.contains(it)) {
                            broadcastList.add(it)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error finding broadcast addresses", e)
        }
        return broadcastList
    }

    private fun generateRoomCode(ip: String): String {
        val parts = ip.split(".")
        return if (parts.size == 4) {
            val p3 = parts[2].padStart(2, '0').takeLast(2)
            val p4 = parts[3].padStart(2, '0').takeLast(2)
            "$p3$p4"
        } else {
            (1000..9999).random().toString()
        }
    }

    fun startWifiHosting(localPlayerName: String) {
        disconnect()
        clearConnectionError()
        _connectionMedium.value = ConnectionMedium.WIFI_LAN
        _connectionStatus.value = ConnectionStatus.WAITING_FOR_PLAYER
        _opponentName.value = "Đang chờ đối thủ..."

        val ip = getLocalIpAddress()
        _localWifiIp.value = ip
        val code = generateRoomCode(ip)
        _wifiRoomCode.value = code

        acceptJob = coroutineScope.launch {
            try {
                acquireMulticastLock()
                tcpServerSocket = ServerSocket(TCP_PORT)
                startUdpBroadcast(localPlayerName, code, TCP_PORT)

                while (isActive && _connectionStatus.value == ConnectionStatus.WAITING_FOR_PLAYER) {
                    val socket = tcpServerSocket?.accept() ?: break
                    socket.soTimeout = 3000
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), "UTF-8"))
                    val firstLine = try { reader.readLine() } catch (e: Exception) { null }

                    if (firstLine != null && firstLine.contains("PING_ROOM")) {
                        try {
                            val probeResp = JSONObject().apply {
                                put("type", "ROOM_INFO")
                                put("name", localPlayerName)
                                put("ip", ip)
                                put("port", TCP_PORT)
                                put("code", code)
                            }.toString()
                            val probeWriter = PrintWriter(OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true)
                            probeWriter.println(probeResp)
                            probeWriter.flush()
                        } catch (e: Exception) {}
                        try { socket.close() } catch (e: Exception) {}
                        continue
                    } else if (firstLine != null) {
                        tcpActiveSocket = socket
                        socket.soTimeout = 0
                        val remoteIp = socket.inetAddress?.hostAddress ?: "Đối thủ Wi-Fi"
                        _opponentName.value = remoteIp
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        stopUdpBroadcast()

                        startIoStreamsWithInitialLine(
                            socket.getInputStream(),
                            socket.getOutputStream(),
                            localPlayerName,
                            isHost = true,
                            initialLine = firstLine
                        )
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Wi-Fi hosting failed or cancelled", e)
                if (_connectionStatus.value == ConnectionStatus.WAITING_FOR_PLAYER) {
                    _connectionStatus.value = ConnectionStatus.IDLE
                    _connectionErrorMessage.value = "Đóng phòng Wi-Fi hoặc cổng mạng đang bận."
                }
            }
        }
    }

    fun connectToWifiRoom(ip: String, port: Int = TCP_PORT, localPlayerName: String) {
        disconnect()
        clearConnectionError()
        _connectionMedium.value = ConnectionMedium.WIFI_LAN
        _connectionStatus.value = ConnectionStatus.CONNECTING
        _opponentName.value = "Đang kết nối tới $ip..."

        connectJob = coroutineScope.launch {
            try {
                stopWifiDiscovery()
                val socket = Socket()
                socket.connect(InetSocketAddress(ip, port), 5000)

                if (socket.isConnected) {
                    tcpActiveSocket = socket
                    _opponentName.value = "Chủ phòng ($ip)"
                    _connectionStatus.value = ConnectionStatus.CONNECTED

                    startIoStreams(socket.getInputStream(), socket.getOutputStream(), localPlayerName, isHost = false)
                } else {
                    _connectionStatus.value = ConnectionStatus.IDLE
                    _connectionErrorMessage.value = "Không thể kết nối đến máy chủ $ip:$port."
                }
            } catch (e: Exception) {
                Log.e(TAG, "Wi-Fi connection failed", e)
                _connectionStatus.value = ConnectionStatus.IDLE
                _connectionErrorMessage.value = "Kết nối đến $ip thất bại! Hãy chắc chắn 2 máy cùng chung Wi-Fi hoặc Hotspot và chủ phòng đã bấm 'Tạo Phòng'."
            }
        }
    }

    fun connectByRoomCodeOrIp(target: String, localPlayerName: String) {
        val clean = target.trim().replace("#", "").replace(" ", "").replace("-", "")
        if (clean.isBlank()) {
            _connectionErrorMessage.value = "Vui lòng nhập Mã phòng hoặc Địa chỉ IP!"
            return
        }

        clearConnectionError()

        val matchedRoom = _discoveredWifiRooms.value.firstOrNull {
            it.roomCode.equals(clean, ignoreCase = true) || it.ip.equals(clean, ignoreCase = true)
        }
        if (matchedRoom != null) {
            connectToWifiRoom(matchedRoom.ip, matchedRoom.port, localPlayerName)
            return
        }

        if (clean.contains(".")) {
            val parts = clean.split(":")
            val ipPart = parts[0]
            val port = if (parts.size > 1) parts[1].toIntOrNull() ?: TCP_PORT else TCP_PORT

            val dots = ipPart.count { it == '.' }
            val resolvedIp = when (dots) {
                3 -> ipPart
                1 -> {
                    val myIp = getLocalIpAddress()
                    val p = myIp.split(".")
                    if (p.size >= 2) "${p[0]}.${p[1]}.$ipPart" else ipPart
                }
                else -> ipPart
            }
            connectToWifiRoom(resolvedIp, port, localPlayerName)
            return
        }

        _connectionStatus.value = ConnectionStatus.CONNECTING
        _opponentName.value = "Đang tìm phòng mã $clean..."

        connectJob = coroutineScope.launch {
            val myIp = getLocalIpAddress()
            val myParts = myIp.split(".")
            val mySubnet = if (myParts.size == 4) "${myParts[0]}.${myParts[1]}.${myParts[2]}" else "192.168.1"
            val candidateIps = mutableListOf<String>()

            if (clean.length in 1..3) {
                candidateIps.add("$mySubnet.$clean")
            }

            if (clean.length == 4 && myParts.size == 4) {
                val p3 = clean.substring(0, 2).toIntOrNull()
                val p4 = clean.substring(2, 4).toIntOrNull()
                if (p3 != null && p4 != null) {
                    val base = "${myParts[0]}.${myParts[1]}"
                    candidateIps.add("$base.$p3.$p4")
                    candidateIps.add("$mySubnet.$p4")
                }
            }

            if (clean == "4301" || clean == "1") {
                candidateIps.add(0, "192.168.43.1")
            }

            var connected = false
            for (candidate in candidateIps.distinct()) {
                if (!isActive) break
                try {
                    val socket = Socket()
                    socket.connect(InetSocketAddress(candidate, TCP_PORT), 2000)
                    if (socket.isConnected) {
                        tcpActiveSocket = socket
                        _opponentName.value = "Chủ phòng ($candidate)"
                        _connectionStatus.value = ConnectionStatus.CONNECTED
                        startIoStreams(socket.getInputStream(), socket.getOutputStream(), localPlayerName, isHost = false)
                        connected = true
                        break
                    }
                } catch (e: Exception) {}
            }

            if (connected) return@launch

            val foundRoomIp = probeSubnetForSpecificCode(mySubnet, clean)
            if (foundRoomIp != null && isActive) {
                connectToWifiRoom(foundRoomIp, TCP_PORT, localPlayerName)
            } else {
                _connectionStatus.value = ConnectionStatus.IDLE
                _connectionErrorMessage.value = "Không tìm thấy phòng có mã $clean trên mạng Wi-Fi. Hãy kiểm tra cả 2 máy kết nối chung Wi-Fi/Hotspot hoặc dùng mục 'Online Internet'!"
            }
        }
    }

    private suspend fun probeSubnetForSpecificCode(subnet: String, targetCode: String): String? = withContext(Dispatchers.IO) {
        val myIp = getLocalIpAddress()
        val ipList = (1..254).map { "$subnet.$it" }.filter { it != myIp }.toMutableList()
        if (myIp != "192.168.43.1") {
            ipList.add(0, "192.168.43.1")
        }

        var matchIp: String? = null
        val chunks = ipList.chunked(32)
        for (chunk in chunks) {
            if (!isActive || matchIp != null) break
            val deferreds = chunk.map { targetIp ->
                async { probeSingleIpForCode(targetIp, targetCode) }
            }
            val results = deferreds.awaitAll()
            val found = results.firstOrNull { it != null }
            if (found != null) {
                matchIp = found
                break
            }
        }
        matchIp
    }

    private fun probeSingleIpForCode(targetIp: String, targetCode: String): String? {
        var socket: Socket? = null
        return try {
            socket = Socket()
            socket.connect(InetSocketAddress(targetIp, TCP_PORT), 350)
            socket.soTimeout = 1200
            val pWriter = PrintWriter(OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true)
            val pReader = BufferedReader(InputStreamReader(socket.getInputStream(), "UTF-8"))
            pWriter.println(JSONObject().apply { put("type", "PING_ROOM") }.toString())
            pWriter.flush()

            val line = pReader.readLine()
            if (line != null) {
                val json = JSONObject(line)
                val code = json.optString("code", "")
                if (code.equals(targetCode, ignoreCase = true) || targetCode.isBlank()) {
                    targetIp
                } else null
            } else null
        } catch (e: Exception) {
            null
        } finally {
            try { socket?.close() } catch (e: Exception) {}
        }
    }

    fun startWifiDiscovery() {
        _isScanningWifi.value = true
        _discoveredWifiRooms.value = emptyList()
        clearConnectionError()
        acquireMulticastLock()

        udpListenJob?.cancel()
        udpListenJob = coroutineScope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(UDP_DISCOVERY_PORT))
                    broadcast = true
                    soTimeout = 3000
                }
                val buffer = ByteArray(1024)

                while (isActive && _isScanningWifi.value) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket.receive(packet)
                        val jsonStr = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val json = JSONObject(jsonStr)
                        val hostName = json.optString("name", "Chủ phòng Wi-Fi")
                        val ip = json.optString("ip")
                        val port = json.optInt("port", TCP_PORT)
                        val code = json.optString("code", "")

                        val myIp = getLocalIpAddress()
                        if (ip.isNotBlank() && ip != myIp) {
                            val currentList = _discoveredWifiRooms.value.toMutableList()
                            if (currentList.none { it.ip == ip && it.port == port }) {
                                currentList.add(WifiRoomItem(hostName, ip, port, code))
                                _discoveredWifiRooms.value = currentList
                            }
                        }
                    } catch (e: SocketTimeoutException) {
                    } catch (e: Exception) {
                        if (isActive) delay(300)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "UDP listen error", e)
            } finally {
                socket?.close()
            }
        }

        subnetProbeJob?.cancel()
        subnetProbeJob = coroutineScope.launch {
            try {
                val myIp = getLocalIpAddress()
                if (myIp != "127.0.0.1") {
                    val prefix = myIp.substringBeforeLast(".")
                    val ipList = (1..254).map { "$prefix.$it" }.filter { it != myIp }.toMutableList()
                    if (myIp != "192.168.43.1") {
                        ipList.add(0, "192.168.43.1")
                    }

                    val batches = ipList.chunked(32)
                    for (batch in batches) {
                        if (!isActive || !_isScanningWifi.value) break
                        batch.map { targetIp ->
                            async { probeIpForRoomInfo(targetIp) }
                        }.awaitAll()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Subnet probe error", e)
            }
        }
    }

    private fun probeIpForRoomInfo(targetIp: String) {
        var socket: Socket? = null
        try {
            socket = Socket()
            socket.connect(InetSocketAddress(targetIp, TCP_PORT), 350)
            socket.soTimeout = 1200
            val pWriter = PrintWriter(OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true)
            val pReader = BufferedReader(InputStreamReader(socket.getInputStream(), "UTF-8"))
            pWriter.println(JSONObject().apply { put("type", "PING_ROOM") }.toString())
            pWriter.flush()

            val line = pReader.readLine()
            if (line != null) {
                val json = JSONObject(line)
                if (json.optString("type") == "ROOM_INFO") {
                    val hostName = json.optString("name", "Chủ phòng Wi-Fi")
                    val code = json.optString("code", "")
                    val port = json.optInt("port", TCP_PORT)
                    val currentList = _discoveredWifiRooms.value.toMutableList()
                    if (currentList.none { it.ip == targetIp }) {
                        currentList.add(WifiRoomItem(hostName, targetIp, port, code))
                        _discoveredWifiRooms.value = currentList
                    }
                }
            }
        } catch (e: Exception) {
        } finally {
            try { socket?.close() } catch (e: Exception) {}
        }
    }

    fun stopWifiDiscovery() {
        _isScanningWifi.value = false
        udpListenJob?.cancel()
        subnetProbeJob?.cancel()
        releaseMulticastLock()
    }

    private fun startUdpBroadcast(roomName: String, roomCode: String, port: Int) {
        udpBroadcastJob?.cancel()
        udpBroadcastJob = coroutineScope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply { broadcast = true }
                val localIp = getLocalIpAddress()
                val payload = JSONObject().apply {
                    put("name", roomName)
                    put("ip", localIp)
                    put("port", port)
                    put("code", roomCode)
                }.toString().toByteArray(Charsets.UTF_8)

                val broadcastAddrs = getBroadcastAddresses()

                while (isActive && _connectionStatus.value == ConnectionStatus.WAITING_FOR_PLAYER) {
                    for (bAddr in broadcastAddrs) {
                        try {
                            val packet = DatagramPacket(payload, payload.size, bAddr, UDP_DISCOVERY_PORT)
                            socket.send(packet)
                        } catch (e: Exception) {}
                    }
                    delay(800)
                }
            } catch (e: Exception) {
                Log.e(TAG, "UDP broadcast error", e)
            } finally {
                socket?.close()
            }
        }
    }

    private fun stopUdpBroadcast() {
        udpBroadcastJob?.cancel()
        releaseMulticastLock()
    }

    // ==========================================
    // 3. BOT PRACTICE MODE
    // ==========================================

    fun startBotMode(botName: String = "AI CyberDuel ⚡") {
        disconnect()
        clearConnectionError()
        _opponentName.value = botName
        _connectionStatus.value = ConnectionStatus.BOT_CONNECTED
    }

    // ==========================================
    // 4. COMMON STREAM IO & PACKET PROTOCOL
    // ==========================================

    private fun startIoStreams(
        inputStream: java.io.InputStream,
        outputStream: java.io.OutputStream,
        localPlayerName: String,
        isHost: Boolean
    ) {
        startIoStreamsWithInitialLine(inputStream, outputStream, localPlayerName, isHost, initialLine = null)
    }

    private fun startIoStreamsWithInitialLine(
        inputStream: java.io.InputStream,
        outputStream: java.io.OutputStream,
        localPlayerName: String,
        isHost: Boolean,
        initialLine: String?
    ) {
        try {
            writer = PrintWriter(OutputStreamWriter(outputStream, "UTF-8"), true)
            val reader = BufferedReader(InputStreamReader(inputStream, "UTF-8"))

            val handshake = JSONObject().apply {
                put("playerName", localPlayerName)
                put("isHost", isHost)
            }
            sendPacket("HANDSHAKE", handshake)

            if (initialLine != null && initialLine.isNotBlank()) {
                coroutineScope.launch {
                    parseIncomingMessage(initialLine)
                }
            }

            readerJob = coroutineScope.launch {
                try {
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        if (line.isNotBlank()) {
                            parseIncomingMessage(line)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Socket read error / disconnected", e)
                } finally {
                    handleDisconnect()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error opening socket streams", e)
            handleDisconnect()
        }
    }

    private suspend fun parseIncomingMessage(line: String) {
        try {
            val json = JSONObject(line)
            val type = json.optString("type")
            val data = json.optJSONObject("data") ?: JSONObject()

            if (type == "HANDSHAKE") {
                val opponentName = data.optString("playerName")
                if (opponentName.isNotBlank()) {
                    _opponentName.value = opponentName
                }
            }

            withContext(Dispatchers.Main) {
                onPacketReceived?.invoke(type, data)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing packet: $line", e)
        }
    }

    fun sendPacket(type: String, data: JSONObject) {
        if (_connectionStatus.value == ConnectionStatus.BOT_CONNECTED) {
            return
        }

        if (_connectionMedium.value == ConnectionMedium.INTERNET) {
            internetManager.sendPacket(type, data)
            return
        }

        coroutineScope.launch {
            try {
                val packet = JSONObject().apply {
                    put("type", type)
                    put("data", data)
                }
                writer?.println(packet.toString())
                writer?.flush()
            } catch (e: Exception) {
                Log.e(TAG, "Error sending packet: $type", e)
            }
        }
    }

    private fun handleDisconnect() {
        coroutineScope.launch(Dispatchers.Main) {
            if (_connectionStatus.value == ConnectionStatus.CONNECTED) {
                _connectionStatus.value = ConnectionStatus.IDLE
                onOpponentDisconnected?.invoke()
            }
        }
    }

    fun disconnect() {
        stopDiscovery()
        stopWifiDiscovery()
        stopUdpBroadcast()
        stopBluetoothLobbyListener()
        unregisterReceiver()
        releaseMulticastLock()

        internetManager.disconnect()

        acceptJob?.cancel()
        connectJob?.cancel()
        readerJob?.cancel()

        try { writer?.close() } catch (e: Exception) {}
        writer = null

        try { activeSocket?.close() } catch (e: Exception) {}
        activeSocket = null

        try { pendingChallengeSocket?.close() } catch (e: Exception) {}
        pendingChallengeSocket = null

        try { serverSocket?.close() } catch (e: Exception) {}
        serverSocket = null

        try { tcpActiveSocket?.close() } catch (e: Exception) {}
        tcpActiveSocket = null

        try { tcpServerSocket?.close() } catch (e: Exception) {}
        tcpServerSocket = null

        _connectionStatus.value = ConnectionStatus.IDLE
        _incomingChallenge.value = null
    }
}
