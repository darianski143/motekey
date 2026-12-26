package ro.razandtim.motekey;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The latest GitHub release, as far as the updater needs it. No Android classes, so it can be tested on a PC. */
final class Release {
    static final String REPO = "razandtim/motekey";
    static final String APK = "Motekey.apk";

    final String version;
    final String apkUrl;

    private Release(String version, String apkUrl) {
        this.version = version;
        this.apkUrl = apkUrl;
    }

    static Release parse(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        String tag = o.getString("tag_name");
        JSONArray assets = o.getJSONArray("assets");
        for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.getJSONObject(i);
            String url = a.getString("browser_download_url");
            if (APK.equals(a.getString("name")) && url.startsWith("https://github.com/" + REPO + "/releases/download/")) {
                return new Release(tag.startsWith("v") ? tag.substring(1) : tag, url);
            }
        }
        throw new JSONException("The release has no " + APK);
    }

    /** Compares versions like 2.0 and 2.10.1 number by number. */
    static boolean isNewer(String candidate, String installed) {
        String[] a = candidate.split("\\."), b = installed.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? number(a[i]) : 0, y = i < b.length ? number(b[i]) : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int number(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; }
    }
}
