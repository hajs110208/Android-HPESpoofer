package com.google.android.libraries.play.hpe;

public class InputMappingSharedLib {
    // The SDK needs >= 2 for the remapping listener and setInputContext.
    private static final int VERSION = 2;

    public InputMappingSharedLib() {}

    public static int version() {
        return VERSION;
    }
}
