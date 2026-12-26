package ro.razandtim.motekey;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class KeyService extends AccessibilityService {
    static volatile boolean running = false; // true only while Android really has the service connected
    private int heldCode = -1; // button whose press we handled, so its release is swallowed too

    @Override
    protected void onServiceConnected() {
        running = true;
        Log.i("motekey", "Service connected");
    }

    @Override
    public boolean onUnbind(Intent intent) {
        running = false;
        Log.i("motekey", "Service disconnected");
        return super.onUnbind(intent);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        if (!Buttons.isAppButton(code)) return false;

        if (event.getAction() == KeyEvent.ACTION_UP) {
            boolean ours = heldCode == code;
            if (ours) heldCode = -1;
            return ours;
        }
        if (event.getRepeatCount() > 0) return heldCode == code;

        heldCode = -1;
        String pkg = Buttons.target(this, code);
        if (pkg == null) {
            Log.i("motekey", "Button " + code + ": no app chosen, TV default");
            return false;
        }
        Intent i = Buttons.launchIntent(this, pkg);
        if (i == null) { // app was uninstalled: let the TV do its default
            Log.w("motekey", "Button " + code + ": cannot open " + pkg);
            return false;
        }
        try {
            startActivity(i);
        } catch (RuntimeException e) {
            Log.w("motekey", "Could not open " + pkg, e);
            return false;
        }
        Log.i("motekey", "Button " + code + " -> " + pkg);
        heldCode = code;
        return true;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
}
