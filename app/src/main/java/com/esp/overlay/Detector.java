package com.esp.overlay;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;

public class Detector {
    private static final Detector INSTANCE = new Detector();
    public static Detector getInstance() { return INSTANCE; }

    private volatile List<Vec2> lastDetections = new ArrayList<>();
    public List<Vec2> getDetections() { return lastDetections; }

    public void process(ByteBuffer buf, int w, int h, int pixelStride, int rowStride) {
        int cell = Config.DETECT_CELL;
        int cols = w / cell;
        int rows = h / cell;
        if (cols <= 0 || rows <= 0) { lastDetections = new ArrayList<>(); return; }

        int[][] hits = new int[cols][rows];

        int rMin = Config.TARGET_R_MIN, rMax = Config.TARGET_R_MAX;
        int gMin = Config.TARGET_G_MIN, gMax = Config.TARGET_G_MAX;
        int bMin = Config.TARGET_B_MIN, bMax = Config.TARGET_B_MAX;
        boolean swap = Config.SWAP_RB;
        int limit = buf.limit();

        for (int y = 0; y < h; y += 2) {
            int rowStart = y * rowStride;
            int cy = y / cell;
            if (cy >= rows) break;
            for (int x = 0; x < w; x += 2) {
                int idx = rowStart + x * pixelStride;
                if (idx + 3 >= limit) break;
                int c0 = buf.get(idx)     & 0xFF;
                int c1 = buf.get(idx + 1) & 0xFF;
                int c2 = buf.get(idx + 2) & 0xFF;
                int r = swap ? c2 : c0;
                int g = c1;
                int b = swap ? c0 : c2;
                if (r >= rMin && r <= rMax &&
                    g >= gMin && g <= gMax &&
                    b >= bMin && b <= bMax) {
                    hits[x / cell][cy]++;
                }
            }
        }

        boolean[][] active = new boolean[cols][rows];
        int minHits = Config.DETECT_MIN_HITS;
        for (int cx = 0; cx < cols; cx++)
            for (int cy = 0; cy < rows; cy++)
                if (hits[cx][cy] >= minHits) active[cx][cy] = true;

        List<Vec2> out = new ArrayList<>();
        boolean[][] seen = new boolean[cols][rows];
        int minCells = Config.DETECT_MIN_CELLS;
        for (int cx = 0; cx < cols; cx++) {
            for (int cy = 0; cy < rows; cy++) {
                if (!active[cx][cy] || seen[cx][cy]) continue;
                ArrayDeque<int[]> stack = new ArrayDeque<>();
                stack.push(new int[]{cx, cy});
                seen[cx][cy] = true;
                long sx = 0, sy = 0; int n = 0;
                while (!stack.isEmpty()) {
                    int[] p = stack.pop();
                    int px = p[0], py = p[1];
                    sx += px; sy += py; n++;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            if (dx == 0 && dy == 0) continue;
                            int nx = px + dx, ny = py + dy;
                            if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) continue;
                            if (!active[nx][ny] || seen[nx][ny]) continue;
                            seen[nx][ny] = true;
                            stack.push(new int[]{nx, ny});
                        }
                    }
                }
                if (n >= minCells) {
                    float fcx = (sx / (float) n + 0.5f) * cell;
                    float fcy = (sy / (float) n + 0.5f) * cell;
                    out.add(new Vec2(fcx, fcy));
                }
            }
        }
        lastDetections = out;
    }
             }
