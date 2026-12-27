package ro.razandtim.motekey;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds the remote's model in the name it was made with, e.g. "BT_RC833A_B5" is an RC833A. */
final class RemoteModel {
    private static final Pattern MODEL = Pattern.compile("(?<![A-Z0-9])RC\\d{3,4}[A-Z]{0,3}(?![A-Z0-9])");

    /** Android lists each part of a remote as its own input device and puts what the part is after the name. */
    private static final Pattern PART = Pattern.compile("( (Consumer Control|System Control|Wireless Radio Control|System Multi Axis|Keyboard|Keypad|Mouse|Touchpad|Touchscreen|Stylus|Pen|UNKNOWN))+$");

    private RemoteModel() {}

    /** The remote's own name, from the name of one of its input devices. */
    static String whole(String inputDevice) {
        return PART.matcher(inputDevice).replaceFirst("");
    }

    /** The model, or null if this name is not a TCL remote's. */
    static String of(String factoryName) {
        if (factoryName == null) return null;
        Matcher m = MODEL.matcher(factoryName.toUpperCase(Locale.ROOT));
        return m.find() ? m.group() : null;
    }
}
