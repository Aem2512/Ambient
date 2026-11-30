package ambient.aem;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import java.util.Locale;

/** The ambient screen as a layer over the lock screen (face / fingerprint unlock keep running under it). */
final class GlanceOverlay extends android.content.ContextWrapper implements SensorEventListener {
    static volatile GlanceOverlay live;

    /** Show (or update) the ambient layer over the lock screen. ctx is the accessibility service. */
    static void show(Context ctx, Item it) {
        GlanceOverlay g = live;
        if (g != null && !g.finished) { g.post(it); return; }
        try {
            GlanceOverlay o = new GlanceOverlay(ctx);
            live = o;
            o.create(it);
        } catch (Throwable t) {
            live = null;
            P.log(ctx, "overlay failed: " + t);
        }
    }

    private GlanceOverlay(Context base) { super(base); }

    private WindowManager wmgr;
    private WindowManager.LayoutParams lp;
    private FrameLayout root;
    private boolean finished, added;
    private android.os.PowerManager.WakeLock wake;
    private android.content.BroadcastReceiver screenRx;

    // timings (ms)
    private static final int SWAP_MS = 220;
    private int inMs = 560, outMs = 380;   // from Fine Tuning

    private final Handler h = new Handler(Looper.getMainLooper());
    private final PathInterpolator ease = new PathInterpolator(0.16f, 1f, 0.3f, 1f);
    private float dp, k, kt;   // icon scale, text scale
    private boolean blurMode, blurOk, noctis;
    private int maxBlur;

    private View shade, glow, vignette;
    private LinearLayout content;
    private FrameLayout imgFrame;
    private ImageView main, small;
    private TextView badge, title, text, label;
    private ColorDrawable scrim;

    private Item item;
    private float p;            // 0 = hidden, 1 = fully shown
    private float reveal;       // 0 = covered, 1 = lock screen visible (dismiss)
    private ValueAnimator anim, revealAnim, dimAnim;
    private float shadeFrom;   // black cover at the start of a reveal (after a sleep fade was interrupted)
    private int lastBlur = -1;
    private float bgIn;
    private boolean leaving, waved, touched;   // touched: the user tapped, raised or unlocked

    private SensorManager sm;
    private float[] base;
    private long shownAt;

    private void create(Item it) {
        dp = getResources().getDisplayMetrics().density;
        k = P.iconSize(this) / 100f * P.ICON_BASE;   // 100% = the owner's 130% of the old base
        kt = P.textSize(this) / 100f * P.TEXT_BASE;  // 100% = the owner's 120% of the old base
        wmgr = getSystemService(WindowManager.class);
        lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                android.graphics.PixelFormat.TRANSLUCENT);
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        lp.setFitInsetsTypes(0);
        lp.windowAnimations = 0;

        blurMode = P.on(this, P.BLUR);
        // battery saver on: plain black (no blur, no vignette, no Noctis effects), like a system feature
        if (blurMode && getSystemService(android.os.PowerManager.class).isPowerSaveMode()) {
            blurMode = false;
            P.log(this, "battery saver: black background");
        }
        WindowManager wm = getSystemService(WindowManager.class);
        blurOk = blurMode && wm != null && wm.isCrossWindowBlurEnabled();
        inMs = Math.max(1, P.tune(this, P.T_IN));
        outMs = Math.max(1, P.tune(this, P.T_OUT));
        maxBlur = Math.round(P.tune(this, P.T_BLUR) * dp);   // default 30 dp, tuned on the phone against ShortLook
        // Noctis is fine white dots on black: a full blur and dim would wipe it (and its wave) out,
        // so behind Noctis the touch is light and the dots stay visible.
        noctis = blurMode && isNoctis();
        if (noctis) maxBlur = Math.round(P.tune(this, P.T_N_BLUR) * dp);
        // Blur mode: the wallpaper is drawn behind this window (the locked screen behind an
        // occluding window can be black), blurred by the system when cross-window blur is on.
        // The real lock screen (clock, wallpaper, Noctis) sits right behind this layer: blur it.
        // Set once at full strength: changing it means a window re-layout, which stutters. A black
        // cover over it fades instead, and on the way out the system fades the whole layer.
        if (blurOk) { lp.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND; lp.setBlurBehindRadius(maxBlur); }
        // ShortLook's dark blur, measured over a pure white wallpaper: white comes out as grey 31/255,
        // i.e. 88% black over the blur (alpha 224).
        int darkA = Math.round(P.tune(this, noctis ? P.T_N_DIM : P.T_DARK) * 2.55f);
        scrim = new ColorDrawable(!blurMode || (!blurOk && !noctis) ? 0 : (Math.min(255, darkA) << 24));   // 82%, a touch lighter than measured: Android's blur reads darker

