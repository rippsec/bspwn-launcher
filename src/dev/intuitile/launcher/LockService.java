package dev.intuitile.launcher;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * Only here to lock the screen: Android gives that to accessibility services,
 * and locking this way keeps fingerprint unlock working.
 */
public final class LockService extends AccessibilityService {
    private static LockService running;

    @Override protected void onServiceConnected() { running = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    @Override public void onDestroy() {
        running = null;
        super.onDestroy();
    }

    /** False if the service is not switched on (or Android is older than 9). */
    static boolean lock() {
        return running != null && running.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }
}
