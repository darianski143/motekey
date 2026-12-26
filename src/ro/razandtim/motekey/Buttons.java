package ro.razandtim.motekey;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

/** The 6 app buttons. Key codes were captured from a TCL 50C6K with the RC833A remote. */
final class Buttons {
    static final int[] CODES = {4062, 4099, 190, 4057, 4020, 4141};
    static final String[] NAMES = {"Netflix", "Prime Video", "YouTube", "Blue film icon", "TCL Channel", "Disney+"};

    private Buttons() {}

    static boolean isAppButton(int code) {
        for (int c : CODES) if (c == code) return true;
        return false;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("buttons", Context.MODE_PRIVATE);
    }

    /** Package chosen for this button, or null to keep the TV's own behaviour. */
    static String target(Context c, int code) {
        return prefs(c).getString("key_" + code, null);
    }

    static void setTarget(Context c, int code, String pkg) {
        SharedPreferences.Editor e = prefs(c).edit();
        if (pkg == null) e.remove("key_" + code); else e.putString("key_" + code, pkg);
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
