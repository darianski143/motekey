package ro.razandtim.motekey;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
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
    private static final int STEPS = 6; // the six dots that fill while downloading
    private final ExecutorService thread = Executors.newSingleThreadExecutor();
    private final Context context;
    private final Listener listener;
    private volatile Release latest;

    Updater(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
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
                    HttpURLConnection c = open("https://api.github.com/repos/" + Release.REPO + "/releases/latest");
                    ByteArrayOutputStream body = new ByteArrayOutputStream();
                    try { copy(c.getInputStream(), body, 2 * 1024 * 1024, 0, quiet); } finally { c.disconnect(); }
                    Release r = Release.parse(body.toString("UTF-8"));
                    if (!Release.isNewer(r.version, installedVersion(context))) {
                        listener.onUpdate(news("latest", quiet).put("version", r.version).put("notes", new JSONArray(r.notes)));
                        return;
                    }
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
                    session.commit(PendingIntent.getBroadcast(context, id, result, PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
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
