using System;
using System.Collections;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Net.NetworkInformation;
using System.Net.Sockets;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;

namespace BQVocaPlayNativeBridge
{
    public sealed class DuelNativeBridge : IDisposable
    {
        public const int BRIDGE_HTTP_PORT = 18880;
        public const int WIFI_TCP_PORT = 8888;
        public const int WIFI_UDP_DISCOVERY_PORT = 8889;
        public const int INTERNET_UDP_RELAY_PORT = 8891;
        public static readonly Guid DUEL_UUID = new Guid("fa87c0d0-afac-11de-8a39-0800200c9a66");

        private readonly object _sync = new object();
        private readonly JavaScriptSerializer _json = new JavaScriptSerializer { MaxJsonLength = 8 * 1024 * 1024 };

        private HttpListener _httpListener;
        private Thread _httpThread;
        private volatile bool _running;
        public DateTime LastPollUtc { get; private set; }

        // Shared State matching app.js applyNativeBridgeState()
        private string _status = "IDLE"; // IDLE | WAITING_FOR_PLAYER | CONNECTING | CONNECTED
        private string _medium = "";     // "" | WIFI | BLUETOOTH
        private bool _isHost = false;
        private string _opponentName = "";
        private string _statusMessage = "";
        private string _errorMessage = null;
        private bool _firewallReady = false;
        private string _localPlayerName = Environment.MachineName;

        // Wi-Fi State
        private TcpListener _wifiTcpListener;
        private Thread _wifiAcceptThread;
        private Thread _wifiBroadcastThread;
        private UdpClient _wifiScanUdp;
        private Thread _wifiScanThread;
        private volatile bool _isScanningWifi = false;
        private CancellationTokenSource _wifiScanCts;
        private readonly List<WifiRoomInfo> _discoveredWifiRooms = new List<WifiRoomInfo>();

        // Internet Mode UDP 8891 LAN Relay (zero-latency mirror matching InternetDuelManager.kt)
        private string _activeInternetRoomCode = "";
        private UdpClient _internetRelayUdp;
        private Thread _internetRelayThread;
        private readonly object _internetRelaySync = new object();

        // Bluetooth State
        private string _btRadioName = "";
        private string _btRadioAddress = "";
        private volatile bool _isScanningBt = false;
        private readonly List<BtDeviceInfo> _discoveredBtDevices = new List<BtDeviceInfo>();
        private IntPtr _btListenSock = IntPtr.Zero;
        private Thread _btAcceptThread;
        private IntPtr _btActiveSock = IntPtr.Zero;
        private IntPtr _btPendingChallengeSock = IntPtr.Zero;
        private StreamReader _btPendingReader;
        private StreamWriter _btPendingWriter;
        private IncomingChallengeInfo _incomingChallenge = null;
        private OutgoingChallengeInfo _outgoingChallenge = null;
        private CancellationTokenSource _btOutgoingCts;
        private bool _wsaInitialized = false;

        // Active Stream IO (either TCP 8888 or Bluetooth RFCOMM)
        private TcpClient _activeTcpClient;
        private NetworkStream _activeTcpStream;
        private StreamWriter _activeWriter;
        private Thread _readerThread;
        private readonly Queue<Dictionary<string, object>> _incomingPackets = new Queue<Dictionary<string, object>>();

        private class WifiRoomInfo
        {
            public string name;
            public string address;
            public int port;
            public string roomCode;
        }

        private class BtDeviceInfo
        {
            public string name;
            public string address;
            public string roomCode;
            public bool isBonded;
            public bool isConnected;
            public string deviceType;
        }

        private class IncomingChallengeInfo
        {
            public string challengerName;
            public string mode;
            public int rounds;
            public string deviceAddress;
            public string mediumLabel;
        }

        private class OutgoingChallengeInfo
        {
            public string name;
            public string address;
            public string statusText;
            public bool isConnecting;
            public string errorMessage;
        }

        public bool Start()
        {
            if (_running) return true;
            try
            {
                EnsureWsa();
                RefreshBtRadioInfo();
                RefreshPairedBtDevices();
                _firewallReady = CheckFirewallRuleExists();

                _httpListener = new HttpListener();
                _httpListener.Prefixes.Add("http://127.0.0.1:" + BRIDGE_HTTP_PORT + "/");
                _httpListener.Prefixes.Add("http://localhost:" + BRIDGE_HTTP_PORT + "/");
                _httpListener.Start();
                _running = true;
                LastPollUtc = DateTime.UtcNow;

                _httpThread = new Thread(HttpServeLoop) { IsBackground = true, Name = "BQ_DuelBridge_HTTP" };
                _httpThread.Start();
                return true;
            }
            catch (Exception ex)
            {
                Debug.WriteLine("DuelNativeBridge.Start failed: " + ex.Message);
                _running = false;
                return false;
            }
        }

        public void Stop()
        {
            _running = false;
            DisconnectAll();
            try { if (_httpListener != null) _httpListener.Stop(); } catch { }
            try { if (_httpListener != null) _httpListener.Close(); } catch { }
            _httpListener = null;
            if (_wsaInitialized)
            {
                try { NativeBt.WSACleanup(); } catch { }
                _wsaInitialized = false;
            }
        }

        public void Dispose()
        {
            Stop();
        }

        private void HttpServeLoop()
        {
            while (_running && _httpListener != null && _httpListener.IsListening)
            {
                try
                {
                    var ctx = _httpListener.GetContext();
                    ThreadPool.QueueUserWorkItem(_ => HandleHttpRequest(ctx));
                }
                catch
                {
                    if (!_running) break;
                }
            }
        }

