package javacraft;

import org.joml.Matrix4f;

import java.awt.image.BufferedImage;
import java.util.HashMap;

import static org.lwjgl.opengl.GL33.*;

/**
 * Loads official Minecraft Mojangles font sheets directly from:
 * - texstures/font/ascii.png (128x128)
 * - texstures/font/nonlatin_european.png (128x536, Russian Cyrillic + arrows + quotes)
 * Computes exact tight per-character pixel advance widths just like Minecraft's BitmapProvider.
 */
public final class Font {
    private static final int ATLAS_W = 512, ATLAS_H = 512;

    private static final class Glyph {
        float u0, v0, u1, v1, w, h, adv;
    }

    private static final HashMap<Character, Glyph> glyphs = new HashMap<>();
    private static int texId;
    private static GL.Shader shader;
    private static GL.Mesh mesh;
    private static GL.VB vb;

    private static final int[] ATLAS_PX = new int[ATLAS_W * ATLAS_H];
    private static int penX = 1, penY = 1;

    public static void init() {
        glyphs.clear();
        penX = 1; penY = 1;

        BufferedImage ascii = Textures.loadImage("font/ascii.png");
        BufferedImage euro = Textures.loadImage("font/nonlatin_european.png");

        // Space glyph (exact Minecraft width = 4px)
        Glyph sp = new Glyph();
        sp.w = 0; sp.h = 8; sp.adv = 4;
        glyphs.put(' ', sp);

        // 1. Load ASCII 0x21..0x7E directly from official ascii.png
        if (ascii != null) {
            for (int ch = 33; ch <= 126; ch++) {
                int col = ch & 15, row = ch >> 4;
                addCellFromSheet((char) ch, ascii, col * 8, row * 8, 8, 8);
            }
        }

        // 2. Load official Mojangles Cyrillic + punctuation directly from nonlatin_european.png
        if (euro != null) {
            // Exact verified positions in nonlatin_european.png:
            // Row 4 cols 6..15: А Б В Г Д Е Ж З И К
            String r4 = "АБВГДЕЖЗИК";
            for (int i = 0; i < r4.length(); i++) addCellFromSheet(r4.charAt(i), euro, (6 + i) * 8, 4 * 8, 8, 8);
            // Row 5 cols 0..15: Л М Н О П Р С Т У Ф Х Ц Ч Ш Щ Ъ
            String r5 = "ЛМНОПРСТУФХЦЧШЩЪ";
            for (int i = 0; i < r5.length(); i++) addCellFromSheet(r5.charAt(i), euro, i * 8, 5 * 8, 8, 8);
            // Row 6 cols 0..4: Ы Ь Э Ю Я, cols 5..15: а б в г д е ж з и к л
            String r6 = "ЫЬЭЮЯабвгдежзикл";
            for (int i = 0; i < r6.length(); i++) addCellFromSheet(r6.charAt(i), euro, i * 8, 6 * 8, 8, 8);
            // Row 7 cols 0..15: м н о п р с т у ф х ц ч ш щ ъ ы
            String r7 = "мнопрстуфхцчшщъы";
            for (int i = 0; i < r7.length(); i++) addCellFromSheet(r7.charAt(i), euro, i * 8, 7 * 8, 8, 8);
            // Row 8 cols 0..3: ь э ю я
            String r8 = "ьэюя";
            for (int i = 0; i < r8.length(); i++) addCellFromSheet(r8.charAt(i), euro, i * 8, 8 * 8, 8, 8);

            // Punctuation & arrows from nonlatin_european.png
            addCellFromSheet('–', euro, 10 * 8, 8 * 8, 8, 8);
            addCellFromSheet('—', euro, 11 * 8, 8 * 8, 8, 8);
            addCellFromSheet('←', euro, 3 * 8, 9 * 8, 8, 8);
            addCellFromSheet('↑', euro, 4 * 8, 9 * 8, 8, 8);
            addCellFromSheet('→', euro, 5 * 8, 9 * 8, 8, 8);
            addCellFromSheet('↓', euro, 6 * 8, 9 * 8, 8, 8);
            addCellFromSheet('°', ascii != null ? ascii : euro, 8 * 8, 15 * 8, 8, 8); // fallback degree if needed
            // Explicit crisp degree, bullet, multiply, guillemets
            addBitGlyph('°', new String[]{".##.", "#..#", ".##.", "....", "....", "....", "....", "...."});
            addBitGlyph('•', new String[]{"....", "....", ".##.", ".##.", "....", "....", "....", "...."});
            addBitGlyph('×', new String[]{".....", ".....", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "....."});
            addBitGlyph('«', new String[]{".....", ".....", ".#.#.", "#.#..", ".#.#.", ".....", ".....", "....."});
            addBitGlyph('»', new String[]{".....", ".....", ".#.#.", "..#.#", ".#.#.", ".....", ".....", "....."});

            // Clean Mojangles Ё / ё / Й / й built directly on official Е / е / И / и cells!
            addAccentedFromSheet('ё', euro, 10 * 8, 6 * 8, false, true);  // dots over 'е'
            addAccentedFromSheet('й', euro, 13 * 8, 6 * 8, true, true);   // breve over 'и'
            addAccentedFromSheet('Ё', euro, 11 * 8, 4 * 8, false, false); // dots over 'Е'
            addAccentedFromSheet('Й', euro, 14 * 8, 4 * 8, true, false);  // breve over 'И'

            // Ukrainian & Belarusian Cyrillic extras
            addBitGlyph('І', new String[]{"..##..", "...#..", "...#..", "...#..", "...#..", "...#..", "..##..", "......"});
            addBitGlyph('і', new String[]{"..#...", "......", ".##...", "..#...", "..#...", "..#...", ".###..", "......"});
            addBitGlyph('Ї', new String[]{".#..#.", "......", "..##..", "...#..", "...#..", "...#..", "..##..", "......"});
            addBitGlyph('ї', new String[]{".#.#..", "......", ".##...", "..#...", "..#...", "..#...", ".###..", "......"});
            addBitGlyph('Є', new String[]{".####.", "#....#", "#.....", "####..", "#.....", "#....#", ".####.", "......"});
            addBitGlyph('є', new String[]{"......", "......", ".####.", "#.....", "####..", "#.....", ".####.", "......"});
            addBitGlyph('Ў', new String[]{".#..#.", "..##..", "#...#.", "#...#.", ".####.", "....#.", ".###..", "......"});
            addBitGlyph('ў', new String[]{".#..#.", "..##..", "#...#.", "#...#.", ".####.", "....#.", ".###..", "......"});
            addBitGlyph('ß', new String[]{".###..", "#...#.", "#..#..", "#...#.", "#...#.", "#..#..", "#.....", "......"});
            addBitGlyph('¡', new String[]{"..#...", "......", "..#...", "..#...", "..#...", "..#...", "..#...", "......"});
            addBitGlyph('♪', new String[]{"...###", "...#.#", "...#..", "...#..", ".###..", "####..", ".##...", "......"});
        }

        // Map accented Latin letters (DE/FR/ES/IT/PT/PL/TR/NL) cleanly to base ASCII/accented Mojangles glyphs!
        String[][] latinMap = {
                {"ÄÁÀÂÃĄ", "A"}, {"äáàâãą", "a"}, {"ÇĆ", "C"}, {"çć", "c"}, {"ÉÈÊĘ", "E"}, {"éèêę", "e"},
                {"Ğ", "G"}, {"ğ", "g"}, {"ÍÌÎİ", "I"}, {"íìîı", "i"}, {"Ł", "L"}, {"ł", "l"},
                {"ÑŃ", "N"}, {"ñń", "n"}, {"ÖÓÒÔÕ", "O"}, {"öóòôõ", "o"}, {"ŚŞ", "S"}, {"śş", "s"},
                {"ÜÚÙÛ", "U"}, {"üúùû", "u"}, {"ŹŻ", "Z"}, {"źż", "z"}
        };
        for (String[] pair : latinMap) {
            Glyph base = glyphs.get(pair[1].charAt(0));
            if (base == null) continue;
            for (int i = 0; i < pair[0].length(); i++) {
                glyphs.putIfAbsent(pair[0].charAt(i), base);
            }
        }

        texId = GL.texture(ATLAS_PX, ATLAS_W, ATLAS_H, false, 0);

        String vs = "#version 330 core\n"
                + "layout(location=0) in vec2 aPos;\n"
                + "layout(location=1) in vec2 aUV;\n"
                + "layout(location=2) in vec4 aCol;\n"
                + "uniform mat4 uProj;\n"
                + "out vec2 vUV; out vec4 vCol;\n"
                + "void main() { gl_Position = uProj * vec4(aPos, 0.0, 1.0); vUV = aUV; vCol = aCol; }\n";
        String fs = "#version 330 core\n"
                + "in vec2 vUV; in vec4 vCol;\n"
                + "uniform sampler2D uTex;\n"
                + "out vec4 frag;\n"
                + "void main() { vec4 t = texture(uTex, vUV); if (t.a < 0.5) discard; frag = vec4(vCol.rgb, vCol.a * t.a); }\n";
        shader = new GL.Shader(vs, fs);
        mesh = new GL.Mesh(new int[][]{{2, 0}, {2, 0}, {4, 1}}, true);
        vb = new GL.VB(1 << 16);
    }

