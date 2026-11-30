package ambient.aem;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.pm.PackageManager;

import java.lang.reflect.Method;

/** Is a smartwatch connected over Bluetooth right now? */
final class Watch {
    private Watch() {}

    static boolean connected(Context c) {
        if (c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return false;
        try {
            BluetoothManager bm = c.getSystemService(BluetoothManager.class);
            BluetoothAdapter a = bm == null ? null : bm.getAdapter();
            if (a == null || !a.isEnabled()) return false;
            Method isConn = BluetoothDevice.class.getMethod("isConnected");
            for (BluetoothDevice d : a.getBondedDevices()) {
                BluetoothClass bc = d.getBluetoothClass();
                String name = d.getName() == null ? "" : d.getName().toLowerCase();
                boolean watch = (bc != null && bc.getMajorDeviceClass() == BluetoothClass.Device.Major.WEARABLE)
                        || name.contains("watch") || name.contains("band");
                if (watch && Boolean.TRUE.equals(isConn.invoke(d))) {
                    P.log(c, "watch connected: " + d.getName());
                    return true;
                }
            }
        } catch (Throwable t) {
            P.log(c, "watch check failed: " + t);
        }
        return false;
    }
}
