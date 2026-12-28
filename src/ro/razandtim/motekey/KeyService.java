package ro.razandtim.motekey;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import java.util.HashSet;
import java.util.Set;

public class KeyService extends AccessibilityService {
    static boolean running = false; // true only while Android really has the service connected
    // Presses we handled, so their repeats and releases are swallowed too. Per device: two remotes can be held at once.
    private final Set<Long> held = new HashSet<Long>();

    @Override
    protected void onServiceConnected() {
        running = true;
        Log.i("motekey", "Service connected");
        Link.sendState();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        running = false;
        Log.i("motekey", "Service disconnected");
        Link.sendState();
        return super.onUnbind(intent);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode(), button = Buttons.indexOf(code);
        if (button < 0) return false;

        Long press = ((long) event.getDeviceId() << 32) | code;
        if (event.getAction() == KeyEvent.ACTION_UP) return held.remove(press);
        if (event.getRepeatCount() > 0) return held.contains(press);
        held.remove(press);
        if (Buttons.fromController(event)) return false;
        if (!Link.toScreen(button) && !open(Buttons.CODES[button])) return false;
        held.add(press);
        return true;
    }

    /** Opens the app chosen for this button. False leaves the button to the TV. */
    private boolean open(int code) {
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
        return true;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
}
