package dev.intuitile.launcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A sketch as a list of strokes, with undo and redo. Free of Android classes. */
final class Drawing {
    static final String PEN = "pen", LINE = "line", BOX = "box", ARROW = "arrow", ERASE = "erase";
    static final String[] TOOLS = {PEN, LINE, BOX, ARROW, ERASE};

    static final class Stroke {
        final String tool;
        final int colour;
        final float width;
        /** x, y pairs, as fractions of the page width. Shapes have just two points. */
        final List<float[]> points = new ArrayList<>();
        Stroke(String tool, int colour, float width) {
            this.tool = tool;
            this.colour = colour;
            this.width = width;
        }
        boolean shape() {
            return tool.equals(LINE) || tool.equals(BOX) || tool.equals(ARROW);
        }
        void add(float x, float y) {
            if (shape() && points.size() == 2) points.set(1, new float[] {x, y});
            else points.add(new float[] {x, y});
        }
    }

    final List<Stroke> strokes = new ArrayList<>();
    private final List<Stroke> undone = new ArrayList<>();

    void add(Stroke s) {
        strokes.add(s);
        undone.clear();
    }

    void undo() {
        if (!strokes.isEmpty()) undone.add(strokes.remove(strokes.size() - 1));
    }

    void redo() {
        if (!undone.isEmpty()) strokes.add(undone.remove(undone.size() - 1));
    }

    /** One stroke per line: tool colour width x,y x,y ... */
    String text() {
        StringBuilder out = new StringBuilder();
        for (Stroke s : strokes) {
            out.append(s.tool).append(' ').append(Integer.toHexString(s.colour)).append(' ').append(s.width);
            for (float[] p : s.points) out.append(String.format(Locale.ROOT, " %.4f,%.4f", p[0], p[1]));
            out.append('\n');
        }
        return out.toString();
    }

    /** Lines that do not read as a stroke are skipped. */
    static Drawing parse(String text) {
        Drawing d = new Drawing();
        for (String line : text.split("\n")) {
            String[] part = line.split(" ");
            if (part.length < 4) continue;
            try {
                Stroke s = new Stroke(part[0], (int) Long.parseLong(part[1], 16), Float.parseFloat(part[2]));
                for (int i = 3; i < part.length; i++) {
                    String[] xy = part[i].split(",");
                    s.points.add(new float[] {Float.parseFloat(xy[0]), Float.parseFloat(xy[1])});
                }
                d.strokes.add(s);
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException damaged) {
                // keep the rest of the sketch
            }
        }
        return d;
    }
}
