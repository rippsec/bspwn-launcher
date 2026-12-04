package dev.intuitile.launcher;

import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;

/** Torch switch. Needs no camera permission; Android 6 or newer. */
final class Lamp {
    private final Context context;
    private final TextView button;
    private final Theme theme;
    private CameraManager cameras;
    private CameraManager.TorchCallback watching;
    private String camera;
    private boolean lit;

    Lamp(Context c, Theme theme, TextView button) {
        context = c;
        this.theme = theme;
        this.button = button;
        draw();
        button.setOnClickListener(v -> toggle());
    }

    /** False on phones without a flash that apps can switch. */
    static boolean available(Context c) {
        return find(c) != null;
    }

    private static String find(Context c) {
        if (Build.VERSION.SDK_INT < 23) return null;
        CameraManager m = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        try {
            String any = null;
            for (String id : m.getCameraIdList()) {
                CameraCharacteristics about = m.getCameraCharacteristics(id);
                if (!Boolean.TRUE.equals(about.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) continue;
                Integer facing = about.get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) return id;
                any = id;
            }
            return any;
        } catch (CameraAccessException e) {
            return null;
        }
    }

    /** Follows the torch, which the quick settings tile can also switch. */
    void start() {
        camera = find(context);
        if (camera == null) return;
        cameras = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
        watching = new CameraManager.TorchCallback() {
            @Override public void onTorchModeChanged(String id, boolean enabled) {
                if (!id.equals(camera)) return;
                lit = enabled;
                draw();
            }
        };
        cameras.registerTorchCallback(watching, new Handler(Looper.getMainLooper()));
    }

    void stop() {
        if (watching != null) cameras.unregisterTorchCallback(watching);
        watching = null;
    }

    private void toggle() {
        if (cameras == null || camera == null) return;
        try {
            cameras.setTorchMode(camera, !lit);
        } catch (CameraAccessException | IllegalArgumentException e) {
            // typically: the camera is in use by another app
            Toast.makeText(context, "Lamp unavailable: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void draw() {
        button.setText(Format.glyph(lit ? 0xF0244 : 0xF0245));
        button.setTextColor(lit ? theme.fg : theme.dim);
        button.setContentDescription(lit ? "Turn lamp off" : "Turn lamp on");
    }
}
