package dev.intuitile.launcher;

import android.content.Context;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/**
 * Wraps a widget and notices a finger held still anywhere on it, whatever is
 * under the finger. Watching every event (not only intercepting) means a child
 * that claims the gesture, such as a slider, still cancels the hold by moving.
 */
final class HoldBox extends FrameLayout {
    interface Hold {
        /** False where holding must mean something else, such as while drawing. */
        boolean wanted(float y);
        void held();
    }

    private final Hold hold;
    private final int slop;
    private float downX, downY;
    private boolean fired;

    private final Runnable timer = () -> {
        fired = true;
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        // whatever was being pressed must not also react on release
        MotionEvent cancel = MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, downX, downY, 0);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
        held();
    };

    HoldBox(Context c, Hold hold) {
        super(c);
        this.hold = hold;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    private void held() {
        hold.held();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            removeCallbacks(timer);
            fired = false;
            downX = e.getX();
            downY = e.getY();
            if (hold.wanted(downY)) postDelayed(timer, ViewConfiguration.getLongPressTimeout() - 50);
            super.dispatchTouchEvent(e);
            return true; // keep receiving the gesture even if no child wants it
        }
        if (fired) return true;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                || Math.abs(e.getX() - downX) > slop || Math.abs(e.getY() - downY) > slop) {
            removeCallbacks(timer);
        }
        super.dispatchTouchEvent(e);
        return true;
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(timer);
        super.onDetachedFromWindow();
    }
}
