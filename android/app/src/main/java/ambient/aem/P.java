package ambient.aem;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Settings and the debug log. */
final class P {
    static final String ENABLED = "enabled";
    static final String PHOTOS = "photos";
    static final String BLUR = "blur";
    static final String CONTENT = "content";
    static final String TIMEOUT = "timeout";
    static final String RAISE = "raise";
    static final String SLEEP = "sleep";
    static final String WATCH = "watch";
    static final String ICON_PACK = "iconPack";
    static final String HIDE_ICON = "hideIcon";
    static final String DEBUG = "debug";
    static final String CLASSIC = "classic";
    static final String GUIDE_DONE = "guideDone";
    static final String UNLOCK = "unlockOnTap";
    static final String TAP_OPEN = "tapOpen";
    /** Set when this phone would not wake the screen for the layer (twice in a row): Classic Mode's window is used. */
    static final String NO_WAKE = "overlayNoWake";
    static final String WAKE_FAILS = "overlayWakeFails";
    static final String SLIDER_HAPTIC = "sliderHaptic";
    static final String CONTENT_ALL = "contentAll";
    static final String CONTENT_OFF = "contentOff";
    static final String ICON_SIZE = "iconSize";
    static final String TEXT_SIZE = "textSize";

    static final int TIMEOUT_MIN = 2000, TIMEOUT_MAX = 10000, TIMEOUT_STEP = 500;   // ms
    static final int ICON_MIN = 70, ICON_MAX = 160, TEXT_MIN = 70, TEXT_MAX = 140;

    private P() {}

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static boolean def(String key) {
        switch (key) {
            case ENABLED: case PHOTOS: case CONTENT: case CONTENT_ALL: case RAISE: case SLEEP: case UNLOCK: case TAP_OPEN: case SLIDER_HAPTIC: return true;
            default: return false;
        }
    }

    static boolean on(Context c, String key) { return sp(c).getBoolean(key, def(key)); }
    /** Reset App Settings: every setting back to its default (the setup guide shows again). */
    static void resetAll(Context c) { sp(c).edit().clear().apply(); }

    static void set(Context c, String key, boolean v) { sp(c).edit().putBoolean(key, v).apply(); }
    /** Timeout in ms (half-second steps; older versions stored whole seconds under "timeout"). */
    static int timeout(Context c) { return sp(c).getInt("timeoutMs", sp(c).getInt(TIMEOUT, 5) * 1000); }
    static void timeout(Context c, int ms) { sp(c).edit().putInt("timeoutMs", ms).apply(); }
    /** 100% today is 130% (icon) and 120% (text) of the first sizes. */
    static final float ICON_BASE = 1.3f, TEXT_BASE = 1.2f;

    /** Values saved before the new 100% are converted once, so nothing changes size on update. */
    private static void migrateSizes(Context c) {
        SharedPreferences s = sp(c);
        if (s.getBoolean("sizesV2", false)) return;
        SharedPreferences.Editor e = s.edit().putBoolean("sizesV2", true);
        if (s.contains(ICON_SIZE)) e.putInt(ICON_SIZE, Math.max(ICON_MIN, Math.round(s.getInt(ICON_SIZE, 100) / ICON_BASE / 5f) * 5));
        if (s.contains(TEXT_SIZE)) e.putInt(TEXT_SIZE, Math.max(TEXT_MIN, Math.round(s.getInt(TEXT_SIZE, 100) / TEXT_BASE / 5f) * 5));
        e.commit();
    }

    static int iconSize(Context c) { migrateSizes(c); return sp(c).getInt(ICON_SIZE, 100); }
    static void iconSize(Context c, int pct) { sp(c).edit().putInt(ICON_SIZE, pct).apply(); }
    static int textSize(Context c) { migrateSizes(c); return sp(c).getInt(TEXT_SIZE, 100); }
    static void textSize(Context c, int pct) { sp(c).edit().putInt(TEXT_SIZE, pct).apply(); }

    static java.util.Set<String> contentOff(Context c) {
        return new java.util.HashSet<>(sp(c).getStringSet(CONTENT_OFF, new java.util.HashSet<>()));
    }
    static void contentFor(Context c, String pkg, boolean show) {
        java.util.Set<String> s = contentOff(c);
        if (show) s.remove(pkg); else s.add(pkg);
        sp(c).edit().putStringSet(CONTENT_OFF, s).apply();
    }
    /** Show the message text for this app? */
    static boolean showContent(Context c, String pkg) {
        if (!on(c, CONTENT)) return false;
        return on(c, CONTENT_ALL) || !contentOff(c).contains(pkg);
    }

