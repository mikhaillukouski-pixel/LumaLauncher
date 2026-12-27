package javacraft;

import java.awt.image.BufferedImage;
import static org.lwjgl.opengl.GL33.*;

/**
 * 128x128 (8x8 grid of 16x16 RGBA tiles) particle spritesheet.
 * Loads original Minecraft particle textures from texstures/particle/ for all standard particles,
 * while keeping the custom redesigned procedural billowing cloud & fireburst exclusively for explosions.
 */
public final class ParticleArt {
    public static final int P_BLOCK = 0;           // Textured block-chip / food crumb from main Textures atlas
    public static final int P_SMOKE = 1;           // Original Minecraft smoke (generic_7..generic_0)
    public static final int P_FLAME = 2;           // Original Minecraft flame.png
    public static final int P_PORTAL = 3;          // Original Minecraft portal dust (generic_0..3)
    public static final int P_SPARKLE = 4;         // Original Minecraft potion/magic swirl (effect_0..6)
    public static final int P_CRIT = 5;            // Original Minecraft critical_hit.png / enchanted_hit.png
    public static final int P_HEART = 6;           // Original Minecraft heart.png
    public static final int P_BUBBLE = 7;          // Original Minecraft bubble.png
    public static final int P_REDSTONE = 8;        // Original Minecraft redstone dust (generic_0..1)
    public static final int P_DROPLET = 9;         // Original Minecraft drip_hang.png / drip_fall.png
    public static final int P_GLOW = 10;           // Original Minecraft glow.png
    public static final int P_EXPLOSION = 11;      // Custom redesigned 8-frame billowing explosion cloud
    public static final int P_EXPLOSION_FLAME = 12;// Custom redesigned 4-frame explosion fireburst
    public static final int P_NOTE = 13;           // Original Minecraft note.png (Note Block pitch pulse)

    private static final int SIZE = 128, CELL = 16, COLS = 8;
    private static int glTexId = 0;

    private ParticleArt() {}

    private static boolean blitPng(int[] px, int tile, String relPath) {
        BufferedImage img = Textures.loadImage(relPath);
        if (img == null) return false;
        int iw = img.getWidth(), ih = img.getHeight();
        if (iw <= 0 || ih <= 0) return false;
        for (int y = 0; y < CELL; y++) {
            int sy = (y * ih) / CELL;
            for (int x = 0; x < CELL; x++) {
                int sx = (x * iw) / CELL;
                set(px, tile, x, y, img.getRGB(sx, sy));
            }
        }
        return true;
    }

