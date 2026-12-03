package dev.bspwn.launcher;

import java.util.ArrayList;
import java.util.List;

/** The pinned apps: an ordered list of at most MAX component names. */
final class Pins {
    static final int MAX = 6;
    private final List<String> ids = new ArrayList<>();

    Pins(String saved) {
        for (String id : saved.split("\n")) {
            if (!id.isEmpty() && !ids.contains(id) && ids.size() < MAX) ids.add(id);
        }
    }

    List<String> ids() { return ids; }

    boolean has(String id) { return ids.contains(id); }

    /** False when all slots are taken. */
    boolean add(String id) {
        if (has(id)) return true;
        if (ids.size() >= MAX) return false;
        return ids.add(id);
    }

    void remove(String id) { ids.remove(id); }

    String save() {
        StringBuilder out = new StringBuilder();
        for (String id : ids) out.append(id).append('\n');
        return out.toString();
    }
}
