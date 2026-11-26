package it.helioveer.app;

/** Appearance policy shared by the UI and Android-independent checks. */
public final class AppearanceSettings {
    public static final String SYSTEM="system", LIGHT="light", DARK="dark";
    public static String resolve(String requested,boolean legacyPresent,boolean legacyDark) {
        if(SYSTEM.equals(requested)||LIGHT.equals(requested)||DARK.equals(requested))return requested;
        return legacyPresent?(legacyDark?DARK:LIGHT):SYSTEM;
    }
    public static boolean dark(String mode,boolean systemDark) {
        return DARK.equals(mode)||(SYSTEM.equals(mode)&&systemDark);
    }
}
