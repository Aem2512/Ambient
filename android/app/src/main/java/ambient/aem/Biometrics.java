package ambient.aem;

import android.content.Context;
import android.content.res.Resources;
import android.hardware.biometrics.BiometricManager;

/** Which unlock Ambient asks for, and where the in-display fingerprint sensor is. */
final class Biometrics {
    private Biometrics() {}

    static final String FACE = "face", FINGER = "finger";

    /**
     * Is a fingerprint enrolled? Checked as "a strong biometric is set up": on ColorOS that is the
     * fingerprint, since its face unlock is not a strong (or app-visible) biometric.
     */
    static boolean hasFingerprint(Context c) {
        try {
            BiometricManager bm = c.getSystemService(BiometricManager.class);
            return bm != null && bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Default: Fingerprint Only when a fingerprint is enrolled (never steals the finger scan), else Face. */
    static String mode(Context c) {
        String m = P.sp(c).getString("unlockMode", null);
        if (m != null) return m;
        return hasFingerprint(c) ? FINGER : FACE;
    }

    static void mode(Context c, String m) { P.sp(c).edit().putString("unlockMode", m).apply(); }

    /**
     * Is (x, y) on the in-display fingerprint sensor? Uses the system's own sensor position when it
     * publishes one, otherwise the usual spot: lower middle of the screen. Generous on purpose.
     */
    static boolean onSensor(float x, float y, int w, int h) {
        try {
            Resources r = Resources.getSystem();
            int id = r.getIdentifier("config_udfps_sensor_props", "array", "android");
            if (id != 0) {
                int[] p = r.getIntArray(id);   // sensorId, x, y, radius (pixels, natural orientation)
                if (p.length >= 4 && p[3] > 0) {
                    float dx = x - p[1], dy = y - p[2], rr = p[3] * 2.2f;
                    return dx * dx + dy * dy <= rr * rr;
                }
            }
        } catch (Throwable ignored) {}
        // sensors sit on the vertical centre line, lower half; their height varies by phone
        return Math.abs(x - w / 2f) < w * 0.1f && y > h * 0.55f && y < h * 0.96f;
    }
}
