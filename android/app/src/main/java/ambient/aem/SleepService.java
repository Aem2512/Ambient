package ambient.aem;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/** Accessibility service: only used to turn the screen back off, and to launch the ambient screen reliably. */
public class SleepService extends AccessibilityService {
    static SleepService instance;

    @Override protected void onServiceConnected() { instance = this; P.log(this, "accessibility connected"); }
    @Override public boolean onUnbind(android.content.Intent i) { if (instance == this) instance = null; return super.onUnbind(i); }
    @Override public void onDestroy() { if (instance == this) instance = null; super.onDestroy(); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    /** Turns the screen off (the phone stays locked). */
    static boolean sleep() {
        SleepService s = instance;
        if (s == null) return false;
        return s.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }
}
