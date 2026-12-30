using System;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Threading;
using System.Windows.Forms;
using BQVocaPlayNativeBridge;

namespace BQVocaPlayLauncher
{
    static class Program
    {
        static int GetFreePort()
        {
            var listener = new TcpListener(IPAddress.Loopback, 0);
            listener.Start();
            int port = ((IPEndPoint)listener.LocalEndpoint).Port;
            listener.Stop();
            return port;
        }

        static string GetMime(string ext)
        {
            switch (ext.ToLowerInvariant())
            {
                case ".html": return "text/html; charset=utf-8";
                case ".css": return "text/css; charset=utf-8";
                case ".js": return "application/javascript; charset=utf-8";
                case ".png": return "image/png";
                case ".jpg": return "image/jpeg";
                case ".ico": return "image/x-icon";
                case ".mp3": return "audio/mpeg";
                case ".json": return "application/json; charset=utf-8";
                default: return "application/octet-stream";
            }
        }

        static string FindBrowser()
        {
            string[] candidates = new[]
            {
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "Microsoft\\Edge\\Application\\msedge.exe"),
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Microsoft\\Edge\\Application\\msedge.exe"),
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Google\\Chrome\\Application\\chrome.exe"),
                Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "Google\\Chrome\\Application\\chrome.exe")
            };
            foreach (var c in candidates)
            {
                if (File.Exists(c)) return c;
            }
            return null;
        }

        [STAThread]
        static void Main()
        {
            string baseDir = AppDomain.CurrentDomain.BaseDirectory;
            string webRoot = Path.Combine(baseDir, "src");
            if (!Directory.Exists(webRoot)) webRoot = baseDir;

            int port = GetFreePort();
            string url = "http://127.0.0.1:" + port + "/index.html";
            string profileDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "BQVocaPlayDesktop");
            Directory.CreateDirectory(profileDir);

            var bridge = new DuelNativeBridge();
            bool bridgeStarted = bridge.Start();

            var listener = new HttpListener();
            listener.Prefixes.Add("http://127.0.0.1:" + port + "/");
            listener.Start();

            bool running = true;
            var serverThread = new Thread(() =>
            {
                while (running)
                {
                    try
                    {
                        var ctx = listener.GetContext();
                        string rel = ctx.Request.Url.AbsolutePath.TrimStart('/').Replace('/', Path.DirectorySeparatorChar);
                        if (string.IsNullOrEmpty(rel)) rel = "index.html";
                        string fullPath = Path.GetFullPath(Path.Combine(webRoot, rel));
                        if (!fullPath.StartsWith(Path.GetFullPath(webRoot), StringComparison.OrdinalIgnoreCase) || !File.Exists(fullPath))
                        {
                            ctx.Response.StatusCode = 404;
                            ctx.Response.Close();
                            continue;
                        }
                        byte[] data = File.ReadAllBytes(fullPath);
                        ctx.Response.ContentType = GetMime(Path.GetExtension(fullPath));
                        ctx.Response.ContentLength64 = data.Length;
                        ctx.Response.OutputStream.Write(data, 0, data.Length);
                        ctx.Response.Close();
                    }
                    catch { }
                }
            });
            serverThread.IsBackground = true;
            serverThread.Start();

            try
            {
                string browser = FindBrowser();
                if (browser != null)
                {
                    var psi = new ProcessStartInfo
                    {
                        FileName = browser,
                        Arguments = string.Format("--app=\"{0}\" --window-size=1360,860 --user-data-dir=\"{1}\" --disable-features=Translate", url, profileDir),
                        UseShellExecute = false
                    };
                    var started = DateTime.UtcNow;
                    var proc = Process.Start(psi);
                    if (proc != null)
                    {
                        proc.WaitForExit();
                        if ((DateTime.UtcNow - started).TotalSeconds <= 3.5 && bridgeStarted)
                        {
                            Thread.Sleep(4000);
                            while ((DateTime.UtcNow - bridge.LastPollUtc).TotalSeconds < 25)
                            {
                                Thread.Sleep(2000);
                            }
                        }
                    }
                }
                else
                {
                    Process.Start(new ProcessStartInfo(url) { UseShellExecute = true });
                    MessageBox.Show("BQ VocaPlay dang chay tai: " + url + "\nNhan OK sau khi hoc xong de tat may chu cuc bo.", "BQ VocaPlay");
                }
            }
            finally
            {
                running = false;
                try { listener.Stop(); } catch { }
                bridge.Dispose();
            }
        }
    }
}
