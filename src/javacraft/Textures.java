package javacraft;

import org.lwjgl.BufferUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

import static org.lwjgl.opengl.GL33.*;

/**
 * Loads official Minecraft textures from ./texstures (or ./resourcepack) into:
 * - Main 1024x1024 block/item atlas (with mipmaps & grass side overlay compositing)
 * - Standalone OpenGL textures for GUI widgets, containers, entities (Steve, mobs, armor), sun/moon/clouds
 * Falls back cleanly to built-in pixel art if any file is absent.
 */
public final class Textures {
    public static final int SIZE = 1024, PER = 64;
    public static final float TS = 16f / SIZE;
    public static final int[] atlas = new int[SIZE * SIZE];
    private static final HashMap<String, Integer> idx = new HashMap<>();
    private static final HashMap<String, Tex> standalone = new HashMap<>();
    public static int glId, whiteId;

    private static final class AnimStrip {
        final int tileId, frameCount;
        final ByteBuffer[] mip0;
        final float fps;
        int lastFrame = -1;
        AnimStrip(int tileId, ByteBuffer[] mip0, float fps) {
            this.tileId = tileId; this.mip0 = mip0; this.frameCount = mip0.length; this.fps = fps;
        }
    }
    private static final List<AnimStrip> animStrips = new ArrayList<>();

    static final File[] ROOTS = {new File("texstures"), new File("textures"), new File("resourcepack")};

    public static final int GRASS = 0x7CBD6B, FOLIAGE = 0x59AE30, WATER = 0x265EE8, BIRCH = 0x80A755, SPRUCE = 0x619961;

    public static final class Tex {
        public final int id, w, h;
        public boolean hasHat, hasBrim;
        Tex(int id, int w, int h) { this.id = id; this.w = w; this.h = h; }
    }

    public static File findAsset(String relPath) {
        for (File root : ROOTS) {
            File f = new File(root, relPath);
            if (f.exists()) return f;
        }
        return null;
    }

    /**
     * Reads exact sRGB pixel value from a BufferedImage.
     * Bypasses Java ImageIO's linear-to-sRGB bleaching bug on 8-bit grayscale PNGs
     * (such as Minecraft's stone.png, bedrock.png, and grass_block_top.png)!
     */
    private static int readPixel(BufferedImage img, int x, int y) {
        if (img.getColorModel().getColorSpace().getType() == java.awt.color.ColorSpace.TYPE_GRAY) {
            java.awt.image.WritableRaster r = img.getRaster();
            int g = r.getSample(x, y, 0);
            if (img.getColorModel().getComponentSize(0) > 8) g >>= (img.getColorModel().getComponentSize(0) - 8);
            g &= 0xFF;
            int a;
            if (r.getNumBands() >= 2) {
                a = r.getSample(x, y, 1);
                if (img.getColorModel().getComponentSize(1) > 8) a >>= (img.getColorModel().getComponentSize(1) - 8);
                a &= 0xFF;
            } else if (img.getColorModel().hasAlpha()) {
                a = (img.getRGB(x, y) >>> 24) & 0xFF;
            } else {
                a = 255;
            }
            return (a << 24) | (g << 16) | (g << 8) | g;
        }
        return img.getRGB(x, y);
    }

