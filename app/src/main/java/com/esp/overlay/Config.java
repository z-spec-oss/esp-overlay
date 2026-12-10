package com.esp.overlay;

public class Config {

    // Target warna health bar Free Fire (merah saturated)
    public static int TARGET_R_MIN = 190, TARGET_R_MAX = 255;
    public static int TARGET_G_MIN = 0,   TARGET_G_MAX = 90;
    public static int TARGET_B_MIN = 0,   TARGET_B_MAX = 70;

    public static boolean SWAP_RB = false;

    public static float LERP = 0.35f;
    public static int   STALE_FRAMES = 8;
    public static float MATCH_RADIUS = 140f;

    public static float BOX_W = 90f;
    public static float BOX_H = 130f;
    public static float LINE_START_Y_OFFSET = 70f;
    public static boolean DRAW_LINE = true;
    public static boolean DRAW_BOX  = true;

    public static int CAPTURE_FPS = 20;
    public static int DETECT_CELL = 32;
    public static int DETECT_MIN_HITS = 4;
    public static int DETECT_MIN_CELLS = 2;
}
