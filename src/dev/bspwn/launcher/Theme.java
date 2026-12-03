package dev.bspwn.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;

/** The user's look and widget choices, read from preferences. */
final class Theme {
    final SharedPreferences prefs;
    final int bg, fg, dim, line, press;
    final Typeface mono, icons;
    private final float density;

    Theme(Context c) {
        prefs = c.getSharedPreferences("ui", Context.MODE_PRIVATE);
        int[] colours = new Saved(prefs.getString("saved", "")).colours(name());
        for (int i = 0; i < colours.length; i++) colours[i] = prefs.getInt("colour" + i, colours[i]);
        bg = colours[0];
        fg = colours[1];
        dim = colours[2];
        line = colours[3];
        press = (line & 0x00ffffff) | 0x66000000;
        mono = Typeface.createFromAsset(c.getAssets(), "mono.ttf");
        icons = Typeface.createFromAsset(c.getAssets(), "icons.ttf");
        density = c.getResources().getDisplayMetrics().density;
    }

    String name() {
        return prefs.getString("theme", Palette.NAMES[0]);
    }

    /** True when colours were changed and not saved as a theme. */
    boolean modified() {
        int[] base = new Saved(prefs.getString("saved", "")).colours(name());
        for (int i = 0; i < base.length; i++) {
            if (colour(i) != base[i]) return true;
        }
        return false;
    }

    /**
     * Progress and remaining colours of the music bar. Where the lines colour is
     * far more vivid than the text (hackthebox's green), it marks the progress.
     */
    int[] barColours() {
        float[] text = new float[3], lines = new float[3];
        Color.colorToHSV(fg, text);
        Color.colorToHSV(line, lines);
        return lines[1] - text[1] > 0.4f ? new int[] {line, fg} : new int[] {fg, line};
    }

    int colour(int role) {
        return new int[] {bg, fg, dim, line}[role];
    }

    boolean on(String widget) {
        return prefs.getBoolean(widget, true);
    }

    StateListDrawable pressable() {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[] {android.R.attr.state_pressed}, new ColorDrawable(press));
        return d;
    }

    int dp(int v) {
        return Math.round(v * density);
    }
}
