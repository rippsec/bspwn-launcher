package dev.intuitile.launcher;

import android.app.Notification;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.UserManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import java.util.Collections;
import java.util.Map;

/**
 * Android only lists other apps' media sessions to an enabled notification
 * listener. It also notes which apps have unread notifications. Only the sending
 * app, a number identifying the notification, two flags and whether it is a media
 * player are read, never the text. That list stays on the phone.
 */
public final class MediaAccess extends NotificationListenerService {
    /** Unread per "package#user serial". Replaced as a whole, never modified. */
    static volatile Map<String, Integer> counts = Collections.emptyMap();
    /** Told when the counts change; set while the launcher is visible. */
    static volatile Runnable watcher;
    private static Pending pending;

    /** Call before reading counts: restores them after a restart. */
    static synchronized void load(Context c) {
        if (pending != null) return;
        pending = new Pending(store(c).getString("list", ""));
        counts = pending.counts();
    }

    /** The user opened this app, so its notifications count as read. */
    static synchronized void opened(Context c, String app) {
        load(c);
        pending.open(app);
        publish(c);
    }

    static synchronized void clearAll(Context c) {
        load(c);
        pending.clear();
        publish(c);
    }

    private static SharedPreferences store(Context c) {
        return c.getSharedPreferences("pending", Context.MODE_PRIVATE);
    }

    private static synchronized void publish(Context c) {
        store(c).edit().putString("list", pending.text()).apply();
        Map<String, Integer> next = pending.counts();
        if (next.equals(counts)) return;
        counts = next;
        Runnable r = watcher;
        if (r != null) r.run();
    }

    @Override public void onListenerConnected() {
        try {
            for (StatusBarNotification n : getActiveNotifications()) add(n);
        } catch (SecurityException e) { // access withdrawn while we were asking
            Log.w("intuitile", "cannot read notifications: " + e.getMessage());
        }
    }

    @Override public void onNotificationPosted(StatusBarNotification n) {
        add(n);
    }

    private void add(StatusBarNotification n) {
        // ongoing ones (players, downloads, calls) are not news, nor are a player's buttons
        if (n.isOngoing() || n.getNotification().extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
            return;
        }
        synchronized (MediaAccess.class) {
            load(this);
            pending.post(app(n), n.getKey().hashCode(),
                    (n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0);
            publish(this);
        }
    }

    /** Android 8 and newer say why a notification went away. */
    @Override public void onNotificationRemoved(StatusBarNotification n, RankingMap map, int reason) {
        switch (reason) {
            case REASON_CLICK:
            case REASON_APP_CANCEL:
            case REASON_APP_CANCEL_ALL:
            case REASON_PACKAGE_BANNED:
                forget(n);
                break;
            default: // swiped away, timed out, snoozed: still unread
        }
    }

    /** Older versions give no reason, so any removal counts as read there. */
    @Override public void onNotificationRemoved(StatusBarNotification n) {
        if (Build.VERSION.SDK_INT < 26) forget(n);
    }

    private void forget(StatusBarNotification n) {
        synchronized (MediaAccess.class) {
            load(this);
            pending.read(app(n), n.getKey().hashCode());
            publish(this);
        }
    }

    private String app(StatusBarNotification n) {
        UserManager users = (UserManager) getSystemService(Context.USER_SERVICE);
        return n.getPackageName() + "#" + users.getSerialNumberForUser(n.getUser());
    }
}
