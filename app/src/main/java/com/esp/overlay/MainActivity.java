package com.esp.overlay;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

public class MainActivity extends Activity {

    public static int RESULT_CODE = 0;
    public static Intent RESULT_DATA = null;

    private static final int REQ_CAPTURE = 1001;
    private static final int REQ_OVERLAY = 1002;
    private static final int REQ_NOTIFICATION = 1003;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        
        // Minta izin notifikasi untuk Android 13+
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATION);
                return;
            }
        }

        cekIzinOverlay();
    }

    private void cekIzinOverlay() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            startActivityForResult(new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())), REQ_OVERLAY);
            return;
        }
        requestCapture();
    }

    private void requestCapture() {
        MediaProjectionManager mpm =
                (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAPTURE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFICATION) {
            cekIzinOverlay();
        }
    }

    @Override
    protected void onActivityResult(int req, int code, Intent data) {
        super.onActivityResult(req, code, data);
        if (req == REQ_OVERLAY) { 
            cekIzinOverlay(); 
            return; 
        }
        if (req == REQ_CAPTURE && code == RESULT_OK && data != null) {
            RESULT_CODE = code;
            RESULT_DATA = data;
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(new Intent(this, ScreenCaptureService.class));
            } else {
                startService(new Intent(this, ScreenCaptureService.class));
            }
            startService(new Intent(this, OverlayService.class));
            finish();
        }
    }
}
