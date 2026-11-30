package ambient.aem;

import android.graphics.Bitmap;

/** One thing to show on the ambient screen. */
final class Item {
    String pkg;
    String key;
    String title;
    String text;
    String label;      // app name, shown in small caps
    int accent;
    int count = 1;     // notifications from this app waiting
    Bitmap icon;       // app icon (rounded square or icon pack)
    Bitmap photo;      // contact / profile picture, or null
    boolean test;
    boolean sysHidden;  // Android hides this content on the lock screen: show the app only
}
