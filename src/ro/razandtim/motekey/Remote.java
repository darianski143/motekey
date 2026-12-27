package ro.razandtim.motekey;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import android.view.InputDevice;

import java.util.HashSet;
import java.util.Set;

/** The TV's paired remote: the name shown in the Bluetooth menu, and its model. */
final class Remote {
    final String name;  // follows renames made in the Bluetooth menu
    final String model; // read from the factory name, so a rename does not change it

    private Remote(String name, String model) {
        this.name = name;
        this.model = model;
    }

    /** The remote, or null if none is known. Prefers one that is connected. */
    static Remote find(Context c) {
        try {
            Set<String> connected = new HashSet<String>();
            for (int id : InputDevice.getDeviceIds()) {
                InputDevice d = InputDevice.getDevice(id);
                if (d != null) connected.add(RemoteModel.whole(d.getName()));
            }
            Remote plugged = null; // by its factory name, for when the Bluetooth menu cannot be read
            for (String name : connected) if (RemoteModel.of(name) != null) plugged = new Remote(name, RemoteModel.of(name));
            BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
            if (bt == null || !mayAsk(c)) return plugged;
            Remote found = null;
            for (BluetoothDevice d : bt.getBondedDevices()) {
                String factoryName = d.getName();
                String model = RemoteModel.of(factoryName);
                if (model == null) continue;
                String alias = alias(d);
                Remote r = new Remote(alias == null || alias.trim().isEmpty() ? factoryName : alias, model);
                if (connected.contains(factoryName)) return r;
                if (found == null) found = r;
            }
            return found == null ? plugged : found;
        } catch (RuntimeException e) { // the TV refused Bluetooth access: motekey works without the name
            Log.w("motekey", "Could not read the remote's name", e);
            return null;
        }
    }

    /** From Android 12 the names in the Bluetooth menu need a permission, which the installer grants. */
    private static boolean mayAsk(Context c) {
        return Build.VERSION.SDK_INT < 31 || c.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == PackageManager.PERMISSION_GRANTED;
    }

    /** The name given in the Bluetooth menu. Public since Android 11, but this builds against an older SDK. */
    private static String alias(BluetoothDevice d) {
        try {
            return (String) BluetoothDevice.class.getMethod("getAlias").invoke(d);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
