// Line-based config parsing. No libc dependency, so it can be tested on the host.
#pragma once

// Calls fn(line) for each trimmed, non-empty, non-comment line. Modifies buf.
template <typename F>
static void for_each_line(char *buf, F fn) {
    char *p = buf;
    while (*p) {
        char *start = p;
        while (*p && *p != '\n') p++;
        char *end = p;
        if (*p) p++;
        while (start < end && (*start == ' ' || *start == '\t')) start++;
        while (end > start && (end[-1] == ' ' || end[-1] == '\t' || end[-1] == '\r')) end--;
        *end = 0;
        if (*start && *start != '#') fn(start);
    }
}

// True if the process (e.g. "com.a.b:remote") belongs to package pkg.
static inline bool process_matches(const char *process, const char *pkg) {
    while (*pkg && *pkg == *process) { pkg++; process++; }
    return !*pkg && (!*process || *process == ':');
}
