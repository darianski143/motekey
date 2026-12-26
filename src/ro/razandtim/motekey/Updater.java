package ro.razandtim.motekey;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Runs only when the user selects "Check for updates". Android refuses any APK not signed with the same key. */
final class Updater {
    private static final int MAX_APK = 50 * 1024 * 1024;
    private final Activity activity;
    private AlertDialog dialog;

    Updater(Activity activity) { this.activity = activity; }

    static String installedVersion(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "0";
        }
    }

    void check() {
        show("Checking for updates...", null);
        new Thread() {
            @Override public void run() {
                try {
                    HttpURLConnection c = open("https://api.github.com/repos/" + Release.REPO + "/releases/latest");
                    ByteArrayOutputStream body = new ByteArrayOutputStream();
                    try { copy(c.getInputStream(), body, 2 * 1024 * 1024); } finally { c.disconnect(); }
                    final Release r = Release.parse(body.toString("UTF-8"));
                    String mine = installedVersion(activity);
                    if (Release.isNewer(r.version, mine)) show("Version " + r.version + " is available. You have " + mine + ".", r);
                    else show("You have the latest version (" + mine + ").", null);
                } catch (FileNotFoundException e) {
                    show("No releases published yet.", null);
                } catch (Exception e) {
                    fail(e);
                }
            }
        }.start();
    }

    private void install(final Release r) {
        show("Downloading version " + r.version + "...", null);
        new Thread() {
            @Override public void run() {
                PackageInstaller installer = activity.getPackageManager().getPackageInstaller();
                PackageInstaller.Session session = null;
                try {
                    PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                    p.setAppPackageName(activity.getPackageName());
                    int id = installer.createSession(p);
                    session = installer.openSession(id);
                    HttpURLConnection c = open(r.apkUrl);
                    try {
                        OutputStream out = session.openWrite("motekey", 0, -1);
                        try {
                            copy(c.getInputStream(), out, MAX_APK);
                            session.fsync(out);
                        } finally { out.close(); }
                    } finally { c.disconnect(); }
                    Intent result = new Intent(activity, InstallReceiver.class);
                    session.commit(PendingIntent.getBroadcast(activity, id, result, PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
                    show("Confirm the installation on the next screen.", null);
                } catch (Exception e) {
                    if (session != null) session.abandon();
                    fail(e);
                } finally {
                    if (session != null) session.close();
                }
            }
        }.start();
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "motekey");
        return c;
    }

    private static void copy(InputStream in, OutputStream out, int max) throws IOException {
        byte[] buf = new byte[16384];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > max) throw new IOException("File is too large");
            out.write(buf, 0, n);
        }
    }

    private void fail(Exception e) {
        Log.w("motekey", "Update failed", e);
        show("Update failed: " + e.getMessage(), null);
    }

    private void show(final String text, final Release offer) {
        activity.runOnUiThread(new Runnable() {
            @Override public void run() {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (dialog != null) dialog.dismiss();
                AlertDialog.Builder b = new AlertDialog.Builder(activity).setTitle("motekey updates").setMessage(text);
                if (offer != null) {
                    b.setPositiveButton("Install", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { install(offer); }
                    });
                    b.setNegativeButton("Later", null);
                } else b.setPositiveButton("OK", null);
                dialog = b.show();
            }
        });
    }
}
