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

    static final int NOTE = 0, MESSAGE = 1, STACK = 2, STACK_MSG = 3, TWO_APPS = 4;

    private static final String[] CHAT_APPS = {"com.whatsapp", "org.telegram.messenger", "com.android.mms",
            "com.google.android.apps.messaging", "org.thoughtcrime.securesms", "com.facebook.orca",
            "com.instagram.android", "com.discord", "com.snapchat.android"};

    static void send(Context c, boolean contact) { send(c, contact ? MESSAGE : NOTE); }

    /**
     * Locks the phone, then plays a test: one notification, one message (photo + app badge), three
     * stacking from one app, three stacking messages, or two apps one after the other.
     */
    static void send(Context c, int kind) {
        Context app = c.getApplicationContext();
        float dp = app.getResources().getDisplayMetrics().density;
        PackageManager pm = app.getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.removeIf(r -> r.activityInfo.packageName.equals(app.getPackageName()));
        Random rnd = new Random();
        String any = apps.isEmpty() ? app.getPackageName() : apps.get(rnd.nextInt(apps.size())).activityInfo.packageName;
        String other = any;
        for (int i = 0; i < 8 && other.equals(any) && apps.size() > 1; i++) other = apps.get(rnd.nextInt(apps.size())).activityInfo.packageName;
        String chat = any;
        for (String p : CHAT_APPS) if (pm.getLaunchIntentForPackage(p) != null) { chat = p; break; }

        List<Item> seq = new java.util.ArrayList<>();
        String hello = "Hello from Ambient!", body = "This is a test notification from Ambient.";
        switch (kind) {
            case MESSAGE:
                seq.add(item(app, chat, "Jamie Bishop", "Are we still on for tonight?", "JB", 1, dp));
                break;
            case STACK:
                for (int n = 1; n <= 3; n++) seq.add(item(app, any, hello, body, null, n, dp));
                break;
            case STACK_MSG:
                seq.add(item(app, chat, "Jamie Bishop", "Are we still on for tonight?", "JB", 1, dp));
                seq.add(item(app, chat, "Jamie Bishop", "I can pick you up at 8.", "JB", 2, dp));
                seq.add(item(app, chat, "Alex Morgan", "Count me in too!", "AM", 3, dp));
                break;
            case TWO_APPS:
                seq.add(item(app, any, hello, body, null, 1, dp));
                seq.add(item(app, other, "Hello again!", "A notification from a second app.", null, 1, dp));
                break;
            default:
                seq.add(item(app, any, hello, body, null, 1, dp));
        }
        P.log(app, "test " + kind + " with " + seq.size() + " notification(s)");
        Handler h = new Handler(Looper.getMainLooper());
        Runnable play = () -> {
            for (int i = 0; i < seq.size(); i++) {
                final Item it = seq.get(i);
                h.postDelayed(() -> GlanceActivity.show(app, it), i * 1700L);
            }
        };
        if (SleepService.sleep()) h.postDelayed(play, 1300);
        else play.run();
    }

    private static Item item(Context app, String pkg, String title, String text, String initials, int count, float dp) {
        PackageManager pm = app.getPackageManager();
        Item it = new Item();
        it.test = true;
        it.pkg = pkg;
        it.key = "test";
        it.title = title;
        it.text = text;
        it.count = count;
        if (initials != null) it.photo = avatar(initials, Math.round(180 * dp));
        try { it.label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0))); } catch (Exception e) { it.label = "Ambient"; }
        it.icon = Icons.appIcon(app, pkg, Math.round(160 * dp));
        it.accent = Icons.accent(0, it.icon);
        return it;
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