        private void HandleHttpRequest(HttpListenerContext ctx)
        {
            try
            {
                var req = ctx.Request;
                var resp = ctx.Response;
                resp.Headers["Access-Control-Allow-Origin"] = "*";
                resp.Headers["Access-Control-Allow-Methods"] = "GET, POST, OPTIONS";
                resp.Headers["Access-Control-Allow-Headers"] = "Content-Type, Accept";
                resp.Headers["Access-Control-Allow-Private-Network"] = "true";
                resp.Headers["Cache-Control"] = "no-store";

                if (string.Equals(req.HttpMethod, "OPTIONS", StringComparison.OrdinalIgnoreCase))
                {
                    resp.StatusCode = 204;
                    resp.Close();
                    return;
                }

                string path = (req.Url != null ? req.Url.AbsolutePath : "").TrimEnd('/').ToLowerInvariant();
                Dictionary<string, object> body = ReadBody(req);

                if (path == "/api/duel/status")
                {
                    LastPollUtc = DateTime.UtcNow;
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: true));
                    return;
                }
                if (path == "/api/duel/wifi/host")
                {
                    string playerName = GetStr(body, "playerName", _localPlayerName);
                    StartWifiHost(playerName);
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/wifi/scan")
                {
                    bool stop = GetBool(body, "stop", false);
                    if (stop) StopWifiScan();
                    else StartWifiScan();
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/wifi/connect")
                {
                    string target = GetStr(body, "target", "");
                    string playerName = GetStr(body, "playerName", _localPlayerName);
                    ConnectWifiTarget(target, playerName);
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/bt/lobby")
                {
                    string playerName = GetStr(body, "playerName", _localPlayerName);
                    StartBluetoothLobby(playerName);
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/bt/scan")
                {
                    bool stop = GetBool(body, "stop", false);
                    if (stop) StopBluetoothScan();
                    else StartBluetoothScan();
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/bt/challenge")
                {
                    string addr = GetStr(body, "address", "");
                    string targetName = GetStr(body, "name", "Đối thủ Bluetooth");
                    string playerName = GetStr(body, "playerName", _localPlayerName);
                    string mode = GetStr(body, "mode", "FAST_CHOICE");
                    int rounds = GetInt(body, "rounds", 5);
                    SendBluetoothChallenge(addr, targetName, playerName, mode, rounds);
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/bt/cancel-challenge")
                {
                    CancelOutgoingBtChallenge();
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/bt/respond-challenge")
                {
                    bool accept = GetBool(body, "accept", false);
                    string playerName = GetStr(body, "playerName", _localPlayerName);
                    RespondIncomingBtChallenge(accept, playerName);
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/bt/settings")
                {
                    try { Process.Start(new ProcessStartInfo("ms-settings:bluetooth") { UseShellExecute = true }); } catch { }
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/firewall/open")
                {
                    OpenWindowsFirewallRules();
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/send")
                {
                    string type = GetStr(body, "type", "");
                    object data = body != null && body.ContainsKey("data") ? body["data"] : new Dictionary<string, object>();
                    SendActivePacket(type, data);
                    WriteJson(resp, 200, new Dictionary<string, object> { { "ok", true }, { "bridgeActive", true } });
                    return;
                }
                if (path == "/api/duel/disconnect")
                {
                    DisconnectAll();
                    WriteJson(resp, 200, BuildStatusSnapshot(drainPackets: false));
                    return;
                }
                if (path == "/api/duel/internet/join")
                {
                    string roomCode = GetStr(body, "roomCode", "");
                    StartInternetUdpRelay(roomCode);
                    WriteJson(resp, 200, new Dictionary<string, object> { { "ok", true }, { "bridgeActive", true } });
                    return;
                }
                if (path == "/api/duel/internet/relay")
                {
                    string rawJson = GetStr(body, "rawJson", "");
                    SendInternetUdpRelay(rawJson);
                    WriteJson(resp, 200, new Dictionary<string, object> { { "ok", true }, { "bridgeActive", true } });
                    return;
                }

                WriteJson(resp, 404, new Dictionary<string, object> { { "error", "Not found" } });
            }
            catch
            {
                try { ctx.Response.StatusCode = 500; ctx.Response.Close(); } catch { }
            }
        }

        private Dictionary<string, object> ReadBody(HttpListenerRequest req)
        {
            try
            {
                if (!req.HasEntityBody) return new Dictionary<string, object>();
                using (var sr = new StreamReader(req.InputStream, Encoding.UTF8))
                {
                    string raw = sr.ReadToEnd();
                    if (string.IsNullOrWhiteSpace(raw)) return new Dictionary<string, object>();
                    var obj = _json.Deserialize<Dictionary<string, object>>(raw);
                    return obj ?? new Dictionary<string, object>();
                }
            }
            catch
            {
                return new Dictionary<string, object>();
            }
        }

        private void WriteJson(HttpListenerResponse resp, int statusCode, object payload)
        {
            string s = _json.Serialize(payload);
            byte[] bytes = Encoding.UTF8.GetBytes(s);
            resp.StatusCode = statusCode;
            resp.ContentType = "application/json; charset=utf-8";
            resp.ContentLength64 = bytes.Length;
            resp.OutputStream.Write(bytes, 0, bytes.Length);
            resp.Close();
        }

        // =====================================================================
        // STATUS SNAPSHOT
        // =====================================================================
        private Dictionary<string, object> BuildStatusSnapshot(bool drainPackets)
        {
            List<string> allIps = GetAllLocalIpv4Addresses();
            string primaryIp = allIps.Count > 0 ? allIps[0] : "127.0.0.1";
            string wifiCode = IpToRoomCode4Digits(primaryIp);

            lock (_sync)
            {
                var drained = new List<Dictionary<string, object>>();
                if (drainPackets)
                {
                    while (_incomingPackets.Count > 0)
                    {
                        drained.Add(_incomingPackets.Dequeue());
                    }
                }

                var wifiRoomsOut = new List<Dictionary<string, object>>();
                foreach (var r in _discoveredWifiRooms)
                {
                    wifiRoomsOut.Add(new Dictionary<string, object>
                    {
                        { "name", r.name },
                        { "address", r.address },
                        { "port", r.port },
                        { "roomCode", r.roomCode }
                    });
                }

                var btOut = new List<Dictionary<string, object>>();
                foreach (var b in _discoveredBtDevices)
                {
                    btOut.Add(new Dictionary<string, object>
                    {
                        { "name", b.name },
                        { "address", b.address },
                        { "roomCode", b.roomCode },
                        { "isBonded", b.isBonded },
                        { "isConnected", b.isConnected },
                        { "deviceType", b.deviceType }
                    });
                }

                object incObj = null;
                if (_incomingChallenge != null)
                {
                    incObj = new Dictionary<string, object>
                    {
                        { "challengerName", _incomingChallenge.challengerName },
                        { "mode", _incomingChallenge.mode },
                        { "rounds", _incomingChallenge.rounds },
                        { "deviceAddress", _incomingChallenge.deviceAddress },
                        { "mediumLabel", _incomingChallenge.mediumLabel }
                    };
                }

                object outObj = null;
                if (_outgoingChallenge != null)
                {
                    outObj = new Dictionary<string, object>
                    {
                        { "name", _outgoingChallenge.name },
                        { "address", _outgoingChallenge.address },
                        { "statusText", _outgoingChallenge.statusText },
                        { "isConnecting", _outgoingChallenge.isConnecting },
                        { "errorMessage", _outgoingChallenge.errorMessage }
                    };
                }

                return new Dictionary<string, object>
                {
                    { "bridgeActive", true },
                    { "localIp", primaryIp },
                    { "allLocalIps", allIps },
                    { "wifiRoomCode", wifiCode },
                    { "firewallReady", _firewallReady },
                    { "btRadioName", _btRadioName },
                    { "btRadioAddress", _btRadioAddress },
                    { "discoveredWifiRooms", wifiRoomsOut },
                    { "discoveredBtDevices", btOut },
                    { "isScanningWifi", _isScanningWifi },
                    { "isScanningBt", _isScanningBt },
                    { "incomingChallenge", incObj },
                    { "outgoingChallenge", outObj },
                    { "status", _status },
                    { "medium", _medium },
                    { "isHost", _isHost },
                    { "opponentName", _opponentName },
                    { "statusMessage", _statusMessage },
                    { "errorMessage", _errorMessage },
                    { "incomingPackets", drained }
                };
            }
        }

        // =====================================================================
        // NETWORK HELPERS (IP, ROOM CODE, FIREWALL)
        // =====================================================================
        private static List<string> GetAllLocalIpv4Addresses()
        {
            var result = new List<string>();
            var fallback = new List<string>();
            try
            {
                foreach (NetworkInterface ni in NetworkInterface.GetAllNetworkInterfaces())
                {
                    if (ni.OperationalStatus != OperationalStatus.Up) continue;
                    if (ni.NetworkInterfaceType == NetworkInterfaceType.Loopback ||
                        ni.NetworkInterfaceType == NetworkInterfaceType.Tunnel) continue;
                    string desc = (ni.Description + " " + ni.Name).ToLowerInvariant();
                    bool isVirtual = desc.Contains("virtual") || desc.Contains("vmware") ||
                                     desc.Contains("vbox") || desc.Contains("hyper-v") ||
                                     desc.Contains("wsl") || desc.Contains("loopback");
                    var props = ni.GetIPProperties();
                    foreach (UnicastIPAddressInformation ua in props.UnicastAddresses)
                    {
                        if (ua.Address.AddressFamily != AddressFamily.InterNetwork) continue;
                        string ip = ua.Address.ToString();
                        if (ip.StartsWith("127.") || ip.StartsWith("169.254.")) continue;
                        if (isVirtual || ni.NetworkInterfaceType == NetworkInterfaceType.Wireless80211)
                        {
                            if (!isVirtual && ni.NetworkInterfaceType == NetworkInterfaceType.Wireless80211)
                            {
                                if (!result.Contains(ip)) result.Insert(0, ip);
                            }
                            else
                            {
                                if (!fallback.Contains(ip)) fallback.Add(ip);
                            }
                        }
                        else
                        {
                            if (!result.Contains(ip)) result.Add(ip);
                        }
                    }
                }
            }
            catch { }
            foreach (var f in fallback)
            {
                if (!result.Contains(f)) result.Add(f);
            }
            if (result.Count == 0) result.Add("127.0.0.1");
            return result;
        }

        private static string IpToRoomCode4Digits(string ip)
        {
            if (string.IsNullOrWhiteSpace(ip)) return "0100";
            var parts = ip.Trim().Split('.');
            if (parts.Length != 4) return "0100";
            string p3 = parts[2].PadLeft(2, '0');
            if (p3.Length > 2) p3 = p3.Substring(p3.Length - 2);
            string p4 = parts[3].PadLeft(2, '0');
            if (p4.Length > 2) p4 = p4.Substring(p4.Length - 2);
            return p3 + p4;
        }

        private static List<IPAddress> GetUdpBroadcastTargets()
        {
            var list = new List<IPAddress> { IPAddress.Broadcast };
            try
            {
                foreach (NetworkInterface ni in NetworkInterface.GetAllNetworkInterfaces())
                {
                    if (ni.OperationalStatus != OperationalStatus.Up ||
                        ni.NetworkInterfaceType == NetworkInterfaceType.Loopback) continue;
                    foreach (UnicastIPAddressInformation ua in ni.GetIPProperties().UnicastAddresses)
                    {
                        if (ua.Address.AddressFamily != AddressFamily.InterNetwork) continue;
                        byte[] ipBytes = ua.Address.GetAddressBytes();
                        byte[] maskBytes = ua.IPv4Mask != null ? ua.IPv4Mask.GetAddressBytes() : new byte[] { 255, 255, 255, 0 };
                        byte[] bcBytes = new byte[4];
                        for (int i = 0; i < 4; i++)
                        {
                            bcBytes[i] = (byte)(ipBytes[i] | ~maskBytes[i]);
                        }
                        var bc = new IPAddress(bcBytes);
                        if (!list.Contains(bc)) list.Add(bc);
                    }
                }
            }
            catch { }
            return list;
        }

        private bool CheckFirewallRuleExists()
        {
            try
            {
                var psi = new ProcessStartInfo
                {
                    FileName = "netsh",
                    Arguments = "advfirewall firewall show rule name=\"BQ_VocaPlay_LAN_TCP\"",
                    RedirectStandardOutput = true,
                    UseShellExecute = false,
                    CreateNoWindow = true
                };
                using (var p = Process.Start(psi))
                {
                    string output = p.StandardOutput.ReadToEnd();
                    p.WaitForExit(2000);
                    return p.ExitCode == 0 && output.Contains("BQ_VocaPlay_LAN_TCP");
                }
            }
            catch { return false; }
        }

        private void OpenWindowsFirewallRules()
        {
            try
            {
                string cmdArgs =
                    "/c netsh advfirewall firewall delete rule name=\"BQ_VocaPlay_LAN_TCP\" >nul 2>&1 & " +
                    "netsh advfirewall firewall add rule name=\"BQ_VocaPlay_LAN_TCP\" dir=in action=allow protocol=TCP localport=8888 & " +
                    "netsh advfirewall firewall delete rule name=\"BQ_VocaPlay_LAN_UDP\" >nul 2>&1 & " +
                    "netsh advfirewall firewall add rule name=\"BQ_VocaPlay_LAN_UDP\" dir=in action=allow protocol=UDP localport=8889 & " +
                    "netsh advfirewall firewall delete rule name=\"BQ_VocaPlay_LAN_UDP_RELAY\" >nul 2>&1 & " +
                    "netsh advfirewall firewall add rule name=\"BQ_VocaPlay_LAN_UDP_RELAY\" dir=in action=allow protocol=UDP localport=8891";

                var psi = new ProcessStartInfo
                {
                    FileName = "cmd.exe",
                    Arguments = cmdArgs,
                    Verb = "runas",
                    UseShellExecute = true,
                    WindowStyle = ProcessWindowStyle.Hidden
                };
                var p = Process.Start(psi);
                if (p != null) p.WaitForExit(6000);
                lock (_sync)
                {
                    _firewallReady = CheckFirewallRuleExists();
                }
            }
            catch (Exception ex)
            {
                lock (_sync)
                {
                    _errorMessage = "Không thể tự động mở tường lửa Windows (hãy chọn Yes khi hộp thoại UAC hiện lên): " + ex.Message;
                }
            }
        }

        // =====================================================================
        // WI-FI / HOTSPOT LAN (TCP 8888 + UDP 8889 — ANDROID COMPATIBLE)
        // =====================================================================
        private void StartWifiHost(string playerName)
        {
            DisconnectAll();
            if (!string.IsNullOrWhiteSpace(playerName)) _localPlayerName = playerName;

            lock (_sync)
            {
                _medium = "WIFI";
                _isHost = true;
                _status = "WAITING_FOR_PLAYER";
                _errorMessage = null;
                _opponentName = "";
            }

            List<string> ips = GetAllLocalIpv4Addresses();
            string primaryIp = ips.Count > 0 ? ips[0] : "127.0.0.1";
            string roomCode = IpToRoomCode4Digits(primaryIp);

            try
            {
                _wifiTcpListener = new TcpListener(IPAddress.Any, WIFI_TCP_PORT);
                _wifiTcpListener.Server.SetSocketOption(SocketOptionLevel.Socket, SocketOptionName.ReuseAddress, true);
                _wifiTcpListener.Start();

                lock (_sync)
                {
                    _statusMessage = "Đang mở phòng Wi-Fi TCP " + WIFI_TCP_PORT + " (Mã: " + roomCode + " • IP: " + primaryIp + ")";
                }

                _wifiAcceptThread = new Thread(WifiAcceptLoop) { IsBackground = true, Name = "BQ_WifiHostAccept" };
                _wifiAcceptThread.Start();

                _wifiBroadcastThread = new Thread(WifiUdpBroadcastLoop) { IsBackground = true, Name = "BQ_WifiUdpBroadcast" };
                _wifiBroadcastThread.Start();
            }
            catch (Exception ex)
            {
                lock (_sync)
                {
                    _status = "IDLE";
                    _errorMessage = "Không mở được cổng Wi-Fi TCP 8888: " + ex.Message;
                }
            }
        }

        private void WifiAcceptLoop()
        {
            while (_running && _wifiTcpListener != null)
            {
                try
                {
                    TcpClient client = _wifiTcpListener.AcceptTcpClient();
                    client.NoDelay = true;
                    NetworkStream ns = client.GetStream();
                    ns.ReadTimeout = 2500;

                    var sr = new StreamReader(ns, new UTF8Encoding(false), false, 4096, leaveOpen: true);
                    string firstLine = null;
                    try { firstLine = sr.ReadLine(); } catch { }
                    ns.ReadTimeout = Timeout.Infinite;

                    // Android WifiScanner sends "PING_ROOM\n" expecting ROOM_INFO JSON
                    if (firstLine != null && firstLine.Trim() == "PING_ROOM")
                    {
                        List<string> ips = GetAllLocalIpv4Addresses();
                        string ip = ips.Count > 0 ? ips[0] : "127.0.0.1";
                        string infoJson = _json.Serialize(new Dictionary<string, object>
                        {
                            { "type", "ROOM_INFO" },
                            { "name", _localPlayerName },
                            { "ip", ip },
                            { "port", WIFI_TCP_PORT },
                            { "code", IpToRoomCode4Digits(ip) }
                        });
                        byte[] outBytes = Encoding.UTF8.GetBytes(infoJson + "\n");
                        ns.Write(outBytes, 0, outBytes.Length);
                        ns.Flush();
                        try { client.Close(); } catch { }
                        continue;
                    }

                    // Real duel client connected!
                    StopWifiBroadcastOnly();
                    AttachActiveTcpClient(client, ns, true, firstLine);
                    break;
                }
                catch
                {
                    break;
                }
            }
        }

        private void WifiUdpBroadcastLoop()
        {
            using (var udp = new UdpClient())
            {
                udp.EnableBroadcast = true;
                while (_running && _wifiTcpListener != null && _status == "WAITING_FOR_PLAYER")
                {
                    try
                    {
                        List<string> ips = GetAllLocalIpv4Addresses();
                        string ip = ips.Count > 0 ? ips[0] : "127.0.0.1";
                        string code = IpToRoomCode4Digits(ip);
                        string payload = _json.Serialize(new Dictionary<string, object>
                        {
                            { "name", _localPlayerName },
                            { "ip", ip },
                            { "port", WIFI_TCP_PORT },
                            { "code", code }
                        });
                        byte[] bytes = Encoding.UTF8.GetBytes(payload);
                        foreach (var targetIp in GetUdpBroadcastTargets())
                        {
                            try { udp.Send(bytes, bytes.Length, new IPEndPoint(targetIp, WIFI_UDP_DISCOVERY_PORT)); } catch { }
                        }
                    }
                    catch { }
                    Thread.Sleep(800);
                }
            }
        }

        private void StopWifiBroadcastOnly()
        {
            try { if (_wifiTcpListener != null) _wifiTcpListener.Stop(); } catch { }
            _wifiTcpListener = null;
        }

        private void StartWifiScan()
        {
            StopWifiScan();
            lock (_sync)
            {
                _discoveredWifiRooms.Clear();
                _isScanningWifi = true;
                _errorMessage = null;
            }
            _wifiScanCts = new CancellationTokenSource();
            var token = _wifiScanCts.Token;

            // 1. UDP 8889 Passive Broadcast Listener (catches Android/Windows UDP beacons)
            _wifiScanThread = new Thread(() =>
            {
                try
                {
                    _wifiScanUdp = new UdpClient();
                    _wifiScanUdp.Client.SetSocketOption(SocketOptionLevel.Socket, SocketOptionName.ReuseAddress, true);
                    _wifiScanUdp.Client.Bind(new IPEndPoint(IPAddress.Any, WIFI_UDP_DISCOVERY_PORT));
                    _wifiScanUdp.Client.ReceiveTimeout = 600;

                    while (!token.IsCancellationRequested && _running)
                    {
                        try
                        {
                            IPEndPoint remoteEp = new IPEndPoint(IPAddress.Any, 0);
                            byte[] data = _wifiScanUdp.Receive(ref remoteEp);
                            string msg = Encoding.UTF8.GetString(data).Trim();
                            var obj = _json.Deserialize<Dictionary<string, object>>(msg);
                            string ip = GetStr(obj, "ip", remoteEp.Address.ToString());
                            string name = GetStr(obj, "name", "Chủ phòng (" + ip + ")");
                            int port = GetInt(obj, "port", WIFI_TCP_PORT);
                            string code = GetStr(obj, "code", IpToRoomCode4Digits(ip));
                            AddDiscoveredWifiRoom(name, ip, port, code);
                        }
                        catch (SocketException) { }
                        catch { }
                    }
                }
                catch { }
                finally
                {
                    try { if (_wifiScanUdp != null) _wifiScanUdp.Close(); } catch { }
                    _wifiScanUdp = null;
                }
            }) { IsBackground = true, Name = "BQ_WifiUdpScanner" };
            _wifiScanThread.Start();

            // 2. Active Subnet + Hotspot TCP 8888 PING_ROOM Sweep (Android parity)
            ThreadPool.QueueUserWorkItem(_ =>
            {
                var candidates = BuildSubnetProbeCandidates();
                var ownIps = new HashSet<string>(GetAllLocalIpv4Addresses());
                var sem = new SemaphoreSlim(32);
                var tasks = new List<System.Threading.Tasks.Task>();

                foreach (string targetIp in candidates)
                {
                    if (token.IsCancellationRequested) break;
                    if (ownIps.Contains(targetIp)) continue;
                    string ipCopy = targetIp;
                    tasks.Add(System.Threading.Tasks.Task.Run(() =>
                    {
                        sem.Wait();
                        try
                        {
                            if (token.IsCancellationRequested) return;
                            var room = ProbeWifiTcpRoom(ipCopy, 320);
                            if (room != null) AddDiscoveredWifiRoom(room.name, room.address, room.port, room.roomCode);
                        }
                        finally { sem.Release(); }
                    }));
                }

                try { System.Threading.Tasks.Task.WaitAll(tasks.ToArray(), 6000); } catch { }
                lock (_sync)
                {
                    _isScanningWifi = false;
                }
                StopWifiScan();
            });
        }

        private void StopWifiScan()
        {
            lock (_sync) _isScanningWifi = false;
            try { if (_wifiScanCts != null) _wifiScanCts.Cancel(); } catch { }
            try { if (_wifiScanUdp != null) _wifiScanUdp.Close(); } catch { }
        }

        private void AddDiscoveredWifiRoom(string name, string address, int port, string roomCode)
        {
            var ownIps = GetAllLocalIpv4Addresses();
            if (ownIps.Contains(address) && _wifiTcpListener != null) return; // Don't list self when hosting
            lock (_sync)
            {
                foreach (var r in _discoveredWifiRooms)
                {
                    if (r.address == address) return;
                }
                _discoveredWifiRooms.Add(new WifiRoomInfo
                {
                    name = name,
                    address = address,
                    port = port > 0 ? port : WIFI_TCP_PORT,
                    roomCode = string.IsNullOrEmpty(roomCode) ? IpToRoomCode4Digits(address) : roomCode
                });
            }
        }

        private List<string> BuildSubnetProbeCandidates()
        {
            var list = new List<string> { "192.168.43.1", "192.168.137.1", "192.168.49.1", "192.168.1.1", "192.168.0.1" };
            var seen = new HashSet<string>(list);
            foreach (string ip in GetAllLocalIpv4Addresses())
            {
                var parts = ip.Split('.');
                if (parts.Length != 4) continue;
                string prefix = parts[0] + "." + parts[1] + "." + parts[2] + ".";
                for (int i = 1; i <= 254; i++)
                {
                    string c = prefix + i;
                    if (seen.Add(c)) list.Add(c);
                }
            }
            return list;
        }

        private WifiRoomInfo ProbeWifiTcpRoom(string ip, int timeoutMs)
        {
            try
            {
                using (var client = new TcpClient())
                {
                    var ar = client.BeginConnect(ip, WIFI_TCP_PORT, null, null);
                    if (!ar.AsyncWaitHandle.WaitOne(timeoutMs, false)) return null;
                    client.EndConnect(ar);
                    var ns = client.GetStream();
                    ns.ReadTimeout = 700;
                    byte[] ping = Encoding.UTF8.GetBytes("PING_ROOM\n");
                    ns.Write(ping, 0, ping.Length);
                    ns.Flush();
                    using (var sr = new StreamReader(ns, Encoding.UTF8))
                    {
                        string line = sr.ReadLine();
                        if (string.IsNullOrWhiteSpace(line)) return null;
                        var obj = _json.Deserialize<Dictionary<string, object>>(line);
                        if (obj != null && GetStr(obj, "type", "") == "ROOM_INFO")
                        {
                            return new WifiRoomInfo
                            {
                                name = GetStr(obj, "name", "Chủ phòng (" + ip + ")"),
                                address = GetStr(obj, "ip", ip),
                                port = GetInt(obj, "port", WIFI_TCP_PORT),
                                roomCode = GetStr(obj, "code", IpToRoomCode4Digits(ip))
                            };
                        }
                    }
                }
            }
            catch { }
            return null;
        }

        private void ConnectWifiTarget(string target, string playerName)
        {
            DisconnectAll();
            if (!string.IsNullOrWhiteSpace(playerName)) _localPlayerName = playerName;

            lock (_sync)
            {
                _medium = "WIFI";
                _isHost = false;
                _status = "CONNECTING";
                _errorMessage = null;
                _statusMessage = "Đang dò và kết nối Wi-Fi TCP 8888 tới [" + target + "]...";
            }

            ThreadPool.QueueUserWorkItem(_ =>
            {
                string clean = (target ?? "").Trim();
                int targetPort = WIFI_TCP_PORT;
                string directIp = null;

                if (clean.Contains(":"))
                {
                    var sp = clean.Split(':');
                    IPAddress parsed;
                    if (sp.Length == 2 && IPAddress.TryParse(sp[0], out parsed))
                    {
                        directIp = sp[0];
                        int.TryParse(sp[1], out targetPort);
                        if (targetPort <= 0) targetPort = WIFI_TCP_PORT;
                    }
                }
                else
                {
                    IPAddress parsed;
                    if (IPAddress.TryParse(clean, out parsed)) directIp = clean;
                }

                var ipsToTry = new List<string>();
                if (!string.IsNullOrEmpty(directIp))
                {
                    ipsToTry.Add(directIp);
                }
                else
                {
                    string digits = "";
                    foreach (char c in clean) if (char.IsDigit(c)) digits += c;
                    // Check already discovered rooms first
                    lock (_sync)
                    {
                        foreach (var r in _discoveredWifiRooms)
                        {
                            if (r.roomCode == digits && !ipsToTry.Contains(r.address)) ipsToTry.Add(r.address);
                        }
                    }
                    if (digits.Length == 4)
                    {
                        int p3 = int.Parse(digits.Substring(0, 2));
                        int p4 = int.Parse(digits.Substring(2, 2));
                        foreach (string localIp in GetAllLocalIpv4Addresses())
                        {
                            var p = localIp.Split('.');
                            if (p.Length == 4)
                            {
                                string cand = p[0] + "." + p[1] + "." + p3 + "." + p4;
                                if (!ipsToTry.Contains(cand)) ipsToTry.Add(cand);
                            }
                        }
                        string hs1 = "192.168." + p3 + "." + p4;
                        string hs2 = "192.168.43." + p4;
                        string hs3 = "192.168.137." + p4;
                        foreach (var h in new[] { hs1, hs2, hs3, "192.168.43.1", "192.168.137.1" })
                        {
                            if (!ipsToTry.Contains(h)) ipsToTry.Add(h);
                        }
                    }
                }

                TcpClient connectedClient = null;
                string connectedIp = "";

                foreach (string ip in ipsToTry)
                {
                    try
                    {
                        var cli = new TcpClient { NoDelay = true };
                        var ar = cli.BeginConnect(ip, targetPort, null, null);
                        if (ar.AsyncWaitHandle.WaitOne(1400, false))
                        {
                            cli.EndConnect(ar);
                            if (cli.Connected)
                            {
                                connectedClient = cli;
                                connectedIp = ip;
                                break;
                            }
                        }
                        try { cli.Close(); } catch { }
                    }
                    catch { }
                }

                // Final fallback: sweep /24 subnet checking ROOM_INFO code match
                if (connectedClient == null && string.IsNullOrEmpty(directIp))
                {
                    string digits = "";
                    foreach (char c in clean) if (char.IsDigit(c)) digits += c;
                    foreach (string cand in BuildSubnetProbeCandidates())
                    {
                        if (_status != "CONNECTING") break;
                        var room = ProbeWifiTcpRoom(cand, 220);
                        if (room != null && (string.IsNullOrEmpty(digits) || room.roomCode == digits))
                        {
                            try
                            {
                                var cli = new TcpClient { NoDelay = true };
                                cli.Connect(room.address, room.port);
                                if (cli.Connected)
                                {
                                    connectedClient = cli;
                                    connectedIp = room.address;
                                    break;
                                }
                            }
                            catch { }
                        }
                    }
                }

                if (connectedClient != null)
                {
                    AttachActiveTcpClient(connectedClient, connectedClient.GetStream(), false, null);
                    // Send initial HANDSHAKE matching BluetoothDuelManager.kt
                    SendActivePacket("HANDSHAKE", new Dictionary<string, object>
                    {
                        { "playerName", _localPlayerName },
                        { "isHost", false },
                        { "roomCode", IpToRoomCode4Digits(connectedIp) }
                    });
                }
                else
                {
                    lock (_sync)
                    {
                        _status = "IDLE";
                        _errorMessage = "Không tìm thấy phòng Wi-Fi [" + target + "].\nHãy kiểm tra:\n1. Hai máy cùng chung mạng Wi-Fi / Hotspot\n2. Chủ phòng đã bấm Tạo Phòng\n3. Mở Tường lửa Windows TCP 8888";
                    }
                }
            });
        }

        private void AttachActiveTcpClient(TcpClient client, NetworkStream ns, bool isHost, string firstLine)
        {
            lock (_sync)
            {
                _activeTcpClient = client;
                _activeTcpStream = ns;
                _activeWriter = new StreamWriter(ns, new UTF8Encoding(false)) { AutoFlush = true };
                _medium = "WIFI";
                _isHost = isHost;
                _status = "CONNECTED";
                _errorMessage = null;
                if (string.IsNullOrEmpty(_opponentName)) _opponentName = isHost ? "Chiến Binh Wi-Fi" : "Chủ Phòng Wi-Fi";
                _statusMessage = "Đã kết nối trực tiếp Wi-Fi LAN TCP 8888!";
            }

            if (!string.IsNullOrWhiteSpace(firstLine))
            {
                EnqueueRawIncomingLine(firstLine);
            }

            if (isHost)
            {
                SendActivePacket("HANDSHAKE", new Dictionary<string, object>
                {
                    { "playerName", _localPlayerName },
                    { "isHost", true },
                    { "roomCode", IpToRoomCode4Digits(GetAllLocalIpv4Addresses()[0]) }
                });
            }

            _readerThread = new Thread(() =>
            {
                try
                {
                    using (var sr = new StreamReader(ns, Encoding.UTF8))
                    {
                        string line;
                        while (_running && (line = sr.ReadLine()) != null)
                        {
                            EnqueueRawIncomingLine(line);
                        }
                    }
                }
                catch { }
                finally
                {
                    NotifyRemoteDisconnected();
                }
            }) { IsBackground = true, Name = "BQ_WifiPacketReader" };
            _readerThread.Start();
        }

        // =====================================================================
        // BLUETOOTH CLASSIC RFCOMM (WIN32 ws2_32.dll + BluetoothAPIs.dll)
        // =====================================================================
        private void EnsureWsa()
        {
            if (_wsaInitialized) return;
            NativeBt.WSAData data;
            int res = NativeBt.WSAStartup(0x0202, out data);
            if (res == 0) _wsaInitialized = true;
        }

        private void RefreshBtRadioInfo()
        {
            try
            {
                var findParams = new NativeBt.BLUETOOTH_FIND_RADIO_PARAMS
                {
                    dwSize = (uint)Marshal.SizeOf(typeof(NativeBt.BLUETOOTH_FIND_RADIO_PARAMS))
                };
                IntPtr hRadio;
                IntPtr hFind = NativeBt.BluetoothFindFirstRadio(ref findParams, out hRadio);
                if (hFind != IntPtr.Zero)
                {
                    try
                    {
                        if (hRadio != IntPtr.Zero)
                        {
                            var info = new NativeBt.BLUETOOTH_RADIO_INFO
                            {
                                dwSize = (uint)Marshal.SizeOf(typeof(NativeBt.BLUETOOTH_RADIO_INFO))
                            };
                            if (NativeBt.BluetoothGetRadioInfo(hRadio, ref info) == 0)
                            {
                                lock (_sync)
                                {
                                    _btRadioName = info.szName ?? Environment.MachineName;
                                    _btRadioAddress = FormatBtAddr(info.address);
                                }
                            }
                            NativeBt.CloseHandle(hRadio);
                        }
                    }
                    finally { NativeBt.BluetoothFindRadioClose(hFind); }
                }
            }
            catch { }
        }

        private void RefreshPairedBtDevices()
        {
            EnumerateBtDevices(issueInquiry: false);
        }

        private void StartBluetoothScan()
        {
            StopBluetoothScan();
            lock (_sync)
            {
                _isScanningBt = true;
                _errorMessage = null;
            }
            RefreshBtRadioInfo();
            RefreshPairedBtDevices();

            ThreadPool.QueueUserWorkItem(_ =>
            {
                try
                {
                    EnumerateBtDevices(issueInquiry: true);
                }
                finally
                {
                    lock (_sync) _isScanningBt = false;
                }
            });
        }

        private void StopBluetoothScan()
        {
            lock (_sync) _isScanningBt = false;
        }

        private void EnumerateBtDevices(bool issueInquiry)
        {
            try
            {
                var sp = new NativeBt.BLUETOOTH_DEVICE_SEARCH_PARAMS
                {
                    dwSize = (uint)Marshal.SizeOf(typeof(NativeBt.BLUETOOTH_DEVICE_SEARCH_PARAMS)),
                    fReturnAuthenticated = true,
                    fReturnRemembered = true,
                    fReturnConnected = true,
                    fReturnUnknown = issueInquiry,
                    fIssueInquiry = issueInquiry,
                    cTimeoutMultiplier = (byte)(issueInquiry ? 4 : 0),
                    hRadio = IntPtr.Zero
                };

                var devInfo = new NativeBt.BLUETOOTH_DEVICE_INFO
                {
                    dwSize = (uint)Marshal.SizeOf(typeof(NativeBt.BLUETOOTH_DEVICE_INFO))
                };

                IntPtr hFind = NativeBt.BluetoothFindFirstDevice(ref sp, ref devInfo);
                if (hFind == IntPtr.Zero) return;

                try
                {
                    do
                    {
                        string mac = FormatBtAddr(devInfo.Address);
                        string name = string.IsNullOrWhiteSpace(devInfo.szName) ? mac : devInfo.szName.Trim();
                        bool bonded = devInfo.fAuthenticated || devInfo.fRemembered;
                        bool connected = devInfo.fConnected;
                        string devType = ClassifyBtClass(devInfo.ulClassofDevice);
                        UpsertBtDevice(name, mac, bonded, connected, devType);
                    } while (NativeBt.BluetoothFindNextDevice(hFind, ref devInfo));
                }
                finally
                {
                    NativeBt.BluetoothFindDeviceClose(hFind);
                }
            }
            catch { }
        }

        private void UpsertBtDevice(string name, string mac, bool bonded, bool connected, string devType)
        {
            lock (_sync)
            {
                foreach (var b in _discoveredBtDevices)
                {
                    if (string.Equals(b.address, mac, StringComparison.OrdinalIgnoreCase))
                    {
                        if (!string.IsNullOrWhiteSpace(name)) b.name = name;
                        b.isBonded = bonded || b.isBonded;
                        b.isConnected = connected;
                        b.deviceType = devType;
                        return;
                    }
                }
                _discoveredBtDevices.Add(new BtDeviceInfo
                {
                    name = name,
                    address = mac,
                    roomCode = mac,
                    isBonded = bonded,
                    isConnected = connected,
                    deviceType = devType
                });
            }
        }

        private void StartBluetoothLobby(string playerName)
        {
            DisconnectAll();
            if (!string.IsNullOrWhiteSpace(playerName)) _localPlayerName = playerName;
            EnsureWsa();
            RefreshBtRadioInfo();
            RefreshPairedBtDevices();

            lock (_sync)
            {
                _medium = "BLUETOOTH";
                _isHost = true;
                _status = "WAITING_FOR_PLAYER";
                _errorMessage = null;
            }

            _btAcceptThread = new Thread(BluetoothRfcommAcceptLoop)
            {
                IsBackground = true,
                Name = "BQ_BtRfcommAccept"
            };
            _btAcceptThread.Start();
        }

        private void BluetoothRfcommAcceptLoop()
        {
            IntPtr listenSock = IntPtr.Zero;
            IntPtr pCsAddr = IntPtr.Zero;
            IntPtr pBoundAddr = IntPtr.Zero;
            bool sdpRegistered = false;
            var serviceGuid = DUEL_UUID;

            try
            {
                listenSock = NativeBt.socket(NativeBt.AF_BTH, NativeBt.SOCK_STREAM, NativeBt.BTHPROTO_RFCOMM);
                if (listenSock == IntPtr.Zero || listenSock == NativeBt.INVALID_SOCKET)
                {
                    int werr = NativeBt.WSAGetLastError();
                    lock (_sync)
                    {
                        _status = "IDLE";
                        _errorMessage = "Không thể mở Bluetooth RFCOMM trên máy tính (Mã WinSock: " + werr + "). Hãy bật Bluetooth trong Cài đặt Windows!";
                    }
                    return;
                }

                _btListenSock = listenSock;
                var localAddr = new NativeBt.SOCKADDR_BTH
                {
                    addressFamily = NativeBt.AF_BTH,
                    btAddr = 0,
                    serviceClassId = Guid.Empty,
                    port = 0 // BT_PORT_ANY
                };

                int addrSize = Marshal.SizeOf(typeof(NativeBt.SOCKADDR_BTH));
                if (NativeBt.bind(listenSock, ref localAddr, addrSize) != 0)
                {
                    int werr = NativeBt.WSAGetLastError();
                    lock (_sync)
                    {
                        _status = "IDLE";
                        _errorMessage = "Máy tính chưa bật Bluetooth Radio hoặc chưa có adapter Bluetooth (bind " + werr + ").";
                    }
                    return;
                }

                var boundAddr = new NativeBt.SOCKADDR_BTH();
                int boundLen = addrSize;
                NativeBt.getsockname(listenSock, ref boundAddr, ref boundLen);

                if (NativeBt.listen(listenSock, 2) != 0)
                {
                    int werr = NativeBt.WSAGetLastError();
                    lock (_sync)
                    {
                        _status = "IDLE";
                        _errorMessage = "Không thể lắng nghe kênh Bluetooth RFCOMM (listen " + werr + ").";
                    }
                    return;
                }

                // Register SDP record with DUEL_UUID so Android finds our service immediately
                sdpRegistered = RegisterSdpService(boundAddr, serviceGuid, out pCsAddr, out pBoundAddr);

                lock (_sync)
                {
                    _statusMessage = "Đang mở sảnh Bluetooth RFCOMM (Kênh " + boundAddr.port + ") — Sẵn sàng nhận thách đấu!";
                }

                while (_running && _btListenSock == listenSock)
                {
                    var remoteAddr = new NativeBt.SOCKADDR_BTH();
                    int remoteLen = addrSize;
                    IntPtr clientSock = NativeBt.accept(listenSock, ref remoteAddr, ref remoteLen);
                    if (clientSock == IntPtr.Zero || clientSock == NativeBt.INVALID_SOCKET)
                    {
                        break;
                    }

                    string remoteMac = FormatBtAddr(remoteAddr.btAddr);
                    var btStream = new RfcommSocketStream(clientSock, ownsSocket: false);
                    var sr = new StreamReader(btStream, Encoding.UTF8, false, 4096, leaveOpen: true);
                    var sw = new StreamWriter(btStream, new UTF8Encoding(false)) { AutoFlush = true };

                    string firstLine = null;
                    try { firstLine = sr.ReadLine(); } catch { }
                    if (string.IsNullOrWhiteSpace(firstLine))
                    {
                        NativeBt.closesocket(clientSock);
                        continue;
                    }

                    var pkt = ParsePacketDictionary(firstLine);
                    string pType = GetStr(pkt, "type", "");
                    var pData = pkt != null && pkt.ContainsKey("data") ? pkt["data"] as Dictionary<string, object> : null;

                    if (pType == "CHALLENGE_INVITE")
                    {
                        // Store pending challenge socket so user can Accept / Reject from UI
                        ClosePendingChallengeSocket();
                        lock (_sync)
                        {
                            _btPendingChallengeSock = clientSock;
                            _btPendingReader = sr;
                            _btPendingWriter = sw;
                            _incomingChallenge = new IncomingChallengeInfo
                            {
                                challengerName = GetStr(pData, "challengerName", remoteMac),
                                mode = GetStr(pData, "mode", "FAST_CHOICE"),
                                rounds = GetInt(pData, "rounds", 5),
                                deviceAddress = remoteMac,
                                mediumLabel = "Bluetooth RFCOMM"
                            };
                        }
                        // Stop listening loop while incoming challenge / match is handled;
                        // if user rejects, RespondIncomingBtChallenge can re-open lobby if desired.
                        break;
                    }
                    else
                    {
                        // Direct connect / HANDSHAKE flow
                        AttachActiveBtSocket(clientSock, true, firstLine);
                        break;
                    }
                }
            }
            catch (Exception ex)
            {
                if (_running)
                {
                    lock (_sync)
                    {
                        _errorMessage = "Lỗi sảnh Bluetooth RFCOMM: " + ex.Message;
                    }
                }
            }
            finally
            {
                if (sdpRegistered && pCsAddr != IntPtr.Zero)
                {
                    UnregisterSdpService(pCsAddr, pBoundAddr, serviceGuid);
                }
                if (listenSock != IntPtr.Zero && _btListenSock == listenSock)
                {
                    try { NativeBt.closesocket(listenSock); } catch { }
                    _btListenSock = IntPtr.Zero;
                }
            }
        }

        private void RespondIncomingBtChallenge(bool accept, string playerName)
        {
            if (!string.IsNullOrWhiteSpace(playerName)) _localPlayerName = playerName;
            IntPtr sock;
            StreamWriter sw;
            IncomingChallengeInfo chInfo;
            lock (_sync)
            {
                sock = _btPendingChallengeSock;
                sw = _btPendingWriter;
                chInfo = _incomingChallenge;
                _btPendingChallengeSock = IntPtr.Zero;
                _btPendingReader = null;
                _btPendingWriter = null;
                _incomingChallenge = null;
            }

            if (sock == IntPtr.Zero || sock == NativeBt.INVALID_SOCKET) return;

            try
            {
                if (accept && sw != null)
                {
                    string accJson = _json.Serialize(new Dictionary<string, object>
                    {
                        { "type", "CHALLENGE_ACCEPT" },
                        { "data", new Dictionary<string, object> { { "responderName", _localPlayerName } } }
                    });
                    sw.WriteLine(accJson);
                    sw.Flush();

                    lock (_sync)
                    {
                        if (chInfo != null && !string.IsNullOrWhiteSpace(chInfo.challengerName))
                        {
                            _opponentName = chInfo.challengerName;
                        }
                    }
                    AttachActiveBtSocket(sock, false, null);
                }
                else
                {
                    if (sw != null)
                    {
                        string rejJson = _json.Serialize(new Dictionary<string, object>
                        {
                            { "type", "CHALLENGE_REJECT" },
                            { "data", new Dictionary<string, object> { { "responderName", _localPlayerName } } }
                        });
                        sw.WriteLine(rejJson);
                        sw.Flush();
                    }
                    try { NativeBt.closesocket(sock); } catch { }
                    // Re-open lobby after rejecting
                    StartBluetoothLobby(_localPlayerName);
                }
            }
            catch
            {
                try { NativeBt.closesocket(sock); } catch { }
            }
        }

        private void SendBluetoothChallenge(string address, string targetName, string playerName, string mode, int rounds)
        {
            DisconnectAll();
            if (!string.IsNullOrWhiteSpace(playerName)) _localPlayerName = playerName;
            EnsureWsa();

            lock (_sync)
            {
                _medium = "BLUETOOTH";
                _isHost = true;
                _status = "CONNECTING";
                _errorMessage = null;
                _outgoingChallenge = new OutgoingChallengeInfo
                {
                    name = targetName,
                    address = address,
                    statusText = "Đang kết nối Bluetooth RFCOMM tới " + targetName + " [" + address + "]...",
                    isConnecting = true,
                    errorMessage = null
                };
            }

            _btOutgoingCts = new CancellationTokenSource();
            var token = _btOutgoingCts.Token;

            ThreadPool.QueueUserWorkItem(_ =>
            {
                ulong btMac = ParseBtAddr(address);
                if (btMac == 0)
                {
                    FailOutgoingBt("Địa chỉ MAC Bluetooth không hợp lệ: " + address);
                    return;
                }

                IntPtr sock = ConnectRfcommWithStrategies(btMac);
                if (token.IsCancellationRequested)
                {
                    if (sock != IntPtr.Zero) try { NativeBt.closesocket(sock); } catch { }
                    return;
                }

                if (sock == IntPtr.Zero || sock == NativeBt.INVALID_SOCKET)
                {
                    FailOutgoingBt("Không thể kết nối Bluetooth tới " + targetName + ".\nHãy đảm bảo:\n1. Hai máy đã bật Bluetooth & ghép đôi trong Cài đặt Windows\n2. Máy kia đang mở mục Đấu Trường 1vs1 (tab Bluetooth)");
                    return;
                }

                try
                {
                    lock (_sync)
                    {
                        if (_outgoingChallenge != null)
                        {
                            _outgoingChallenge.statusText = "Đã bắt tay! Đang gửi lời thách đấu tới " + targetName + "...";
                        }
                    }

                    var btStream = new RfcommSocketStream(sock, ownsSocket: false);
                    var sw = new StreamWriter(btStream, new UTF8Encoding(false)) { AutoFlush = true };
                    var sr = new StreamReader(btStream, Encoding.UTF8, false, 4096, leaveOpen: true);

                    string inviteJson = _json.Serialize(new Dictionary<string, object>
                    {
                        { "type", "CHALLENGE_INVITE" },
                        { "data", new Dictionary<string, object>
                        {
                            { "challengerName", _localPlayerName },
                            { "mode", mode },
                            { "rounds", rounds }
                        }}
                    });
                    sw.WriteLine(inviteJson);
                    sw.Flush();

                    lock (_sync)
                    {
                        if (_outgoingChallenge != null)
                        {
                            _outgoingChallenge.statusText = "⏳ Đang đợi " + targetName + " bấm Chấp nhận...";
                        }
                    }

                    // Wait up to 25 seconds for CHALLENGE_ACCEPT / CHALLENGE_REJECT
                    NativeBt.SetSocketRecvTimeout(sock, 25000);
                    string respLine = sr.ReadLine();
                    NativeBt.SetSocketRecvTimeout(sock, 0);

                    if (token.IsCancellationRequested)
                    {
                        try { NativeBt.closesocket(sock); } catch { }
                        return;
                    }

                    if (!string.IsNullOrWhiteSpace(respLine) && respLine.Contains("CHALLENGE_ACCEPT"))
                    {
                        lock (_sync)
                        {
                            _opponentName = targetName;
                            _outgoingChallenge = null;
                        }
                        AttachActiveBtSocket(sock, true, null);
                    }
                    else if (!string.IsNullOrWhiteSpace(respLine) && respLine.Contains("CHALLENGE_REJECT"))
                    {
                        try { NativeBt.closesocket(sock); } catch { }
                        FailOutgoingBt(targetName + " đã từ chối lời thách đấu.");
                    }
                    else
                    {
                        try { NativeBt.closesocket(sock); } catch { }
                        FailOutgoingBt(targetName + " không phản hồi lời thách đấu.");
                    }
                }
                catch (Exception ex)
                {
                    try { NativeBt.closesocket(sock); } catch { }
                    FailOutgoingBt("Lỗi gửi thách đấu Bluetooth: " + ex.Message);
                }
            });
        }

        private void FailOutgoingBt(string reason)
        {
            lock (_sync)
            {
                _status = "IDLE";
                _errorMessage = reason;
                if (_outgoingChallenge != null)
                {
                    _outgoingChallenge.isConnecting = false;
                    _outgoingChallenge.errorMessage = reason;
                    _outgoingChallenge.statusText = reason;
                }
            }
        }

        private void CancelOutgoingBtChallenge()
        {
            try { if (_btOutgoingCts != null) _btOutgoingCts.Cancel(); } catch { }
            lock (_sync)
            {
                _outgoingChallenge = null;
                if (_status == "CONNECTING") _status = "IDLE";
            }
        }

        private IntPtr ConnectRfcommWithStrategies(ulong btMac)
        {
            // Strategy 1: SDP UUID lookup via serviceClassId = DUEL_UUID
            IntPtr s = TrySingleRfcommConnect(btMac, DUEL_UUID, 0);
            if (s != IntPtr.Zero) return s;

            // Strategy 2: Probe common RFCOMM channels 1..6 in case SDP cache is stale
            for (uint ch = 1; ch <= 6; ch++)
            {
                if (_btOutgoingCts != null && _btOutgoingCts.IsCancellationRequested) break;
                s = TrySingleRfcommConnect(btMac, Guid.Empty, ch);
                if (s != IntPtr.Zero) return s;
            }
            return IntPtr.Zero;
        }

        private IntPtr TrySingleRfcommConnect(ulong btMac, Guid serviceGuid, uint channel)
        {
            IntPtr sock = NativeBt.socket(NativeBt.AF_BTH, NativeBt.SOCK_STREAM, NativeBt.BTHPROTO_RFCOMM);
            if (sock == IntPtr.Zero || sock == NativeBt.INVALID_SOCKET) return IntPtr.Zero;
            try
            {
                var remote = new NativeBt.SOCKADDR_BTH
                {
                    addressFamily = NativeBt.AF_BTH,
                    btAddr = btMac,
                    serviceClassId = serviceGuid,
                    port = channel
                };
                int size = Marshal.SizeOf(typeof(NativeBt.SOCKADDR_BTH));
                if (NativeBt.connect(sock, ref remote, size) == 0)
                {
                    return sock;
                }
            }
            catch { }
            try { NativeBt.closesocket(sock); } catch { }
            return IntPtr.Zero;
        }

        private void AttachActiveBtSocket(IntPtr sock, bool isHost, string initialLine)
        {
            var btStream = new RfcommSocketStream(sock, ownsSocket: true);
            lock (_sync)
            {
                _btActiveSock = sock;
                _activeWriter = new StreamWriter(btStream, new UTF8Encoding(false)) { AutoFlush = true };
                _medium = "BLUETOOTH";
                _isHost = isHost;
                _status = "CONNECTED";
                _errorMessage = null;
                if (string.IsNullOrEmpty(_opponentName)) _opponentName = "Đối thủ Bluetooth";
                _statusMessage = "Đã kết nối Bluetooth RFCOMM với " + _opponentName + "!";
            }

            if (!string.IsNullOrWhiteSpace(initialLine))
            {
                EnqueueRawIncomingLine(initialLine);
            }

            SendActivePacket("HANDSHAKE", new Dictionary<string, object>
            {
                { "playerName", _localPlayerName },
                { "isHost", isHost },
                { "roomCode", "BT" }
            });

            _readerThread = new Thread(() =>
            {
                try
                {
                    using (var sr = new StreamReader(btStream, Encoding.UTF8))
                    {
                        string line;
                        while (_running && (line = sr.ReadLine()) != null)
                        {
                            EnqueueRawIncomingLine(line);
                        }
                    }
                }
                catch { }
                finally
                {
                    NotifyRemoteDisconnected();
                }
            }) { IsBackground = true, Name = "BQ_BtPacketReader" };
            _readerThread.Start();
        }

        // =====================================================================
        // PACKET SEND / RECEIVE & DISCONNECT
        // =====================================================================
        private void SendActivePacket(string type, object data)
        {
            if (string.IsNullOrWhiteSpace(type)) return;
            try
            {
                string line = _json.Serialize(new Dictionary<string, object>
                {
                    { "type", type },
                    { "data", data ?? new Dictionary<string, object>() }
                });
                lock (_sync)
                {
                    if (_activeWriter != null)
                    {
                        _activeWriter.WriteLine(line);
                        _activeWriter.Flush();
                    }
                }
            }
            catch { }
        }

        private void EnqueueRawIncomingLine(string line)
        {
            if (string.IsNullOrWhiteSpace(line)) return;
            var pkt = ParsePacketDictionary(line);
            if (pkt == null || !pkt.ContainsKey("type")) return;
            string type = GetStr(pkt, "type", "");
            if (type == "HANDSHAKE")
            {
                var d = pkt.ContainsKey("data") ? pkt["data"] as Dictionary<string, object> : null;
                string opp = GetStr(d, "playerName", "");
                if (!string.IsNullOrWhiteSpace(opp))
                {
                    lock (_sync) _opponentName = opp;
                }
            }
            lock (_sync)
            {
                _incomingPackets.Enqueue(pkt);
            }
        }

        private void NotifyRemoteDisconnected()
        {
            lock (_sync)
            {
                if (_status == "CONNECTED")
                {
                    _status = "IDLE";
                    _incomingPackets.Enqueue(new Dictionary<string, object>
                    {
                        { "type", "PLAYER_DISCONNECTED" },
                        { "data", new Dictionary<string, object> { { "playerName", _opponentName } } }
                    });
                }
                CleanupStreamsOnly();
            }
        }

        private void ClosePendingChallengeSocket()
        {
            lock (_sync)
            {
                if (_btPendingChallengeSock != IntPtr.Zero)
                {
                    try { NativeBt.closesocket(_btPendingChallengeSock); } catch { }
                    _btPendingChallengeSock = IntPtr.Zero;
                }
                _btPendingReader = null;
                _btPendingWriter = null;
                _incomingChallenge = null;
            }
        }

        private void CleanupStreamsOnly()
        {
            try { if (_activeWriter != null) _activeWriter.Close(); } catch { }
            _activeWriter = null;
            try { if (_activeTcpStream != null) _activeTcpStream.Close(); } catch { }
            _activeTcpStream = null;
            try { if (_activeTcpClient != null) _activeTcpClient.Close(); } catch { }
            _activeTcpClient = null;
            if (_btActiveSock != IntPtr.Zero)
            {
                try { NativeBt.closesocket(_btActiveSock); } catch { }
                _btActiveSock = IntPtr.Zero;
            }
        }

        public void DisconnectAll()
        {
            StopWifiScan();
            StopBluetoothScan();
            StopInternetUdpRelay();
            try { if (_btOutgoingCts != null) _btOutgoingCts.Cancel(); } catch { }
            ClosePendingChallengeSocket();

            lock (_sync)
            {
                if (_status == "CONNECTED" && _activeWriter != null)
                {
                    try
                    {
                        string bye = _json.Serialize(new Dictionary<string, object>
                        {
                            { "type", "PLAYER_DISCONNECTED" },
                            { "data", new Dictionary<string, object> { { "playerName", _localPlayerName } } }
                        });
                        _activeWriter.WriteLine(bye);
                        _activeWriter.Flush();
                    }
                    catch { }
                }

                StopWifiBroadcastOnly();
                if (_btListenSock != IntPtr.Zero)
                {
                    try { NativeBt.closesocket(_btListenSock); } catch { }
                    _btListenSock = IntPtr.Zero;
                }
                CleanupStreamsOnly();

                _status = "IDLE";
                _medium = "";
                _isHost = false;
                _opponentName = "";
                _outgoingChallenge = null;
                _incomingChallenge = null;
                _errorMessage = null;
            }
        }

        // =====================================================================
        // INTERNET MODE UDP 8891 LAN RELAY (Matching InternetDuelManager.kt)
        // =====================================================================
        private void StartInternetUdpRelay(string roomCode)
        {
            StopInternetUdpRelay();
            string clean = (roomCode ?? "").Trim();
            if (string.IsNullOrEmpty(clean)) return;
            lock (_internetRelaySync)
            {
                _activeInternetRoomCode = clean;
                try
                {
                    _internetRelayUdp = new UdpClient();
                    _internetRelayUdp.Client.SetSocketOption(SocketOptionLevel.Socket, SocketOptionName.ReuseAddress, true);
                    _internetRelayUdp.Client.Bind(new IPEndPoint(IPAddress.Any, INTERNET_UDP_RELAY_PORT));
                    _internetRelayUdp.Client.ReceiveTimeout = 600;
                    _internetRelayUdp.EnableBroadcast = true;
                }
                catch
                {
                    _internetRelayUdp = null;
                    return;
                }
            }

            _internetRelayThread = new Thread(() =>
            {
                while (_running)
                {
                    UdpClient clientCopy;
                    string expectedRoom;
                    lock (_internetRelaySync)
                    {
                        clientCopy = _internetRelayUdp;
                        expectedRoom = _activeInternetRoomCode;
                    }
                    if (clientCopy == null || string.IsNullOrEmpty(expectedRoom)) break;
                    try
                    {
                        IPEndPoint ep = new IPEndPoint(IPAddress.Any, 0);
                        byte[] data = clientCopy.Receive(ref ep);
                        string raw = Encoding.UTF8.GetString(data).Trim();
                        var pkt = ParsePacketDictionary(raw);
                        if (pkt != null && string.Equals(GetStr(pkt, "roomCode", ""), expectedRoom, StringComparison.OrdinalIgnoreCase))
                        {
                            lock (_sync)
                            {
                                _incomingPackets.Enqueue(pkt);
                            }
                        }
                    }
                    catch (SocketException) { }
                    catch { break; }
                }
            }) { IsBackground = true, Name = "BQ_InternetUdpRelay" };
            _internetRelayThread.Start();
        }

        private void SendInternetUdpRelay(string rawJson)
        {
            if (string.IsNullOrWhiteSpace(rawJson)) return;
            ThreadPool.QueueUserWorkItem(_ =>
            {
                try
                {
                    byte[] bytes = Encoding.UTF8.GetBytes(rawJson);
                    using (var udp = new UdpClient())
                    {
                        udp.EnableBroadcast = true;
                        foreach (var ip in GetUdpBroadcastTargets())
                        {
                            try { udp.Send(bytes, bytes.Length, new IPEndPoint(ip, INTERNET_UDP_RELAY_PORT)); } catch { }
                        }
                    }
                }
                catch { }
            });
        }

        private void StopInternetUdpRelay()
        {
            lock (_internetRelaySync)
            {
                _activeInternetRoomCode = "";
                try { if (_internetRelayUdp != null) _internetRelayUdp.Close(); } catch { }
                _internetRelayUdp = null;
            }
        }

        private Dictionary<string, object> ParsePacketDictionary(string raw)
        {
            try
            {
                return _json.Deserialize<Dictionary<string, object>>(raw);
            }
            catch
            {
                return null;
            }
        }

        // =====================================================================
        // WIN32 SDP & UTILS
        // =====================================================================
        private static bool RegisterSdpService(NativeBt.SOCKADDR_BTH boundAddr, Guid serviceGuid, out IntPtr pCsAddr, out IntPtr pBoundAddr)
        {
            pCsAddr = IntPtr.Zero;
            pBoundAddr = IntPtr.Zero;
            try
            {
                int addrSize = Marshal.SizeOf(typeof(NativeBt.SOCKADDR_BTH));
                pBoundAddr = Marshal.AllocHGlobal(addrSize);
                Marshal.StructureToPtr(boundAddr, pBoundAddr, false);

                var csAddr = new NativeBt.CSADDR_INFO
                {
                    LocalAddr = new NativeBt.SOCKET_ADDRESS { lpSockaddr = pBoundAddr, iSockaddrLength = addrSize },
                    RemoteAddr = new NativeBt.SOCKET_ADDRESS { lpSockaddr = IntPtr.Zero, iSockaddrLength = 0 },
                    iSocketType = NativeBt.SOCK_STREAM,
                    iProtocol = NativeBt.BTHPROTO_RFCOMM
                };
                pCsAddr = Marshal.AllocHGlobal(Marshal.SizeOf(typeof(NativeBt.CSADDR_INFO)));
                Marshal.StructureToPtr(csAddr, pCsAddr, false);

                Guid guidCopy = serviceGuid;
                IntPtr pGuid = Marshal.AllocHGlobal(16);
                Marshal.Copy(guidCopy.ToByteArray(), 0, pGuid, 16);

                var qs = new NativeBt.WSAQUERYSET
                {
                    dwSize = (uint)Marshal.SizeOf(typeof(NativeBt.WSAQUERYSET)),
                    lpszServiceInstanceName = "BQVocaPlayDuel",
                    lpServiceClassId = pGuid,
                    dwNameSpace = NativeBt.NS_BTH,
                    dwNumberOfCsAddrs = 1,
                    lpcsaBuffer = pCsAddr
                };

                int res = NativeBt.WSASetService(ref qs, NativeBt.RNRSERVICE_REGISTER, 0);
                Marshal.FreeHGlobal(pGuid);
                return res == 0;
            }
            catch
            {
                return false;
            }
        }

        private static void UnregisterSdpService(IntPtr pCsAddr, IntPtr pBoundAddr, Guid serviceGuid)
        {
            try
            {
                IntPtr pGuid = Marshal.AllocHGlobal(16);
                Marshal.Copy(serviceGuid.ToByteArray(), 0, pGuid, 16);
                var qs = new NativeBt.WSAQUERYSET
                {
                    dwSize = (uint)Marshal.SizeOf(typeof(NativeBt.WSAQUERYSET)),
                    lpszServiceInstanceName = "BQVocaPlayDuel",
                    lpServiceClassId = pGuid,
                    dwNameSpace = NativeBt.NS_BTH,
                    dwNumberOfCsAddrs = 1,
                    lpcsaBuffer = pCsAddr
                };
                NativeBt.WSASetService(ref qs, NativeBt.RNRSERVICE_DELETE, 0);
                Marshal.FreeHGlobal(pGuid);
            }
            catch { }
            try { if (pCsAddr != IntPtr.Zero) Marshal.FreeHGlobal(pCsAddr); } catch { }
            try { if (pBoundAddr != IntPtr.Zero) Marshal.FreeHGlobal(pBoundAddr); } catch { }
        }

        private static string FormatBtAddr(ulong addr)
        {
            if (addr == 0) return "00:00:00:00:00:00";
            byte[] b = BitConverter.GetBytes(addr);
            return string.Format("{0:X2}:{1:X2}:{2:X2}:{3:X2}:{4:X2}:{5:X2}", b[5], b[4], b[3], b[2], b[1], b[0]);
        }

        private static ulong ParseBtAddr(string mac)
        {
            if (string.IsNullOrWhiteSpace(mac)) return 0;
            string hex = mac.Replace(":", "").Replace("-", "").Trim();
            if (hex.Length != 12) return 0;
            ulong res;
            return ulong.TryParse(hex, System.Globalization.NumberStyles.HexNumber, null, out res) ? res : 0;
        }

        private static string ClassifyBtClass(uint cod)
        {
            uint major = (cod >> 8) & 0x1F;
            if (major == 0x02) return "PHONE";
            if (major == 0x01) return "PC";
            if (major == 0x04) return "AUDIO";
            return "OTHER";
        }

        private static string GetStr(Dictionary<string, object> d, string key, string fallback)
        {
            if (d == null || !d.ContainsKey(key) || d[key] == null) return fallback;
            return Convert.ToString(d[key]);
        }

        private static bool GetBool(Dictionary<string, object> d, string key, bool fallback)
        {
            if (d == null || !d.ContainsKey(key) || d[key] == null) return fallback;
            try { return Convert.ToBoolean(d[key]); } catch { return fallback; }
        }

        private static int GetInt(Dictionary<string, object> d, string key, int fallback)
        {
            if (d == null || !d.ContainsKey(key) || d[key] == null) return fallback;
            try { return Convert.ToInt32(d[key]); } catch { return fallback; }
        }

        // =====================================================================
        // STREAM WRAPPER AROUND NATIVE RFCOMM SOCKET
        // =====================================================================
        private sealed class RfcommSocketStream : Stream
        {
            private readonly IntPtr _sock;
            private readonly bool _ownsSocket;
            private bool _disposed;

            public RfcommSocketStream(IntPtr sock, bool ownsSocket)
            {
                _sock = sock;
                _ownsSocket = ownsSocket;
            }

            public override bool CanRead { get { return true; } }
            public override bool CanSeek { get { return false; } }
            public override bool CanWrite { get { return true; } }
            public override long Length { get { throw new NotSupportedException(); } }
            public override long Position
            {
                get { throw new NotSupportedException(); }
                set { throw new NotSupportedException(); }
            }

            public override int Read(byte[] buffer, int offset, int count)
            {
                if (_disposed || _sock == IntPtr.Zero) return 0;
                byte[] tmp = new byte[count];
                int n = NativeBt.recv(_sock, tmp, count, 0);
                if (n <= 0) return 0;
                Buffer.BlockCopy(tmp, 0, buffer, offset, n);
                return n;
            }

            public override void Write(byte[] buffer, int offset, int count)
            {
                if (_disposed || _sock == IntPtr.Zero || count <= 0) return;
                int sent = 0;
                byte[] chunk = new byte[count];
                Buffer.BlockCopy(buffer, offset, chunk, 0, count);
                while (sent < count)
                {
                    int n = NativeBt.send(_sock, chunk, sent, count - sent);
                    if (n <= 0) throw new IOException("RFCOMM send failed");
                    sent += n;
                }
            }

            public override void Flush() { }
            public override long Seek(long offset, SeekOrigin origin) { throw new NotSupportedException(); }
            public override void SetLength(long value) { throw new NotSupportedException(); }

            protected override void Dispose(bool disposing)
            {
                if (!_disposed && _ownsSocket && _sock != IntPtr.Zero)
                {
                    try { NativeBt.closesocket(_sock); } catch { }
                }
                _disposed = true;
                base.Dispose(disposing);
            }
        }

        // =====================================================================
        // P/INVOKE DEFINITIONS FOR ws2_32.dll & BluetoothAPIs.dll
        // =====================================================================
        private static class NativeBt
        {
            public const int AF_BTH = 32;
            public const int SOCK_STREAM = 1;
            public const int BTHPROTO_RFCOMM = 3;
            public const int NS_BTH = 16;
            public const int RNRSERVICE_REGISTER = 0;
            public const int RNRSERVICE_DELETE = 2;
            public static readonly IntPtr INVALID_SOCKET = new IntPtr(-1);

            [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Ansi)]
            public struct WSAData
            {
                public ushort wVersion;
                public ushort wHighVersion;
                [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 257)]
                public string szDescription;
                [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 129)]
                public string szSystemStatus;
                public ushort iMaxSockets;
                public ushort iMaxUdpDg;
                public IntPtr lpVendorInfo;
            }

            [StructLayout(LayoutKind.Sequential, Pack = 1)]
            public struct SOCKADDR_BTH
            {
                public ushort addressFamily;
                public ulong btAddr;
                public Guid serviceClassId;
                public uint port;
            }

            [StructLayout(LayoutKind.Sequential)]
            public struct SOCKET_ADDRESS
            {
                public IntPtr lpSockaddr;
                public int iSockaddrLength;
            }

            [StructLayout(LayoutKind.Sequential)]
            public struct CSADDR_INFO
            {
                public SOCKET_ADDRESS LocalAddr;
                public SOCKET_ADDRESS RemoteAddr;
                public int iSocketType;
                public int iProtocol;
            }

            [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
            public struct WSAQUERYSET
            {
                public uint dwSize;
                public string lpszServiceInstanceName;
                public IntPtr lpServiceClassId;
                public IntPtr lpVersion;
                public string lpszComment;
                public uint dwNameSpace;
                public IntPtr lpNSProviderId;
                public string lpszContext;
                public uint dwNumberOfProtocols;
                public IntPtr lpafpProtocols;
                public string lpszQueryString;
                public uint dwNumberOfCsAddrs;
                public IntPtr lpcsaBuffer;
                public uint dwOutputFlags;
                public IntPtr lpBlob;
            }

            [StructLayout(LayoutKind.Sequential)]
            public struct BLUETOOTH_FIND_RADIO_PARAMS
            {
                public uint dwSize;
            }

            [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
            public struct SYSTEMTIME
            {
                public ushort wYear, wMonth, wDayOfWeek, wDay, wHour, wMinute, wSecond, wMilliseconds;
            }

            [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
            public struct BLUETOOTH_RADIO_INFO
            {
                public uint dwSize;
                public ulong address;
                [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 248)]
                public string szName;
                public uint ulClassofDevice;
                public ushort lmpSubversion;
                public ushort manufacturer;
            }

            [StructLayout(LayoutKind.Sequential)]
            public struct BLUETOOTH_DEVICE_SEARCH_PARAMS
            {
                public uint dwSize;
                [MarshalAs(UnmanagedType.Bool)] public bool fReturnAuthenticated;
                [MarshalAs(UnmanagedType.Bool)] public bool fReturnRemembered;
                [MarshalAs(UnmanagedType.Bool)] public bool fReturnUnknown;
                [MarshalAs(UnmanagedType.Bool)] public bool fReturnConnected;
                [MarshalAs(UnmanagedType.Bool)] public bool fIssueInquiry;
                public byte cTimeoutMultiplier;
                public IntPtr hRadio;
            }

            [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
            public struct BLUETOOTH_DEVICE_INFO
            {
                public uint dwSize;
                public ulong Address;
                public uint ulClassofDevice;
                [MarshalAs(UnmanagedType.Bool)] public bool fConnected;
                [MarshalAs(UnmanagedType.Bool)] public bool fRemembered;
                [MarshalAs(UnmanagedType.Bool)] public bool fAuthenticated;
                public SYSTEMTIME stLastSeen;
                public SYSTEMTIME stLastUsed;
                [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 248)]
                public string szName;
            }

            [DllImport("ws2_32.dll", CharSet = CharSet.Ansi)]
            public static extern int WSAStartup(ushort wVersionRequested, out WSAData lpWSAData);

            [DllImport("ws2_32.dll")]
            public static extern int WSACleanup();

            [DllImport("ws2_32.dll")]
            public static extern int WSAGetLastError();

            [DllImport("ws2_32.dll")]
            public static extern IntPtr socket(int af, int type, int protocol);

            [DllImport("ws2_32.dll")]
            public static extern int bind(IntPtr s, ref SOCKADDR_BTH name, int namelen);

            [DllImport("ws2_32.dll")]
            public static extern int getsockname(IntPtr s, ref SOCKADDR_BTH name, ref int namelen);

            [DllImport("ws2_32.dll")]
            public static extern int listen(IntPtr s, int backlog);

            [DllImport("ws2_32.dll")]
            public static extern IntPtr accept(IntPtr s, ref SOCKADDR_BTH addr, ref int addrlen);

            [DllImport("ws2_32.dll")]
            public static extern int connect(IntPtr s, ref SOCKADDR_BTH name, int namelen);

            [DllImport("ws2_32.dll")]
            public static extern int closesocket(IntPtr s);

            [DllImport("ws2_32.dll")]
            public static extern int recv(IntPtr s, [Out] byte[] buf, int len, int flags);

            [DllImport("ws2_32.dll", EntryPoint = "send")]
            private static extern int sendNative(IntPtr s, IntPtr buf, int len, int flags);

            public static int send(IntPtr s, byte[] buf, int offset, int len)
            {
                IntPtr ptr = Marshal.AllocHGlobal(len);
                try
                {
                    Marshal.Copy(buf, offset, ptr, len);
                    return sendNative(s, ptr, len, 0);
                }
                finally
                {
                    Marshal.FreeHGlobal(ptr);
                }
            }

            [DllImport("ws2_32.dll")]
            private static extern int setsockopt(IntPtr s, int level, int optname, ref int optval, int optlen);

            public static void SetSocketRecvTimeout(IntPtr s, int timeoutMs)
            {
                try { setsockopt(s, 0xFFFF /* SOL_SOCKET */, 0x1006 /* SO_RCVTIMEO */, ref timeoutMs, 4); } catch { }
            }

            [DllImport("ws2_32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
            public static extern int WSASetService(ref WSAQUERYSET lpqsRegInfo, int essOperation, uint dwControlFlags);

            [DllImport("BluetoothAPIs.dll", SetLastError = true)]
            public static extern IntPtr BluetoothFindFirstRadio(ref BLUETOOTH_FIND_RADIO_PARAMS pbtfrp, out IntPtr phRadio);

            [DllImport("BluetoothAPIs.dll", SetLastError = true)]
            [return: MarshalAs(UnmanagedType.Bool)]
            public static extern bool BluetoothFindRadioClose(IntPtr hFind);

            [DllImport("BluetoothAPIs.dll", CharSet = CharSet.Unicode, SetLastError = true)]
            public static extern uint BluetoothGetRadioInfo(IntPtr hRadio, ref BLUETOOTH_RADIO_INFO pRadioInfo);

            [DllImport("BluetoothAPIs.dll", CharSet = CharSet.Unicode, SetLastError = true)]
            public static extern IntPtr BluetoothFindFirstDevice(ref BLUETOOTH_DEVICE_SEARCH_PARAMS pbtsp, ref BLUETOOTH_DEVICE_INFO pbtdi);

            [DllImport("BluetoothAPIs.dll", CharSet = CharSet.Unicode, SetLastError = true)]
            [return: MarshalAs(UnmanagedType.Bool)]
            public static extern bool BluetoothFindNextDevice(IntPtr hFind, ref BLUETOOTH_DEVICE_INFO pbtdi);

            [DllImport("BluetoothAPIs.dll", SetLastError = true)]
            [return: MarshalAs(UnmanagedType.Bool)]
            public static extern bool BluetoothFindDeviceClose(IntPtr hFind);

            [DllImport("kernel32.dll", SetLastError = true)]
            [return: MarshalAs(UnmanagedType.Bool)]
            public static extern bool CloseHandle(IntPtr hObject);
        }
    }
}
