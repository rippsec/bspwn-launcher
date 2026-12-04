package dev.intuitile.launcher;

import java.util.List;

/** Names of saved sketches; each one is a file, so names are kept safe for that. */
final class Pages {
    private Pages() {}

    /** Why a sketch cannot have this name, or null if it can. */
    static String refusal(String name) {
        if (name.isEmpty()) return "Give the sketch a name";
        if (name.length() > 40) return "Keep the name under 40 characters";
        if (!name.matches("[\\p{L}\\p{N} _.-]+") || name.startsWith(".")) {
            return "Use letters, numbers, spaces, _ - and dots";
        }
        return null;
    }

    static String nextName(List<String> taken) {
        int n = 1;
        while (taken.contains("sketch_" + n)) n++;
        return "sketch_" + n;
    }
}