    public static void init() {
        if (glTexId != 0) return;
        int[] px = new int[SIZE * SIZE];

        // Row 0 (0..7): Original Minecraft smoke (generic_7 down to generic_0)
        for (int f = 0; f < 8; f++) {
            if (!blitPng(px, f, "particle/generic_" + (7 - f) + ".png")) {
                paintSmokeCell(px, f, 3.2f + (f <= 3 ? f * 1.15f : (3 * 1.15f - (f - 3) * 0.55f)), f / 7f);
            }
        }
        // Row 1 (8..11): Original Minecraft flame.png
        for (int f = 0; f < 4; f++) {
            if (!blitPng(px, 8 + f, "particle/flame.png")) paintFlameCell(px, 8 + f, f);
        }
        // Row 1 (12..15): Original Minecraft portal dust (generic_0..3)
        for (int f = 0; f < 4; f++) {
            if (!blitPng(px, 12 + f, "particle/generic_" + f + ".png")) paintPortalCell(px, 12 + f, f);
        }
        // Row 2 (16..19): Original Minecraft potion/magic effect (effect_0, 2, 4, 6)
        for (int f = 0; f < 4; f++) {
            if (!blitPng(px, 16 + f, "particle/effect_" + (f * 2) + ".png")) paintSparkleCell(px, 16 + f, f);
        }
        // Row 2 (20..21): Original Minecraft critical_hit & enchanted_hit
        if (!blitPng(px, 20, "particle/critical_hit.png")) paintCritCell(px, 20, false);
        if (!blitPng(px, 21, "particle/enchanted_hit.png")) paintCritCell(px, 21, true);
        // Row 2 (22): Original Minecraft heart.png
        if (!blitPng(px, 22, "particle/heart.png")) paintHeartCell(px, 22);
        // Row 2 (23): Original Minecraft bubble.png
        if (!blitPng(px, 23, "particle/bubble.png")) paintBubbleCell(px, 23);
        // Row 3 (24..25): Original Minecraft redstone dust (generic_0..1)
        if (!blitPng(px, 24, "particle/generic_0.png")) paintDustCell(px, 24, 0);
        if (!blitPng(px, 25, "particle/generic_1.png")) paintDustCell(px, 25, 1);
        // Row 3 (26..27): Original Minecraft droplet
        if (!blitPng(px, 26, "particle/drip_hang.png")) paintDropletCell(px, 26, false);
        if (!blitPng(px, 27, "particle/drip_fall.png")) paintDropletCell(px, 27, true);
        // Row 3 (28..31): Original Minecraft glow.png
        for (int f = 0; f < 4; f++) {
            if (!blitPng(px, 28 + f, "particle/glow.png")) paintGlowCell(px, 28 + f, f);
        }
        // Row 4 (32..39): Custom redesigned 8-frame billowing explosion cloud (kept for explosions!)
        for (int f = 0; f < 8; f++) {
            float radius = 3.2f + (f <= 3 ? f * 1.15f : (3 * 1.15f - (f - 3) * 0.55f));
            float erode = f / 7f;
            paintSmokeCell(px, 32 + f, radius, erode);
        }
        // Row 5 (40..43): Custom redesigned 4-frame explosion fireburst
        for (int f = 0; f < 4; f++) paintFlameCell(px, 40 + f, f);
        // Row 5 (44): Original Minecraft note.png (8x8)
        blitPng(px, 44, "particle/note.png");

        glTexId = GL.texture(px, SIZE, SIZE, false, 0);
        glBindTexture(GL_TEXTURE_2D, glTexId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    }

    public static int texId() {
        if (glTexId == 0) init();
        return glTexId;
    }

    public static void uv(int kind, float ageFrac, float[] out4) {
        float t = Math.max(0f, Math.min(0.999f, ageFrac));
        int tile;
        switch (kind) {
            case P_SMOKE -> tile = (int) (t * 8);
            case P_FLAME -> tile = 8 + ((int) (t * 6) & 3);
            case P_PORTAL -> tile = 12 + ((int) (t * 8) & 3);
            case P_SPARKLE -> tile = 16 + ((int) (t * 6) & 3);
            case P_CRIT -> tile = 20 + (t > 0.45f ? 1 : 0);
            case P_HEART -> tile = 22;
            case P_BUBBLE -> tile = 23;
            case P_REDSTONE -> tile = 24 + ((int) (t * 4) & 1);
            case P_DROPLET -> tile = 26 + (t > 0.5f ? 1 : 0);
            case P_GLOW -> tile = 28 + ((int) (t * 4) & 3);
            case P_EXPLOSION -> tile = 32 + (int) (t * 8);
            case P_EXPLOSION_FLAME -> tile = 40 + ((int) (t * 6) & 3);
            case P_NOTE -> tile = 44;
            default -> tile = 16;
        }
        int cx = tile % COLS, cy = tile / COLS;
        float step = CELL / (float) SIZE;
        float pad = 0.25f / SIZE;
        out4[0] = cx * step + pad;
        out4[1] = cy * step + pad;
        out4[2] = (cx + 1) * step - pad;
        out4[3] = (cy + 1) * step - pad;
    }

    private static void set(int[] px, int tile, int x, int y, int argb) {
        if (x < 0 || x >= CELL || y < 0 || y >= CELL) return;
        int tx = (tile % COLS) * CELL + x;
        int ty = (tile / COLS) * CELL + y;
        px[ty * SIZE + tx] = argb;
    }

    private static int hash(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    private static void paintSmokeCell(int[] px, int tile, float radius, float erode) {
        float cx = 7.5f, cy = 7.5f;
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                float dx = x - cx, dy = y - cy;
                float d = (float) Math.hypot(dx, dy);
                float wobble = ((hash(x, y, tile) & 15) / 15f - 0.5f) * 1.4f;
                float effR = radius + wobble - erode * 1.1f;
                if (d > effR) continue;
                float n = (hash(x * 3, y * 5, tile + 11) & 255) / 255f;
                if (erode > 0.45f && d > effR * 0.42f && n < (erode - 0.35f) * 1.15f) continue;
                int shade = (y < 7 && x < 9) ? 248 : (d < effR * 0.6f ? 222 : 188);
                int alpha = (d > effR - 1.1f) ? (int) (185 * (1f - erode * 0.45f)) : (int) (240 * (1f - erode * 0.4f));
                set(px, tile, x, y, (alpha << 24) | (shade << 16) | (shade << 8) | shade);
            }
        }
    }

