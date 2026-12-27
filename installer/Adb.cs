using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Threading.Tasks;

namespace Motekey
{
    /// <summary>Runs Google's adb with a server of our own, so an adb the person already uses is left alone.</summary>
    sealed class Adb : IDisposable
    {
        readonly string exe;
        readonly int port;
        Process server;

        public Adb(string exe)
        {
            this.exe = exe;
            var free = new TcpListener(IPAddress.Loopback, 0);
            free.Start();
            port = ((IPEndPoint)free.LocalEndpoint).Port;
            free.Stop();
        }

        Process Launch(string args)
        {
            var start = new ProcessStartInfo(exe, args)
            {
                UseShellExecute = false, CreateNoWindow = true, RedirectStandardOutput = true, RedirectStandardError = true,
                StandardOutputEncoding = Encoding.UTF8, StandardErrorEncoding = Encoding.UTF8, WorkingDirectory = Path.GetDirectoryName(exe),
            };
            start.EnvironmentVariables["ANDROID_ADB_SERVER_PORT"] = port.ToString();
            start.EnvironmentVariables["ADB_MDNS_OPENSCREEN"] = "1"; // adb's own search for TVs, with nothing else to install
            start.EnvironmentVariables["ADB_MDNS_AUTO_CONNECT"] = "0"; // we connect to one TV, by its address
            return Process.Start(start);
        }

        /// <summary>The server runs as our child, so it closes with us and never holds on to our output.</summary>
        public async Task Start()
        {
            if (server != null && !server.HasExited) return;
            server = Launch("nodaemon server");
            server.OutputDataReceived += (s, e) => { };
            server.ErrorDataReceived += (s, e) => { };
            server.BeginOutputReadLine();
            server.BeginErrorReadLine();
            for (var i = 0; i < 60 && !server.HasExited; i++)
            {
                try { using (var c = new TcpClient()) { await c.ConnectAsync(IPAddress.Loopback, port); return; } }
                catch (SocketException) { await Task.Delay(250); }
            }
            throw new Fail("MK-99", "adb did not start");
        }

        /// <summary>Everything adb says, output and errors together. No argument may hold a double quote.</summary>
        public async Task<string> Run(int seconds, params string[] args)
        {
            await Start();
            var line = new List<string>();
            foreach (var a in args)
            {
                if (a.IndexOf('"') >= 0) throw new ArgumentException("quote");
                line.Add("\"" + a + "\"");
            }
            using (var p = Launch(string.Join(" ", line)))
            {
                var text = Task.WhenAll(p.StandardOutput.ReadToEndAsync(), p.StandardError.ReadToEndAsync());
                if (await Task.WhenAny(text, Task.Delay(seconds * 1000)) != text)
                {
                    try { p.Kill(); } catch (InvalidOperationException) { }
                    return "error: timeout";
                }
                return string.Join("\n", await text).Replace("\r", "").Trim();
            }
        }

        public void Dispose()
        {
            if (server == null) return;
            try { server.Kill(); server.WaitForExit(3000); } catch (Exception) { } // already gone
            server.Dispose();
            server = null;
        }
    }
}