        buildViews();
        root.setBackground(scrim);
        bind(it);
        apply(0);
        animateTo(1, inMs);
        armTimeout();

        sm = getSystemService(SensorManager.class);
        wmgr.addView(root, lp);
        added = true;
        startWatching();
        // the layer is in place first, then the screen lights up on it
        h.postDelayed(this::wakeScreen, 20);
        if (blurMode) {
            // once laid out, ask a live wallpaper (Noctis) for one wave from the icon
            content.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    content.getViewTreeObserver().removeOnPreDrawListener(this);
                    content.post(GlanceOverlay.this::sendWave);
                    return true;
                }
            });
        }
        P.log(this, "shown " + it.pkg + (blurMode ? (noctis ? " (Noctis, light blur)" : blurOk ? " (system blur)" : " (system blur off, wallpaper-colour glow)") : " (black)")
                + (blurMode ? " blur " + Math.round(maxBlur / dp) + "dp, dark " + P.tune(this, noctis ? P.T_N_DIM : P.T_DARK) + "%" : ""));
    }

    private void startWatching() {
        shownAt = System.currentTimeMillis();
        base = null;
        if (sm != null && P.on(this, P.RAISE)) {
            Sensor g = sm.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if (g == null) g = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (g != null) sm.registerListener(this, g, SensorManager.SENSOR_DELAY_UI);
        }
        screenRx = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                    // the display is still fading out: stay black a moment, then go
                    coverBlack();
                    h.removeCallbacksAndMessages(null);
                    h.postDelayed(GlanceOverlay.this::finishNow, 500);
                } else if (Intent.ACTION_USER_PRESENT.equals(i.getAction())) {
                    P.log(c, "unlocked (face / fingerprint), dismiss");
                    touched = true;
                    dismiss(false);
                }
            }
        };
        android.content.IntentFilter f = new android.content.IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_USER_PRESENT);
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(screenRx, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(screenRx, f);
    }

    @SuppressWarnings("deprecation")
    private void wakeScreen() {
        if (finished) return;
        try {
            android.os.PowerManager pm = getSystemService(android.os.PowerManager.class);
            if (pm.isInteractive()) return;
            wake = pm.newWakeLock(android.os.PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                    | android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP | android.os.PowerManager.ON_AFTER_RELEASE, "ambient:wake");
            wake.acquire(4000);
            h.postDelayed(this::checkWake, 1000);
        } catch (Throwable t) {
            P.log(this, "wake failed: " + t);
            checkWake();
        }
    }

    /**
     * Some phones (Samsung One UI) ignore the wake request: the screen stays in AOD with this layer
     * hidden on top, its animations paused. Then the layer goes at once (AOD shows again) and the
     * notification is shown with Classic Mode's window, which turns the screen on itself.
     */
    private void checkWake() {
        if (finished) return;
        android.os.PowerManager pm = getSystemService(android.os.PowerManager.class);
        android.content.SharedPreferences sp = P.sp(this);
        if (pm.isInteractive()) { sp.edit().putInt(P.WAKE_FAILS, 0).apply(); return; }
        int fails = sp.getInt(P.WAKE_FAILS, 0) + 1;
        sp.edit().putInt(P.WAKE_FAILS, fails).putBoolean(P.NO_WAKE, fails >= 2).apply();
        P.log(this, "screen did not wake for the layer (" + fails + "x), using the classic window"
                + (fails >= 2 ? " from now on" : ""));
        Item it = item;
        finishNow();
        if (it != null) GlanceActivity.launch(this, it);
    }

    // ---------------------------------------------------------------- views

    private void buildViews() {
        FrameLayout root = new FrameLayout(this);
        if (blurMode && !blurOk && !noctis) {
            // No system blur available: a soft field of the wallpaper's own colours instead.
            glow = new View(this);
            glow.setBackground(wallpaperGlow());
            root.addView(glow, new FrameLayout.LayoutParams(-1, -1));
        }
        if (blurMode) {
            // a short dark edge that melts the blurred wallpaper into the phone's black bezel
            float edge = P.tune(this, P.T_VIG_EDGE) / 100f;
            vignette = new Vignette(this, 1f - edge, Math.max(0f, 1f - edge - 0.1f),
                    P.tune(this, P.T_VIG_WIDTH) / 1000f, P.tune(this, P.T_VIG_CURVE) / 10f);
            root.addView(vignette, new FrameLayout.LayoutParams(-1, -1));
        }
        shade = new View(this);
        shade.setBackgroundColor(Color.BLACK);
        root.addView(shade, new FrameLayout.LayoutParams(-1, -1));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        root.addView(content, clp);

        int frame = sx(200);
        imgFrame = new FrameLayout(this);
        imgFrame.setClipChildren(false);
        main = new ImageView(this);
        imgFrame.addView(main, new FrameLayout.LayoutParams(sx(112), sx(112), Gravity.CENTER));
        small = new ImageView(this);
        imgFrame.addView(small, new FrameLayout.LayoutParams(sx(44), sx(44), Gravity.CENTER));
        badge = new TextView(this);
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14 * k);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        badge.setGravity(Gravity.CENTER);
        badge.setMinWidth(sx(28));
        badge.setPadding(sx(7), 0, sx(7), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFF3B30);
        bg.setCornerRadius(sx(14));
        badge.setBackground(bg);
        imgFrame.addView(badge, new FrameLayout.LayoutParams(-2, sx(28), Gravity.CENTER));
        content.addView(imgFrame, new LinearLayout.LayoutParams(frame, frame));

        title = tv(16, Color.WHITE, "sans-serif-medium");
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        content.addView(title, lp(0));
        text = tv(14, 0xFFA1A1A6, "sans-serif");
        text.setMaxLines(2);
        text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        content.addView(text, lp(-4));
        label = tv(11, Color.WHITE, "sans-serif-medium");
        label.setLetterSpacing(0.08f);
        label.setAllCaps(true);
        label.setMaxLines(1);
        content.addView(label, lp(-6));

        root.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                if (onIcon(e.getRawX(), e.getRawY())) openTapped();
                else userDismiss(e.getRawX(), e.getRawY());
            }
            return true;
        });
        this.root = root;
    }

    /** Dark gradient from the lock screen wallpaper's colours (no permission needed). */
    private android.graphics.drawable.Drawable wallpaperGlow() {
        int a = 0xFF1F1F1F, b = 0xFF1C1C1C, c = 0xFF191919;
        try {
            android.app.WallpaperManager wpm = android.app.WallpaperManager.getInstance(this);
            android.app.WallpaperColors wc = wpm.getWallpaperColors(android.app.WallpaperManager.FLAG_LOCK);
            if (wc == null) wc = wpm.getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM);
            if (wc != null) {
                // same 12% brightness as the measured ShortLook blur
                float lv = (100 - P.tune(this, P.T_DARK)) / 100f * 0.83f;   // matches the blur darkness
                a = dim(wc.getPrimaryColor().toArgb(), lv);
                b = dim(wc.getSecondaryColor() != null ? wc.getSecondaryColor().toArgb() : wc.getPrimaryColor().toArgb(), lv * 0.9f);
                c = dim(wc.getTertiaryColor() != null ? wc.getTertiaryColor().toArgb() : wc.getPrimaryColor().toArgb(), lv * 0.8f);
            }
        } catch (Throwable t) { P.log(this, "wallpaper colours failed: " + t); }
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b, c});
        return g;
    }

    private static int dim(int col, float v) {
        return Color.rgb(Math.round(Color.red(col) * v), Math.round(Color.green(col) * v), Math.round(Color.blue(col) * v));
    }

    private TextView tv(float sp, int color, String face) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * kt);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(face, Typeface.NORMAL));
        t.setGravity(Gravity.CENTER);
        t.setPadding(px(44), px(6), px(44), px(6));
        return t;
    }

    private LinearLayout.LayoutParams lp(int topDp) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.topMargin = px(topDp);
        return l;
    }

    private int px(float v) { return Math.round(v * dp); }
    private int sx(float v) { return Math.round(v * dp * k); }

    // ---------------------------------------------------------------- content

    private void bind(Item it) {
        item = it;
        boolean stacked = it.count > 1;
        boolean showPhoto = !it.sysHidden && it.photo != null && P.on(this, P.PHOTOS);
        imgFrame.setVisibility(P.on(this, P.HIDE_ICON) ? View.GONE : View.VISIBLE);

        FrameLayout.LayoutParams ml = (FrameLayout.LayoutParams) main.getLayoutParams();
        FrameLayout.LayoutParams sl = (FrameLayout.LayoutParams) small.getLayoutParams();
        FrameLayout.LayoutParams bl = (FrameLayout.LayoutParams) badge.getLayoutParams();
        int mainSize = showPhoto ? sx(136) : sx(112);
        ml.width = ml.height = mainSize;
        // the frame hugs the icon: a small, even gap to the text below (room for the badges)
        LinearLayout.LayoutParams fl = (LinearLayout.LayoutParams) imgFrame.getLayoutParams();
        int gap = P.tune(this, P.T_GAP);
        fl.height = mainSize + sx(showPhoto ? gap + 4 : gap);
        imgFrame.setLayoutParams(fl);
        // the icon's centre sits at one fixed spot (44% down the screen) in every state; the text
        // hangs below it, so a longer or shorter message never moves the icon
        FrameLayout.LayoutParams cl = (FrameLayout.LayoutParams) content.getLayoutParams();
        if (imgFrame.getVisibility() == View.VISIBLE) {
            int screenH = getSystemService(WindowManager.class).getCurrentWindowMetrics().getBounds().height();
            cl.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            cl.topMargin = Math.round(screenH * 0.44f - fl.height / 2f);
        } else {
            cl.gravity = Gravity.CENTER;
            cl.topMargin = 0;
        }
        content.setLayoutParams(cl);
        main.setLayoutParams(ml);
        main.setImageBitmap(showPhoto ? it.photo : it.icon);
        main.setElevation(0);

        float half = mainSize / 2f;
        if (showPhoto) {
            small.setVisibility(View.VISIBLE);
            small.setImageBitmap(it.icon);
            sl.gravity = Gravity.CENTER;
            small.setLayoutParams(sl);
            small.setTranslationX(half * 0.72f);
            small.setTranslationY(half * 0.72f);
        } else {
            small.setVisibility(View.GONE);
        }
        badge.setVisibility(stacked ? View.VISIBLE : View.GONE);
        badge.setText(it.count > 99 ? "99+" : String.valueOf(it.count));
        badge.setLayoutParams(bl);
        // on the icon's top-right corner (centre just inside it); on a round photo, on its edge
        float corner = showPhoto ? half * 0.80f : half - sx(6);
        badge.setTranslationX(corner);
        badge.setTranslationY(-corner);

        // stacked messages keep the sender (photo, name, latest message); other apps read "N Notifications"
        boolean sum = stacked && !showPhoto;
        String t = sum ? it.count + " Notifications" : it.sysHidden ? "Notification" : it.title;
        title.setText(t);
        title.setVisibility(t.isEmpty() ? View.GONE : View.VISIBLE);
        String body = sum || it.sysHidden || !P.showContent(this, it.pkg) ? "" : it.text;
        text.setText(body);
        text.setVisibility(body.isEmpty() ? View.GONE : View.VISIBLE);
        label.setText(it.label.toUpperCase(Locale.getDefault()));
        label.setTextColor(it.accent);
    }

    /** Called when a new notification arrives while the screen is up. */
    void post(Item it) {
        h.post(() -> {
            if (finished) { show(getBaseContext(), it); return; }
            boolean wasLeaving = leaving;
            leaving = false;
            if (revealAnim != null) revealAnim.cancel();
            float dimmed = shade.getAlpha();
            boolean wasDimming = blurMode && wasLeaving && dimmed > 0.01f;
            reveal = 0;
            shadeFrom = 0;
            applyReveal();
            if (wasDimming) { shade.setAlpha(dimmed); fadeShade(0f, 320, null); }
            armTimeout();
            if (item != null && item.pkg.equals(it.pkg) && !wasLeaving && p > 0.5f) {
                // every new alert from the same app counts (WhatsApp updates one notification per chat)
                it.count = Math.max(it.count, item.count + 1);
                stack(it);
                P.log(this, "stack " + it.pkg + " -> " + it.count);
            } else if (p < 0.05f) {
                bind(it);
                animateTo(1, inMs);
            } else {
                // another app: dissolve the old one, focus the new one in
                animateTo(0, SWAP_MS, () -> { bind(it); animateTo(1, inMs); });
                P.log(this, "replace with " + it.pkg);
            }
        });
    }

    /**
     * A new notification from the app already showing: nothing is rebuilt. The icon (or photo) dips
     * and springs back, the badge pops with the new number, and the picture and text crossfade.
     */
    private void stack(Item it) {
        android.graphics.drawable.Drawable before = main.getDrawable();
        CharSequence oldTitle = title.getText(), oldText = text.getText();
        bind(it);
        android.graphics.drawable.Drawable after = main.getDrawable();
        if (before != null && after != null && before != after) {
            android.graphics.drawable.TransitionDrawable td =
                    new android.graphics.drawable.TransitionDrawable(new android.graphics.drawable.Drawable[]{before, after});
            td.setCrossFadeEnabled(true);
            main.setImageDrawable(td);
            td.startTransition(220);
        }
        if (!title.getText().toString().contentEquals(oldTitle)) { title.setAlpha(0.15f); title.animate().alpha(1f).setDuration(260).start(); }
        if (!text.getText().toString().contentEquals(oldText)) { text.setAlpha(0.15f); text.animate().alpha(1f).setDuration(300).start(); }
        imgFrame.setScaleX(0.9f);
        imgFrame.setScaleY(0.9f);
        spring(imgFrame, DynamicAnimation.SCALE_X, 1f, 600f, 0.45f);
        spring(imgFrame, DynamicAnimation.SCALE_Y, 1f, 600f, 0.45f);
        if (badge.getVisibility() == View.VISIBLE) {
            badge.setScaleX(0.5f);
            badge.setScaleY(0.5f);
            spring(badge, DynamicAnimation.SCALE_X, 1f, 700f, 0.42f);
            spring(badge, DynamicAnimation.SCALE_Y, 1f, 700f, 0.42f);
        }
        root.invalidate();
    }

    private void bump() {
        content.setScaleX(1.07f);
        content.setScaleY(1.07f);
        spring(content, DynamicAnimation.SCALE_X, 1f, 520f, 0.38f);
        spring(content, DynamicAnimation.SCALE_Y, 1f, 520f, 0.38f);
        if (badge.getVisibility() == View.VISIBLE) {
            badge.setScaleX(0.5f);
            badge.setScaleY(0.5f);
            spring(badge, DynamicAnimation.SCALE_X, 1f, 700f, 0.42f);
            spring(badge, DynamicAnimation.SCALE_Y, 1f, 700f, 0.42f);
        }
    }

    private void spring(View v, DynamicAnimation.ViewProperty prop, float to, float stiff, float damp) {
        SpringAnimation s = new SpringAnimation(v, prop, to);
        s.getSpring().setStiffness(stiff).setDampingRatio(damp);
        s.addUpdateListener((a, val, vel) -> root.invalidate());
        s.start();
    }

    // ---------------------------------------------------------------- animation

    private float clamp(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    /** Lays every element out for show-progress v (0..1). Reversible at any point. */
    private void apply(float v) {
        p = v;
        if (root != null) root.invalidate();   // full redraw: no ghost of an earlier frame
        float e = ease.getInterpolation(clamp(v));
        float s = 0.05f + 0.95f * e;
        imgFrame.setScaleX(s);
        imgFrame.setScaleY(s);
        imgFrame.setAlpha(clamp(v * 2.6f));
        blur(imgFrame, (1 - e) * 26 * dp);
        stage(title, v, 0.10f, 12);
        stage(text, v, 0.18f, 14);
        stage(label, v, 0.24f, 14);
        if (blurMode && reveal == 0 && e > bgIn) {
            // background only ever comes in (a swap to another app keeps it)
            bgIn = e;
            shade.setAlpha(1 - e);
            setWindowBlur(Math.round(e * maxBlur));
        }
    }

    private void stage(View t, float v, float delay, float fromDp) {
        float q = ease.getInterpolation(clamp((v - delay) / (1 - delay)));
        t.setAlpha(q);
        t.setTranslationY((1 - q) * fromDp * dp);
        blur(t, (1 - q) * 14 * dp);
    }

    private static void blur(View v, float r) {
        if (r < 0.5f) v.setRenderEffect(null);
        else v.setRenderEffect(RenderEffect.createBlurEffect(r, r, Shader.TileMode.DECAL));
    }

    private void setWindowBlur(int r) {
        // the layer's blur is fixed (see create); nothing to animate here
    }

    private void animateTo(float target, int fullMs) { animateTo(target, fullMs, null); }

    private void animateTo(float target, int fullMs, Runnable end) {
        if (anim != null) { anim.removeAllListeners(); anim.cancel(); }
        float from = p;
        long ms = Math.max(1, Math.round(fullMs * Math.abs(target - from)));
        anim = ValueAnimator.ofFloat(from, target);
        anim.setDuration(ms);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> apply((float) a.getAnimatedValue()));
        if (end != null) anim.addListener(new android.animation.AnimatorListenerAdapter() {
            boolean cancelled;
            @Override public void onAnimationCancel(android.animation.Animator a) { cancelled = true; }
            @Override public void onAnimationEnd(android.animation.Animator a) { if (!cancelled) end.run(); }
        });
        anim.start();
    }

    /** Lock-screen reveal while leaving: the black (or blur) dissolves away. */
    private void applyReveal() {
        float r = reveal;
        if (blurMode) {
            shade.setAlpha(shadeFrom * (1 - r));   // background stays; the window fade takes it away
        } else {
            shade.setAlpha(1 - r);
        }
    }

    // ---------------------------------------------------------------- leaving

    private final Runnable timeoutRun = () -> {
        boolean sleep = P.on(this, P.SLEEP) && SleepService.instance != null;
        P.log(this, "timeout, " + (sleep ? "back to sleep" : "to lock screen"));
        dismiss(sleep);
    };

    private void armTimeout() {
        h.removeCallbacks(timeoutRun);
        h.postDelayed(timeoutRun, inMs + (long) P.timeout(this));
    }

    /** toSleep: fade the content and turn the screen off; otherwise dissolve into the lock screen. */
    private void dismiss(boolean toSleep) {
        if (leaving && toSleep) return;
        // screen already off: animations would wait for the next wake, so just go
        if (!getSystemService(android.os.PowerManager.class).isInteractive()) { finishNow(); return; }
        leaving = true;
        h.removeCallbacks(timeoutRun);
        if (toSleep) {
            Runnable sleep = () -> {
                if (finished) return;
                android.app.KeyguardManager km = getSystemService(android.app.KeyguardManager.class);
                if (km != null && !km.isKeyguardLocked()) { P.log(this, "unlocked during fade, not sleeping"); finishNow(); return; }
                // stay as solid black until the screen is really off (SCREEN_OFF removes the layer);
                // removing it earlier shows the lock screen while ColorOS animates the screen off
                coverBlack();
                SleepService.sleep();
                h.postDelayed(this::finishNow, 2500);   // fallback if the screen never goes off
            };
            if (blurMode) {
                // the blurred wallpaper dims to black with the content, then the screen goes off
                animateTo(0, outMs, null);
                fadeShade(1f, outMs + 260, sleep);
            } else {
                animateTo(0, outMs, sleep);
            }
            return;
        }
        // Into the lock screen: the system fades the whole layer (blur, darkening, vignette, icon,
        // text) together. Tap / raise / fingerprint / face: Dismiss on Touch; timeout: Dismiss Duration.
        if (removeFading(touched ? P.tune(this, P.T_TOUCH) : outMs)) return;
        animateTo(0, outMs, null);
        if (dimAnim != null) { dimAnim.removeAllListeners(); dimAnim.cancel(); }
        shadeFrom = blurMode ? shade.getAlpha() : 0f;
        if (revealAnim != null) revealAnim.cancel();
        revealAnim = ValueAnimator.ofFloat(reveal, 1);
        revealAnim.setDuration(Math.max(1, Math.round((blurMode ? outMs : outMs * 1.2f) * (1 - reveal))));
        revealAnim.setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f));
        revealAnim.addUpdateListener(a -> { reveal = (float) a.getAnimatedValue(); applyReveal(); });
        revealAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            boolean cancelled;
            @Override public void onAnimationCancel(android.animation.Animator a) { cancelled = true; }
            @Override public void onAnimationEnd(android.animation.Animator a) { if (!cancelled) finishNow(); }
        });
        revealAnim.start();
    }

    private void fadeShade(float to, int ms, Runnable end) {
        if (dimAnim != null) { dimAnim.removeAllListeners(); dimAnim.cancel(); }
        dimAnim = ValueAnimator.ofFloat(shade.getAlpha(), to);
        dimAnim.setDuration(ms);
        dimAnim.setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f));
        dimAnim.addUpdateListener(a -> shade.setAlpha((float) a.getAnimatedValue()));
        if (end != null) dimAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            boolean cancelled;
            @Override public void onAnimationCancel(android.animation.Animator a) { cancelled = true; }
            @Override public void onAnimationEnd(android.animation.Animator a) { if (!cancelled) end.run(); }
        });
        dimAnim.start();
    }

    /** Leave with the system fading the whole layer (blur included) into the lock screen. */
    private static final int[] OUT_MS = {100, 150, 200, 230, 260, 300, 350, 380, 450, 550, 700, 850, 1000, 1250, 1500};
    private static final int[] OUT_STYLE = {R.style.AmbientOut100, R.style.AmbientOut150, R.style.AmbientOut200, R.style.AmbientOut230, R.style.AmbientOut260, R.style.AmbientOut300, R.style.AmbientOut350, R.style.AmbientOut380, R.style.AmbientOut450, R.style.AmbientOut550, R.style.AmbientOut700, R.style.AmbientOut850, R.style.AmbientOut1000, R.style.AmbientOut1250, R.style.AmbientOut1500};

    /** Fades the whole layer out over about ms (nearest step), then it is gone. False if it could not. */
    private boolean removeFading(int ms) {
        if (finished || !added) return false;
        stopAnims();   // cancels a pending fade-to-sleep: an unlock or touch wins
        int best = 0;
        for (int i = 1; i < OUT_MS.length; i++) if (Math.abs(OUT_MS[i] - ms) < Math.abs(OUT_MS[best] - ms)) best = i;
        try {
            lp.windowAnimations = OUT_STYLE[best];
            wmgr.updateViewLayout(root, lp);
        } catch (Throwable t) {
            return false;
        }
        finished = true;
        if (live == this) live = null;
        h.removeCallbacksAndMessages(null);
        if (sm != null) sm.unregisterListener(this);
        try { if (screenRx != null) unregisterReceiver(screenRx); } catch (Throwable ignored) {}
        // one frame for the new animation to reach the system, then remove (it fades out)
        root.postOnAnimation(() -> {
            try { wmgr.removeView(root); } catch (Throwable ignored) {}
            try { if (wake != null && wake.isHeld()) wake.release(); } catch (Throwable ignored) {}
        });
        P.log(this, "dismiss " + (touched ? "touch " : "timeout ") + OUT_MS[best] + "ms");
        return true;
    }

    /** Is (x, y) on the icon or photo? */
    private boolean onIcon(float x, float y) {
        if (!P.on(this, P.TAP_OPEN) || item == null || leaving || imgFrame.getVisibility() != View.VISIBLE) return false;
        int[] l = new int[2];
        main.getLocationOnScreen(l);
        float w = main.getWidth() * imgFrame.getScaleX(), hh = main.getHeight() * imgFrame.getScaleY(), pad = sx(10);
        return x >= l[0] - pad && x <= l[0] + w + pad && y >= l[1] - pad && y <= l[1] + hh + pad;
    }

    /** Icon tapped: unlock with your usual method, then open that notification (the chat, the video...). */
    private void openTapped() {
        UnlockActivity.pendingOpen = item.open;
        UnlockActivity.pendingCancel = item.autoCancel ? item.key : null;
        try {
            startActivity(new Intent(this, UnlockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
            P.log(this, "icon tapped: unlock, then open");
        } catch (Throwable t) {
            P.log(this, "unlock request failed: " + t);
        }
        touched = true;
        dismiss(false);
    }

    /** Tap or raise: show the lock screen and (if on) ask ColorOS to unlock, which starts the face scan. */
    private void userDismiss(float x, float y) {
        boolean finger = false;
        if (!Float.isNaN(x)) {
            finger = Biometrics.onSensor(x, y, root.getWidth(), root.getHeight());
            P.log(this, "touch at " + Math.round(100 * x / Math.max(1, root.getWidth())) + "%, "
                    + Math.round(100 * y / Math.max(1, root.getHeight())) + "%" + (finger ? " (fingerprint area)" : ""));
        }
        // the fingerprint area never asks for the face scan, so the finger scan goes through
        if (!leaving && !finger && Biometrics.FACE.equals(Biometrics.mode(this))) {
            try {
                startActivity(new Intent(this, UnlockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
                P.log(this, "asked to unlock (face scan)");
            } catch (Throwable t) {
                P.log(this, "unlock request failed: " + t);
            }
        }
        touched = true;
        dismiss(false);
    }

    /** Everything black: content hidden, the black cover fully on. */
    private void coverBlack() {
        if (anim != null) { anim.removeAllListeners(); anim.cancel(); }
        if (dimAnim != null) { dimAnim.removeAllListeners(); dimAnim.cancel(); }
        if (revealAnim != null) { revealAnim.removeAllListeners(); revealAnim.cancel(); }
        content.setAlpha(0f);
        shade.setAlpha(1f);
    }

    private void stopAnims() {
        if (anim != null) { anim.removeAllListeners(); anim.cancel(); }
        if (dimAnim != null) { dimAnim.removeAllListeners(); dimAnim.cancel(); }
        if (revealAnim != null) { revealAnim.removeAllListeners(); revealAnim.cancel(); }
    }

    private void finishNow() {
        if (finished) return;
        finished = true;
        stopAnims();
        if (live == this) live = null;
        h.removeCallbacksAndMessages(null);
        if (sm != null) sm.unregisterListener(this);
        try { if (screenRx != null) unregisterReceiver(screenRx); } catch (Throwable ignored) {}
        try { if (added) wmgr.removeViewImmediate(root); } catch (Throwable ignored) {}
        try { if (wake != null && wake.isHeld()) wake.release(); } catch (Throwable ignored) {}
    }

    private boolean isNoctis() {
        try {
            android.app.WallpaperInfo wi = android.app.WallpaperManager.getInstance(this).getWallpaperInfo();
            return wi != null && "voidzen.aem".equals(wi.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    /** Wallpaper command: a live wallpaper that knows it (Noctis) rings a wave out from the icon. */
    private void sendWave() {
        if (waved) return;
        waved = true;
        View decor = root;
        int x = decor.getWidth() / 2, y = decor.getHeight() / 2;
        if (imgFrame.getVisibility() == View.VISIBLE) {
            int[] l = new int[2];
            content.getLocationOnScreen(l);
            x = l[0] + imgFrame.getLeft() + imgFrame.getWidth() / 2;
            y = l[1] + imgFrame.getTop() + imgFrame.getHeight() / 2;
        }
        try {
            android.app.WallpaperManager.getInstance(this)
                    .sendWallpaperCommand(decor.getWindowToken(), "ambient.wave", x, y, 0, null);
            P.log(this, "wave sent at " + x + "," + y);
        } catch (Throwable t) {
            P.log(this, "wave failed: " + t);
        }
        // and as a broadcast, which works from any window (Noctis 1.2.9+ listens for it)
        try {
            float w = Math.max(1, decor.getWidth()), hh = Math.max(1, decor.getHeight());
            sendBroadcast(new Intent("voidzen.aem.WAVE").setPackage("voidzen.aem")
                    .putExtra("x", x / w).putExtra("y", y / hh));
        } catch (Throwable ignored) {}
    }

    /**
     * ShortLook's edge vignette, measured from a screenshot over a pure white wallpaper: brightness
     * is about half at the edge (0.52 at the top and sides, 0.42 at the bottom) and eases back to
     * full 12.5% of the screen width in. Edges multiply, so the corners go to about a fifth.
     * Built once as a quarter-resolution mask and drawn stretched (a soft gradient, free to draw).
     */
    static final class Vignette extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
        private final android.graphics.Rect dst = new android.graphics.Rect();
        private android.graphics.Bitmap mask;

        private final float base, baseBottom, width, curve;

        /** base: brightness kept at the edge (0 = black); width: fraction of the screen width; curve: falloff exponent. */
        Vignette(Context c, float base, float baseBottom, float width, float curve) {
            super(c);
            this.base = base; this.baseBottom = baseBottom; this.width = Math.max(0.001f, width); this.curve = Math.max(0.1f, curve);
        }

        /** Brightness factor at distance d (px) from an edge whose own factor is base. */
        private float ramp(float d, float len, float base) {
            float t = d / len;
            if (t >= 1f) return 1f;
            if (t < 0f) t = 0f;
            float e = 1f - (float) Math.pow(1f - t, curve);   // 1.3: nearly linear, settles gently
            return base + (1f - base) * e;
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w <= 0 || h <= 0) return;
            float s = 0.25f;
            int bw = Math.max(1, Math.round(w * s)), bh = Math.max(1, Math.round(h * s));
            float len = width * w;
            float[] fx = new float[bw], fy = new float[bh];
            for (int x = 0; x < bw; x++) {
                float px = (x + 0.5f) / s;
                fx[x] = ramp(px, len, base) * ramp(w - px, len, base);
            }
            for (int y = 0; y < bh; y++) {
                float py = (y + 0.5f) / s;
                fy[y] = ramp(py, len, base) * ramp(h - py, len, baseBottom);
            }
            int[] px = new int[bw * bh];
            for (int y = 0; y < bh; y++) for (int x = 0; x < bw; x++) {
                int a = Math.round((1f - fx[x] * fy[y]) * 255f);
                px[y * bw + x] = a << 24;   // black at that alpha
            }
            mask = android.graphics.Bitmap.createBitmap(px, bw, bh, android.graphics.Bitmap.Config.ARGB_8888);
            dst.set(0, 0, w, h);
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            if (mask != null) c.drawBitmap(mask, null, dst, paint);
        }
    }

    // ---------------------------------------------------------------- raise to dismiss

    @Override
    public void onSensorChanged(SensorEvent e) {
        float[] g = e.values;
        if (System.currentTimeMillis() - shownAt < 350) return;
        if (base == null) { base = new float[]{g[0], g[1], g[2]}; return; }
        double dot = base[0] * g[0] + base[1] * g[1] + base[2] * g[2];
        double n = Math.sqrt(base[0] * base[0] + base[1] * base[1] + base[2] * base[2])
                * Math.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]);
        if (n < 1) return;
        double deg = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot / n))));
        if (deg > 32 && !leaving) {
            P.log(this, "raised (" + Math.round(deg) + " deg), dismiss");
            userDismiss(Float.NaN, Float.NaN);
        }
    }

    @Override public void onAccuracyChanged(Sensor s, int a) {}
}
