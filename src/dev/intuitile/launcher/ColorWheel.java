package dev.intuitile.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

/** Hue around the circle, saturation from the middle outwards. */
final class ColorWheel extends View {
    interface Listener { void onPick(float hue, float saturation); }

    private final Paint hues = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float hue, saturation;
    Listener listener;

    ColorWheel(Context c) {
        super(c);
        mark.setStyle(Paint.Style.STROKE);
    }

    void show(float h, float s) {
        hue = h;
        saturation = s;
        invalidate();
    }

    private float radius() {
        return Math.min(getWidth(), getHeight()) / 2f - 8 * getResources().getDisplayMetrics().density;
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        int[] ring = new int[7];
        for (int i = 0; i < ring.length; i++) ring[i] = Color.HSVToColor(new float[] {i * 60 % 360, 1, 1});
        hues.setShader(new SweepGradient(w / 2f, h / 2f, ring, null));
        white.setShader(new RadialGradient(w / 2f, h / 2f, Math.max(1, radius()),
                0xffffffff, 0x00ffffff, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas canvas) {
        float x = getWidth() / 2f, y = getHeight() / 2f, r = radius();
        canvas.drawCircle(x, y, r, hues);
        canvas.drawCircle(x, y, r, white);
        double angle = Math.toRadians(hue);
        float px = x + (float) Math.cos(angle) * r * saturation;
        float py = y + (float) Math.sin(angle) * r * saturation;
        float d = getResources().getDisplayMetrics().density;
        mark.setStrokeWidth(3 * d);
        mark.setColor(0xff000000);
        canvas.drawCircle(px, py, 7 * d, mark);
        mark.setStrokeWidth(d);
        mark.setColor(0xffffffff);
        canvas.drawCircle(px, py, 7 * d, mark);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        getParent().requestDisallowInterceptTouchEvent(true);
        float dx = e.getX() - getWidth() / 2f, dy = e.getY() - getHeight() / 2f;
        hue = (float) (Math.toDegrees(Math.atan2(dy, dx)) + 360) % 360;
        saturation = Math.min(1, (float) Math.hypot(dx, dy) / Math.max(1, radius()));
        invalidate();
        if (listener != null) listener.onPick(hue, saturation);
        return true;
    }
}
