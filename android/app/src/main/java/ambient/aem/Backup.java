package ambient.aem;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Back up / import every setting (and Fine Tuning value) as a small JSON file the user picks. */
final class Backup {
    private Backup() {}

    // learned from the phone itself, not settings: never exported
    private static final Set<String> SKIP = new HashSet<>(java.util.Arrays.asList("sysHidden", "warnDismissed",
            "updLatest", "updNotes", "updUrl", "updChecked", "updNotified", "overlayNoWake", "overlayWakeFails"));

    static boolean write(Context c, Uri uri) {
        try {
            JSONObject prefs = new JSONObject();
            for (Map.Entry<String, ?> e : P.sp(c).getAll().entrySet()) {
                if (SKIP.contains(e.getKey())) continue;
                Object v = e.getValue();
                JSONObject o = new JSONObject();
                if (v instanceof Boolean) o.put("b", v);
                else if (v instanceof Integer) o.put("i", v);
                else if (v instanceof String) o.put("s", v);
                else if (v instanceof Set) o.put("set", new JSONArray((Set<?>) v));
                else continue;
                prefs.put(e.getKey(), o);
            }
            JSONObject root = new JSONObject();
            root.put("app", "ambient");
            root.put("version", 1);
            root.put("prefs", prefs);
            try (OutputStream out = c.getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) return false;
                out.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            }
            return true;
        } catch (Throwable t) {
            P.log(c, "backup failed: " + t);
            return false;
        }
    }

    static boolean read(Context c, Uri uri) {
        try {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                if (in == null) return false;
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) { buf.write(b, 0, n); if (buf.size() > 512 * 1024) return false; }
            }
            JSONObject root = new JSONObject(buf.toString("UTF-8"));
            if (!"ambient".equals(root.optString("app"))) return false;
            JSONObject prefs = root.getJSONObject("prefs");
            SharedPreferences.Editor ed = P.sp(c).edit();
            for (Iterator<String> it = prefs.keys(); it.hasNext(); ) {
                String k = it.next();
                if (SKIP.contains(k)) continue;
                JSONObject o = prefs.getJSONObject(k);
                if (o.has("b")) ed.putBoolean(k, o.getBoolean("b"));
                else if (o.has("i")) ed.putInt(k, o.getInt("i"));
                else if (o.has("s")) ed.putString(k, o.getString("s"));
                else if (o.has("set")) {
                    JSONArray a = o.getJSONArray("set");
                    Set<String> s = new HashSet<>();
                    for (int i = 0; i < a.length(); i++) s.add(a.getString(i));
                    ed.putStringSet(k, s);
                }
            }
            ed.apply();
            return true;
        } catch (Throwable t) {
            P.log(c, "import failed: " + t);
            return false;
        }
    }
}
