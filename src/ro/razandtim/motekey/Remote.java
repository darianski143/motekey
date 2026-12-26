package ro.razandtim.motekey;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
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

    /** The paired remote, or null if Bluetooth is off or no known remote is paired. Prefers one that is connected. */
    static Remote find() {
        try {
            BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
            if (bt == null) return null;
            Set<String> connected = new HashSet<String>();
            for (int id : InputDevice.getDeviceIds()) {
                InputDevice d = InputDevice.getDevice(id);
                if (d != null) connected.add(d.getName());
            }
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
            return found;
        } catch (RuntimeException e) { // the TV refused Bluetooth access: motekey works without the name
            Log.w("motekey", "Could not read the remote's name", e);
            return null;
        }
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