    private static void addCellFromSheet(char ch, BufferedImage sheet, int sx, int sy, int cw, int chH) {
        if (sx + cw > sheet.getWidth() || sy + chH > sheet.getHeight()) return;
        int minX = cw, maxX = -1;
        for (int y = 0; y < chH; y++) {
            for (int x = 0; x < cw; x++) {
                if (((sheet.getRGB(sx + x, sy + y) >>> 24) & 255) > 64) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                }
            }
        }
        if (maxX < minX) {
            Glyph gl = new Glyph();
            gl.adv = 4; gl.h = chH;
            glyphs.put(ch, gl);
            return;
        }
        int gw = maxX - minX + 1;
        if (penX + gw + 2 >= ATLAS_W) { penX = 1; penY += 12; }
        for (int y = 0; y < chH; y++) {
            for (int x = 0; x < gw; x++) {
                int argb = sheet.getRGB(sx + minX + x, sy + y);
                if (((argb >>> 24) & 255) > 64) ATLAS_PX[(penY + y) * ATLAS_W + (penX + x)] = 0xFFFFFFFF;
            }
        }
        Glyph gl = new Glyph();
        gl.u0 = penX / (float) ATLAS_W;
        gl.v0 = penY / (float) ATLAS_H;
        gl.u1 = (penX + gw) / (float) ATLAS_W;
        gl.v1 = (penY + chH) / (float) ATLAS_H;
        gl.w = gw;
        gl.h = chH;
        gl.adv = gw + 1;
        glyphs.put(ch, gl);
        penX += gw + 2;
    }

    private static void addAccentedFromSheet(char ch, BufferedImage sheet, int sx, int sy, boolean breve, boolean lower) {
        int[][] buf = new int[10][8];
        int shiftY = lower ? 0 : 2;
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 8; x++)
                if (((sheet.getRGB(sx + x, sy + y) >>> 24) & 255) > 64 && y + shiftY < 10)
                    buf[y + shiftY][x] = 1;
        // Draw crisp Mojangles diacritic on rows 0..1
        if (breve) {
            buf[0][1] = 1; buf[0][3] = 1; buf[1][2] = 1;
        } else {
            buf[0][1] = 1; buf[0][3] = 1;
        }
        int maxX = 4;
        for (int y = 0; y < 10; y++) for (int x = 0; x < 8; x++) if (buf[y][x] != 0 && x > maxX) maxX = x;
        int gw = maxX + 1, gh = lower ? 8 : 10;
        if (penX + gw + 2 >= ATLAS_W) { penX = 1; penY += 12; }
        if (penY + gh >= ATLAS_H) return;
        for (int y = 0; y < gh; y++)
            for (int x = 0; x < gw; x++)
                if (buf[y][x] != 0) ATLAS_PX[(penY + y) * ATLAS_W + (penX + x)] = 0xFFFFFFFF;
        Glyph gl = new Glyph();
        gl.u0 = penX / (float) ATLAS_W;
        gl.v0 = penY / (float) ATLAS_H;
        gl.v1 = (penY + gh) / (float) ATLAS_H;
        gl.h = gh;
        gl.u1 = (penX + gw) / (float) ATLAS_W;
        gl.w = gw;
        gl.adv = gw + 1;
        glyphs.put(ch, gl);
        penX += gw + 2;
    }

    private static void addBitGlyph(char ch, String[] rows) {
        int gw = rows[0].length(), gh = rows.length;
        if (penX + gw + 2 >= ATLAS_W) { penX = 1; penY += 12; }
        for (int y = 0; y < gh; y++)
            for (int x = 0; x < gw; x++)
                if (rows[y].charAt(x) == '#') ATLAS_PX[(penY + y) * ATLAS_W + (penX + x)] = 0xFFFFFFFF;
        Glyph gl = new Glyph();
        gl.u0 = penX / (float) ATLAS_W;
        gl.v0 = penY / (float) ATLAS_H;
        gl.u1 = (penX + gw) / (float) ATLAS_W;
        gl.v1 = (penY + gh) / (float) ATLAS_H;
        gl.w = gw; gl.h = gh; gl.adv = gw + 1;
        glyphs.put(ch, gl);
        penX += gw + 2;
    }

    public static float height(float scale) { return 8f * scale; }
    public static int atlasTexId() { return texId; }
    public static float[] glyphInfo(char ch) {
        Glyph gl = glyphs.get(ch);
        if (gl == null) return null;
        return new float[]{gl.u0, gl.v0, gl.u1, gl.v1, gl.w, gl.h, gl.adv};
    }

    public static float width(String text, float scale) {
        if (text == null) return 0;
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            Glyph gl = glyphs.get(text.charAt(i));
            w += (gl != null ? gl.adv : 4) * scale;
        }
        return w;
    }

    public static void begin() { vb.reset(); }

    public static void draw(String text, float x, float y, float scale, int argb, boolean shadow) {
        if (text == null || text.isEmpty()) return;
        float px = Math.round(x), py = Math.round(y);
        if (shadow) {
            int a = (argb >>> 24) & 255;
            int r = ((argb >> 16) & 255) / 4;
            int g = ((argb >> 8) & 255) / 4;
            int b = (argb & 255) / 4;
            emit(text, px + scale, py + scale, scale, (a << 24) | (r << 16) | (g << 8) | b);
        }
        emit(text, px, py, scale, argb);
    }

    public static void drawCentered(String text, float cx, float y, float scale, int argb, boolean shadow) {
        draw(text, cx - width(text, scale) * 0.5f, y, scale, argb, shadow);
    }

    public static void drawRotatedCentered(String text, float cx, float cy, float scale, float angleRad, int argb, boolean shadow) {
        if (text == null || text.isEmpty()) return;
        float cos = (float) Math.cos(angleRad), sin = (float) Math.sin(angleRad);
        float tw = width(text, scale), th = height(scale);
        if (shadow) {
            int a = (argb >>> 24) & 255;
            emitRot(text, cx + scale, cy + scale, -tw * 0.5f, -th * 0.5f, scale, cos, sin, (a << 24) | 0x3F3F00);
        }
        emitRot(text, cx, cy, -tw * 0.5f, -th * 0.5f, scale, cos, sin, argb);
    }

    private static void emitRot(String text, float cx, float cy, float ox, float oy, float scale, float cos, float sin, int argb) {
        int a = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        float curX = ox;
        for (int i = 0; i < text.length(); i++) {
            Glyph gl = glyphs.get(text.charAt(i));
            if (gl == null || gl.w == 0) { curX += (gl != null ? gl.adv : 4) * scale; continue; }
            float yOff = (gl.h > 8) ? -1.5f * scale : 0f;
            float x0 = curX, y0 = oy + yOff, x1 = curX + gl.w * scale, y1 = y0 + gl.h * scale;
            vb.ensure(4 * 20);
            vb.f(cx + x0 * cos - y0 * sin).f(cy + x0 * sin + y0 * cos).f(gl.u0).f(gl.v0).b(r).b(g).b(b).b(a);
            vb.f(cx + x0 * cos - y1 * sin).f(cy + x0 * sin + y1 * cos).f(gl.u0).f(gl.v1).b(r).b(g).b(b).b(a);
            vb.f(cx + x1 * cos - y1 * sin).f(cy + x1 * sin + y1 * cos).f(gl.u1).f(gl.v1).b(r).b(g).b(b).b(a);
            vb.f(cx + x1 * cos - y0 * sin).f(cy + x1 * sin + y0 * cos).f(gl.u1).f(gl.v0).b(r).b(g).b(b).b(a);
            vb.verts += 4;
            curX += gl.adv * scale;
        }
    }

    private static void emit(String text, float x, float y, float scale, int argb) {
        int a = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        float curX = x;
        for (int i = 0; i < text.length(); i++) {
            Glyph gl = glyphs.get(text.charAt(i));
            if (gl == null || gl.w == 0) { curX += (gl != null ? gl.adv : 4) * scale; continue; }
            float yOff = (gl.h > 8) ? -2f * scale : 0f;
            float x0 = curX, y0 = y + yOff, x1 = curX + gl.w * scale, y1 = y0 + gl.h * scale;
            vb.ensure(4 * 20);
            vb.f(x0).f(y0).f(gl.u0).f(gl.v0).b(r).b(g).b(b).b(a);
            vb.f(x0).f(y1).f(gl.u0).f(gl.v1).b(r).b(g).b(b).b(a);
            vb.f(x1).f(y1).f(gl.u1).f(gl.v1).b(r).b(g).b(b).b(a);
            vb.f(x1).f(y0).f(gl.u1).f(gl.v0).b(r).b(g).b(b).b(a);
            vb.verts += 4;
            curX += gl.adv * scale;
        }
    }

    public static void flush(Matrix4f ortho) {
        if (vb.verts == 0) return;
        mesh.upload(vb, true);
        shader.use();
        shader.set("uProj", ortho);
        shader.seti("uTex", 0);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, texId);
        glEnable(GL_BLEND);
        glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);
        mesh.drawQuads();
        vb.reset();
    }

    public static void shutdown() {
        if (mesh != null) { mesh.delete(); mesh = null; }
        if (vb != null) { vb.free(); vb = null; }
        if (shader != null) { shader.delete(); shader = null; }
        if (texId != 0) { glDeleteTextures(texId); texId = 0; }
    }
}
