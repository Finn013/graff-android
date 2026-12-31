package ir.finni.graff;

/** Graff branding: names and texts shown in the app. */
public final class GraffBrand {
    public static final String APP_NAME = "Graff";
    public static final String MODIFIED_BY = "\u041c\u043e\u0434\u0438\u0444\u0438\u0446\u0438\u0440\u043e\u0432\u0430\u043d\u043e Nott";

    private GraffBrand() {}

    /** Footer at the bottom of Settings. */
    public static String versionText(String version) {
        return APP_NAME + " " + version + "\n" + MODIFIED_BY;
    }
}
