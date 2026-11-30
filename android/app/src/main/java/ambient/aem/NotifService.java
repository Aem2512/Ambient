package ambient.aem;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import androidx.core.app.NotificationCompat;
import androidx.core.app.Person;
import androidx.core.graphics.drawable.IconCompat;

import java.util.HashSet;
import java.util.Set;

/** Watches incoming notifications and hands the right ones to the ambient screen. */
public class NotifService extends NotificationListenerService {
    static NotifService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Set<String> seen = new HashSet<>();

    @Override public void onListenerConnected() { instance = this; P.log(this, "listener connected"); Updater.schedule(this, false); }
    @Override public void onListenerDisconnected() { if (instance == this) instance = null; P.log(this, "listener disconnected"); }
    @Override public void onDestroy() { if (instance == this) instance = null; super.onDestroy(); }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        seen.remove(sbn.getKey());
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn, RankingMap map) {
        try { handle(sbn, map); } catch (Throwable t) { P.log(this, "error: " + t); }
    }

    private void handle(StatusBarNotification sbn, RankingMap map) {
        Notification n = sbn.getNotification();
        String pkg = sbn.getPackageName();
        String why = skipReason(sbn, map);
        boolean repeat = !seen.add(sbn.getKey());
        if (why == null && repeat && (n.flags & Notification.FLAG_ONLY_ALERT_ONCE) != 0) why = "update (alert once)";
        if (why != null) { P.log(this, "skip " + pkg + ": " + why); return; }

        Item it = build(sbn);
        Ranking rk = new Ranking();
        it.sysHidden = Privacy.hidesContent(this, sbn, map != null && map.getRanking(sbn.getKey(), rk) ? rk : null);
        if (it.sysHidden) { it.title = ""; it.text = ""; it.photo = null; }   // never even kept in memory
        P.log(this, "candidate " + pkg + " count " + it.count + (it.sysHidden ? " (content hidden by Android)" : ""));

        GlanceOverlay ov = GlanceOverlay.live;
        if (ov != null) { ov.post(it); return; }       // already showing: stack or replace
        GlanceActivity live = GlanceActivity.live;
        if (live != null) { live.post(it); return; }

        if (!P.on(this, P.WATCH) && Watch.connected(this)) { P.log(this, "skip: smartwatch connected"); return; }
        gate(() -> GlanceActivity.show(this, it));
    }

    private String skipReason(StatusBarNotification sbn, RankingMap map) {
        if (!P.on(this, P.ENABLED)) return "disabled";
        Notification n = sbn.getNotification();
        if (sbn.getPackageName().equals(getPackageName())) return "own";
        if (sbn.isOngoing() || (n.flags & Notification.FLAG_FOREGROUND_SERVICE) != 0) return "ongoing";
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return "group summary";
        if (!sbn.isClearable()) return "not clearable";
        String cat = n.category;
        if (Notification.CATEGORY_TRANSPORT.equals(cat) || Notification.CATEGORY_SERVICE.equals(cat)
                || Notification.CATEGORY_PROGRESS.equals(cat) || Notification.CATEGORY_SYSTEM.equals(cat)) return "category " + cat;
        String tpl = n.extras.getString(Notification.EXTRA_TEMPLATE, "");
        if (tpl.contains("MediaStyle")) return "media";
        Ranking r = new Ranking();
        if (map != null && map.getRanking(sbn.getKey(), r)) {
            if (r.getImportance() < NotificationManager.IMPORTANCE_DEFAULT) return "silent (importance " + r.getImportance() + ")";
            if (!r.matchesInterruptionFilter()) return "do not disturb";
            if (r.isSuspended()) return "suspended";
        }
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean showing = GlanceOverlay.live != null || GlanceActivity.live != null;
        if (pm.isInteractive() && !showing) return "screen is on";
        return null;
    }

    private Item build(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        Bundle x = n.extras;
        float d = getResources().getDisplayMetrics().density;
        Item it = new Item();
        it.pkg = sbn.getPackageName();
        it.key = sbn.getKey();
        it.title = str(x.getCharSequence(Notification.EXTRA_TITLE));
        it.text = str(x.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (it.text.isEmpty()) it.text = str(x.getCharSequence(Notification.EXTRA_TEXT));
        try {
            it.label = String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(it.pkg, 0)));
        } catch (Exception e) { it.label = it.pkg; }

        Drawable photo = null;
        try {
            NotificationCompat.MessagingStyle ms = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n);
            if (ms != null && !ms.getMessages().isEmpty()) {
                NotificationCompat.MessagingStyle.Message m = ms.getMessages().get(ms.getMessages().size() - 1);
                if (m.getText() != null) it.text = m.getText().toString();
                Person p = m.getPerson();
                if (p != null) {
                    if (it.title.isEmpty() && p.getName() != null) it.title = p.getName().toString();
                    IconCompat ic = p.getIcon();
                    if (ic != null) photo = ic.loadDrawable(this);
                }
            }
        } catch (Throwable ignored) {}
        if (photo == null) {
            Icon li = n.getLargeIcon();
            if (li != null) {
                try {
                    Drawable dl = li.loadDrawable(this);
                    if (dl != null) {
                        float ar = dl.getIntrinsicWidth() / (float) Math.max(1, dl.getIntrinsicHeight());
                        if (ar > 0.8f && ar < 1.25f) photo = dl;
                    }
                } catch (Throwable ignored) {}
            }
        }
        if (photo != null) it.photo = Icons.circle(photo, Math.round(180 * d));
        it.icon = Icons.appIcon(this, it.pkg, Math.round(160 * d));
        it.accent = Icons.accent(n.color, it.icon);
        it.open = n.contentIntent;
        it.autoCancel = (n.flags & Notification.FLAG_AUTO_CANCEL) != 0;
        it.count = countFor(it.pkg);
        if (it.count < 1) it.count = 1;
        return it;
    }

    int countFor(String pkg) {
        int c = 0;
        try {
            StatusBarNotification[] all = getActiveNotifications();
            if (all != null) for (StatusBarNotification s : all) {
                if (!pkg.equals(s.getPackageName())) continue;
                if (s.isOngoing() || !s.isClearable()) continue;
                if ((s.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
                c++;
            }
        } catch (Exception ignored) {}
        return c;
    }

    private static String str(CharSequence s) { return s == null ? "" : s.toString().trim(); }

    /** Don't wake the screen in a pocket or face down on a table. */
    private void gate(Runnable go) {
        SensorManager sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        Sensor prox = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        Sensor acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        final float[] st = {-1, Float.NaN};  // proximity, gravity z
        final boolean[] done = {false};
        SensorEventListener l = new SensorEventListener() {
            @Override public void onSensorChanged(SensorEvent e) {
                if (e.sensor.getType() == Sensor.TYPE_PROXIMITY) st[0] = e.values[0] < Math.min(3f, e.sensor.getMaximumRange()) ? 1 : 0;
                else st[1] = e.values[2];
            }
            @Override public void onAccuracyChanged(Sensor s, int a) {}
        };
        if (prox != null) sm.registerListener(l, prox, SensorManager.SENSOR_DELAY_FASTEST);
        if (acc != null) sm.registerListener(l, acc, SensorManager.SENSOR_DELAY_GAME);
        h.postDelayed(() -> {
            if (done[0]) return;
            done[0] = true;
            sm.unregisterListener(l);
            if (st[0] == 1) { P.log(this, "skip: covered (pocket)"); return; }
            if (!Float.isNaN(st[1]) && st[1] < -7f) { P.log(this, "skip: face down"); return; }
            go.run();
        }, 260);
    }
}
