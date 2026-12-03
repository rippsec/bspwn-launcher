package dev.bspwn.launcher;

import android.service.notification.NotificationListenerService;

/**
 * Empty on purpose. Android only lists other apps' media sessions to an enabled
 * notification listener; this one never looks at any notification.
 */
public final class MediaAccess extends NotificationListenerService {
}
