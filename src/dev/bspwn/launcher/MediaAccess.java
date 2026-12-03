package dev.bspwn.launcher;

import android.app.Notification;
import android.content.Context;
import android.os.UserManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Android only lists other apps' media sessions to an enabled notification
 * listener. It also counts notifications per app for the marks in the app list.
 * Only the sending app, two flags and whether it is a media player are read, never
 * the text, and nothing is stored or sent anywhere.
 */
public final class MediaAccess extends NotificationListenerService {
    /** Keyed by "package#user serial". Replaced as a whole, never modified. */
    static volatile Map<String, Integer> counts = Collections.emptyMap();
    /** Told when the counts change; set while the launcher is visible. */
    static volatile Runnable watcher;

    @Override public void onListenerConnected() { recount(); }
    @Override public void onNotificationPosted(StatusBarNotification n) { recount(); }
    @Override public void onNotificationRemoved(StatusBarNotification n) { recount(); }

    @Override public void onListenerDisconnected() {
        publish(Collections.emptyMap());
    }

    private void recount() {
        UserManager users = (UserManager) getSystemService(Context.USER_SERVICE);
        List<Marks.Note> notes = new ArrayList<>();
        try {
            for (StatusBarNotification n : getActiveNotifications()) {
                // ongoing ones (players, downloads, calls) are not news
                if (n.isOngoing()) continue;
                // nor is a paused player's set of buttons
                if (n.getNotification().extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) continue;
                String app = n.getPackageName() + "#" + users.getSerialNumberForUser(n.getUser());
                notes.add(new Marks.Note(app,
                        (n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0));
            }
        } catch (SecurityException e) { // access withdrawn while we were asking
            Log.w("bspwn", "cannot read notifications: " + e.getMessage());
        }
        publish(Marks.tally(notes));
    }

    private static void publish(Map<String, Integer> next) {
        if (next.equals(counts)) return;
        counts = next;
        Runnable r = watcher;
        if (r != null) r.run();
    }
}
