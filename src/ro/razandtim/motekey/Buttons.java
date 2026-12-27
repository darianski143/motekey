package ro.razandtim.motekey;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

/**
 * The 6 app buttons. Key codes were captured from a TCL 50C6K with the RC833A remote.
 * Only the main process reads and writes the choices (see Link), so the two processes never disagree.
 */
final class Buttons {
    /** In the order the remote and the screen show them. */
    static final int[] CODES = {4062, 4099, 190, 4057, 4020, 4141};

    private Buttons() {}

    /** Position of this app button, or -1 for any other key. */
    static int indexOf(int code) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i] == code) return i;
        return -1;
    }

    /** YouTube's code, 190, is also "button 3" on some game controllers. Only a controller has sticks. */
    static boolean fromController(KeyEvent event) {
        InputDevice d = event.getDevice();
        return d != null && d.getMotionRange(MotionEvent.AXIS_X, InputDevice.SOURCE_JOYSTICK) != null;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("buttons", Context.MODE_PRIVATE);
    }

    /** Package chosen for this button, or null to keep the TV's own behaviour. */
    static String target(Context c, int code) {
        return prefs(c).getString("key_" + code, null);
    }

    /** The chosen app's name, kept so it can still be shown after the app is uninstalled. */
    static String label(Context c, int code) {
        String pkg = target(c, code), saved = prefs(c).getString("label_" + code, null);
        if (pkg == null || saved != null) return saved;
        try { // chosen in 0.0.1, which did not save names
            PackageManager pm = c.getPackageManager();
            saved = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
            prefs(c).edit().putString("label_" + code, saved).apply();
            return saved;
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    static void setTarget(Context c, int code, String pkg, String label) {
        SharedPreferences.Editor e = prefs(c).edit();
        if (pkg == null) e.remove("key_" + code).remove("label_" + code);
        else e.putString("key_" + code, pkg).putString("label_" + code, label);
        e.apply();
    }

    static Intent launchIntent(Context c, String pkg) {
        PackageManager pm = c.getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        if (i != null) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return i;
    }
}
