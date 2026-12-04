package dev.intuitile.launcher;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.util.Log;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The optional icon beside an app's name, in one of the styles from settings. */
final class AppIcons {
    static final String[] STYLES = {"off", "original", "mono", "symbols"};

    private final LauncherApps launcher;
    private final Theme theme;
    private final Resources resources;
    private final String style;
    private final int size;
    private final Runnable loaded;
    private final Map<String, Drawable> done = new HashMap<>();
    private final Set<String> asked = new HashSet<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    AppIcons(LauncherApps launcher, Resources resources, Theme theme, Runnable loaded) {
        this.resources = resources;
        this.launcher = launcher;
        this.theme = theme;
        this.loaded = loaded;
        style = theme.prefs.getString("icons", STYLES[0]);
        size = theme.dp(28);
    }

    void close() {
        worker.shutdownNow();
        main.removeCallbacks(null);
    }

    /** Forget loaded icons: apps were updated. */
    void clear() {
        done.clear();
        asked.clear();
    }

    /**
     * The icon, or null when icons are off. App icons are read in the background:
     * a blank of the same size stands in, and "loaded" runs when one arrives.
     */
    Drawable get(String id, ComponentName component, UserHandle user, String label) {
        if (style.equals("off")) return null;
        Drawable icon = done.get(id);
        if (icon != null) return icon;
        if (asked.add(id)) {
            worker.execute(() -> {
                Drawable made = make(component, user, label);
                main.post(() -> {
                    done.put(id, made);
                    loaded.run();
                });
            });
        }
        return sized(new Glyph(""));
    }

    private Drawable make(ComponentName component, UserHandle user, String label) {
        try {
            LauncherActivityInfo info = launcher.resolveActivity(
                    new Intent().setComponent(component), user);
            if (info == null) return sized(new Glyph(""));
            if (style.equals("symbols")) {
                int category = Build.VERSION.SDK_INT >= 26 ? info.getApplicationInfo().category : -1;
                return sized(new Glyph(Format.glyph(
                        Symbols.pick(component.getPackageName(), label, category))));
            }
            if (style.equals("original")) return sized(info.getBadgedIcon(0));
            return sized(mono(info.getIcon(0)));
        } catch (RuntimeException e) { // a broken or vanishing app must not stop the list
            Log.w("intuitile", "no icon for " + component.flattenToShortString() + ": " + e);
            return sized(new Glyph(Format.glyph(Symbols.pick("", "", -1))));
        }
    }

    /**
     * The app's own themed layer where it ships one (Android 13), tinted like the
     * text; otherwise its normal icon turned into shades of the text colour.
     */
    private Drawable mono(Drawable icon) {
        if (Build.VERSION.SDK_INT >= 33 && icon instanceof AdaptiveIconDrawable) {
            Drawable layer = ((AdaptiveIconDrawable) icon).getMonochrome();
            if (layer != null) {
                Drawable copy = layer.mutate();
                copy.setColorFilter(new PorterDuffColorFilter(theme.fg, PorterDuff.Mode.SRC_IN));
                return trimmed(copy);
            }
        }
        float r = (theme.fg >> 16 & 0xff) / 255f, g = (theme.fg >> 8 & 0xff) / 255f,
                b = (theme.fg & 0xff) / 255f;
        ColorMatrix tint = new ColorMatrix(new float[] {
                .21f * r, .72f * r, .07f * r, 0, 0,
                .21f * g, .72f * g, .07f * g, 0, 0,
                .21f * b, .72f * b, .07f * b, 0, 0,
                0, 0, 0, 1, 0});
        Drawable copy = icon.mutate();
        copy.setColorFilter(new ColorMatrixColorFilter(tint));
        return copy;
    }

    /**
     * Themed layers have margins of very different widths: cut each one to the
     * pixels actually drawn, so that all end up the same size.
     */
    private Drawable trimmed(Drawable layer) {
        int canvasSize = size * 3;
        Bitmap full = Bitmap.createBitmap(canvasSize, canvasSize, Bitmap.Config.ARGB_8888);
        layer.setBounds(0, 0, canvasSize, canvasSize);
        layer.draw(new Canvas(full));
        int[] pixels = new int[canvasSize * canvasSize];
        full.getPixels(pixels, 0, canvasSize, 0, 0, canvasSize, canvasSize);
        Rect ink = new Rect(canvasSize, canvasSize, 0, 0);
        for (int y = 0; y < canvasSize; y++) {
            for (int x = 0; x < canvasSize; x++) {
                if (pixels[y * canvasSize + x] >>> 24 > 24) {
                    ink.left = Math.min(ink.left, x);
                    ink.top = Math.min(ink.top, y);
                    ink.right = Math.max(ink.right, x + 1);
                    ink.bottom = Math.max(ink.bottom, y + 1);
                }
            }
        }
        if (ink.isEmpty()) return new BitmapDrawable(resources, full);
        int side = Math.max(ink.width(), ink.height());
        Bitmap square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        new Canvas(square).drawBitmap(full, (side - ink.width()) / 2f - ink.left,
                (side - ink.height()) / 2f - ink.top, null);
        // a little air, to match the weight of the round icons
        int inner = size * 7 / 8;
        Bitmap small = Bitmap.createScaledBitmap(square, inner, inner, true);
        Bitmap padded = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        new Canvas(padded).drawBitmap(small, (size - inner) / 2f, (size - inner) / 2f, null);
        return new BitmapDrawable(resources, padded);
    }

    private Drawable sized(Drawable d) {
        d.setBounds(0, 0, size, size);
        return d;
    }

    private final class Glyph extends Drawable {
        private final String text;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(String text) {
            this.text = text;
            paint.setTypeface(theme.icons);
            paint.setColor(theme.fg);
            paint.setTextSize(theme.dp(24));
        }
        @Override public void draw(Canvas canvas) {
            // centre the ink, not the advance: these glyphs overhang it
            Rect ink = new Rect(), b = getBounds();
            paint.getTextBounds(text, 0, text.length(), ink);
            canvas.drawText(text, b.exactCenterX() - ink.exactCenterX(),
                    b.exactCenterY() - ink.exactCenterY(), paint);
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
