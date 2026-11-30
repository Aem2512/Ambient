package ambient.aem;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

import androidx.palette.graphics.Palette;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** App icons (rounded-square, or from an icon pack), photos and accent colours. */
final class Icons {
    private Icons() {}

    private static String packLoaded;
    private static Map<String, String> packMap = new HashMap<>();        // component -> drawable
    private static Map<String, String> packByPkg = new HashMap<>();      // package -> drawable
    private static Resources packRes;

    /** Installed icon packs: package -> label. */
    static Map<String, String> listPacks(Context c) {
        PackageManager pm = c.getPackageManager();
        Map<String, String> out = new LinkedHashMap<>();
        String[] actions = {"org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme",
                "com.teslacoilsw.launcher.THEME", "com.anddoes.launcher.THEME"};
        for (String a : actions) {
            List<ResolveInfo> l = pm.queryIntentActivities(new Intent(a), PackageManager.GET_META_DATA);
            for (ResolveInfo r : l) {
                String p = r.activityInfo.packageName;
                if (!out.containsKey(p)) out.put(p, String.valueOf(r.loadLabel(pm)));
            }
        }
        return out;
    }

    private static synchronized void loadPack(Context c, String pack) {
        if (pack.equals(packLoaded)) return;
        packLoaded = pack;
        packMap = new HashMap<>();
        packByPkg = new HashMap<>();
        packRes = null;
        if (pack.isEmpty()) return;
        try {
            packRes = c.getPackageManager().getResourcesForApplication(pack);
            XmlPullParser xp;
            int id = packRes.getIdentifier("appfilter", "xml", pack);
            InputStream in = null;
            if (id != 0) {
                xp = packRes.getXml(id);
            } else {
                in = packRes.getAssets().open("appfilter.xml");
                xp = XmlPullParserFactory.newInstance().newPullParser();
                xp.setInput(in, "UTF-8");
            }
            int ev;
            while ((ev = xp.next()) != XmlPullParser.END_DOCUMENT) {
                if (ev != XmlPullParser.START_TAG || !"item".equals(xp.getName())) continue;
                String comp = xp.getAttributeValue(null, "component");
                String dr = xp.getAttributeValue(null, "drawable");
                if (comp == null || dr == null) continue;
                int s = comp.indexOf('{'), e = comp.indexOf('}');
                if (s < 0 || e < s) continue;
                String ci = comp.substring(s + 1, e);
                packMap.put(ci, dr);
                int slash = ci.indexOf('/');
                if (slash > 0) {
                    String p = ci.substring(0, slash);
                    if (!packByPkg.containsKey(p)) packByPkg.put(p, dr);
                }
            }
            if (in != null) in.close();
            P.log(c, "icon pack " + pack + ": " + packMap.size() + " icons");
        } catch (Exception e) {
            P.log(c, "icon pack load failed: " + e);
        }
    }

    private static Drawable fromPack(Context c, String pkg) {
        String pack = P.iconPack(c);
        loadPack(c, pack);
        if (packRes == null) return null;
        try {
            String dr = null;
            Intent li = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (li != null && li.getComponent() != null) {
                ComponentName cn = li.getComponent();
                dr = packMap.get(cn.getPackageName() + "/" + cn.getClassName());
            }
            if (dr == null) dr = packByPkg.get(pkg);
            if (dr == null) return null;
            int id = packRes.getIdentifier(dr, "drawable", pack);
            if (id == 0) return null;
            return packRes.getDrawable(id, null);
        } catch (Exception e) {
            return null;
        }
    }