    private static void paintFlameCell(int[] px, int tile, int f) {
        float cx = 7.5f + ((f & 1) == 0 ? -0.35f : 0.35f);
        for (int y = 2; y < 14; y++) {
            float t = (y - 2) / 11f; // 0 = top tip, 1 = bottom base
            float halfW = (t < 0.55f) ? (1.0f + t * 7.2f) : (5.0f - (t - 0.55f) * 6.5f);
            float sway = (float) Math.sin(t * 4.5f + f * 1.7f) * 0.65f;
            for (int x = 2; x < 14; x++) {
                float dist = Math.abs(x - (cx + sway)) / Math.max(0.5f, halfW);
                if (dist > 1.0f) continue;
                int col;
                if (dist < 0.38f && t > 0.38f && t < 0.85f) col = 0xFFFFF8C4;
                else if (dist < 0.72f && t > 0.22f) col = 0xFFFFA826;
                else col = 0xFFE64810;
                set(px, tile, x, y, col);
            }
        }
    }

    private static void paintPortalCell(int[] px, int tile, int f) {
        float rOuter = 5.8f - f * 0.6f;
        for (int y = 1; y < 15; y++) {
            for (int x = 1; x < 15; x++) {
                float dx = x - 7.5f, dy = y - 7.5f;
                float d = (float) Math.hypot(dx, dy);
                boolean cross = (Math.abs(dx) < 1.1f || Math.abs(dy) < 1.1f) && d < rOuter;
                boolean diag = (Math.abs(Math.abs(dx) - Math.abs(dy)) < 0.9f) && d < rOuter * 0.78f;
                if ((f & 1) == 0 ? cross : diag) {
                    int b = d < 2.1f ? 0xFFFFFFFF : (d < 4.0f ? 0xFFE6C8FF : 0xFFAAD8FF);
                    set(px, tile, x, y, b);
                } else if (Math.abs(d - rOuter * 0.85f) < 0.75f && ((hash(x, y, tile) & 3) == 0)) {
                    set(px, tile, x, y, 0xCCFFFFFF);
                }
            }
        }
        set(px, tile, 7, 7, 0xFFFFFFFF);
        set(px, tile, 8, 7, 0xFFFFFFFF);
        set(px, tile, 7, 8, 0xFFFFFFFF);
        set(px, tile, 8, 8, 0xFFFFFFFF);
    }

    private static void paintSparkleCell(int[] px, int tile, int f) {
        float r = 2.6f + f * 1.15f;
        for (int y = 1; y < 15; y++) {
            for (int x = 1; x < 15; x++) {
                float d = (float) Math.hypot(x - 7.5f, y - 7.5f);
                if (Math.abs(d - r) < 0.85f) {
                    int a = Math.max(90, 245 - f * 42);
                    set(px, tile, x, y, (a << 24) | 0xFFFFFF);
                }
            }
        }
        // Subtle 4 diamond points rotating smoothly
        int o = 1 + (f % 3);
        set(px, tile, 7, 7 - o, 0xEEFFFFFF);
        set(px, tile, 8, 8 + o, 0xEEFFFFFF);
        set(px, tile, 7 - o, 8, 0xEEFFFFFF);
        set(px, tile, 8 + o, 7, 0xEEFFFFFF);
        if (f < 2) set(px, tile, 7, 7, 0xFFFFFFFF);
    }

