package dev.intuitile.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The pinned apps: an ordered list of component names, each once. */
final class Pins {
    private final List<String> ids = new ArrayList<>();

    Pins(String saved) {
        for (String id : saved.split("\n")) {
            if (!id.isEmpty() && !ids.contains(id)) ids.add(id);
        }
    }

    List<String> ids() { return ids; }

    /** A saved order of a fixed set: unknown names are dropped, new ones go last. */
    static Pins order(String saved, String... all) {
        Pins p = new Pins(saved);
        p.ids.retainAll(java.util.Arrays.asList(all));
        for (String id : all) p.add(id);
        return p;
    }

    boolean has(String id) { return ids.contains(id); }

    void add(String id) {
        if (!has(id)) ids.add(id);
    }

    void remove(String id) { ids.remove(id); }

    /** Moves a pin up (-1) or down (+1); does nothing past either end. */
    void move(String id, int by) {
        int from = ids.indexOf(id), to = from + by;
        if (from < 0 || to < 0 || to >= ids.size()) return;
        Collections.swap(ids, from, to);
    }

    String save() {
        StringBuilder out = new StringBuilder();
        for (String id : ids) out.append(id).append('\n');
        return out.toString();
    }
}
