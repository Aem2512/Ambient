package ambient.aem;

import android.content.Context;
import android.content.res.Resources;
import android.hardware.fingerprint.FingerprintManager;

/** Which unlock Ambient asks for, and where the in-display fingerprint sensor is. */
final class Biometrics {
    private Biometrics() {}

    static final String FACE = "face", FINGER = "finger";

    /** Is a fingerprint enrolled? (Face unlock on ColorOS is not visible to apps.) */
    @SuppressWarnings("deprecation")
    static boolean hasFingerprint(Context c) {
        try {
            FingerprintManager fm = c.getSystemService(FingerprintManager.class);
            return fm != null && fm.isHardwareDetected() && fm.hasEnrolledFingerprints();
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
        return Math.abs(x - w / 2f) < w * 0.2f && y > h * 0.70f && y < h * 0.94f;
    }
}
