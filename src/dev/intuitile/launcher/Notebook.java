package dev.intuitile.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Saved sketches, one file each, and the windows to save and open them. The page
 * being drawn on is kept separately (SketchActivity.store) and is never lost.
 */
final class Notebook {
    /** Where the drawing being edited lives. */
    interface Page {
        Drawing get();
        void set(Drawing drawing);
    }

    private final Context context;
    private final Theme theme;
    private final Page page;
    /** Remembers which saved sketch the page came from. */
    private final SharedPreferences state;

    Notebook(Context c, Theme theme, Page page) {
        context = c;
        this.theme = theme;
        this.page = page;
        state = c.getSharedPreferences("notebook", Context.MODE_PRIVATE);
    }

    private File folder() {
        File f = new File(context.getFilesDir(), "sketches");
        f.mkdirs();
        return f;
    }

    private File file(String name) {
        return new File(folder(), name + ".txt");
    }

    /** Newest first. */
    private List<String> names() {
        File[] files = folder().listFiles();
        List<String> out = new ArrayList<>();
        if (files == null) return out;
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File f : files) {
            if (f.getName().endsWith(".txt")) out.add(f.getName().substring(0, f.getName().length() - 4));
        }
        return out;
    }

    private String current() {
        String name = state.getString("current", null);
        return name != null && file(name).exists() ? name : null;
    }

    private String read(String name) throws IOException {
        try (InputStream in = new FileInputStream(file(name))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return out.toString("UTF-8");
        }
    }

    /** True if the page holds something that no saved sketch has. */
    private boolean unsaved() {
        if (page.get().strokes.isEmpty()) return false;
        String name = current();
        if (name == null) return true;
        try {
            return !read(name).equals(page.get().text());
        } catch (IOException e) {
            return true;
        }
    }

    private boolean write(String name) {
        try (OutputStream out = new FileOutputStream(file(name))) {
            out.write(page.get().text().getBytes("UTF-8"));
        } catch (IOException e) {
            toast("Not saved: " + e.getMessage());
            return false;
        }
        state.edit().putString("current", name).apply();
        toast("Saved as " + name);
        return true;
    }

    void save() {
        save(() -> {});
    }

    private void save(Runnable then) {
        if (page.get().strokes.isEmpty()) {
            toast("Nothing drawn yet");
            return;
        }
        Tui w = new Tui(context, theme, "Save sketch");
        String now = current();
        if (now != null) {
            w.exact("Update " + now, () -> {
                if (write(now)) then.run();
            });
            w.note("or save as a new one:");
        }
        askName(w, Pages.nextName(names()), then);
        w.item("cancel", () -> {});
        w.show();
    }

    private void askName(Tui w, String suggestion, Runnable then) {
        w.input(suggestion, "name", name -> {
            String refusal = Pages.refusal(name);
            if (refusal == null && file(name).exists()) refusal = "There is already a sketch called " + name;
            if (refusal != null) {
                toast(refusal);
                Tui again = new Tui(context, theme, "Save sketch");
                askName(again, name, then);
                again.item("cancel", () -> {});
                again.show();
                return;
            }
            if (write(name)) then.run();
        });
    }

    /** The list of saved sketches, and a blank page. */
    void open() {
        Tui w = new Tui(context, theme, "Notebook").limit(8);
        w.item("[+] new blank page", () -> replace(() -> {
            state.edit().remove("current").apply();
            page.set(new Drawing());
        }));
        List<String> all = names();
        if (all.isEmpty()) w.note("No saved sketches yet.");
        for (String name : all) {
            w.exact((name.equals(current()) ? "(*) " : "( ) ") + name, () -> replace(() -> {
                try {
                    page.set(Drawing.parse(read(name)));
                    state.edit().putString("current", name).apply();
                } catch (IOException e) {
                    toast("Cannot open it: " + e.getMessage());
                }
            }));
        }
        if (!all.isEmpty()) w.item("delete a sketch >", this::delete);
        w.item("[ close ]", () -> {});
        w.show();
    }

    /** Before the page is overwritten, offers to keep what is on it. */
    private void replace(Runnable action) {
        if (!unsaved()) {
            action.run();
            return;
        }
        new Tui(context, theme, "Save this page first?")
                .item("save it >", () -> save(action))
                .item("discard it", action)
                .item("cancel", () -> {})
                .show();
    }

    private void delete() {
        Tui w = new Tui(context, theme, "Delete which?").limit(8);
        for (String name : names()) {
            w.exact("[x] " + name, () -> new Tui(context, theme, "Delete " + name + "?")
                    .item("yes, delete it", () -> {
                        if (!file(name).delete()) toast("Could not delete it");
                        open();
                    })
                    .item("no", this::open)
                    .show());
        }
        w.item("< back", this::open);
        w.show();
    }

    private void toast(String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}
