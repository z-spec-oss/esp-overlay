package com.esp.overlay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.nio.ByteBuffer;

public class ScreenCaptureService extends Service {

    public static boolean SURFACE_READY = false;

    private static final String CH = "esp_capture";
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private Thread worker;
    private volatile boolean running = true;
    private int W, H, DPI;

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(1, buildNotification());

        DisplayMetrics m = new DisplayMetrics();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(m);
        W = m.widthPixels; H = m.heightPixels; DPI = m.densityDpi;

        reader = ImageReader.newInstance(W, H, PixelFormat.RGBA_8888, 2);

        int resultCode = MainActivity.RESULT_CODE;
        Intent data = MainActivity.RESULT_DATA;
        if (resultCode != 0 && data != null) {
            MediaProjectionManager mpm =
                    (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            projection = mpm.getMediaProjection(resultCode, data);
            if (projection != null) {
                display = projection.createVirtualDisplay(
                        "esp", W, H, DPI,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                        reader.getSurface(), null, null);
                SURFACE_READY = true;
                startWorker();
            }
        }
    }

    private void startWorker() {
        worker = new Thread(() -> {
            Detector det = Detector.getInstance();
            long frameNs = 1_000_000_000L / Config.CAPTURE_FPS;
            long last = 0;
            while (running) {
                long now = System.nanoTime();
                if (now - last < frameNs) {
                    try { Thread.sleep(4); } catch (InterruptedException e) { break; }
                    continue;
                }
                last = now;
                Image img = null;
                try {
                    img = reader.acquireLatestImage();
                    if (img == null) continue;
                    Image.Plane p = img.getPlanes()[0];
                    ByteBuffer buf = p.getBuffer();
                    det.process(buf, W, H, p.getPixelStride(), p.getRowStride());
                } catch (Throwable ignored) {
                } finally {
                    if (img != null) img.close();
                }
            }
        }, "esp-capture");
        worker.start();
    }

    private Notification buildNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    CH, "System", NotificationManager.IMPORTANCE_MIN));
        }
        return new Notification.Builder(this, CH)
                .setContentTitle("System")
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setOngoing(true)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) { return START_STICKY; }

    @Override
    public void onDestroy() {
        running = false;
        SURFACE_READY = false;
        try { if (worker != null) worker.join(300); } catch (InterruptedException ignored) {}
        if (display != null) display.release();
        if (reader != null) reader.close();
        if (projection != null) projection.stop();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
