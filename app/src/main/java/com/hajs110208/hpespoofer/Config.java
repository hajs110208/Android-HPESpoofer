package com.hajs110208.hpespoofer;

/** Settings shared by the hook and the settings screen, plus the line-based parsing. */
final class Config {
    static final String PACKAGE = "com.hajs110208.hpespoofer";
    static final String PREFS = "settings";
    static final String KEY_TARGETS = "targets";
    static final String KEY_SPOOF = "spoof";

    static final String DEFAULT_TARGETS =
            "# One package name per line. Only these apps see the spoofed Build fields.\n"
                    + "# The HPE_EXPERIENCE feature is visible to every app in the module scope.\n"
                    + "com.epidgames.trickcalrevive\n";

    static final String DEFAULT_SPOOF =
            "MANUFACTURER=Google\n"
                    + "BRAND=google\n"
                    + "MODEL=HPE device\n";

    interface LineHandler {
        void onLine(String line);
    }

    private Config() {}

    /** Calls handler for each trimmed, non-empty, non-comment line. */
    static void forEachLine(String text, LineHandler handler) {
        if (text == null) return;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (!line.isEmpty() && line.charAt(0) != '#') handler.onLine(line);
        }
    }

    /** True if the process (e.g. "com.a.b:remote") belongs to package pkg. */
    static boolean processMatches(String process, String pkg) {
        if (process == null || pkg == null || !process.startsWith(pkg)) return false;
        return process.length() == pkg.length() || process.charAt(pkg.length()) == ':';
    }
}
