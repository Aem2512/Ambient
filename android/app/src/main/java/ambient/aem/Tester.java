package ambient.aem;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.Random;

/** Send Test Notification: turns the screen off, then shows a test with a random app's icon. */
final class Tester {
    private Tester() {}

    static void send(Context c) { send(c, false); }

    private static final String[] CHAT_APPS = {"com.whatsapp", "org.telegram.messenger", "com.android.mms",
            "com.google.android.apps.messaging", "org.thoughtcrime.securesms", "com.facebook.orca",
            "com.instagram.android", "com.discord", "com.snapchat.android"};

    /** contact: a message from a person, with a contact photo and the chat app's icon as a badge. */
    /** Returns true when the phone refused to lock itself: the user should press the power button. */
    static boolean send(Context c, boolean contact) {
        Context app = c.getApplicationContext();
        float dp = app.getResources().getDisplayMetrics().density;
        Item it = new Item();
        it.test = true;
        PackageManager pm = app.getPackageManager();
        Intent li = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(li, 0);
        apps.removeIf(r -> r.activityInfo.packageName.equals(app.getPackageName()));
        String pkg = apps.isEmpty() ? app.getPackageName() : apps.get(new Random().nextInt(apps.size())).activityInfo.packageName;
        if (contact) {
            for (String chat : CHAT_APPS) {
                if (pm.getLaunchIntentForPackage(chat) != null) { pkg = chat; break; }
            }
        }
        it.pkg = pkg;
        it.key = "test";
        if (contact) {
            it.title = "Jamie Bishop";
            it.text = "Are we still on for tonight?";
            it.photo = avatar("JB", Math.round(180 * dp));
        } else {
            it.title = "Hello from Ambient!";
            it.text = "This is a test notification from Ambient.";
        }
        try { it.label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0))); } catch (Exception e) { it.label = "Ambient"; }
        it.icon = Icons.appIcon(app, pkg, Math.round(160 * dp));
        it.accent = Icons.accent(0, it.icon);
        P.log(app, (contact ? "contact test with " : "test with ") + pkg);
        // The test appears once the screen is off, like a real notification: Ambient locks the phone
        // itself when it may, otherwise it waits (20 s) for the power button.
        Handler h = new Handler(Looper.getMainLooper());
        final android.content.BroadcastReceiver[] rx = new android.content.BroadcastReceiver[1];
        rx[0] = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context x, Intent i) {
                try { app.unregisterReceiver(this); } catch (Throwable ignored) {}
                rx[0] = null;
                h.postDelayed(() -> GlanceActivity.show(app, it), 1200);
            }
        };
        android.content.IntentFilter f = new android.content.IntentFilter(Intent.ACTION_SCREEN_OFF);
        if (android.os.Build.VERSION.SDK_INT >= 33) app.registerReceiver(rx[0], f, Context.RECEIVER_NOT_EXPORTED);
        else app.registerReceiver(rx[0], f);
        h.postDelayed(() -> {
            if (rx[0] != null) { try { app.unregisterReceiver(rx[0]); } catch (Throwable ignored) {} rx[0] = null; }
        }, 20000);
        boolean locked = SleepService.sleep();
        P.log(app, "test: " + (locked ? "screen locked by Ambient" : "lock refused, waiting for the power button"));
        return !locked;
    }

    /** A stand-in contact photo: soft gradient circle with initials. */
    private static android.graphics.Bitmap avatar(String initials, int size) {
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setShader(new android.graphics.LinearGradient(0, 0, size, size, 0xFFFF9A6B, 0xFFB44BE1, android.graphics.Shader.TileMode.CLAMP));
        cv.drawCircle(size / 2f, size / 2f, size / 2f, p);
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(size * 0.38f);
        p.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        p.setTextAlign(android.graphics.Paint.Align.CENTER);
        android.graphics.Paint.FontMetrics fm = p.getFontMetrics();
        cv.drawText(initials, size / 2f, size / 2f - (fm.ascent + fm.descent) / 2f, p);
        return b;
    }
}