    /** Load a standalone PNG texture (GUI, entity skin, armor layer, sun/moon) with GL_NEAREST. */
    public static Tex loadTex(String relPath) {
        Tex existing = standalone.get(relPath);
        if (existing != null) return existing;
        try {
            BufferedImage img = loadImage(relPath);
            if (img == null) return null;
            int w = img.getWidth(), h = img.getHeight();
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) px[y * w + x] = readPixel(img, x, y);
            int id = GL.texture(px, w, h, false, 0);
            Tex t = new Tex(id, w, h);
            standalone.put(relPath, t);
            return t;
        } catch (Exception e) {
            return null;
        }
    }

    /** Composite multiple 64x64 entity PNG layers (e.g. Villager base + biome + profession + level badge) into 1 cached GL texture! */
    public static Tex compositeEntityTex(String cacheKey, String... paths) {
        Tex existing = standalone.get(cacheKey);
        if (existing != null) return existing;
        int w = 64, h = 64;
        int[] out = new int[w * h];
        boolean any = false;
        for (String p : paths) {
            if (p == null || p.isEmpty()) continue;
            BufferedImage img = loadImage(p);
            if (img == null) continue;
            any = true;
            int iw = Math.min(w, img.getWidth()), ih = Math.min(h, img.getHeight());
            for (int y = 0; y < ih; y++) {
                for (int x = 0; x < iw; x++) {
                    int src = readPixel(img, x, y);
                    int sa = (src >>> 24) & 255;
                    if (sa == 0) continue;
                    int idx0 = y * w + x;
                    if (sa >= 250 || ((out[idx0] >>> 24) & 255) == 0) {
                        out[idx0] = src;
                    } else {
                        int dst = out[idx0];
                        int inv = 255 - sa;
                        int r = (((src >> 16) & 255) * sa + ((dst >> 16) & 255) * inv) / 255;
                        int g = (((src >> 8) & 255) * sa + ((dst >> 8) & 255) * inv) / 255;
                        int b = ((src & 255) * sa + (dst & 255) * inv) / 255;
                        int oa = Math.min(255, sa + (((dst >>> 24) & 255) * inv) / 255);
                        out[idx0] = (oa << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        if (!any) return null;
        int id = GL.texture(out, w, h, false, 0);
        Tex t = new Tex(id, w, h);
        standalone.put(cacheKey, t);
        return t;
    }

    private static final HashMap<String, BufferedImage> cachedVillagerImages = new HashMap<>();

    private static int[] compositeVillagerPixels(String basePath, String biomePath, String profPath, String lvlPath) {
        int w = 64, h = 64;
        int[] out = new int[w * h];
        BufferedImage profImg = (profPath != null && !profPath.isEmpty()) ? loadImage(profPath) : null;
        boolean profHasHat = false;
        if (profImg != null) {
            int pw = Math.min(w, profImg.getWidth()), ph = Math.min(h, profImg.getHeight());
            for (int y = 0; y < 18 && y < ph && !profHasHat; y++) {
                for (int x = 32; x < pw; x++) {
                    if (((readPixel(profImg, x, y) >>> 24) & 255) >= 26) { profHasHat = true; break; }
                }
            }
        }
        String[] layers = {basePath, biomePath, profPath, lvlPath};
        for (int li = 0; li < layers.length; li++) {
            String p = layers[li];
            if (p == null || p.isEmpty()) continue;
            BufferedImage img = (li == 2 && profImg != null) ? profImg : loadImage(p);
            if (img == null) continue;
            boolean skipHatRegion = (li == 1 && profHasHat);
            int iw = Math.min(w, img.getWidth()), ih = Math.min(h, img.getHeight());
            for (int y = 0; y < ih; y++) {
                for (int x = 0; x < iw; x++) {
                    if (skipHatRegion && ((x >= 32 && y < 18) || (x >= 30 && y >= 47))) continue;
                    int src = readPixel(img, x, y);
                    int sa = (src >>> 24) & 255;
                    if (sa == 0) continue;
                    int idx0 = y * w + x;
                    if (sa >= 250 || ((out[idx0] >>> 24) & 255) == 0) {
                        out[idx0] = src;
                    } else {
                        int dst = out[idx0];
                        int inv = 255 - sa;
                        int r = (((src >> 16) & 255) * sa + ((dst >> 16) & 255) * inv) / 255;
                        int g = (((src >> 8) & 255) * sa + ((dst >> 8) & 255) * inv) / 255;
                        int b = ((src & 255) * sa + (dst & 255) * inv) / 255;
                        int oa = Math.min(255, sa + (((dst >>> 24) & 255) * inv) / 255);
                        out[idx0] = (oa << 24) | (r << 16) | (g << 8) | b;
                    }
                }
            }
        }
        return out;
    }

    public static Tex compositeVillagerTex(String cacheKey, String basePath, String biomePath, String profPath, String lvlPath) {
        Tex existing = standalone.get(cacheKey);
        if (existing != null) return existing;
        int[] out = compositeVillagerPixels(basePath, biomePath, profPath, lvlPath);
        boolean hasHat = false, hasBrim = false;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                if (((out[y * 64 + x] >>> 24) & 255) < 26) continue;
                if (x >= 32 && y < 18) hasHat = true;
                if (x >= 30 && y >= 47) hasBrim = true;
            }
        }
        int id = GL.texture(out, 64, 64, false, 0);
        Tex t = new Tex(id, 64, 64);
        t.hasHat = hasHat;
        t.hasBrim = hasBrim;
        standalone.put(cacheKey, t);
        return t;
    }

    public static BufferedImage compositeVillagerImage(String cacheKey, String basePath, String biomePath, String profPath, String lvlPath) {
        BufferedImage cached = cachedVillagerImages.get(cacheKey);
        if (cached != null) return cached;
        int[] out = compositeVillagerPixels(basePath, biomePath, profPath, lvlPath);
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, 64, 64, out, 0, 64);
        cachedVillagerImages.put(cacheKey, img);
        return img;
    }

    public static BufferedImage loadImage(String relPath) {
        BufferedImage pack = VisualPacks.image(relPath);
        if(pack != null) return pack;
        File f = findAsset(relPath);
        if (f == null) return null;
        try { return ImageIO.read(f); } catch (Exception e) { return null; }
    }

    static int contentTile(String key, byte[] raw) {
        String path="adapter/"+key;
        Integer cached=idx.get(path);
        if(cached!=null)return cached;
        int id=idx.size();
        // Keep space for GUI and animated tiles allocated later during startup.
        if(id>=PER*PER-256)throw new IllegalArgumentException("Texture atlas full");
        idx.put(path,id);
        java.nio.ByteBuffer pixels=java.nio.ByteBuffer.wrap(raw);
        for(int y=0;y<16;y++)for(int x=0;x<16;x++)
            atlas[(id/PER*16+y)*SIZE+id%PER*16+x]=pixels.getInt();
        return id;
    }

    public static int get(String name) {
        Integer i = idx.get(name);
        if (i != null) return i;
        int id = idx.size();
        idx.put(name, id);
        int[] px = new int[256];
        if (!loadTile(name, px)) paintFallback(name, px, new Random(name.hashCode() * 31L + 7));
        int ox = (id % PER) * 16, oy = (id / PER) * 16;
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) atlas[(oy + y) * SIZE + ox + x] = px[y * 16 + x];
        return id;
    }

    // Keep frame zero in a separate tile so its mipmaps stay stable during animation.
    static int stillTile(int source) {
        String key = "still/" + source;
        Integer cached = idx.get(key);
        if (cached != null) return cached;
        int id = idx.size();
        if (id >= PER * PER) return source;
        idx.put(key, id);
        int[] px = pixels(source);
        for (int y = 0; y < 16; y++)
            System.arraycopy(px, y * 16, atlas, (id / PER * 16 + y) * SIZE + id % PER * 16, 16);
        return id;
    }

    public static int[] pixels(int id) {
        int[] px = new int[256];
        int ox = (id % PER) * 16, oy = (id / PER) * 16;
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) px[y * 16 + x] = atlas[(oy + y) * SIZE + ox + x];
        return px;
    }

    public static float u(int id) { return (id % PER) * TS; }
    public static float v(int id) { return (id / PER) * TS; }

    public static void upload() {
        whiteId = get("block/white");
        glId = GL.texture(atlas, SIZE, SIZE, false, Settings.mipmapLevels);
    }

    private static boolean loadTile(String name, int[] px) {
        // Special composite: grass_block_side = base + biome-tinted grass_block_side_overlay
        if (name.equals("block/grass_block_side") || name.startsWith("grass_side/")) {
            int color = name.startsWith("grass_side/") ? Integer.parseInt(name.substring(11),16) : GRASS;
            BufferedImage base = loadImage("block/grass_block_side.png");
            if (base != null) {
                sample16(base, px);
                BufferedImage ov = loadImage("block/grass_block_side_overlay.png");
                if (ov != null) {
                    int[] ovPx = new int[256];
                    sample16(ov, ovPx);
                    for (int i = 0; i < 256; i++) {
                        int a = (ovPx[i] >>> 24) & 255;
                        if (a > 16) px[i] = tint(ovPx[i] | 0xFF000000, color);
                    }
                }
                return true;
            }
            return false;
        }
        // Extract chest block faces directly from official entity/chest/*.png (64x64) for GUI/hand cube icon
        if (name.equals("block/chest_top") || name.equals("block/chest_side") || name.equals("block/chest_front")
                || name.equals("block/ender_chest_top") || name.equals("block/ender_chest_side") || name.equals("block/ender_chest_front")
                || name.equals("block/trapped_chest_top") || name.equals("block/trapped_chest_side") || name.equals("block/trapped_chest_front")) {
            String chestFile = name.contains("ender_chest") ? "entity/chest/ender.png"
                    : (name.contains("trapped_chest") ? "entity/chest/trapped.png" : "entity/chest/normal.png");
            BufferedImage ch = loadImage(chestFile);
            if (ch != null && ch.getWidth() >= 64 && ch.getHeight() >= 64) {
                if (name.endsWith("_top")) {
                    copyRect16(ch, 28, 0, 14, 14, px);
                } else {
                    int lx = name.endsWith("_front") ? 42 : 14;
                    for (int y = 0; y < 16; y++) {
                        int sy;
                        if (y == 0) sy = 14;
                        else if (y <= 3) sy = 14 + y;            // lid wood rows 15..17
                        else if (y == 4) sy = 18;                // single crisp 1px seam between lid & base
                        else if (y <= 14) sy = 34 + (y - 5) * 8 / 10; // base wood rows 34..41
                        else sy = 42;                            // bottom dark border
                        for (int x = 0; x < 16; x++) {
                            int sx = lx + (x * 14 / 16);
                            px[y * 16 + x] = ch.getRGB(Math.min(63, sx), sy);
                        }
                    }
                    if (name.endsWith("_front")) {
                        // Crisp silver Minecraft latch spanning the seam (rows 3..6, cols 7..8)
                        for (int y = 3; y <= 6; y++)
                            for (int x = 7; x <= 8; x++)
                                px[y * 16 + x] = (y == 3) ? 0xFFEAEAEA : (y == 6 ? 0xFF6E6E6E : 0xFFC0C0C0);
                    }
                }
                return true;
            }
            return false;
        }
        // Custom 16x16 icons extracted from entity textures / block sprites for mob drops, skulls & UI 3D faces
        if (name.equals("item/shield") || name.equals("item/shield_front") || name.equals("item/shield_side")) {
            BufferedImage sh = loadImage("entity/shield_base_nopattern.png");
            if (sh != null) {
                if (name.equals("item/shield_side")) {
                    copyRect16(sh, 0, 1, 2, 22, px);
                } else {
                    copyRect16(sh, 1, 1, 12, 22, px);
                }
                return true;
            }
        }
        if (name.equals("block/bell_body")) {
            BufferedImage b = loadImage("entity/bell/bell_body.png");
            if (b != null) {
                copyRect16(b, 6, 6, 6, 7, px);
                return true;
            }
        }
        if (name.equals("block/decorated_pot_side")) {
            BufferedImage s = loadImage("entity/decorated_pot/decorated_pot_side.png");
            if (s != null) {
                sample16(s, px);
                return true;
            }
        }
        if (name.equals("block/decorated_pot_base") || name.equals("block/decorated_pot_cap")
                || name.equals("block/decorated_pot_collar") || name.equals("block/decorated_pot_neck")) {
            BufferedImage db = loadImage("entity/decorated_pot/decorated_pot_base.png");
            if (db != null) {
                if (name.equals("block/decorated_pot_cap")) copyRect16(db, 8, 0, 8, 8, px);
                else if (name.equals("block/decorated_pot_collar")) copyRect16(db, 0, 8, 8, 3, px);
                else if (name.equals("block/decorated_pot_neck")) copyRect16(db, 0, 11, 6, 1, px);
                else copyRect16(db, 14, 13, 14, 14, px);
                return true;
            }
        }
        if (name.startsWith("item/skull_")) {
            // Format: item/skull_<mob>_<top|front|side>
            int lastUs = name.lastIndexOf('_');
            if (lastUs > 11) {
                String mob = name.substring(11, lastUs);
                String face = name.substring(lastUs + 1);
                if (mob.equals("dragon")) {
                    BufferedImage ent = loadImage("entity/enderdragon/dragon.png");
                    if (ent != null) {
                        int rx = face.equals("side") ? 144 : 128;
                        int ry = face.equals("top") ? 30 : 46;
                        copyRect16(ent, rx, ry, 16, 16, px);
                        return true;
                    }
                }
                if (mob.equals("player")) {
                    BufferedImage ent = loadImage("entity/player/wide/steve.png");
                    if (ent != null) {
                        int rx = face.equals("side") ? 16 : 8;
                        int ry = face.equals("top") ? 0 : 8;
                        copyRect16(ent, rx, ry, 8, 8, px);
                        return true;
                    }
                }
                String src = mob.equals("wither_skeleton") ? "entity/skeleton/wither_skeleton.png"
                        : mob.equals("creeper") ? "entity/creeper/creeper.png"
                        : mob.equals("zombie") ? "entity/zombie/zombie.png"
                        : mob.equals("skeleton") ? "entity/skeleton/skeleton.png"
                        : mob.equals("piglin") ? "entity/piglin/piglin.png" : null;
                BufferedImage ent = src != null ? loadImage(src) : null;
                if (ent != null) {
                    if (mob.equals("piglin") && ent.getWidth() >= 64) {
                        if (face.equals("top")) {
                            copyRect16(ent, 8, 0, 10, 8, px);
                        } else if (face.equals("side")) {
                            copyRect16(ent, 18, 8, 8, 8, px);
                        } else {
                            copyRect16(ent, 8, 8, 10, 8, px);
                            compositePiglinSnout(ent, px);
                        }
                    } else {
                        int rx = face.equals("side") ? 16 : 8;
                        int ry = face.equals("top") ? 0 : 8;
                        copyRect16(ent, rx, ry, 8, 8, px);
                    }
                    return true;
                }
            }
        }
        if (name.equals("block/red_bed_pillow") || name.equals("block/red_bed_blanket") || name.equals("block/red_bed_frame")) {
            BufferedImage rw = loadImage("block/red_wool.png");
            BufferedImage op = loadImage("block/oak_planks.png");
            BufferedImage ww = loadImage("block/white_wool.png");
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    if (name.equals("block/red_bed_pillow")) {
                        int p = ww != null ? readPixel(ww, x, y) : 0xFFEAEAEA;
                        px[y * 16 + x] = shade(p, 1.04f);
                    } else if (name.equals("block/red_bed_blanket")) {
                        px[y * 16 + x] = rw != null ? readPixel(rw, x, y) : 0xFFB82620;
                    } else {
                        px[y * 16 + x] = op != null ? readPixel(op, x, y) : 0xFF9C7847;
                    }
                }
            }
            return true;
        }
        if (name.equals("item/red_mushroom") || name.equals("item/brown_mushroom") || name.equals("item/warped_fungus")) {
            BufferedImage b = loadImage("block/" + name.substring("item/".length()) + ".png");
            if (b != null) { sample16(b, px); return true; }
        }
        if (name.equals("item/wither_skeleton_skull") || name.equals("item/creeper_head")
                || name.equals("item/zombie_head") || name.equals("item/skeleton_skull")
                || name.equals("item/piglin_head") || name.equals("item/dragon_head") || name.equals("item/player_head")) {
            if (name.equals("item/dragon_head")) {
                BufferedImage ent = loadImage("entity/enderdragon/dragon.png");
                if (ent != null) { copyRect16(ent, 128, 46, 16, 16, px); return true; }
            }
            if (name.equals("item/player_head")) {
                BufferedImage ent = loadImage("entity/player/wide/steve.png");
                if (ent != null) { copyRect16(ent, 8, 8, 8, 8, px); return true; }
            }
            String src = name.equals("item/wither_skeleton_skull") ? "entity/skeleton/wither_skeleton.png"
                    : name.equals("item/creeper_head") ? "entity/creeper/creeper.png"
                    : name.equals("item/zombie_head") ? "entity/zombie/zombie.png"
                    : name.equals("item/skeleton_skull") ? "entity/skeleton/skeleton.png"
                    : "entity/piglin/piglin.png";
            BufferedImage ent = loadImage(src);
            if (ent != null) {
                if (name.equals("item/piglin_head") && ent.getWidth() >= 64) {
                    copyRect16(ent, 8, 8, 10, 8, px);
                    compositePiglinSnout(ent, px);
                } else {
                    copyRect16(ent, 8, 8, 8, 8, px);
                }
                return true;
            }
        }
        // Tinted Mob Spawn Eggs composited from official item/spawn_egg.png + item/spawn_egg_overlay.png!
        if (name.startsWith("item/spawn_egg_")) {
            BufferedImage base = loadImage("item/spawn_egg.png");
            BufferedImage ov = loadImage("item/spawn_egg_overlay.png");
            if (base != null) {
                String mob = name.substring("item/spawn_egg_".length());
                int[] cols = MobRegistry.eggColors(mob);
                int cBase = cols[0], cSpot = cols[1];
                sample16(base, px);
                for (int i = 0; i < 256; i++) if (((px[i] >>> 24) & 255) > 0) px[i] = tint(px[i], cBase);
                if (ov != null) {
                    int[] ovPx = new int[256];
                    sample16(ov, ovPx);
                    for (int i = 0; i < 256; i++) if (((ovPx[i] >>> 24) & 255) > 128) px[i] = tint(ovPx[i], cSpot);
                }
                return true;
            }
            return false;
        }
        // Leather armor icons: tint leather_helmet/chestplate/leggings/boots warm brown like Minecraft default
        if (name.startsWith("item/leather_") && !name.equals("item/leather")) {
            BufferedImage img = loadImage(name + ".png");
            if (img != null) {
                sample16(img, px);
                for (int i = 0; i < 256; i++) {
                    if (((px[i] >>> 24) & 255) > 0) px[i] = tint(px[i], 0xA06540);
                }
                BufferedImage ov = loadImage(name + "_overlay.png");
                if (ov != null) {
                    int[] ovPx = new int[256];
                    sample16(ov, ovPx);
                    for (int i = 0; i < 256; i++) {
                        if (((ovPx[i] >>> 24) & 255) > 128) px[i] = ovPx[i];
                    }
                }
                return true;
            }
            return false;
        }
        // Potions, Splash Potions & Lingering Potions: composite official bottle + tinted item/potion_overlay.png!
        if (name.equals("item/water_bottle") || name.equals("item/awkward_potion")
                || name.equals("item/splash_water_bottle") || name.equals("item/lingering_potion")
                || name.startsWith("item/potion_") || name.startsWith("item/splash_potion_")) {
            boolean splash = name.startsWith("item/splash_");
            boolean linger = name.equals("item/lingering_potion");
            BufferedImage bottle = loadImage(linger ? "item/lingering_potion.png" : (splash ? "item/splash_potion.png" : "item/potion.png"));
            BufferedImage ov = loadImage("item/potion_overlay.png");
            if (bottle != null) {
                sample16(bottle, px);
                int c = linger ? 0xCC66FF : Potions.colorForTexName(name);
                if (ov != null) {
                    int[] opx = new int[256];
                    sample16(ov, opx);
                    for (int i = 0; i < 256; i++) {
                        if (((opx[i] >>> 24) & 255) > 128) px[i] = tint(opx[i], c);
                    }
                }
                return true;
            }
            return false;
        }
        if (name.equals("item/tipped_arrow")) {
            BufferedImage base = loadImage("item/tipped_arrow_base.png");
            BufferedImage head = loadImage("item/tipped_arrow_head.png");
            if (base != null) {
                sample16(base, px);
                if (head != null) {
                    int[] hpx = new int[256];
                    sample16(head, hpx);
                    for (int i = 0; i < 256; i++) if (((hpx[i] >>> 24) & 255) > 128) px[i] = tint(hpx[i], 0xFF44AAFF);
                }
                return true;
            }
        }
        // Clean 16x16 inventory icons for non-cube workstations (prevents black 1x1x1 cubes!)
        if (name.equals("item/grindstone")) {
            java.util.Arrays.fill(px, 0);
            BufferedImage wheel = loadImage("block/grindstone_side.png");
            BufferedImage wood = loadImage("block/oak_planks.png");
            for (int y = 2; y <= 11; y++) {
                for (int x = 3; x <= 12; x++) {
                    if ((x == 3 || x == 12) && (y == 2 || y == 11)) continue;
                    int c = wheel != null ? readPixel(wheel, (x - 3) * 12 / 10, (y - 2) * 12 / 10) : 0xFF8A8A8A;
                    if (((c >>> 24) & 255) < 128) c = 0xFF8A8A8A;
                    px[y * 16 + x] = c;
                }
            }
            for (int y = 6; y <= 8; y++) for (int x = 2; x <= 3; x++) px[y * 16 + x] = 0xFF5A5A5A;
            for (int y = 6; y <= 8; y++) for (int x = 12; x <= 13; x++) px[y * 16 + x] = 0xFF5A5A5A;
            for (int y = 8; y <= 14; y++) {
                int wc = wood != null ? readPixel(wood, 4, y & 15) : 0xFF9C7847;
                px[y * 16 + 2] = wc; px[y * 16 + 3] = shade(wc, 0.85f);
                px[y * 16 + 12] = wc; px[y * 16 + 13] = shade(wc, 0.85f);
            }
            return true;
        }
        if (name.equals("item/stonecutter")) {
            java.util.Arrays.fill(px, 0);
            BufferedImage side = loadImage("block/stonecutter_side.png");
            BufferedImage saw = loadImage("block/stonecutter_saw.png");
            if (saw != null) {
                for (int y = 2; y <= 8; y++) {
                    for (int x = 1; x < 15; x++) {
                        int sy = Math.min(15, 7 + y);
                        int p = readPixel(saw, x, sy);
                        if (((p >>> 24) & 255) > 128) px[y * 16 + x] = p;
                    }
                }
            }
            for (int y = 8; y <= 15; y++) {
                for (int x = 1; x <= 14; x++) {
                    int p = side != null ? readPixel(side, x, Math.min(15, 7 + (y - 8))) : 0xFF9E9E9E;
                    if (((p >>> 24) & 255) < 128) p = 0xFF9E9E9E;
                    px[y * 16 + x] = p;
                }
            }
            return true;
        }
        if (name.equals("item/lectern")) {
            java.util.Arrays.fill(px, 0);
            BufferedImage top = loadImage("block/lectern_top.png");
            BufferedImage base = loadImage("block/lectern_base.png");
            for (int y = 2; y <= 6; y++) {
                for (int x = 2; x <= 13; x++) {
                    int p = top != null ? readPixel(top, x, y * 2) : 0xFFB88F52;
                    px[y * 16 + x] = p;
                }
            }
            for (int y = 7; y <= 12; y++) {
                for (int x = 5; x <= 10; x++) {
                    int p = base != null ? readPixel(base, x, y) : 0xFF8C6839;
                    px[y * 16 + x] = shade(p, 0.9f);
                }
            }
            for (int y = 13; y <= 14; y++) {
                for (int x = 2; x <= 13; x++) {
                    int p = base != null ? readPixel(base, x, y) : 0xFF7A5A30;
                    px[y * 16 + x] = p;
                }
            }
            return true;
        }
        if (name.equals("item/composter")) {
            java.util.Arrays.fill(px, 0);
            BufferedImage side = loadImage("block/composter_side.png");
            BufferedImage top = loadImage("block/composter_top.png");
            for (int y = 1; y <= 4; y++) {
                for (int x = 2; x <= 13; x++) {
                    int p = top != null ? readPixel(top, x, y + 2) : 0xFF8C6239;
                    if (y >= 2 && y <= 3 && x >= 4 && x <= 11) p = 0xFF5A4024;
                    px[y * 16 + x] = p;
                }
            }
            for (int y = 5; y <= 14; y++) {
                for (int x = 2; x <= 13; x++) {
                    int p = side != null ? readPixel(side, x, (y - 5) * 16 / 10) : 0xFF7A532E;
                    px[y * 16 + x] = p;
                }
            }
            return true;
        }
        // Red Bed crisp 16x16 inventory icon (oak frame + white pillow + red blanket)
        if (name.equals("item/red_bed")) {
            java.util.Arrays.fill(px, 0);
            for (int y = 6; y <= 13; y++) {
                for (int x = 1; x <= 14; x++) {
                    if (y >= 11 && (x <= 2 || x >= 13)) px[y * 16 + x] = 0xFF7B5A32;
                    else if (y == 10 || y == 11) px[y * 16 + x] = 0xFF9C7847;
                    else if (y <= 9 && x <= 5) px[y * 16 + x] = (y == 6) ? 0xFFF2F2F2 : 0xFFDCDCDC;
                    else if (y <= 9) px[y * 16 + x] = (y == 6) ? 0xFFD8302A : 0xFFB2221E;
                }
            }
            return true;
        }
        // Standard block/item PNG lookup
        BufferedImage img = loadImage(name + ".png");
        if (img == null && name.equals("block/short_grass")) img = loadImage("block/grass.png");
        if (img == null && name.equals("item/debug_stick")) img = loadImage("item/stick.png");
        if (img == null && name.equals("item/heavy_core")) {
            BufferedImage hc = loadImage("block/heavy_core.png");
            if (hc != null) {
                BufferedImage cube = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                // Render a crisp 16x16 isometric mini-cube from heavy_core.png (top 8x8 at 0,0; side 8x8 at 0,8)
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        // Isometric diamond centered at (7.5, 8.0), half-width=6, top-h=3, side-h=6
                        float dx = x - 7.5f, dy = y - 5.0f;
                        int argb = 0;
                        // Top face: |dx|/6 + |dy|/3 <= 1
                        if (Math.abs(dx) / 6.2f + Math.abs(dy) / 3.2f <= 1.0f) {
                            float u = (dx / 6.2f + dy / 3.2f) * 0.5f + 0.5f;
                            float v = (dy / 3.2f - dx / 6.2f) * 0.5f + 0.5f;
                            int sx = Math.max(0, Math.min(7, (int) (u * 8f)));
                            int sy = Math.max(0, Math.min(7, (int) (v * 8f)));
                            argb = readPixel(hc, sx, sy);
                        } else if (dx <= 0 && dx >= -6.2f) {
                            float topY = 5.0f + (1.0f + dx / 6.2f) * 3.2f;
                            if (y >= topY && y <= topY + 6.4f) {
                                float u = (dx + 6.2f) / 6.2f;
                                float v = (y - topY) / 6.4f;
                                int sx = Math.max(0, Math.min(7, (int) (u * 8f)));
                                int sy = 8 + Math.max(0, Math.min(7, (int) (v * 8f)));
                                argb = shade(readPixel(hc, sx, sy), 0.84f);
                            }
                        } else if (dx > 0 && dx <= 6.2f) {
                            float topY = 5.0f + (1.0f - dx / 6.2f) * 3.2f;
                            if (y >= topY && y <= topY + 6.4f) {
                                float u = dx / 6.2f;
                                float v = (y - topY) / 6.4f;
                                int sx = Math.max(0, Math.min(7, (int) (u * 8f)));
                                int sy = 8 + Math.max(0, Math.min(7, (int) (v * 8f)));
                                argb = shade(readPixel(hc, sx, sy), 0.66f);
                            }
                        }
                        if ((argb >>> 24) > 0) cube.setRGB(x, y, argb);
                    }
                }
                img = cube;
            }
        }
        if (img == null) return false;
        sample16(img, px);
        // Make water slightly translucent in atlas so water looks clear & refreshing
        if (name.equals("block/water_still")) {
            for (int i = 0; i < 256; i++) px[i] = (0xBE << 24) | (px[i] & 0xFFFFFF);
        }
        // Keep ice crisply frosty while translucent
        if (name.equals("block/ice")) {
            for (int i = 0; i < 256; i++) px[i] = (0xD6 << 24) | (px[i] & 0xFFFFFF);
        }
        // Register vertical animated strip frames (nether_portal, fire, stonecutter_saw, lantern, blast_furnace, smoker, campfire logs)
        boolean water = name.equals("block/water_still"), lava = name.equals("block/lava_still");
        if ((water || lava || name.equals("block/nether_portal") || name.equals("block/fire_0") || name.equals("block/fire_1")
                || name.equals("block/stonecutter_saw") || name.equals("block/lantern") || name.equals("block/soul_lantern")
                || name.equals("block/blast_furnace_front_on") || name.equals("block/smoker_front_on")
                || name.equals("block/campfire_log_lit") || name.equals("block/soul_campfire_log_lit")
                || name.equals("block/kelp") || name.equals("block/kelp_plant"))
                && img.getHeight() >= img.getWidth() * 2) {
            int tileId = idx.get(name);
            int w = img.getWidth();
            int frames = Math.min(64, img.getHeight() / w);
            ByteBuffer[] bufs = new ByteBuffer[frames];
            for (int fr = 0; fr < frames; fr++) {
                ByteBuffer b = BufferUtils.createByteBuffer(16 * 16 * 4);
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        int p = readPixel(img, x * w / 16, fr * w + y * w / 16);
                        int a = (p >>> 24) & 255;
                        if (water) a = 0xBE;
                        if (name.equals("block/nether_portal")) a = Math.max(165, Math.min(220, a));
                        b.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) a);
                    }
                }
                b.flip();
                bufs[fr] = b;
            }
            // The bundled lava strip runs forwards and backwards without repeating the endpoints.
            if (lava && frames > 2) {
                bufs = java.util.Arrays.copyOf(bufs, frames * 2 - 2);
                for (int i = frames; i < bufs.length; i++) bufs[i] = bufs[bufs.length - i];
            }
            float fps = water || lava ? 10f : 18f;
            if (name.equals("block/nether_portal")) fps = 14f;
            else if (name.equals("block/stonecutter_saw")) fps = 12f;
            else if (name.equals("block/lantern") || name.equals("block/soul_lantern")) fps = 4f;
            else if (name.equals("block/blast_furnace_front_on") || name.equals("block/smoker_front_on")) fps = 8f;
            animStrips.add(new AnimStrip(tileId, bufs, fps));
        }
        return true;
    }

    /** Updates animated 16x16 vertical strips (nether_portal.png, fire_0.png) directly inside the GPU atlas! */
    public static void updateAnimations(float timeSec) {
        if (glId == 0 || animStrips.isEmpty()) return;
        boolean bound = false;
        for (AnimStrip a : animStrips) {
            int fr = ((int) (timeSec * a.fps)) % a.frameCount;
            if (fr < 0) fr += a.frameCount;
            if (fr == a.lastFrame) continue;
            a.lastFrame = fr;
            if (!bound) { glBindTexture(GL_TEXTURE_2D, glId); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); bound = true; }
            int ox = (a.tileId % PER) * 16, oy = (a.tileId / PER) * 16;
            glTexSubImage2D(GL_TEXTURE_2D, 0, ox, oy, 16, 16, GL_RGBA, GL_UNSIGNED_BYTE, a.mip0[fr]);
        }
        if (bound && Settings.mipmapLevels > 0) {
            glGenerateMipmap(GL_TEXTURE_2D);
        }
    }

    private static void sample16(BufferedImage img, int[] px) {
        int w = img.getWidth(), h = img.getHeight();
        int side = Math.min(w, h); // top frame of animated vertical strips (water_still, lava_still)
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                px[y * 16 + x] = readPixel(img, x * side / 16, y * side / 16);
    }

    private static void copyRect16(BufferedImage img, int rx, int ry, int rw, int rh, int[] px) {
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                px[y * 16 + x] = readPixel(img, rx + x * rw / 16, ry + y * rh / 16);
    }

    private static void compositePiglinSnout(BufferedImage ent, int[] px) {
        // Snout front face in entity/piglin/piglin.png (64x64) spans (32..35, 2..5), including nostrils & tusks
        for (int y = 8; y <= 15; y++) {
            for (int x = 5; x <= 10; x++) {
                int sx = 32 + (x - 5) * 4 / 6;
                int sy = 2 + (y - 8) * 4 / 8;
                int sp = readPixel(ent, sx, sy);
                if (((sp >>> 24) & 255) > 128) px[y * 16 + x] = sp;
            }
        }
    }

    // ------------------------------------------------------------------ color helpers
    public static int rgb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }
    static int clamp(int v) { return v < 0 ? 0 : Math.min(255, v); }
    public static int shade(int c, float f) {
        int a = c >>> 24;
        int r = clamp((int) (((c >> 16) & 255) * f));
        int g = clamp((int) (((c >> 8) & 255) * f));
        int b = clamp((int) ((c & 255) * f));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    public static int mix(int c1, int c2, float t) {
        int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return rgb(r, g, b);
    }
    public static int tint(int c, int t) {
        int r = ((c >> 16) & 255) * ((t >> 16) & 255) / 255;
        int g = ((c >> 8) & 255) * ((t >> 8) & 255) / 255;
        int b = (c & 255) * (t & 255) / 255;
        return (c & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static void paintFallback(String name, int[] px, Random r) {
        if (name.equals("block/white")) { for (int i = 0; i < 256; i++) px[i] = 0xFFFFFFFF; return; }
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                px[y * 16 + x] = ((x / 8 + y / 8) % 2 == 0) ? 0xFFF800F8 : 0xFF101010;
    }
}
