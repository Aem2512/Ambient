package ambient.aem;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Bundle;

/**
 * Invisible: asks the system to unlock (face scan, or the PIN pad when the face is not recognised),
 * then closes. Started when you tap Ambient or raise the phone.
 */
public class UnlockActivity extends Activity {
    /** Set by Ambient when its icon is tapped: the notification to open once unlocked. */
    static volatile android.app.PendingIntent pendingOpen;
    static volatile String pendingCancel;

    private android.app.PendingIntent open;
    private String cancel;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        open = pendingOpen; pendingOpen = null;
        cancel = pendingCancel; pendingCancel = null;
        setShowWhenLocked(true);
        KeyguardManager km = getSystemService(KeyguardManager.class);
        if (km == null || !km.isKeyguardLocked()) { openNow(); finish(); return; }
        km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
            @Override public void onDismissSucceeded() { openNow(); finish(); }
            @Override public void onDismissCancelled() { finish(); }
            @Override public void onDismissError() { finish(); }
        });
    }

    /** Fires the notification's own action (opens that chat, video...), as tapping it in the shade would. */
    private void openNow() {
        if (open == null) return;
        try {
            android.app.ActivityOptions o = android.app.ActivityOptions.makeBasic();
            if (android.os.Build.VERSION.SDK_INT >= 34)
                o.setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
            open.send(this, 0, null, null, null, null, o.toBundle());
            P.log(this, "opened the notification");
            NotifService ns = NotifService.instance;
            if (cancel != null && ns != null) ns.cancelNotification(cancel);
        } catch (Throwable t) {
            P.log(this, "open failed: " + t.getClass().getSimpleName());
        }
        open = null;
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }
}
