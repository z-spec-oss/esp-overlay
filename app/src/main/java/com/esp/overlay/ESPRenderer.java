package com.esp.overlay;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ESPRenderer {

    private static class Track {
        Vec2 pos;
        int stale;
        Track(Vec2 p) { pos = p; stale = 0; }
    }

    private final List<Track> tracks = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boxPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ESPRenderer() {
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.2f);
        linePaint.setColor(Color.argb(220, 0, 255, 170));

        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(1.8f);
        boxPaint.setColor(Color.argb(200, 0, 255, 170));
    }

    public void update(List<Vec2> detections, int viewW, int viewH) {
        boolean[] used = new boolean[detections.size()];
        float r2 = Config.MATCH_RADIUS * Config.MATCH_RADIUS;

        for (Track t : tracks) {
            float best = r2;
            int bestIdx = -1;
            for (int i = 0; i < detections.size(); i++) {
                if (used[i]) continue;
                Vec2 d = detections.get(i);
                float dx = d.x - t.pos.x, dy = d.y - t.pos.y;
                float dist = dx * dx + dy * dy;
                if (dist < best) { best = dist; bestIdx = i; }
            }
            if (bestIdx >= 0) {
                used[bestIdx] = true;
                Vec2 d = detections.get(bestIdx);
                t.pos.x += (d.x - t.pos.x) * Config.LERP;
                t.pos.y += (d.y - t.pos.y) * Config.LERP;
                t.stale = 0;
            } else {
                t.stale++;
            }
        }

        for (int i = 0; i < detections.size(); i++) {
            if (!used[i]) tracks.add(new Track(detections.get(i)));
        }

        Iterator<Track> it = tracks.iterator();
        while (it.hasNext()) {
            if (it.next().stale > Config.STALE_FRAMES) it.remove();
        }
    }

    public void draw(Canvas c) {
        int w = c.getWidth();
        int h = c.getHeight();
        float startX = w / 2f;
        float startY = h - Config.LINE_START_Y_OFFSET;

        for (Track t : tracks) {
            if (Config.DRAW_LINE) {
                c.drawLine(startX, startY, t.pos.x, t.pos.y, linePaint);
            }
            if (Config.DRAW_BOX) {
                float bx = t.pos.x - Config.BOX_W / 2f;
                float by = t.pos.y - Config.BOX_H / 2f;
                c.drawRect(bx, by, bx + Config.BOX_W, by + Config.BOX_H, boxPaint);
            }
        }
    }
          }
