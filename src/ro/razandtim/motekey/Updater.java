package ro.razandtim.motekey;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Finds and installs updates from GitHub. Android refuses any APK not signed with the same key. */
final class Updater {
    interface Listener { void onUpdate(JSONObject news); } // called on a background thread

    private static final int MAX_APK = 50 * 1024 * 1024;
    /** PendingIntent.FLAG_MUTABLE, required from Android 12: Android writes the result into it. This builds against an older SDK, which lacks the name. */
    private static final int MUTABLE = Build.VERSION.SDK_INT >= 31 ? 1 << 25 : 0;
    private static final int STEPS = 6; // the six dots that fill while downloading
    private final ExecutorService thread = Executors.newSingleThreadExecutor();
    private final Context context;
    private final Listener listener, onMine;
    private volatile Release latest;

    Updater(Context context, Listener listener, Listener onMine) {
        this.context = context.getApplicationContext();
        this.listener = listener;
        this.onMine = onMine;
    }

    static String installedVersion(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "0";
        }
    }

    void close() { thread.shutdown(); }

    /** quiet: the check made when motekey opens. */
    void check(final boolean quiet) {
        thread.execute(new Runnable() {
            @Override public void run() {
                try {
                    Release r = fetch("latest");
                    if (!Release.isNewer(r.version, installedVersion(context))) { tell("latest", quiet); return; }
                    latest = r;
                    listener.onUpdate(news("found", quiet).put("version", r.version).put("notes", new JSONArray(r.notes)));
                } catch (FileNotFoundException e) { // no release published
                    tell("latest", quiet);
                } catch (Release.NotReady e) {
                    tell("soon", quiet);
                } catch (Exception e) {
                    Log.w("motekey", "Update check failed", e);
                    tell("offline", quiet);
                }
            }
        });
    }

    /** What is new in the version that is installed. Says nothing when it cannot find out. */
    void mine() {
        thread.execute(new Runnable() {
            @Override public void run() {
                try {
                    Release r = fetch("tags/v" + installedVersion(context));
                    if (!r.notes.isEmpty()) onMine.onUpdate(new JSONObject().put("version", r.version).put("notes", new JSONArray(r.notes)));
                } catch (Exception e) {
                    Log.w("motekey", "No release notes", e);
                }
            }
        });
    }

    private Release fetch(String which) throws IOException, JSONException {
        HttpURLConnection c = open("https://api.github.com/repos/" + Release.REPO + "/releases/" + which);
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        try { copy(c.getInputStream(), body, 2 * 1024 * 1024, 0, true); } finally { c.disconnect(); }
        return Release.parse(body.toString("UTF-8"));
    }

    void install() {
        thread.execute(new Runnable() {
            @Override public void run() {
                Release r = latest;
                if (r == null) { tell("failed", false); return; }
                PackageInstaller installer = context.getPackageManager().getPackageInstaller();
                PackageInstaller.Session session = null;
                try {
                    PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                    p.setAppPackageName(context.getPackageName());
                    int id = installer.createSession(p);
                    session = installer.openSession(id);
                    HttpURLConnection c = open(r.apkUrl);
                    try {
                        OutputStream out = session.openWrite("motekey", 0, -1);
                        try {
                            copy(c.getInputStream(), out, MAX_APK, c.getContentLength(), false);
                            session.fsync(out);
                        } finally { out.close(); }
                    } finally { c.disconnect(); }
                    tell("confirm", false);
                    Intent result = new Intent(context, InstallReceiver.class);
                    session.commit(PendingIntent.getBroadcast(context, id, result, PendingIntent.FLAG_UPDATE_CURRENT | MUTABLE).getIntentSender());
                } catch (Exception e) {
                    Log.w("motekey", "Update failed", e);
                    if (session != null) session.abandon();
                    tell(e instanceof IOException ? "offline" : "failed", false);
                } finally {
                    if (session != null) session.close();
                }
            }
        });
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "motekey");
        return c;
    }

    /** size: how many bytes to expect, to report progress; 0 or less reports none. */
    private void copy(InputStream in, OutputStream out, int max, int size, boolean quiet) throws IOException {
        byte[] buf = new byte[16384];
        int n, total = 0, step = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > max) throw new IOException("File is too large");
            out.write(buf, 0, n);
            int now = size > 0 ? (int) Math.min(STEPS, (long) total * STEPS / size) : 0;
            if (now > step) {
                step = now;
                try { listener.onUpdate(news("loading", quiet).put("step", step)); } catch (JSONException e) { throw new IOException(e); }
            }
        }
    }

    private void tell(String what, boolean quiet) {
        try { listener.onUpdate(news(what, quiet)); } catch (JSONException e) { throw new IllegalStateException(e); }
    }

    static JSONObject news(String what, boolean quiet) throws JSONException {
        return new JSONObject().put("is", what).put("quiet", quiet);
    }
}
