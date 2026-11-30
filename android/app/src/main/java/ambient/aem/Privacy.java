package ambient.aem;

import android.app.KeyguardManager;
import android.app.Notification;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.service.notification.NotificationListenerService.Ranking;
import android.service.notification.StatusBarNotification;

import java.util.HashSet;
import java.util.Set;

/**
 * Android's own lock-screen privacy, which Ambient always follows: when the system would hide a
 * notification's content on the lock screen, Ambient shows only the app (no sender, photo or text).
 */
final class Privacy {
    private Privacy() {}

    private static final String SYS_HIDDEN = "sysHidden";

    /** Would Android hide this notification's content on the lock screen? */
    static boolean hidesContent(Context c, StatusBarNotification sbn, Ranking r) {
        Notification n = sbn.getNotification();
        int ov = r != null ? r.getLockscreenVisibilityOverride() : Ranking.VISIBILITY_NO_OVERRIDE;
        boolean appHidden = ov == Notification.VISIBILITY_PRIVATE || ov == Notification.VISIBILITY_SECRET;
        remember(c, sbn.getPackageName(), appHidden);

        if (appHidden) return true;                                   // per-app / per-channel system setting
        if (!showOnLockScreen(c)) return true;                        // notifications off on the lock screen
        int vis = ov != Ranking.VISIBILITY_NO_OVERRIDE ? ov : n.visibility;
        if (vis == Notification.VISIBILITY_SECRET) return true;       // the app marked it secret
        if (vis == Notification.VISIBILITY_PRIVATE && globalHidesSensitive(c)) return true;
        if (Build.VERSION.SDK_INT >= 35 && r != null && r.hasSensitiveContent()) return true;   // e.g. one-time codes
        return false;
    }

    /** "Hide sensitive content" on the lock screen, for the whole phone (only applies with a secure lock). */
    static boolean globalHidesSensitive(Context c) {
        KeyguardManager km = c.getSystemService(KeyguardManager.class);
        if (km != null && !km.isDeviceSecure()) return false;
        return readSecure(c, "lock_screen_allow_private_notifications", 1) == 0;
    }

    static boolean showOnLockScreen(Context c) {
        return readSecure(c, "lock_screen_show_notifications", 1) != 0;
    }

    /** Content hidden by Android for every app (shown at the top of the Show Content page). */
    static boolean hidesAll(Context c) {
        return !showOnLockScreen(c) || globalHidesSensitive(c);
    }

    private static int readSecure(Context c, String key, int def) {
        try { return Settings.Secure.getInt(c.getContentResolver(), key, def); }
        catch (Throwable t) { return def; }   // not readable on this version: rely on the per-notification signals
    }

    /** Apps whose content Android hides, learned from their notifications (package names only). */
    static Set<String> hiddenApps(Context c) {
        return new HashSet<>(P.sp(c).getStringSet(SYS_HIDDEN, new HashSet<>()));
    }

    private static void remember(Context c, String pkg, boolean hidden) {
        Set<String> s = hiddenApps(c);
        if (hidden ? s.add(pkg) : s.remove(pkg)) P.sp(c).edit().putStringSet(SYS_HIDDEN, s).apply();
    }
}
