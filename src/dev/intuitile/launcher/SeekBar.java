package dev.intuitile.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

/** A thin progress line. Tap or drag it to seek. */
final class SeekBar extends View {
    interface Listener { void onSeek(float fraction); }

    private final Paint track = new Paint(), fill = new Paint();
    private float fraction;
    private boolean touching;
    Listener listener;
    /** Report while dragging too, not only on release. */
    boolean live;

    SeekBar(Context c, int fg, int line) {
        super(c);
        fill.setColor(fg);
        track.setColor(line);
    }

    /** Ignored while a finger is on the bar, so it does not jump back. */
    void show(float value) {
        if (touching) return;
        fraction = value;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float h = 2 * getResources().getDisplayMetrics().density;
        float top = (getHeight() - h) / 2, x = getWidth() * fraction;
        canvas.drawRect(0, top, getWidth(), top + h, track);
        canvas.drawRect(0, top, x, top + h, fill);
        canvas.drawRect(Math.max(0, x - h), top - 2 * h, Math.max(2 * h, x + h), top + 3 * h, fill);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_CANCEL) {
            touching = false;
            return true;
        }
        // without this a drag along the bar would swipe to the app list
        getParent().requestDisallowInterceptTouchEvent(true);
        touching = action != MotionEvent.ACTION_UP;
        fraction = Math.max(0, Math.min(1, e.getX() / Math.max(1, getWidth())));
        invalidate();
        if ((live || action == MotionEvent.ACTION_UP) && listener != null) listener.onSeek(fraction);
        return true;
    }
}
