package dev.intuitile.launcher;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

/** Writes the settings to a file of the user's choosing and takes them back. */
final class Transfer {
    private static final String[] FILES = {"ui", "launcher", "names"};
    private static final int LIMIT = 6_000_000;

    private Transfer() {}

    /** Left out on purpose: weather place, notification list, launch counts, sketch. */
    static void export(Context c, Uri to) throws IOException {
        StringBuilder out = new StringBuilder(Backup.HEADER).append('\n');
        for (String file : FILES) {
            Map<String, ?> all = c.getSharedPreferences(file, Context.MODE_PRIVATE).getAll();
            for (Map.Entry<String, ?> p : all.entrySet()) {
                Object v = p.getValue();
                String value = String.valueOf(v);
                if (file.equals("ui") && p.getKey().equals("layout")) value = portable(c, value);
                Backup.Entry e = new Backup.Entry(file, p.getKey(),
                        v instanceof Boolean ? "z" : v instanceof Integer ? "i" : "s", value);
                if (Backup.allowed(e)) out.append(Backup.line(e)).append('\n');
            }
        }
        if (Wallpaper.file(c).exists()) {
            try (InputStream in = new FileInputStream(Wallpaper.file(c))) {
                out.append(Backup.line(new Backup.Entry("wallpaper", "jpg", "b",
                        Base64.encodeToString(read(in), Base64.NO_WRAP)))).append('\n');
            }
        }
        try (OutputStream stream = c.getContentResolver().openOutputStream(to, "wt")) {
            stream.write(out.toString().getBytes("UTF-8"));
        }
    }

    /** Android widget numbers mean nothing elsewhere: store which widget it was. */
    private static String portable(Context c, String layout) {
        Layout l = Layout.parse(layout);
        for (Layout.Space s : l.spaces) {
            for (int i = s.widgets.size() - 1; i >= 0; i--) {
                String w = s.widgets.get(i);
                if (!w.startsWith("android:")) continue;
                AppWidgetProviderInfo info = AppWidgetManager.getInstance(c)
                        .getAppWidgetInfo(Integer.parseInt(w.substring(8)));
                if (info == null) s.widgets.remove(i);
                else s.widgets.set(i, "pending:" + info.provider.flattenToString());
            }
        }
        return l.text();
    }

    static Backup read(Context c, Uri from) throws IOException {
        try (InputStream in = c.getContentResolver().openInputStream(from)) {
            return Backup.parse(new String(read(in), "UTF-8"));
        }
    }

    /** Replaces the current settings with those of the file. */
    static void apply(Context c, Backup backup) throws IOException {
        for (String file : FILES) {
            SharedPreferences.Editor edit = c.getSharedPreferences(file, Context.MODE_PRIVATE).edit().clear();
            for (Backup.Entry e : backup.entries) {
                if (!e.file.equals(file)) continue;
                if (e.type.equals("z")) edit.putBoolean(e.key, Boolean.parseBoolean(e.value));
                else if (e.type.equals("i")) edit.putInt(e.key, (int) Long.parseLong(e.value));
                else edit.putString(e.key, e.value);
            }
            edit.apply();
        }
        Wallpaper.file(c).delete();
        for (Backup.Entry e : backup.entries) {
            if (!e.file.equals("wallpaper")) continue;
            try (OutputStream out = new FileOutputStream(Wallpaper.file(c))) {
                out.write(Base64.decode(e.value, Base64.DEFAULT));
            }
        }
    }

    private static byte[] read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) > 0; ) {
            out.write(buffer, 0, n);
            if (out.size() > LIMIT) throw new IOException("file too large to be a backup");
        }
        return out.toByteArray();
    }
}