    /** App icon as a bitmap of the given size: from the icon pack, or rounded-square. */
    static Bitmap appIcon(Context c, String pkg, int size) {
        String shape = P.iconShape(c);
        Drawable d = fromPack(c, pkg);
        boolean packed = d != null;
        // For a shape of our own, read the app's real (layered) icon: the system's copy may be
        // pre-cut to the OS's icon shape, with transparent corners.
        if (d == null && !"original".equals(shape)) d = rawIcon(c, pkg);
        if (d == null) {
            try { d = c.getPackageManager().getApplicationIcon(pkg); }
            catch (Exception e) { d = c.getPackageManager().getDefaultActivityIcon(); }
        }
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        if ("original".equals(shape)) {   // as the app (or icon pack) draws it, system mask for adaptive icons
            d.setBounds(0, 0, size, size);
            d.draw(cv);
            return b;
        }
        // the square artwork that gets cut to the shape
        Bitmap art = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas ac = new Canvas(art);
        if (!packed && d instanceof AdaptiveIconDrawable) {
            AdaptiveIconDrawable a = (AdaptiveIconDrawable) d;
            int o = Math.round(size * 0.25f), s = Math.round(size * 1.5f);
            if (a.getBackground() != null) { a.getBackground().setBounds(-o, -o, s - o, s - o); a.getBackground().draw(ac); }
            if (a.getForeground() != null) { a.getForeground().setBounds(-o, -o, s - o, s - o); a.getForeground().draw(ac); }
        } else {
            Bitmap raw = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, size, size);
            d.draw(new Canvas(raw));
            float cov = coverage(raw);
            if (cov >= 0.9f) {
                ac.drawBitmap(raw, 0, 0, null);   // already fills its square: just cut it
            } else if (cov >= 0.55f && opaqueCentre(raw)) {
                // already cut to some shape (rounded square, circle): enlarge it to fill the new one
                float k = cov < 0.82f ? 1.25f : 1.12f, off = size * (k - 1) / 2f;
                RectF r = new RectF(-off, -off, size + off, size + off);
                ac.drawBitmap(raw, null, r, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
            } else {
                // its own shape or transparent edges: put it on a white plate, like modern launchers do
                ac.drawColor(Color.WHITE);
                float k = 0.72f, off = size * (1 - k) / 2f;
                RectF r = new RectF(off, off, size - off, size - off);
                ac.drawBitmap(raw, null, r, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
            }
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        cv.drawPath(shapePath(shape, size), p);
        return b;
    }

    /** The app's own launcher icon straight from its resources (layered, not pre-shaped by the OS). */
    private static Drawable rawIcon(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            android.content.pm.ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            int id = 0;
            Intent li = pm.getLaunchIntentForPackage(pkg);
            if (li != null) {
                ResolveInfo ri = pm.resolveActivity(li, 0);
                if (ri != null && ri.activityInfo != null) id = ri.activityInfo.getIconResource();
            }
            if (id == 0) id = ai.icon;
            if (id == 0) return null;
            Resources r = pm.getResourcesForApplication(ai);
            return r.getDrawableForDensity(id, c.getResources().getDisplayMetrics().densityDpi, null);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Is the middle of the icon solid (a shaped tile, not a loose logo)? */
    private static boolean opaqueCentre(Bitmap raw) {
        int w = raw.getWidth(), h = raw.getHeight(), hit = 0;
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            if (Color.alpha(raw.getPixel(w * (3 + i) / 11, h * (3 + j) / 11)) > 200) hit++;
        }
        return hit >= 23;
    }

    /** Share of the square the icon covers with (nearly) opaque pixels. */
    private static float coverage(Bitmap raw) {
        int n = 24, hit = 0, w = raw.getWidth(), h = raw.getHeight();
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            int px = raw.getPixel(Math.min(w - 1, (int) ((i + 0.5f) * w / n)), Math.min(h - 1, (int) ((j + 0.5f) * h / n)));
            if (Color.alpha(px) > 200) hit++;
        }
        return hit / (float) (n * n);
    }

    static Path shapePath(String shape, int size) {
        Path p = new Path();
        float h = size / 2f;
        switch (shape) {
            case "circle":
                p.addCircle(h, h, h, Path.Direction.CW);
                break;
            case "rounded":
                p.addRoundRect(new RectF(0, 0, size, size), size * 0.225f, size * 0.225f, Path.Direction.CW);
                break;
            default: {   // squircle: superellipse |x|^5 + |y|^5 = 1, smooth continuous corners
                int steps = 96;
                for (int i = 0; i <= steps; i++) {
                    double t = 2 * Math.PI * i / steps, ct = Math.cos(t), st = Math.sin(t);
                    float x = (float) (h + h * Math.signum(ct) * Math.pow(Math.abs(ct), 0.4));
                    float y = (float) (h + h * Math.signum(st) * Math.pow(Math.abs(st), 0.4));
                    if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
                }
                p.close();
            }
        }
        return p;
    }

    /** A drawable as a circular-cropped bitmap. */
    static Bitmap circle(Drawable d, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Path clip = new Path();
        clip.addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW);
        cv.clipPath(clip);
        int w = Math.max(1, d.getIntrinsicWidth()), h = Math.max(1, d.getIntrinsicHeight());
        float sc = Math.max(size / (float) w, size / (float) h);
        int dw = Math.round(w * sc), dh = Math.round(h * sc);
        int l = (size - dw) / 2, t = (size - dh) / 2;
        d.setBounds(l, t, l + dw, t + dh);
        d.draw(cv);
        return b;
    }

    /** Readable accent colour for the small app label. */
    static int accent(int notifColor, Bitmap icon) {
        int col = notifColor;
        if (col == 0 || Color.alpha(col) < 200) {
            col = 0xFF8E8E93;
            if (icon != null) {
                Palette p = Palette.from(icon).maximumColorCount(16).generate();
                Palette.Swatch s = p.getVibrantSwatch();
                if (s == null) s = p.getLightVibrantSwatch();
                if (s == null) s = p.getDominantSwatch();
                if (s != null) col = s.getRgb();
            }
        }
        float[] hsv = new float[3];
        Color.colorToHSV(col | 0xFF000000, hsv);
        if (hsv[2] < 0.75f) hsv[2] = 0.75f;
        if (hsv[1] < 0.15f) hsv[2] = Math.max(hsv[2], 0.85f);
        return Color.HSVToColor(hsv);
    }
}