    static final String ICON_SHAPE = "iconShape";
    /** squircle, circle, rounded, original */
    static String iconShape(Context c) { return sp(c).getString(ICON_SHAPE, "squircle"); }
    static void iconShape(Context c, String s) { sp(c).edit().putString(ICON_SHAPE, s).apply(); }

    // ---- Fine Tuning (visual numbers, all adjustable in Advanced > Fine Tuning)
    static final String T_BLUR = "tBlur", T_DARK = "tDark", T_VIG_EDGE = "tVigEdge", T_VIG_WIDTH = "tVigWidth",
            T_VIG_CURVE = "tVigCurve", T_N_BLUR = "tNBlur", T_N_DIM = "tNDim", T_GAP = "tGap", T_IN = "tIn", T_OUT = "tOut", T_TOUCH = "tTouch";
    static final String[] TUNE_KEYS = {T_BLUR, T_DARK, T_VIG_EDGE, T_VIG_WIDTH, T_VIG_CURVE, T_N_BLUR, T_N_DIM, T_GAP, T_IN, T_OUT, T_TOUCH};

    static int tuneDefault(String key) {
        switch (key) {
            case T_BLUR: return 25;        // dp
            case T_DARK: return 60;        // % black over the blur
            case T_VIG_EDGE: return 70;    // % darkness right at the screen edge
            case T_VIG_WIDTH: return 300;  // tenths of a % of screen width (30%)
            case T_VIG_CURVE: return 15;   // falloff exponent x10 (lower stays dark longer near the edge)
            case T_N_BLUR: return 5;       // dp, behind Noctis
            case T_N_DIM: return 25;       // %, behind Noctis
            case T_GAP: return 20;         // dp between icon and text
            case T_IN: return 560;         // ms, appear
            case T_OUT: return 360;        // ms, dismiss on timeout
            case T_TOUCH: return 240;      // ms, dismiss on tap / raise / fingerprint / face
            default: return 0;
        }
    }

    static int tune(Context c, String key) { return sp(c).getInt(key, tuneDefault(key)); }
    static void tune(Context c, String key, int v) { sp(c).edit().putInt(key, v).apply(); }
    static void resetTuning(Context c) {
        SharedPreferences.Editor e = sp(c).edit();
        for (String k : TUNE_KEYS) e.remove(k);
        e.apply();
    }

    static String iconPack(Context c) { return sp(c).getString(ICON_PACK, ""); }
    static void iconPack(Context c, String pkg) { sp(c).edit().putString(ICON_PACK, pkg).apply(); }

    // ---- debug log ----
    private static final Object LOCK = new Object();
    private static final SimpleDateFormat FMT = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);

    static File logFile(Context c) { return new File(c.getFilesDir(), "debug.log"); }

    static void log(Context c, String msg) {
        if (c == null || !on(c, DEBUG)) return;
        synchronized (LOCK) {
            try {
                File f = logFile(c);
                if (f.length() > 48 * 1024) trim(f);
                try (FileOutputStream o = new FileOutputStream(f, true)) {
                    o.write((FMT.format(new Date()) + "  " + msg + "\n").getBytes(StandardCharsets.UTF_8));
                }
            } catch (Exception ignored) {}
        }
    }

    private static void trim(File f) throws Exception {
        byte[] keep;
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            long n = r.length(), from = n - 24 * 1024;
            keep = new byte[(int) (n - from)];
            r.seek(from);
            r.readFully(keep);
        }
        try (FileOutputStream o = new FileOutputStream(f, false)) { o.write(keep); }
    }

    static String readLog(Context c) {
        synchronized (LOCK) {
            try {
                File f = logFile(c);
                if (!f.exists()) return "";
                byte[] b = new byte[(int) f.length()];
                try (RandomAccessFile r = new RandomAccessFile(f, "r")) { r.readFully(b); }
                return new String(b, StandardCharsets.UTF_8);
            } catch (Exception e) { return ""; }
        }
    }

    static void clearLog(Context c) {
        synchronized (LOCK) { logFile(c).delete(); }
    }
}
