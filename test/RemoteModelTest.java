package ro.razandtim.motekey;

public class RemoteModelTest {
    static void check(String name, String want) {
        String got = RemoteModel.of(name);
        if (want == null ? got != null : !want.equals(got)) throw new AssertionError(name + " -> " + got + ", wanted " + want);
    }
    public static void main(String[] a) {
        check("BT_RC833A_B5", "RC833A");
        check("RC833A", "RC833A");
        check("bt_rc833a_b5", "RC833A");
        check("Living room", null);
        check("SRC1234", null);
        check("WH-1000XM4", null);
        check("", null);
        check(null, null);
        System.out.println("remote model tests OK");
    }
}
