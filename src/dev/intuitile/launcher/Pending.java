package dev.intuitile.launcher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Notifications not read yet. Swiping one away does not read it: it stays here
 * until its app is opened or the app itself withdraws it. Only the app and a
 * number identifying each notification are kept. Free of Android classes.
 */
final class Pending {
    /** app -> notification number -> whether it only heads a group. */
    private final Map<String, Map<Integer, Boolean>> apps = new LinkedHashMap<>();

    Pending(String saved) {
        for (String line : saved.split("\n")) {
            String[] part = line.split("\t");
            if (part.length == 3) post(part[0], Integer.parseInt(part[1]), part[2].equals("s"));
        }
    }

    void post(String app, int id, boolean summary) {
        Map<Integer, Boolean> of = apps.get(app);
        if (of == null) apps.put(app, of = new LinkedHashMap<>());
        of.put(id, summary);
    }

    /** The app withdrew it, or the user tapped it. */
    void read(String app, int id) {
        Map<Integer, Boolean> of = apps.get(app);
        if (of == null) return;
        of.remove(id);
        if (of.isEmpty()) apps.remove(app);
    }

    void open(String app) {
        apps.remove(app);
    }

    void clear() {
        apps.clear();
    }

    Map<String, Integer> counts() {
        List<Marks.Note> notes = new ArrayList<>();
        for (Map.Entry<String, Map<Integer, Boolean>> app : apps.entrySet()) {
            for (boolean summary : app.getValue().values()) {
                notes.add(new Marks.Note(app.getKey(), summary));
            }
        }
        return new HashMap<>(Marks.tally(notes));
    }

    String text() {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Map<Integer, Boolean>> app : apps.entrySet()) {
            for (Map.Entry<Integer, Boolean> n : app.getValue().entrySet()) {
                out.append(app.getKey()).append('\t').append(n.getKey().intValue()).append('\t')
                        .append(n.getValue() ? 's' : 'n').append('\n');
            }
        }
        return out.toString();
    }
}
