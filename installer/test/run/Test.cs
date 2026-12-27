using System;
using System.IO;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using Motekey;

/// <summary>Runs the installer against the pretend TV: dotnet run --project test/run -- folder-of-the-fake</summary>
static class Test
{
    static string fake;
    static int failed;
    static readonly SemaphoreSlim free = new SemaphoreSlim(4); // more at once and a small PC is too slow to answer in time

    static async Task<int> Main(string[] a)
    {
        fake = Path.GetFullPath(a[0]);
        await Task.WhenAll(
            Try("", "on"), Try("not a TCL", "on"), Try("two TVs", "on"), Try("", "on", byHand: true), Try("hidden", "on", byHand: true),
            Try("no page", "MK-11 adb: the code page is not open on the TV"), Try("", "MK-12", code: "111111"), Try("gone", "MK-13 adb: failed to connect to TV"),
            Try("INSTALL_FAILED_INSUFFICIENT_STORAGE", "MK-31"), Try("INSTALL_FAILED_VERIFICATION_FAILURE", "MK-32"),
            Try("INSTALL_FAILED_UPDATE_INCOMPATIBLE", "MK-33"), Try("INSTALL_FAILED_INTERNAL_ERROR", "MK-39 INSTALL_FAILED_INTERNAL_ERROR"),
            Try("pulled", "MK-13 adb: adb: device offline"), Try("autostart", "MK-41 AUTO_START: ignore"), Try("never on", "MK-51"), Try("odd list", "MK-51"),
            Try("no start", "MK-61"), Try("kept on", "MK-71"), Try("newer on it", "on", use: "1.0"), Try("newer on it", "MK-39 INSTALL_FAILED_VERSION_DOWNGRADE"), Try("", "MK-22 HTTP error 404", use: "0.9.9"), Try("", "MK-22 no such version", use: "1.0/../x"), Try("wifi stays", "MK-71"), Address());
        Console.WriteLine(failed == 0 ? "installer tests OK" : failed + " failed");
        return failed;
    }

    static async Task Try(string scenario, string want, string code = "482913", bool byHand = false, string use = "")
    {
        await free.WaitAsync();
        try { await Run(scenario, want, code, byHand, use); } finally { free.Release(); }
    }

    static async Task Run(string scenario, string want, string code, bool byHand, string use)
    {
        var dir = Path.Combine(Path.GetTempPath(), "motekey-test-" + Guid.NewGuid().ToString("N"));
        Directory.CreateDirectory(dir + "-tv");
        foreach (var f in Directory.GetFiles(fake)) File.Copy(f, Path.Combine(dir + "-tv", Path.GetFileName(f)));
        File.WriteAllText(Path.Combine(dir + "-tv", "scenario.txt"), scenario);
        string got;
        using (var i = new Installer(dir, Path.Combine(dir + "-tv", "adb")))
        {
            try
            {
                i.Use(use);
                var tvs = 0;
                if (byHand) i.Address("192.168.0.24", "37045"); else tvs = await i.Find(CancellationToken.None);
                await i.Pair(code, byHand ? "41235" : "");
                var on = true;
                for (var n = 0; n < 6; n++) on = await i.Step(n);
                await i.TurnOff();
                got = on ? "on" : "off";
                if (use != "" && i.Version != use) got += " but it is version " + i.Version;
                if (!byHand && tvs != (scenario == "two TVs" ? 2 : 1)) got += " but it found " + tvs + " TVs";
                if (i.TvName != "55C6K, Android 14") got += " but TV is " + i.TvName;
            }
            catch (Fail f) { got = f.Code + " " + f.Message; }
        }
        var log = File.Exists(Path.Combine(dir + "-tv", "tv.log")) ? File.ReadAllText(Path.Combine(dir + "-tv", "tv.log")) : "";
        if (log.Contains("uninstall") != (scenario == "newer on it" && use != "")) got += " but motekey was " + (log.Contains("uninstall") ? "" : "not ") + "removed";
        if (want == "on")
        {
            var services = File.ReadAllText(Path.Combine(dir + "-tv", "services"));
            if (services != "com.other/com.other.Reader:ro.razandtim.motekey/ro.razandtim.motekey.KeyService") got += " but services are " + services;
            if (log.Split('\n').Count(l => l.Contains("AUTO_START")) != 1) got += " but AUTO_START was set more than once";
        }
        if (Directory.Exists(dir)) got += " but its folder is still there";
        if (got.Contains("192.168") || got.Contains("SERIAL") || got.Contains("482913")) got += " but that is private";
        Say((scenario == "" ? "all well" : scenario) + (byHand ? ", by hand" : "") + (use != "" ? ", version " + use : ""), got, want);
        for (var n = 0; ; n++) // Windows holds a program's file for a moment after it ends. One that still runs after 5 seconds fails the test
            try { Directory.Delete(dir + "-tv", true); break; }
            catch (UnauthorizedAccessException) when (n < 20) { await Task.Delay(250); }
            catch (IOException) when (n < 20) { await Task.Delay(250); }
    }

    static async Task Address()
    {
        await Task.Yield();
        foreach (var bad in new[] { "tv.local:1", "192.168.0.24:0", "192.168.0.24:99999", "192.168.0.24; reboot:5" })
            using (var i = new Installer(Path.Combine(Path.GetTempPath(), "motekey-test-" + Guid.NewGuid().ToString("N")), "adb"))
                try { i.Address(bad.Substring(0, bad.LastIndexOf(':')), bad.Substring(bad.LastIndexOf(':') + 1)); Say(bad, "accepted", "MK-11"); }
                catch (Fail f) { Say(bad, f.Code, "MK-11"); }
    }

    static void Say(string what, string got, string want)
    {
        var ok = got == want || want.StartsWith("MK") && got.StartsWith(want) && !got.Contains(" but ");
        if (!ok) Interlocked.Increment(ref failed);
        Console.WriteLine((ok ? "ok    " : "FAIL  ") + what + ": " + got + (ok ? "" : ", expected " + want));
    }
}
