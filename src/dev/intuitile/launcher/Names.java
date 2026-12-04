package dev.intuitile.launcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Telling apart apps that call themselves the same. Free of Android classes. */
final class Names {
    /** Package parts that say nothing about who made the app. */
    private static final List<String> PLAIN = Arrays.asList(
            "com", "org", "net", "io", "app", "apps", "android", "mobile", "dev", "me", "co");

    private Names() {}

    /** The maker, as well as the package name tells: "org.example.gallery" is "example". */
    static String maker(String app) {
        String[] part = app.toLowerCase(Locale.ROOT).split("\\.");
        for (int i = 0; i < part.length - 1; i++) {
            // two letters at the front are a country ("de.", "ca.")
            if (PLAIN.contains(part[i]) || (i == 0 && part[i].length() <= 2)) continue;
            return part[i].equals("azure") ? "microsoft" : part[i];
        }
        return part[part.length - 1];
    }

    /** One entry to be named: its own label and its package. */
    static final class Entry {
        final String label, app;
        Entry(String label, String app) {
            this.label = label;
            this.app = app;
        }
    }

    /**
     * The names to show. Labels that occur once stay as they are; repeated ones get
     * the maker, or the whole package when even the makers match.
     */
    static List<String> distinct(List<Entry> entries) {
        Map<String, Integer> labels = new HashMap<>(), tagged = new HashMap<>();
        for (Entry e : entries) {
            count(labels, key(e.label));
            count(tagged, key(e.label) + "/" + maker(e.app));
        }
        List<String> out = new ArrayList<>();
        for (Entry e : entries) {
            if (labels.get(key(e.label)) == 1) out.add(e.label);
            else if (tagged.get(key(e.label) + "/" + maker(e.app)) == 1) {
                out.add(e.label + " (" + maker(e.app) + ")");
            } else out.add(e.label + " (" + e.app + ")");
        }
        return out;
    }

    /** The heading a name belongs under: its first letter without accents, or "#". */
    static String letter(String label) {
        String plain = java.text.Normalizer.normalize(label.trim(), java.text.Normalizer.Form.NFD);
        if (plain.isEmpty() || !Character.isLetter(plain.charAt(0))) return "#";
        return plain.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private static String key(String label) {
        return label.toLowerCase(Locale.ROOT);
    }

    private static void count(Map<String, Integer> map, String key) {
        map.put(key, map.containsKey(key) ? map.get(key) + 1 : 1);
    }
}