    private static void paintCritCell(int[] px, int tile, boolean small) {
        float arm = small ? 5.2f : 6.6f;
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                float ax = Math.abs(x - 7.5f), ay = Math.abs(y - 7.5f);
                if (ax + ay < (small ? 2.4f : 3.1f)
                        || (ax < 1.0f && ay < arm)
                        || (ay < 1.0f && ax < arm)) {
                    int col = (ax + ay < 2.2f) ? 0xFFFFFFFF : ((ax + ay < 4.2f) ? 0xFFFFECA8 : 0xFFE0B460);
                    set(px, tile, x, y, col);
                }
            }
        }
    }

    private static void paintHeartCell(int[] px, int tile) {
        String[] rows = {
                "................",
                "................",
                "...OOO....OOO...",
                "..ORLLO..ORRLO..",
                ".ORWWRROORRRRRO.",
                ".ORWWRRRRRRRRRO.",
                ".ORRRRRRRRRRRDO.",
                ".ORRRRRRRRRRDDO.",
                "..ORRRRRRRRDDO..",
                "...ORRRRRRDDO...",
                "....ORRRRDDO....",
                ".....ORRDDO.....",
                "......ODDO......",
                ".......OO.......",
                "................",
                "................"
        };
        for (int y = 0; y < 16; y++) {
            String row = rows[y];
            for (int x = 0; x < 16; x++) {
                char ch = row.charAt(x);
                if (ch == 'O') set(px, tile, x, y, 0xFF42060B);
                else if (ch == 'R') set(px, tile, x, y, 0xFFE62028);
                else if (ch == 'L') set(px, tile, x, y, 0xFFFF5E66);
                else if (ch == 'W') set(px, tile, x, y, 0xFFFFC8CC);
                else if (ch == 'D') set(px, tile, x, y, 0xFFB0141C);
            }
        }
    }

    private static void paintBubbleCell(int[] px, int tile) {
        for (int y = 2; y < 14; y++) {
            for (int x = 2; x < 14; x++) {
                float d = (float) Math.hypot(x - 7.5f, y - 7.5f);
                if (d >= 4.2f && d <= 5.5f) set(px, tile, x, y, 0xD878C8FF);
                else if (d < 4.2f) set(px, tile, x, y, 0x4478B8F0);
            }
        }
        set(px, tile, 5, 5, 0xFFFFFFFF);
        set(px, tile, 6, 5, 0xDDFFFFFF);
        set(px, tile, 5, 6, 0xDDFFFFFF);
    }

    private static void paintDustCell(int[] px, int tile, int f) {
        for (int y = 3; y < 13; y++) {
            for (int x = 3; x < 13; x++) {
                float d = (float) Math.hypot(x - 7.5f, y - 7.5f);
                int h = hash(x, y, f * 17 + 3) & 7;
                if (d < 2.2f || (d < 4.5f && h < 5)) {
                    int b = (d < 2.2f) ? 255 : 220;
                    int a = (d < 2.8f) ? 240 : 175;
                    set(px, tile, x, y, (a << 24) | (b << 16) | (b << 8) | b);
                }
            }
        }
    }

    private static void paintDropletCell(int[] px, int tile, boolean falling) {
        int hMin = falling ? 3 : 2, hMax = falling ? 13 : 11;
        for (int y = hMin; y <= hMax; y++) {
            float t = (y - hMin) / (float) (hMax - hMin);
            float w = falling ? (t < 0.65f ? 0.6f + t * 3.8f : 3.0f - (t - 0.65f) * 5.0f)
                    : (t < 0.45f ? 2.6f : 2.6f - (t - 0.45f) * 3.5f);
            for (int x = 4; x < 12; x++) {
                if (Math.abs(x - 7.5f) <= w) {
                    set(px, tile, x, y, Math.abs(x - 6.8f) < 1.0f && t > 0.35f && t < 0.7f ? 0xEEFFFFFF : 0xDCD8F0FF);
                }
            }
        }
    }

    private static void paintGlowCell(int[] px, int tile, int f) {
        float s = 2.5f + f * 1.1f;
        for (int y = 1; y < 15; y++) {
            for (int x = 1; x < 15; x++) {
                float ax = Math.abs(x - 7.5f), ay = Math.abs(y - 7.5f);
                float d = (float) Math.hypot(ax, ay);
                if (d < 1.8f || (ax < 0.9f && ay < s) || (ay < 0.9f && ax < s)) {
                    int a = Math.max(85, 250 - f * 38);
                    set(px, tile, x, y, (a << 24) | 0xFFFFFF);
                }
            }
        }
    }
}
