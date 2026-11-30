package ambient.aem;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import androidx.core.app.NotificationManagerCompat;

import java.util.List;
import java.util.Map;
import java.util.Random;

/** Settings, laid out like an iOS preference pane. */
public class MainActivity extends Activity {
    private static final int BG = Color.BLACK, CARD = 0xFF1C1C1E, SEP = 0xFF38383A, GREY = 0xFF8E8E93,
            BLUE = 0xFF0A84FF, GREEN = 0xFF34C759;

    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout stage;
    private View current;
    private String page = "main";
    private float dp;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        stage = new FrameLayout(this);
        stage.setBackgroundColor(BG);
        stage.setFitsSystemWindows(true);
        setContentView(stage);
    }

    @Override
    protected void onResume() {
        super.onResume();
        go(page, false);
    }

    @Override
    public void onBackPressed() {
        if (page.equals("main")) super.onBackPressed();
        else go(page.equals("log") ? "advanced" : "main", true);
    }

    // ------------------------------------------------------------ pages

    private void go(String name, boolean fade) {
        page = name;
        View next;
        switch (name) {
            case "advanced": next = advanced(); break;
            case "packs": next = packs(); break;
            case "log": next = logPage(); break;
            default: next = mainPage();
        }
        View old = current;
        current = next;
        stage.addView(next, new FrameLayout.LayoutParams(-1, -1));
        if (fade && old != null) {
            next.setAlpha(0);
            next.animate().alpha(1).setDuration(220).start();
            old.animate().alpha(0).setDuration(180).withEndAction(() -> stage.removeView(old)).start();
        } else if (old != null) {
            stage.removeView(old);
        }
    }

    private LinearLayout pageShell(String heading, String back, String backTo) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(px(16), px(8), px(16), px(40));
        sv.addView(col);
        if (back != null) {
            TextView bk = text("‹ " + back, 17, BLUE, false);
            bk.setPadding(0, px(10), 0, px(4));
            bk.setOnClickListener(v -> go(backTo, true));
            col.addView(bk);
        }
        TextView h1 = text(heading, 34, Color.WHITE, true);
        h1.setPadding(px(4), px(back == null ? 24 : 4), 0, px(12));
        col.addView(h1);
        sv.setTag(col);
        return col;
    }

    private View root(LinearLayout col) { return (View) col.getParent(); }

    private View mainPage() {
        LinearLayout col = pageShell("Ambient", null, null);

        // --- setup (permissions)
        boolean nl = NotificationManagerCompat.getEnabledListenerPackages(this).contains(getPackageName());
        boolean a11y = a11yOn();
        boolean overlay = Settings.canDrawOverlays(this);
        boolean battery = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        boolean bt = checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        if (!(nl && a11y && overlay && battery && bt)) {
            col.addView(header("Setup"));
            LinearLayout g = group(col);
            status(g, "Notification Access", nl, () -> open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            status(g, "Accessibility (wake & sleep)", a11y, () -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            status(g, "Display Over Other Apps", overlay, () -> open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
            status(g, "Battery: Unrestricted", battery, () -> open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))));
            status(g, "Nearby Devices (watch check)", bt, () -> requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 1));
            link(g, "App Info", () -> open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
            col.addView(footer("If a switch is greyed out, open App Info, tap ⋮ and choose Allow restricted settings. Also turn off the system's own \"wake screen for notifications\" option."));
        }

        // --- main settings
        col.addView(header(""));
        LinearLayout g = group(col);
        toggle(g, "Enabled", P.ENABLED);
        toggle(g, "Contact Photos", P.PHOTOS);
        toggle(g, "Blurred Background", P.BLUR);
        toggle(g, "Show Content", P.CONTENT);
        timeoutRow(g);
        toggle(g, "Dismiss on Raise", P.RAISE);
        toggle(g, "Return to Sleep", P.SLEEP);
        toggle(g, "Show with Smartwatch Connected", P.WATCH);
        String packPkg = P.iconPack(this);
        String packName = packPkg.isEmpty() ? "None" : Icons.listPacks(this).getOrDefault(packPkg, "None");
        nav(g, "Icon Pack", packName, () -> go("packs", true));

        col.addView(header(""));
        LinearLayout t = group(col);
        action(t, "Send Test Notification", this::test);

        col.addView(header(""));
        LinearLayout adv = group(col);
        nav(adv, "Advanced", "", () -> go("advanced", true));
        return root(col);
    }

    private View advanced() {
        LinearLayout col = pageShell("Advanced", "Ambient", "main");
        col.addView(header(""));
        LinearLayout g = group(col);
        toggle(g, "Hide Icon and Profile Picture", P.HIDE_ICON);
        toggle(g, "Debug Logging", P.DEBUG);
        col.addView(header("Log"));
        LinearLayout l = group(col);
        nav(l, "Show Log", "", () -> go("log", true));
        action(l, "Copy Log", () -> {
            ClipboardManager cm = getSystemService(ClipboardManager.class);
            cm.setPrimaryClip(ClipData.newPlainText("Ambient log", P.readLog(this)));
        });
        action(l, "Clear Log", () -> P.clearLog(this));
        return root(col);
    }

    private View logPage() {
        LinearLayout col = pageShell("Log", "Advanced", "advanced");
        String s = P.readLog(this);
        TextView t = text(s.isEmpty() ? "Empty. Turn on Debug Logging, then wait for a notification." : s, 11, 0xFFC7C7CC, false);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextIsSelectable(true);
        col.addView(t);
        return root(col);
    }

    private View packs() {
        LinearLayout col = pageShell("Icon Pack", "Ambient", "main");
        col.addView(header(""));
        LinearLayout g = group(col);
        String cur = P.iconPack(this);
        choice(g, "None", "", cur);
        Map<String, String> all = Icons.listPacks(this);
        for (Map.Entry<String, String> e : all.entrySet()) choice(g, e.getValue(), e.getKey(), cur);
        if (all.isEmpty()) col.addView(footer("No icon packs installed."));
        return root(col);
    }

    // ------------------------------------------------------------ test

    private void test() {
        Item it = new Item();
        it.test = true;
        PackageManager pm = getPackageManager();
        Intent li = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(li, 0);
        apps.removeIf(r -> r.activityInfo.packageName.equals(getPackageName()));
        String pkg = apps.isEmpty() ? getPackageName() : apps.get(new Random().nextInt(apps.size())).activityInfo.packageName;
        it.pkg = pkg;
        it.key = "test";
        it.title = "Hello from Ambient!";
        it.text = "This is a test notification from Ambient.";
        try { it.label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0))); } catch (Exception e) { it.label = "Ambient"; }
        it.icon = Icons.appIcon(this, pkg, Math.round(96 * dp));
        it.accent = Icons.accent(0, it.icon);
        P.log(this, "test with " + pkg);
        if (SleepService.sleep()) h.postDelayed(() -> GlanceActivity.show(getApplicationContext(), it), 1300);
        else GlanceActivity.show(this, it);
    }

    // ------------------------------------------------------------ helpers

    private boolean a11yOn() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        String me = new ComponentName(this, SleepService.class).flattenToString();
        String shortMe = new ComponentName(this, SleepService.class).flattenToShortString();
        for (String part : s.split(":")) if (part.equalsIgnoreCase(me) || part.equalsIgnoreCase(shortMe)) return true;
        return false;
    }

    private void open(Intent i) {
        try { startActivity(i); } catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
            catch (Exception ignored) {}
        }
    }

    private int px(float v) { return Math.round(v * dp); }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    private TextView header(String s) {
        TextView t = text(s.toUpperCase(), 13, GREY, false);
        t.setPadding(px(16), px(s.isEmpty() ? 12 : 22), px(16), px(7));
        return t;
    }

    private TextView footer(String s) {
        TextView t = text(s, 13, GREY, false);
        t.setPadding(px(16), px(7), px(16), px(4));
        return t;
    }

    private LinearLayout group(LinearLayout col) {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(px(12));
        g.setBackground(bg);
        g.setClipToOutline(true);
        col.addView(g);
        return g;
    }

    private LinearLayout row(LinearLayout g, String label) {
        if (g.getChildCount() > 0) {
            View sep = new View(this);
            sep.setBackgroundColor(SEP);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, Math.max(1, px(0.5f)));
            l.leftMargin = px(16);
            g.addView(sep, l);
        }
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(px(50));
        r.setPadding(px(16), px(4), px(12), px(4));
        TextView t = text(label, 17, Color.WHITE, false);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        g.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return r;
    }

    private void toggle(LinearLayout g, String label, String key) {
        LinearLayout r = row(g, label);
        Switch s = new Switch(this);
        s.setChecked(P.on(this, key));
        int[][] st = {{android.R.attr.state_checked}, {}};
        s.setTrackTintList(new ColorStateList(st, new int[]{GREEN, 0xFF39393D}));
        s.setThumbTintList(new ColorStateList(st, new int[]{Color.WHITE, Color.WHITE}));
        s.setOnCheckedChangeListener((v, on) -> P.set(this, key, on));
        r.addView(s);
        r.setOnClickListener(v -> s.toggle());
    }

    private void timeoutRow(LinearLayout g) {
        LinearLayout r = row(g, "Timeout");
        TextView val = text(P.timeout(this) + " s", 17, GREY, false);
        r.addView(val);
        SeekBar sb = new SeekBar(this);
        sb.setMax(P.TIMEOUT_MAX - P.TIMEOUT_MIN);
        sb.setProgress(P.timeout(this) - P.TIMEOUT_MIN);
        sb.setProgressTintList(ColorStateList.valueOf(BLUE));
        sb.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        sb.setPadding(px(16), px(2), px(16), px(14));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                P.timeout(MainActivity.this, v + P.TIMEOUT_MIN);
                val.setText((v + P.TIMEOUT_MIN) + " s");
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        g.addView(sb, new LinearLayout.LayoutParams(-1, -2));
    }

    private void nav(LinearLayout g, String label, String value, Runnable go) {
        LinearLayout r = row(g, label);
        r.addView(text(value + "  ›", 17, GREY, false));
        r.setOnClickListener(v -> go.run());
    }

    private void link(LinearLayout g, String label, Runnable go) { nav(g, label, "", go); }

    private void action(LinearLayout g, String label, Runnable go) {
        LinearLayout r = row(g, label);
        ((TextView) r.getChildAt(0)).setTextColor(BLUE);
        r.setOnClickListener(v -> {
            r.animate().alpha(0.4f).setDuration(80).withEndAction(() -> r.animate().alpha(1).setDuration(220).start()).start();
            go.run();
        });
    }

    private void status(LinearLayout g, String label, boolean ok, Runnable fix) {
        LinearLayout r = row(g, label);
        r.addView(text(ok ? "✓" : "Set Up  ›", 17, ok ? GREEN : BLUE, false));
        if (!ok) r.setOnClickListener(v -> fix.run());
    }

    private void choice(LinearLayout g, String label, String pkg, String cur) {
        LinearLayout r = row(g, label);
        TextView ck = text("✓", 17, BLUE, false);
        ck.setVisibility(pkg.equals(cur) ? View.VISIBLE : View.INVISIBLE);
        r.addView(ck);
        r.setOnClickListener(v -> { P.iconPack(this, pkg); go("packs", false); });
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        go(page, false);
    }
}
