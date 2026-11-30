package ambient.aem;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Bundle;

/**
 * Invisible: asks the system to unlock (face scan, or the PIN pad when the face is not recognised),
 * then closes. Started when you tap Ambient or raise the phone.
 */
public class UnlockActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setShowWhenLocked(true);
        KeyguardManager km = getSystemService(KeyguardManager.class);
        if (km == null || !km.isKeyguardLocked()) { finish(); return; }
        km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override public void onDismissSucceeded() { finish(); }
            @Override public void onDismissCancelled() { finish(); }
            @Override public void onDismissError() { finish(); }
        });
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }
}
