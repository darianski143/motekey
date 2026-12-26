package ro.razandtim.motekey;

public class ReleaseTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    static String json(String name, String url) {
        return "{\"tag_name\":\"v2.1\",\"assets\":[{\"name\":\"" + name + "\",\"browser_download_url\":\"" + url + "\"}]}";
    }
    static boolean rejects(String j) { try { Release.parse(j); return false; } catch (org.json.JSONException e) { return true; } }
    public static void main(String[] a) throws Exception {
        check(Release.isNewer("0.0.2", "0.0.1"), "0.0.2 > 0.0.1");
        check(Release.isNewer("0.1.0", "0.0.9"), "0.1.0 > 0.0.9");
        check(Release.isNewer("2.1", "2.0"), "2.1 > 2.0");
        check(Release.isNewer("2.10", "2.9"), "2.10 > 2.9");
        check(Release.isNewer("2.0.1", "2.0"), "2.0.1 > 2.0");
        check(!Release.isNewer("2.0", "2.0"), "same");
        check(!Release.isNewer("1.9", "2.0"), "older");
        String good = "https://github.com/razandtim/motekey/releases/download/v2.1/motekey.apk";
        Release r = Release.parse(json("motekey.apk", good));
        check(r.version.equals("2.1") && r.apkUrl.equals(good), "parse");
        check(rejects(json("other.apk", good)), "wrong file");
        check(rejects(json("motekey.apk", "https://evil.example/motekey.apk")), "wrong host");
        System.out.println("tests OK");
    }
}
