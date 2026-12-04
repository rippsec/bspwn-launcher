package dev.intuitile.launcher;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Wheel and sliders for one colour of the theme, with a live sample. */
final class Picker extends LinearLayout {
    private final Theme theme;
    private final int role;
    private final TextView sample;
    private final ColorWheel wheel;
    private final SeekBar saturation, brightness, contrast;
    private final float[] hsv = new float[3];
    private float stretch = 1;

    Picker(Context c, Theme theme, int role) {
        this(c, theme, role, theme.colour(role));
    }

    Picker(Context c, Theme theme, int role, int start) {
        super(c);
        this.theme = theme;
        this.role = role;
        setOrientation(VERTICAL);
        setPadding(theme.dp(12), 0, theme.dp(12), 0);
        Color.colorToHSV(start, hsv);

        sample = text("");
        sample.setGravity(Gravity.CENTER);
        addView(sample, new LayoutParams(-1, theme.dp(56)));
        wheel = new ColorWheel(c);
        addView(wheel, new LayoutParams(-1, theme.dp(180)));
        saturation = slider("saturation");
        brightness = slider("brightness");
        contrast = slider("contrast");

        wheel.listener = (h, s) -> {
            hsv[0] = h;
            hsv[1] = s;
            draw();
        };
        saturation.listener = f -> {
            hsv[1] = f;
            draw();
        };
        brightness.listener = f -> {
            hsv[2] = f;
            draw();
        };
        contrast.listener = f -> { // middle is unchanged
            stretch = 0.5f + f;
            draw();
        };
        contrast.show(0.5f);
        draw();
    }

    int colour() {
        return Palette.contrast(Color.HSVToColor(hsv), stretch);
    }

    private void draw() {
        int colour = colour();
        wheel.show(hsv[0], hsv[1]);
        saturation.show(hsv[1]);
        brightness.show(hsv[2]);
        // sample the pair that will actually be seen together
        int back = role == 0 ? colour : theme.bg;
        int front = role == 0 ? theme.fg : colour;
        sample.setBackgroundColor(back);
        sample.setTextColor(front);
        sample.setText(Palette.hex(colour) + "   contrast "
                + String.format(java.util.Locale.ROOT, "%.1f:1", Palette.ratio(back, front)));
    }

    private SeekBar slider(String name) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text(name), new LayoutParams(theme.dp(96), -2));
        int[] ends = theme.barColours();
        SeekBar bar = new SeekBar(getContext(), ends[0], ends[1]);
        bar.live = true;
        row.addView(bar, new LayoutParams(0, theme.dp(40), 1));
        addView(row);
        return bar;
    }

    private TextView text(String s) {
        TextView v = new TextView(getContext());
        v.setText(s);
        v.setTypeface(theme.mono);
        v.setTextSize(13);
        v.setTextColor(theme.fg);
        return v;
    }
}
