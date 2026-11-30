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

    static void send(Context c) {
        Context app = c.getApplicationContext();
        float dp = app.getResources().getDisplayMetrics().density;
        Item it = new Item();
        it.test = true;
        PackageManager pm = app.getPackageManager();
        Intent li = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(li, 0);
        apps.removeIf(r -> r.activityInfo.packageName.equals(app.getPackageName()));
        String pkg = apps.isEmpty() ? app.getPackageName() : apps.get(new Random().nextInt(apps.size())).activityInfo.packageName;
        it.pkg = pkg;
        it.key = "test";
        it.title = "Hello from Ambient!";
        it.text = "This is a test notification from Ambient.";
        try { it.label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0))); } catch (Exception e) { it.label = "Ambient"; }
        it.icon = Icons.appIcon(app, pkg, Math.round(96 * dp));
        it.accent = Icons.accent(0, it.icon);
        P.log(app, "test with " + pkg);
        if (SleepService.sleep()) new Handler(Looper.getMainLooper()).postDelayed(() -> GlanceActivity.show(app, it), 1300);
        else GlanceActivity.show(c, it);
    }
}
