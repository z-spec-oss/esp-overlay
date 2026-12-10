package com.esp.overlay;

import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

public class OverlayService extends Service {

    private WindowManager wm;
    private ESPView view;
    private ESPRenderer renderer;
    private Thread loop;
    private volatile boolean running = true;

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        renderer = new ESPRenderer();

        view = new ESPView();
        view.setBackgroundColor(Color.TRANSPARENT);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        wm.addView(view, p);

        loop = new Thread(() -> {
            while (running) {
                try { Thread.sleep(16); } catch (InterruptedException e) { break; }
                if (ScreenCaptureService.SURFACE_READY) {
                    renderer.update(Detector.getInstance().getDetections(),
                            view.getWidth(), view.getHeight());
                    view.postInvalidate();
                }
            }
        });
        loop.start();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) { return START_STICKY; }

    @Override
    public void onDestroy() {
        running = false;
        try { if (loop != null) loop.join(300); } catch (InterruptedException ignored) {}
        if (view != null && view.getParent() != null) wm.removeView(view);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    private class ESPView extends View {
        ESPView() { super(OverlayService.this); }
        @Override protected void onDraw(Canvas c) { renderer.draw(c); }
    }
}
