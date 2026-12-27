package javacraft;

import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Random;

import static org.lwjgl.opengl.GL33.*;

/**
 * High-performance OpenGL 3.3 Core 3D Renderer:
 * - Greedy-meshed textureGrad atlas tiling with animated water/lava & mipmaps
 * - Authentic Minecraft lightmap + Brightness gamma + Dynamic Handheld Light
 * - Seamless periodic GPU-cached clouds from environment/clouds.png (zero stutter!)
 * - Real textured 64x64 Steve (separate head pitch/yaw & body yaw, 3D equipped armor, held item)
 * - Real textured Minecraft mobs (Pig, Cow, Sheep, Chicken, Zombie, Skeleton, Creeper, Spider)
 * - Real 3D pixel-extruded voxel items (cached VBO per item ID) in hand & on ground
 * - Official sun.png & moon_phases.png
 */
public final class Renderer {
    GL.Shader chunkShader, entityShader, lineShader, skyShader;
    GL.Mesh dynMesh, lineMesh, skyMesh, starMesh, fancyCloudsMesh, fastCloudsMesh;
    GL.VB dynVB, lineVB;

    private final Matrix4f proj = new Matrix4f();
    private final Matrix4f view = new Matrix4f();
    final Matrix4f vp = new Matrix4f();
    private final Matrix4f model = new Matrix4f();
    private final Matrix4f tmpM = new Matrix4f();
    private final Vector4f tmpV = new Vector4f();
    private final FrustumIntersection frustum = new FrustumIntersection();

    private final int[] destroyTex = new int[10];
    int whiteTex;
    private int waterTileX, waterTileY;
    private float waterR, waterG, waterB;
    float animTime;
    private final WorldLighting lighting=new WorldLighting();
    int curEntityUseFog;
    private int rainAudioCooldown = 0;
    public int drawnChunks;
    public int cameraMode = 0; // 0=1st person, 1=3rd behind, 2=3rd front

    // Official standalone textures
    Textures.Tex steveTex, sunTex, moonTex, sheepFurTex, critTex, chestTex, enderChestTex, trappedChestTex, bedRedTex, signOakTex, bellBodyTex, turtleArmorTex, endCrystalTex, endCrystalBeamTex, endSkyTex, campfireFireTex, soulCampfireFireTex, shieldTex, rainTex, snowTex, xpOrbTex, elytraTex, tridentTex, minecartTex, windChargeTex, fishingHookTex, armorStandTex, paintBackTex, mapBgTex, mapPlayerTex, itemFrameTex, glowItemFrameTex;
    private final Textures.Tex[] bedTex = new Textures.Tex[16];
    private final Textures.Tex[] shulkerTex = new Textures.Tex[17];
    private final java.util.ArrayList<Chunk> transSort = new java.util.ArrayList<>(512);
    private final java.util.ArrayList<Chunk> visibleChunks = new java.util.ArrayList<>(512);
    private int sortPcx, sortPcz;
    private final Textures.Tex[] mobTex = new Textures.Tex[10];
    private final HashMap<String, Textures.Tex> entityTexCache = new HashMap<>();
    private final Textures.Tex[] armorL1 = new Textures.Tex[6];
    private final Textures.Tex[] armorL2 = new Textures.Tex[6];
    private float currentFov = 70f;
    public final Matrix4f lastViewProj = new Matrix4f();

    // Cached 3D extruded voxel meshes for non-block items / dynamic textures
    private final HashMap<Integer, GL.Mesh> itemMeshes3D = new HashMap<>();
    private final HashMap<Integer, GL.Mesh> tileMeshes3D = new HashMap<>();

    private static final float CLOUD_CELL = 12f;
    private static final int CLOUD_PERIOD_CELLS = 32;
    private static final float CLOUD_PERIOD = CLOUD_CELL * CLOUD_PERIOD_CELLS; // 384 blocks

    public void init() {
        whiteTex = Textures.get("block/white");
        for (int i = 0; i < 10; i++) destroyTex[i] = Textures.get("block/destroy_stage_" + i);
        int wt = Block.tex[Block.WATER][1]; waterTileX = wt % Textures.PER; waterTileY = wt / Textures.PER;
        // A stable distant colour avoids synchronized flashes when the animation frame changes.
        int[] water = Textures.pixels(wt);
        int red = 0, green = 0, blue = 0;
        for (int pixel : water) {
            red += (pixel >> 16) & 255;
            green += (pixel >> 8) & 255;
            blue += pixel & 255;
        }
        float scale = 1f / (255 * water.length);
        waterR = red * scale; waterG = green * scale; waterB = blue * scale;

        steveTex = Textures.loadTex("entity/player/wide/steve.png");
        armorStandTex = Textures.loadTex("entity/armorstand/wood.png");
        paintBackTex = Textures.loadTex("painting/back.png");
        if (paintBackTex != null) {
            glBindTexture(GL_TEXTURE_2D, paintBackTex.id);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
            glBindTexture(GL_TEXTURE_2D, 0);
        }
        mapBgTex = Textures.loadTex("map/map_background.png");
        mapPlayerTex = Textures.loadTex("map/decorations/player.png");
        itemFrameTex = Textures.loadTex("block/item_frame.png");
        glowItemFrameTex = Textures.loadTex("block/glow_item_frame.png");
        elytraTex = Textures.loadTex("entity/elytra.png");
        tridentTex = Textures.loadTex("entity/trident.png");
        minecartTex = Textures.loadTex("entity/minecart.png");
        windChargeTex = Textures.loadTex("entity/projectiles/wind_charge.png");
        sunTex = Textures.loadTex("environment/sun.png");
        moonTex = Textures.loadTex("environment/moon_phases.png");
        sheepFurTex = Textures.loadTex("entity/sheep/sheep_fur.png");
        critTex = Textures.loadTex("particle/critical_hit.png");
        ParticleArt.init();
        chestTex = Textures.loadTex("entity/chest/normal.png");
        enderChestTex = Textures.loadTex("entity/chest/ender.png");
        trappedChestTex = Textures.loadTex("entity/chest/trapped.png");
        fishingHookTex = Textures.loadTex("entity/fishing_hook.png");
        bedRedTex = Textures.loadTex("entity/bed/red.png");
        for (int c = 0; c < 16; c++) bedTex[c] = Textures.loadTex("entity/bed/" + Block.COLOR_KEYS[c] + ".png");
        shulkerTex[0] = Textures.loadTex("entity/shulker/shulker.png");
        for (int c = 0; c < 16; c++) shulkerTex[c + 1] = Textures.loadTex("entity/shulker/shulker_" + Block.COLOR_KEYS[c] + ".png");
        signOakTex = Textures.loadTex("entity/signs/oak.png");
        bellBodyTex = Textures.loadTex("entity/bell/bell_body.png");
        endCrystalTex = Textures.loadTex("entity/end_crystal/end_crystal.png");
        endCrystalBeamTex = Textures.loadTex("entity/end_crystal/end_crystal_beam.png");
        campfireFireTex = Textures.loadTex("block/campfire_fire.png");
        soulCampfireFireTex = Textures.loadTex("block/soul_campfire_fire.png");
        shieldTex = Textures.loadTex("entity/shield_base_nopattern.png");
        rainTex = Textures.loadTex("environment/rain.png");
        snowTex = Textures.loadTex("environment/snow.png");
        xpOrbTex = Textures.loadTex("entity/experience_orb.png");
        if (rainTex != null) {
            glBindTexture(GL_TEXTURE_2D, rainTex.id);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        }
        if (snowTex != null) {
            glBindTexture(GL_TEXTURE_2D, snowTex.id);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        }
        if (endCrystalBeamTex != null) {
            glBindTexture(GL_TEXTURE_2D, endCrystalBeamTex.id);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        }
        endSkyTex = Textures.loadTex("environment/end_sky.png");
        if (endSkyTex != null) {
            glBindTexture(GL_TEXTURE_2D, endSkyTex.id);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        }
        mobTex[Entities.MOB_PIG] = Textures.loadTex("entity/pig/pig.png");
        mobTex[Entities.MOB_COW] = Textures.loadTex("entity/cow/cow.png");
        mobTex[Entities.MOB_SHEEP] = Textures.loadTex("entity/sheep/sheep.png");
        mobTex[Entities.MOB_CHICKEN] = Textures.loadTex("entity/chicken.png");
        mobTex[Entities.MOB_ZOMBIE] = Textures.loadTex("entity/zombie/zombie.png");
        mobTex[Entities.MOB_SKELETON] = Textures.loadTex("entity/skeleton/skeleton.png");
        mobTex[Entities.MOB_CREEPER] = Textures.loadTex("entity/creeper/creeper.png");
        mobTex[Entities.MOB_SPIDER] = Textures.loadTex("entity/spider/spider.png");
        mobTex[Entities.MOB_VILLAGER] = Textures.loadTex("entity/villager/villager.png");
        mobTex[Entities.MOB_ZOMBIE_VILLAGER] = Textures.loadTex("entity/zombie_villager/zombie_villager.png");

        for (int m = 0; m < 6; m++) {
            armorL1[m] = Textures.loadTex("models/armor/" + Item.ARMOR_TEX_MAT[m] + "_layer_1.png");
            armorL2[m] = Textures.loadTex("models/armor/" + Item.ARMOR_TEX_MAT[m] + "_layer_2.png");
        }
        turtleArmorTex = Textures.loadTex("models/armor/turtle_layer_1.png");

        String chunkVS = "#version 330 core\n"
                + "layout(location=0) in vec3 aPos;\n"
                + "layout(location=1) in vec2 aLocalUV;\n"
                + "layout(location=2) in vec2 aTile;\n"
                + "layout(location=3) in vec4 aCol;\n"
                + "layout(location=4) in vec2 aLight;\n"
                + "uniform mat4 uVP;\n"
                + "uniform vec3 uCam;\n"
                + "out vec2 vLocalUV; flat out vec2 vTile; out vec4 vCol; out vec2 vLight; out vec3 vWorldPos; out float vDist;\n"
                + "void main() {\n"
                + "  gl_Position = uVP * vec4(aPos, 1.0);\n"
                + "  vLocalUV = aLocalUV; vTile = aTile; vCol = aCol;\n"
                + "  vLight = clamp(aLight / 240.0, 0.0, 1.0);\n"
                + "  vWorldPos = aPos;\n"
                + "  vDist = length(aPos - uCam);\n"
                + "}\n";

        int tip = Block.tex[Block.KELP][2], stem = Block.texKelpPlant;
        int stillTip = Textures.stillTile(tip), stillStem = Textures.stillTile(stem);
        String chunkFS = "#version 330 core\n"
                + "in vec2 vLocalUV; flat in vec2 vTile; in vec4 vCol; in vec2 vLight; in vec3 vWorldPos; in float vDist;\n"
                + "uniform sampler2D uTex;\n"
                + "uniform float uTileSize, uFogStart, uFogEnd;\n"
                + "uniform float uSun, uBrightness, uHandLight, uNether, uEnd;\n"
                + "uniform vec3 uHandPos, uFogCol, uCam, uWaterMean;\n"
                + "uniform vec2 uWaterTile;\n"
                + "uniform int uCutout, uUseFog;\n"
                + WorldLighting.FRAGMENT
                + "out vec4 frag;\n"
                + "void main() {\n"
                + "  vec2 uv = vLocalUV;\n"
                + "  bool isWater = abs(vTile.x - uWaterTile.x) < 0.5 && abs(vTile.y - uWaterTile.y) < 0.5;\n"
                + "  vec2 wrapped = mix(vec2(0.002), vec2(0.998), fract(uv));\n"
                + "  vec2 atlasUV = (vTile + wrapped) * uTileSize;\n"
                + "  vec2 dx = dFdx(vLocalUV) * uTileSize, dy = dFdy(vLocalUV) * uTileSize;\n"
                + "  vec4 t = textureGrad(uTex, atlasUV, dx, dy);\n"
                + "  int tile = int(vTile.y) * " + Textures.PER + " + int(vTile.x);\n"
                + "  if (vDist > 24.0 && (tile == " + tip + " || tile == " + stem + ")) {\n"
                + "    int id = tile == " + tip + " ? " + stillTip + " : " + stillStem + ";\n"
                + "    vec2 pos = vec2(id % " + Textures.PER + ", id / " + Textures.PER + ");\n"
                + "    vec4 still = textureGrad(uTex, (pos + wrapped) * uTileSize, dx, dy);\n"
                + "    t = mix(t, still, smoothstep(24.0, 48.0, vDist));\n"
                + "  }\n"
                + "  if (uCutout == 1 && t.a < 0.5) discard;\n"
                + "  float skyN = vLight.x;\n"
                + "  float blkN = vLight.y;\n"
                + "  if (uHandLight > 0.5) {\n"
                + "    float hd = length(vWorldPos - uHandPos);\n"
                + "    blkN = max(blkN, clamp((uHandLight - hd) / 14.0, 0.0, 1.0));\n"
                + "  }\n"
                + "  float sLin = pow(skyN, 1.32);\n"
                + "  float sHyp = skyN / (3.0 - 2.0 * skyN);\n"
                + "  float sCurve = mix(sLin, sHyp, 0.45) * uSun;\n"
                + "  float bCurve = blkN / (3.0 - 2.0 * blkN);\n"
                + "  vec3 shadowBounce = mix(vec3(0.84, 0.89, 0.98), vec3(1.0, 0.99, 0.97), skyN);\n"
                + "  vec3 skyCol = mix(vec3(0.52, 0.60, 0.85), vec3(1.0, 0.99, 0.96), uSun) * shadowBounce * sCurve;\n"
                + "  vec3 endAmb = vec3(0.76, 0.73, 0.84) * mix(0.85, 1.22, clamp(uBrightness, 0.0, 1.5));\n"
                + "  vec3 face=normalize(cross(dFdx(vWorldPos),dFdy(vWorldPos)));\n"
                + "  float sunVis=enhanced==1?visibility(face):1.;\n"
                + "  skyCol*=mix(vec3(.48,.57,.72),vec3(1.),sunVis);\n"
                + "  vec3 baseCol = mix(skyCol, endAmb, uEnd);\n"
                + "  vec3 blkCol = vec3(1.0, 0.87, 0.66) * bCurve * 1.18;\n"
                + "  vec3 lit = max(baseCol, blkCol);\n"
                + "  float minAmb = mix(0.08, 0.30, uBrightness);\n"
                + "  vec3 ambCol = mix(vec3(minAmb * 0.94, minAmb * 0.97, minAmb * 1.04), vec3(0.30, 0.14, 0.12) * mix(0.85, 1.35, uBrightness), uNether);\n"
                + "  lit = max(lit, ambCol);\n"
                + "  lit = pow(clamp(lit, 0.0, 1.05), vec3(mix(1.02, 0.68, uBrightness)));\n"
                + "  vec4 c = t * vec4(vCol.rgb * lit, vCol.a);\n"
                // At grazing angles a pixel covers several blocks. Fade submerged cutouts
                // and average the water tile without filtering into neighbouring atlas tiles.
                + "  if (isWater) {\n"
                + "    float farWater = smoothstep(40.0, 120.0, vDist);\n"
                + "    float grazing = 1.0 - smoothstep(0.10, 0.55, (uCam.y-vWorldPos.y)/max(vDist,0.01));\n"
                + "    c.rgb = mix(c.rgb,uWaterMean*vCol.rgb*lit,farWater);\n"
                + "    c.rgb *= vec3(0.76, 0.88, 1.18);\n"
                + "    float cover = max(farWater*grazing, smoothstep(64.0, 144.0, vDist));\n"
                + "    c.a = mix(clamp(c.a * 1.48,0.76,0.87),1.0,cover*step(0.01,uCam.y-vWorldPos.y));\n"
                + "  }\n"
                + "  if(enhanced==1 && isWater && face.y>.65 && uCam.y>vWorldPos.y)c=surface(c.rgb,sunVis);\n"
                + "  if (uUseFog == 1) {\n"
                + "    float f = clamp((vDist - uFogStart) / max(1.0, uFogEnd - uFogStart), 0.0, 1.0);\n"
                + "    c.rgb = mix(c.rgb, uFogCol, f * f);\n"
                + "  }\n"
                + "  frag = c;\n"
                + "}\n";
        chunkShader = new GL.Shader(chunkVS, chunkFS);

        String entVS = "#version 330 core\n"
                + "layout(location=0) in vec3 aPos;\n"
                + "layout(location=1) in vec2 aUV;\n"
                + "layout(location=2) in vec4 aCol;\n"
                + "uniform mat4 uMVP;\n"
                + "uniform vec3 uCam, uOffset;\n"
                + "uniform vec4 uTint;\n"
                + "out vec2 vUV; out vec4 vCol; out float vDist;\n"
                + "void main() {\n"
                + "  vec3 p = aPos + uOffset;\n"
                + "  gl_Position = uMVP * vec4(p, 1.0);\n"
                + "  vUV = aUV; vCol = aCol * uTint; vDist = max(0.0, gl_Position.w);\n"
                + "}\n";
        String entFS = "#version 330 core\n"
                + "in vec2 vUV; in vec4 vCol; in float vDist;\n"
                + "uniform sampler2D uTex;\n"
                + "uniform vec3 uFogCol;\n"
                + "uniform float uFogStart, uFogEnd;\n"
                + "uniform int uUseFog;\n"
                + "out vec4 frag;\n"
                + "void main() {\n"
                + "  vec4 t = texture(uTex, vUV);\n"
                + "  if (t.a < 0.1) discard;\n"
                + "  vec4 c = t * vCol;\n"
                + "  if (uUseFog == 1) {\n"
                + "    float f = clamp((vDist - uFogStart) / max(1.0, uFogEnd - uFogStart), 0.0, 1.0);\n"
                + "    c.rgb = mix(c.rgb, uFogCol, f * f);\n"
                + "  }\n"
                + "  frag = c;\n"
                + "}\n";
        entityShader = new GL.Shader(entVS, entFS);

        String lineVS = "#version 330 core\n"
                + "layout(location=0) in vec3 aPos;\n"
                + "layout(location=1) in vec4 aCol;\n"
                + "uniform mat4 uMVP;\n"
                + "out vec4 vCol;\n"
                + "void main() { gl_Position = uMVP * vec4(aPos, 1.0); gl_PointSize = 2.5; vCol = aCol; }\n";
        String lineFS = "#version 330 core\n"
                + "in vec4 vCol; out vec4 frag;\n"
                + "void main() { frag = vCol; }\n";
        lineShader = new GL.Shader(lineVS, lineFS);

        String skyVS = "#version 330 core\n"
                + "layout(location=0) in vec3 aPos;\n"
                + "uniform mat4 uVP;\n"
                + "out vec3 vDir;\n"
                + "void main() { vDir = normalize(aPos); gl_Position = uVP * vec4(aPos, 1.0); }\n";
        String skyFS = "#version 330 core\n"
                + "in vec3 vDir;\n"
                + "uniform vec3 uZenith, uHorizon, uSunset, uSunDir;\n"
                + "uniform float uSunsetAmt;\n"
                + "out vec4 frag;\n"
                + "void main() {\n"
                + "  float h = clamp(vDir.y, 0.0, 1.0);\n"
                + "  vec3 col = mix(uHorizon, uZenith, pow(h, 0.55));\n"
                + "  float sd = max(0.0, dot(normalize(vDir), normalize(uSunDir)));\n"
                + "  col += uSunset * pow(sd, 4.0) * (1.0 - h) * uSunsetAmt;\n"
                + "  frag = vec4(col, 1.0);\n"
                + "}\n";
        skyShader = new GL.Shader(skyVS, skyFS);

        dynMesh = new GL.Mesh(new int[][]{{3, 0}, {2, 0}, {4, 1}}, true);
        dynVB = new GL.VB(1 << 18);
        lineMesh = new GL.Mesh(new int[][]{{3, 0}, {4, 1}}, false);
        lineVB = new GL.VB(1 << 14);

        buildSkyBox();
        buildStars();
        buildSeamlessCloudMeshes();
    }

    private void buildSkyBox() {
        skyMesh = new GL.Mesh(new int[][]{{3, 0}}, true);
        GL.VB vb = new GL.VB(4096);
        float r = 100f;
        float[][][] faces = {
                {{-r, -r, r}, {r, -r, r}, {r, -r, -r}, {-r, -r, -r}},
                {{-r, r, -r}, {r, r, -r}, {r, r, r}, {-r, r, r}},
                {{-r, r, -r}, {-r, -r, -r}, {r, -r, -r}, {r, r, -r}},
                {{r, r, r}, {r, -r, r}, {-r, -r, r}, {-r, r, r}},
                {{-r, r, r}, {-r, -r, r}, {-r, -r, -r}, {-r, r, -r}},
                {{r, r, -r}, {r, -r, -r}, {r, -r, r}, {r, r, r}},
        };
        for (float[][] f : faces) { for (float[] v : f) vb.f(v[0]).f(v[1]).f(v[2]); vb.verts += 4; }
        skyMesh.upload(vb, true);
        vb.free();
    }

    private void buildStars() {
        starMesh = new GL.Mesh(new int[][]{{3, 0}, {4, 1}}, false);
        GL.VB vb = new GL.VB(1 << 16);
        Random r = new Random(98765);
        // Full 360-degree celestial sphere (not upper hemisphere only!) so stars cover the entire night sky!
        for (int i = 0; i < 1400; i++) {
            double u = r.nextDouble() * 2 - 1, th = r.nextDouble() * Math.PI * 2, s = Math.sqrt(1 - u * u);
            int br = 175 + r.nextInt(80);
            vb.f((float) (s * Math.cos(th) * 90)).f((float) (u * 90)).f((float) (s * Math.sin(th) * 90))
              .b(br).b(br).b(255).b(255);
            vb.verts++;
        }
        starMesh.upload(vb, false);
        vb.free();
    }

    /**
     * Strictly periodic 32x32 cloud pattern repeated across [-384..+384] using official environment/clouds.png.
     * Snapping camera offset modulo CLOUD_PERIOD (384 blocks) is 100% invisible -> ZERO cloud jitter!
     */
    private void buildSeamlessCloudMeshes() {
        boolean[][] grid = new boolean[CLOUD_PERIOD_CELLS][CLOUD_PERIOD_CELLS];
        BufferedImage cImg = Textures.loadImage("environment/clouds.png");
        if (cImg != null) {
            int cw = cImg.getWidth(), ch = cImg.getHeight();
            for (int z = 0; z < CLOUD_PERIOD_CELLS; z++)
                for (int x = 0; x < CLOUD_PERIOD_CELLS; x++)
                    grid[x][z] = ((cImg.getRGB((x * cw / CLOUD_PERIOD_CELLS) % cw, (z * ch / CLOUD_PERIOD_CELLS) % ch) >>> 24) & 255) > 128;
        } else {
            for (int z = 0; z < CLOUD_PERIOD_CELLS; z++)
                for (int x = 0; x < CLOUD_PERIOD_CELLS; x++)
                    grid[x][z] = (Noise.hash2(123456L, x, z) & 7) <= 2;
        }

        float u = Textures.u(whiteTex) + Textures.TS * 0.5f, v = Textures.v(whiteTex) + Textures.TS * 0.5f;
        float thick = 3.8f;

        // Fancy 3D volumetric clouds spanning [-576..+576] (3x3 periodic tiles = 1152 blocks wide -> never disappears!)
        fancyCloudsMesh = new GL.Mesh(new int[][]{{3, 0}, {2, 0}, {4, 1}}, true);
        dynVB.reset();
        int half = CLOUD_PERIOD_CELLS + CLOUD_PERIOD_CELLS / 2; // -48..+47 = 96 cells = 1152 blocks wide!
        for (int gz = -half; gz < half; gz++) {
            int tz = ((gz % CLOUD_PERIOD_CELLS) + CLOUD_PERIOD_CELLS) % CLOUD_PERIOD_CELLS;
            for (int gx = -half; gx < half; gx++) {
                int tx = ((gx % CLOUD_PERIOD_CELLS) + CLOUD_PERIOD_CELLS) % CLOUD_PERIOD_CELLS;
                if (!grid[tx][tz]) continue;
                float x0 = gx * CLOUD_CELL, z0 = gz * CLOUD_CELL;
                boolean nN = grid[tx][(tz + CLOUD_PERIOD_CELLS - 1) % CLOUD_PERIOD_CELLS];
                boolean nS = grid[tx][(tz + 1) % CLOUD_PERIOD_CELLS];
                boolean nW = grid[(tx + CLOUD_PERIOD_CELLS - 1) % CLOUD_PERIOD_CELLS][tz];
                boolean nE = grid[(tx + 1) % CLOUD_PERIOD_CELLS][tz];
                emitCloudCell(x0, 0, z0, CLOUD_CELL, thick, CLOUD_CELL, u, v, !nN, !nS, !nW, !nE);
            }
        }
        fancyCloudsMesh.upload(dynVB, true);

        // Fast 2D flat clouds
        fastCloudsMesh = new GL.Mesh(new int[][]{{3, 0}, {2, 0}, {4, 1}}, true);
        dynVB.reset();
        for (int gz = -half; gz < half; gz++) {
            int tz = ((gz % CLOUD_PERIOD_CELLS) + CLOUD_PERIOD_CELLS) % CLOUD_PERIOD_CELLS;
            for (int gx = -half; gx < half; gx++) {
                int tx = ((gx % CLOUD_PERIOD_CELLS) + CLOUD_PERIOD_CELLS) % CLOUD_PERIOD_CELLS;
                if (!grid[tx][tz]) continue;
                float x0 = gx * CLOUD_CELL, z0 = gz * CLOUD_CELL;
                dynVB.ensure(4 * 24);
                emitV(x0, 0, z0, u, v, 245, 245, 245, 200);
                emitV(x0, 0, z0 + CLOUD_CELL, u, v, 245, 245, 245, 200);
                emitV(x0 + CLOUD_CELL, 0, z0 + CLOUD_CELL, u, v, 245, 245, 245, 200);
                emitV(x0 + CLOUD_CELL, 0, z0, u, v, 245, 245, 245, 200);
                dynVB.verts += 4;
            }
        }
        fastCloudsMesh.upload(dynVB, true);
    }

    private void emitCloudCell(float x, float y, float z, float w, float h, float d, float u, float v,
                               boolean fN, boolean fS, boolean fW, boolean fE) {
        boolean[] show = {true, true, fN, fS, fW, fE};
        int[] cols = {0xBEBEBE, 0xFFFFFF, 0xDCDCDC, 0xDCDCDC, 0xCECECE, 0xCECECE};
        for (int f = 0; f < 6; f++) {
            if (!show[f]) continue;
            int c = cols[f];
            int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            dynVB.ensure(4 * 24);
            for (int i = 0; i < 4; i++) {
                float[] fv = Chunk.FACE_VERTS[f][i];
                emitV(x + fv[0] * w, y + fv[1] * h, z + fv[2] * d, u, v, r, g, b, 215);
            }
            dynVB.verts += 4;
        }
    }

    public void renderTitlePanorama(World world, float timeSec) {
        animTime = timeSec;
        float yaw = timeSec * 0.09f;
        float pitch = -0.14f;
        double camX = world.spawnX, camY = world.spawnY + 14.0, camZ = world.spawnZ;

        float aspect = Math.max(0.1f, Main.width / (float) Main.height);
        proj.identity().perspective((float) Math.toRadians(80f), aspect, 0.1f, 320f);
        view.identity().rotateX(-pitch).rotateY(-yaw);

        renderSkyAndChunks(world, null, null, null, camX, camY, camZ, 0f, 0f, false, false, 7);
    }

    public void renderWorld(World world, Player player, Entities entities, World.RayHit hit, float partial, float dt, boolean showHand) {
        animTime += dt;
        Textures.updateAnimations(animTime);

        double pX = player.prevX + (player.x - player.prevX) * partial;
        double pY = player.prevY + (player.y - player.prevY) * partial;
        double pZ = player.prevZ + (player.z - player.prevZ) * partial;
        float swimLerp = lerp(player.prevSwimAnim, player.swimAnim, partial);
        float eyeOff = (player.gliding || player.proneUnderCeiling) ? 0.40f
                : (player.sittingInVehicle ? 1.20f
                : lerp(lerp(Player.EYE, Player.SNEAK_EYE, player.sneakAnim), 0.40f, swimLerp));
        double eyeX = pX, eyeY = pY + eyeOff, eyeZ = pZ;

        // FOV interpolation (Spyglass + Sprint/Swim + Bow/Crossbow/Trident charge zoom + Portal dizzy warp)
        float drawZoom = 0f;
        if (player.usingBow) drawZoom = Math.min(1f, player.bowUseTicks / 20f) * Settings.fov * 0.15f * Settings.fovEffects;
        else if (player.usingCrossbow) drawZoom = Math.min(1f, player.bowUseTicks / 25f) * Settings.fov * 0.15f * Settings.fovEffects;
        else if (player.usingTrident) drawZoom = Math.min(1f, player.tridentUseTicks / 10f) * Settings.fov * 0.08f * Settings.fovEffects;
        float targetFov = player.usingSpyglass
                ? Math.max(8f, Settings.fov * 0.14f)
                : (Settings.fov + ((Settings.dynamicFov && (player.sprinting || player.swimming)) ? (8f * Settings.fovEffects) : 0f) - drawZoom);
        if (player != null && !player.usingSpyglass) targetFov *= AdaptedMods.zoom;
        if (Math.abs(currentFov - targetFov) > 35f) currentFov = targetFov;
        else currentFov += (targetFov - currentFov) * Math.min(1f, dt * (player.usingSpyglass ? 16f : 10f));
        float dizzy = Math.max(player.portalOverlay, player.nauseaOverlay) * Settings.distortionEffects;
        float portalWarp = dizzy > 0.01f ? (float) Math.sin(animTime * 5.2f) * 9.5f * dizzy : 0f;
        float aspect = Math.max(0.1f, Main.width / (float) Main.height);
        proj.identity().perspective((float) Math.toRadians(Math.max(5f, Math.min(125f, currentFov + portalWarp))), aspect, 0.08f, 650f);

        double camX = eyeX, camY = eyeY, camZ = eyeZ;
        float camYaw = player.yaw, camPitch = player.pitch;

        if (cameraMode != 0) {
            Vector3f dir = player.lookDir();
            float sign = cameraMode == 1 ? -1f : 1f;
            double rdx = dir.x * sign, rdy = dir.y * sign, rdz = dir.z * sign;
            // Compute perpendicular right & up vectors for 9-ray camera box collision sweep (zero wall/ground clipping!)
            Vector3f fwdV = new Vector3f((float) rdx, (float) rdy, (float) rdz).normalize();
            Vector3f upRef = Math.abs(fwdV.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            Vector3f rightV = new Vector3f(fwdV).cross(upRef).normalize();
            Vector3f camUpV = new Vector3f(rightV).cross(fwdV).normalize();
            double dist = 4.0;
            float boxR = 0.16f;
            for (int oy = -1; oy <= 1; oy++) {
                for (int ox = -1; ox <= 1; ox++) {
                    double sx = eyeX + rightV.x * ox * boxR + camUpV.x * oy * boxR;
                    double sy = eyeY + rightV.y * ox * boxR + camUpV.y * oy * boxR;
                    double sz = eyeZ + rightV.z * ox * boxR + camUpV.z * oy * boxR;
                    World.RayHit ch = world.raycast(sx, sy, sz, rdx, rdy, rdz, dist, false, true);
                    if (ch != null && Block.solid[ch.block]) {
                        dist = Math.min(dist, Math.max(0.32, ch.dist - 0.18));
                    }
                }
            }
            camX = eyeX + rdx * dist;
            camY = eyeY + rdy * dist;
            camZ = eyeZ + rdz * dist;
            if (cameraMode == 2) { camYaw = player.yaw + (float) Math.PI; camPitch = -player.pitch; }
        }

        // Smoothly interpolated view bobbing (no 20Hz stair-step jitter!)
        float bobPhase = lerp(player.prevBobPhase, player.bobPhase, partial);
        float bobAmt = lerp(player.prevBobAmount, player.bobAmount, partial);
        view.identity();
        if (cameraMode == 0 && Settings.viewBobbing && bobAmt > 0.001f) {
            view.translate((float) Math.sin(bobPhase) * 0.032f * bobAmt, -(float) Math.abs(Math.cos(bobPhase)) * 0.032f * bobAmt, 0);
            view.rotateZ((float) Math.sin(bobPhase) * 0.007f * bobAmt);
        }
        if (dizzy > 0.01f) {
            view.rotateZ((float) Math.sin(animTime * 4.2f) * 0.09f * dizzy);
        }
        if (!ModContent.hide("hurt") && player.hurtTimer > 0 && Settings.damageTilt > 0.001f) {
            view.rotateZ((float) Math.toRadians(Math.max(0f, player.hurtTimer - partial) * 1.1f * Settings.damageTilt));
        }
        view.rotateX(-camPitch);
        view.rotateY(-camYaw);

        renderSkyAndChunks(world, player, entities, hit, camX, camY, camZ, partial, player.heldLightLevel(),
                player.eyesInWater, player.eyesInLava, World.chunkRadius(Settings.renderDistance));

        if (showHand && Settings.showHand && cameraMode == 0 && world.gameMode != 3) {
            renderHeldItem(player, world, partial);
        }
        if (!ModContent.hide("totem") && player.totemAnimTicks > 0) {
            renderTotemActivation(player, partial);
        }
    }

    private void renderSkyAndChunks(World world, Player player, Entities entities, World.RayHit hit,
                                    double camX, double camY, double camZ, float partial, float handLight,
                                    boolean inWater, boolean inLava, int rd) {
        boolean isNether = world.dimension == 1;
        boolean isEnd = world.dimension == 2;
        float angle = world.dayAngle();
        float sunY = (float) Math.sin(angle), sunX = (float) Math.cos(angle);
        float day = (isNether || isEnd) ? 0f : Math.max(0f, Math.min(1f, sunY * 2.5f + 0.45f));
        float sunsetAmt = (isNether || isEnd) ? 0f : (float) Math.max(0, 1.0 - Math.abs(sunY) * 3.2);

        int camBiome = world.getBiome((int) Math.floor(camX), (int) Math.floor(camZ));
        float zr, zg, zb, hr, hg, hb;
        if (isEnd) {
            zr = 0.03f; zg = 0.015f; zb = 0.06f;
            hr = 0.07f; hg = 0.045f; hb = 0.12f;
        } else if (isNether) {
            if (camBiome == WorldGen.BIOME_WARPED_FOREST) {
                zr = 0.05f; zg = 0.08f; zb = 0.14f;
                hr = 0.10f; hg = 0.08f; hb = 0.18f;
            } else if (camBiome == WorldGen.BIOME_SOUL_SAND_VALLEY) {
                zr = 0.07f; zg = 0.12f; zb = 0.16f;
                hr = 0.12f; hg = 0.21f; hb = 0.26f;
            } else if (camBiome == WorldGen.BIOME_BASALT_DELTAS) {
                zr = 0.18f; zg = 0.16f; zb = 0.19f;
                hr = 0.34f; hg = 0.30f; hb = 0.34f;
            } else if (camBiome == WorldGen.BIOME_CRIMSON_FOREST) {
                zr = 0.18f; zg = 0.02f; zb = 0.02f;
                hr = 0.30f; hg = 0.04f; hb = 0.04f;
            } else {
                zr = 0.14f; zg = 0.02f; zb = 0.02f;
                hr = 0.24f; hg = 0.04f; hb = 0.04f;
            }
        } else {
            zr = lerp(0.03f, 0.36f, day);
            zg = lerp(0.05f, 0.62f, day);
            zb = lerp(0.14f, 0.98f, day);
            hr = Math.min(1f, lerp(0.06f, 0.74f, day) + sunsetAmt * 0.32f * (1f - world.rainLevel));
            hg = Math.min(1f, lerp(0.08f, 0.87f, day) + sunsetAmt * 0.11f * (1f - world.rainLevel));
            hb = Math.max(0.05f, lerp(0.16f, 0.99f, day) - sunsetAmt * 0.16f * (1f - world.rainLevel));
            if (world.rainLevel > 0.001f) {
                float rMix = Math.min(1f, world.rainLevel * 0.72f + world.thunderLevel * 0.22f);
                float zStorm = lerp(0.02f, 0.21f, day), hStorm = lerp(0.04f, 0.29f, day);
                zr = lerp(zr, zStorm, rMix);
                zg = lerp(zg, zStorm * 1.08f, rMix);
                zb = lerp(zb, zStorm * 1.24f, rMix);
                hr = lerp(hr, hStorm, rMix);
                hg = lerp(hg, hStorm * 1.08f, rMix);
                hb = lerp(hb, hStorm * 1.20f, rMix);
                sunsetAmt *= (1f - world.rainLevel);
            }
        }

        float fogR = hr, fogG = hg, fogB = hb;
        float fogEnd = isNether ? Math.min(96f, Math.max(28f, rd * 11f))
                : (isEnd ? Math.max(48f, rd * 15f) : Math.max(28f, rd * 16f - 16f));
        float fogStart = isNether ? fogEnd * 0.20f : (isEnd ? fogEnd * 0.45f : fogEnd * 0.65f);
        if (inWater) { fogR = 0.08f; fogG = 0.24f; fogB = 0.56f; fogStart = 2f; fogEnd = 28f; }
        else if (inLava) { fogR = 0.74f; fogG = 0.18f; fogB = 0.04f; fogStart = 0.5f; fogEnd = 7f; }

        glClearColor(fogR, fogG, fogB, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);

        // 1. Sky dome (crimson/teal fog in Nether, cosmic void + stars in End, full day/night sky in Overworld)
        Matrix4f skyVP = new Matrix4f(proj).mul(view);
        glDepthMask(false);
        glDisable(GL_CULL_FACE);
        skyShader.use();
        skyShader.set("uVP", skyVP);
        skyShader.set("uZenith", zr, zg, zb);
        skyShader.set("uHorizon", hr, hg, hb);
        skyShader.set("uSunset", 1.0f, 0.42f, 0.15f);
        skyShader.set("uSunDir", sunX, sunY, 0.15f);
        skyShader.set("uSunsetAmt", sunsetAmt);
        skyMesh.drawQuads();

        if (isEnd && endSkyTex != null) {
            entityShader.use();
            entityShader.set("uMVP", skyVP);
            entityShader.set("uOffset", 0, 0, 0);
            entityShader.set("uCam", 0, 0, 0);
            entityShader.set("uTint", 0.28f, 0.24f, 0.34f, 1.0f);
            entityShader.seti("uUseFog", 0);
            entityShader.seti("uTex", 0);
            glBindTexture(GL_TEXTURE_2D, endSkyTex.id);
            float r = 100f, uv = 16f;
            float[][][] skyFaces = {
                    {{-r, -r,  r}, { r, -r,  r}, { r, -r, -r}, {-r, -r, -r}},
                    {{-r,  r, -r}, { r,  r, -r}, { r,  r,  r}, {-r,  r,  r}},
                    {{-r,  r, -r}, {-r, -r, -r}, { r, -r, -r}, { r,  r, -r}},
                    {{ r,  r,  r}, { r, -r,  r}, {-r, -r,  r}, {-r,  r,  r}},
                    {{-r,  r,  r}, {-r, -r,  r}, {-r, -r, -r}, {-r,  r, -r}},
                    {{ r,  r, -r}, { r, -r, -r}, { r, -r,  r}, { r,  r,  r}},
            };
            dynVB.reset();
            dynVB.ensure(6 * 4 * 24);
            for (float[][] f : skyFaces) {
                emitV(f[0][0], f[0][1], f[0][2], 0f, 0f, 255, 255, 255, 255);
                emitV(f[1][0], f[1][1], f[1][2], 0f, uv, 255, 255, 255, 255);
                emitV(f[2][0], f[2][1], f[2][2], uv, uv, 255, 255, 255, 255);
                emitV(f[3][0], f[3][1], f[3][2], uv, 0f, 255, 255, 255, 255);
                dynVB.verts += 4;
            }
            dynMesh.upload(dynVB, true);
            dynMesh.drawQuads();
        } else if (!isNether) {
            float starAlpha = Math.max(0f, Math.min(1f, -sunY * 2.5f + 0.2f)) * (1f - world.rainLevel);
            if (starAlpha > 0.02f) {
                glEnable(GL_BLEND);
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                glEnable(GL_PROGRAM_POINT_SIZE);
                lineShader.use();
                lineShader.set("uMVP", new Matrix4f(skyVP).rotateZ(angle * 0.25f));
                starMesh.draw(GL_POINTS);
            }
            if (world.rainLevel < 0.9f) {
                renderCelestials(skyVP, sunX, sunY, (int) ((world.time / 24000L) & 7));
            } else if (starAlpha > 0.02f) {
                glDisable(GL_BLEND);
            }
        }
        glDepthMask(true);

        // Camera transform
        view.translate((float) -camX, (float) -camY, (float) -camZ);
        vp.set(proj).mul(view);
        lastViewProj.set(vp);
        frustum.set(vp);
        RenderAddon addon=RenderAddon.Registry.get();
        if(addon!=null) addon.beginView(frustum);

        // 2. Chunks (Solid -> Cutout)
        float sunBright = world.sunBrightness();
        int pcx = (int) Math.floor(camX) >> 4, pcz = (int) Math.floor(camZ) >> 4;
        int maxDist2 = (rd + 1) * (rd + 1);
        boolean blind = (player != null && player.blindnessTicks > 0);
        if (blind) {
            fogR = 0.03f; fogG = 0.03f; fogB = 0.04f;
            float darkPulse = 1.0f - Settings.darknessPulsing * (0.28f + 0.28f * (float) Math.sin(animTime * 2.4f));
            fogStart = 1.5f; fogEnd = 6.5f * Math.max(0.45f, darkPulse);
        }
        int useFog = (Settings.fog || isNether || isEnd || inWater || inLava || blind) ? 1 : 0;
        float effBright = (player != null && player.nightVisionTicks > 0) ? Math.max(Settings.brightness, 1.45f) : Settings.brightness;

        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        glDisable(GL_BLEND);

        lighting.begin(world,chunkShader,vp,player!=null&&!isNether&&!isEnd&&!inLava&&!inWater&&VisualPacks.lighting(),
                (float)camX,(float)camY,(float)camZ,sunX,sunY,animTime);
        chunkShader.set("zenith",zr,zg,zb);chunkShader.set("horizon",hr,hg,hb);
        chunkShader.set("uVP", vp);
        chunkShader.set("uCam", (float) camX, (float) camY, (float) camZ);
        chunkShader.set("uSun", sunBright);
        chunkShader.set("uBrightness", effBright);
        chunkShader.set("uNether", isNether ? 1f : 0f);
        chunkShader.set("uEnd", isEnd ? 1f : 0f);
        chunkShader.set("uHandPos", player != null ? (float) player.x : (float) camX,
                player != null ? (float) player.eyeY() : (float) camY,
                player != null ? (float) player.z : (float) camZ);
        chunkShader.set("uHandLight", handLight);
        chunkShader.set("uTileSize", Textures.TS);
        glUniform2f(chunkShader.loc("uWaterTile"), waterTileX, waterTileY);
        chunkShader.set("uWaterMean", waterR, waterG, waterB);
        chunkShader.set("uFogCol", fogR, fogG, fogB);
        chunkShader.set("uFogStart", fogStart);
        chunkShader.set("uFogEnd", fogEnd);
        chunkShader.seti("uUseFog", useFog);
        chunkShader.seti("uTex", 0);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);

        visibleChunks.clear();
        boolean anyChests = false, anyShulkers = false, anyHeads = false, anyBeds = false, anySigns = false, anyBells = false, anySculk = false, anyCampfires = false;
        for (Chunk c : world.chunks.values()) {
            int dcx = c.cx - pcx, dcz = c.cz - pcz;
            if (dcx * dcx + dcz * dcz > maxDist2) continue;
            float x0 = c.cx << 4, z0 = c.cz << 4;
            int yMin = Math.min(c.minY, c.maxY);
            if (addon!=null ? !addon.visible(x0,yMin,z0,x0+16,c.maxY+1,z0+16) : !frustum.testAab(x0, yMin, z0, x0 + 16, c.maxY + 1, z0 + 16)) continue;
            visibleChunks.add(c);
            if (c.chestPositions != null && c.chestPositions.length > 0) anyChests = true;
            if (c.shulkerPositions != null && c.shulkerPositions.length > 0) anyShulkers = true;
            if (c.headPositions != null && c.headPositions.length > 0) anyHeads = true;
            if (c.bedPositions != null && c.bedPositions.length > 0) anyBeds = true;
            if (c.signPositions != null && c.signPositions.length > 0) anySigns = true;
            if (c.bellPositions != null && c.bellPositions.length > 0) anyBells = true;
            if (c.sculkSensorPositions != null && c.sculkSensorPositions.length > 0) anySculk = true;
            if (c.campfirePositions != null && c.campfirePositions.length > 0) anyCampfires = true;
        }
        sortPcx = pcx; sortPcz = pcz;
        if(addon!=null) addon.sort(visibleChunks,pcx,pcz);
        else visibleChunks.sort((a, b) -> {
            int dax = a.cx - sortPcx, daz = a.cz - sortPcz;
            int dbx = b.cx - sortPcx, dbz = b.cz - sortPcz;
            return Integer.compare(dax * dax + daz * daz, dbx * dbx + dbz * dbz);
        });

        drawnChunks = 0;
        chunkShader.seti("uCutout", 0);
        for (int i = 0, vn = visibleChunks.size(); i < vn; i++) {
            Chunk c = visibleChunks.get(i);
            if (c.solidMesh != null && c.solidMesh.count > 0) {
                c.solidMesh.drawQuads();
                drawnChunks++;
            }
        }

        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        chunkShader.seti("uCutout", 1);
        for (int i = 0, vn = visibleChunks.size(); i < vn; i++) {
            Chunk c = visibleChunks.get(i);
            if (c.cutoutMesh != null && c.cutoutMesh.count > 0) c.cutoutMesh.drawQuads();
        }

        // 2.5. Animated 3D Hinged Chests, Shulker Boxes, Heads, Beds, Signs (+ 3D text) & Swinging Village Bells
        if (anyChests) renderAnimatedChests(world, partial, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog, pcx, pcz, maxDist2);
        if (anyShulkers) renderAnimatedShulkerBoxes(world, partial, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog);
        if (anyHeads) renderPlacedHeads(world, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog);
        if (anyBeds) renderAnimatedBeds(world, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog, pcx, pcz, maxDist2);
        if (anySigns) renderSigns(world, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog, pcx, pcz, maxDist2);
        if (anyBells) renderAnimatedBells(world, partial, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog, pcx, pcz, maxDist2);
        if (anySculk) renderSculkSensors(world, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog, pcx, pcz, maxDist2);
        if (anyCampfires) renderAnimatedCampfires(world, (float) camX, (float) camY, (float) camZ,
                fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog, pcx, pcz, maxDist2);

        // 3. Textured Steve (in F5), Textured Mobs, 3D Extruded Drops, Particles
        if (entities != null) {
            renderEntities(world, player, entities, partial, (float) camX, (float) camY, (float) camZ,
                    fogR, fogG, fogB, fogStart, fogEnd, sunBright, useFog);
        }

        // 4. Mining cracks (lit by world light -> dark at night!) & tight object-sized target wireframe
        if (hit != null && player != null) {
            if (player.mining && player.mineProgress > 0.02f) {
                renderBreakOverlay(world, player.mineX, player.mineY, player.mineZ, hit, player.mineProgress, sunBright);
            }
            if (hit.block != Block.FIRE) renderBlockOutline(world, hit);
        }

        // 5. Seamless Jitter-Free Clouds (Overworld only!)
        if (!ModContent.hide("clouds") && !isNether && !isEnd && Settings.clouds > 0 && !inWater && !inLava) {
            renderClouds((float) camX, (float) camZ, day, fogR, fogG, fogB, fogEnd, useFog);
        }

        lighting.capture();
        // 6. Translucent water / ice / nether portal (back-to-front sorted chunks with glDepthMask(false))
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        chunkShader.use();
        chunkShader.seti("uCutout", 0);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        for (int i = visibleChunks.size() - 1; i >= 0; i--) {
            Chunk c = visibleChunks.get(i);
            if (c.transMesh != null && c.transMesh.count > 0) c.transMesh.drawQuads();
        }
        glDepthMask(true);
        glDisable(GL_BLEND);

        if (!ModContent.hide("weather") && !isNether && !isEnd && world.rainLevel > 0.01f && !inWater && !inLava) {
            renderWeather(world, (float) camX, (float) camY, (float) camZ, fogR, fogG, fogB, fogStart, fogEnd, useFog);
        }
        if (!Settings.hideLightning && entities != null && !entities.lightningBolts.isEmpty()) {
            renderLightning(entities, (float) camX, (float) camY, (float) camZ);
        }
        renderWorldBorder(world, (float) camX, (float) camY, (float) camZ);
    }

    private void renderCelestials(Matrix4f skyVP, float sunX, float sunY, int moonPhase) {
        entityShader.use();
        entityShader.set("uMVP", skyVP);
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.set("uCam", 0, 0, 0);
        entityShader.set("uTint", 1, 1, 1, 1);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE); // Additive Minecraft sky glow!

        // Sun
        dynVB.reset();
        emitCelestialQuad(sunX * 80f, sunY * 80f, 12f, 13f, 0f, 0f, 1f, 1f);
        dynMesh.upload(dynVB, true);
        glBindTexture(GL_TEXTURE_2D, sunTex != null ? sunTex.id : Textures.glId);
        dynMesh.drawQuads();

        // Moon (phase 0..7 in 4x2 grid of moon_phases.png)
        int mx = moonPhase & 3, my = (moonPhase >> 2) & 1;
        dynVB.reset();
        emitCelestialQuad(-sunX * 80f, -sunY * 80f, -12f, 10f, mx * 0.25f, my * 0.5f, (mx + 1) * 0.25f, (my + 1) * 0.5f);
        dynMesh.upload(dynVB, true);
        glBindTexture(GL_TEXTURE_2D, moonTex != null ? moonTex.id : Textures.glId);
        dynMesh.drawQuads();

        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_BLEND);
    }

    private void emitCelestialQuad(float cx, float cy, float cz, float half, float u0, float v0, float u1, float v1) {
        Vector3f n = new Vector3f(-cx, -cy, -cz).normalize();
        Vector3f up = Math.abs(n.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f right = new Vector3f(n).cross(up).normalize().mul(half);
        Vector3f realUp = new Vector3f(right).cross(n).normalize().mul(half);
        dynVB.ensure(4 * 24);
        emitV(cx - right.x - realUp.x, cy - right.y - realUp.y, cz - right.z - realUp.z, u0, v1, 255, 255, 255, 255);
        emitV(cx - right.x + realUp.x, cy - right.y + realUp.y, cz - right.z + realUp.z, u0, v0, 255, 255, 255, 255);
        emitV(cx + right.x + realUp.x, cy + right.y + realUp.y, cz + right.z + realUp.z, u1, v0, 255, 255, 255, 255);
        emitV(cx + right.x - realUp.x, cy + right.y - realUp.y, cz + right.z - realUp.z, u1, v1, 255, 255, 255, 255);
        dynVB.verts += 4;
    }

    private void renderClouds(float camX, float camZ, float day, float fogR, float fogG, float fogB, float fogEnd, int useFog) {
        double windX = animTime * 1.1;
        // Round (not floor!) modulo CLOUD_PERIOD so player is ALWAYS centered inside the 1152-block cloud sheet!
        float ox = (float) (Math.round((camX + windX) / CLOUD_PERIOD) * CLOUD_PERIOD - windX);
        float oz = (float) (Math.round(camZ / CLOUD_PERIOD) * CLOUD_PERIOD);
        float cLit = lerp(0.24f, 1.0f, day);
        float cy = Settings.cloudHeight;

        entityShader.use();
        entityShader.set("uMVP", vp);
        entityShader.set("uOffset", ox, cy, oz);
        entityShader.set("uCam", camX, cy, camZ);
        entityShader.set("uTint", cLit, cLit, cLit, 1f);
        entityShader.set("uFogCol", fogR, fogG, fogB);
        entityShader.set("uFogStart", Math.max(120f, fogEnd * 0.70f));
        entityShader.set("uFogEnd", Math.max(320f, fogEnd * 1.75f));
        entityShader.seti("uUseFog", useFog);
        entityShader.seti("uTex", 0);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        if (Settings.clouds == 2 && Settings.fancyGraphics) {
            glEnable(GL_CULL_FACE);
            fancyCloudsMesh.drawQuads();
        } else {
            glDisable(GL_CULL_FACE);
            fastCloudsMesh.drawQuads();
        }
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    // ---------------------------------------------------------------- Animated 3D Hinged Chests (Official 64x64 entity/chest/normal.png!)
    private void renderAnimatedChests(World world, float partial,
                                      float camX, float camY, float camZ,
                                      float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                                      float sunBright, int useFog, int pcx, int pcz, int maxDist2) {
        boolean shaderBound = false;

        for (int ci = 0, vn = visibleChunks.size(); ci < vn; ci++) {
            Chunk c = visibleChunks.get(ci);
            int[] locs = c.chestPositions;
            if (locs == null || locs.length == 0) continue;

            if (!shaderBound) {
                shaderBound = true;
                entityShader.use();
                entityShader.set("uMVP", vp);
                entityShader.set("uOffset", 0, 0, 0);
                entityShader.set("uCam", camX, camY, camZ);
                entityShader.set("uFogCol", fogR, fogG, fogB);
                entityShader.set("uFogStart", fogStart);
                entityShader.set("uFogEnd", fogEnd);
                entityShader.seti("uUseFog", useFog);
                entityShader.seti("uTex", 0);
                glBindTexture(GL_TEXTURE_2D, chestTex != null ? chestTex.id : Textures.glId);
                glDisable(GL_CULL_FACE);
            }

            float px = 1f / 16f;
            for (int loc : locs) {
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                int blk = c.blocks[loc] & 0xFFFF;
                if (blk != Block.CHEST && blk != Block.ENDER_CHEST && blk != Block.TRAPPED_CHEST) continue;
                Textures.Tex cTex = blk == Block.ENDER_CHEST ? enderChestTex
                        : (blk == Block.TRAPPED_CHEST ? trappedChestTex : chestTex);
                glBindTexture(GL_TEXTURE_2D, cTex != null ? cTex.id : Textures.glId);
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                int facing = c.meta[loc] & 3; // 0=-Z, 1=+Z, 2=-X, 3=+X
                float rotY = facing == 0 ? 0f : (facing == 1 ? (float) Math.PI : (facing == 2 ? (float) (Math.PI * 0.5) : (float) (-Math.PI * 0.5)));

                World.ChestData cd = blk == Block.ENDER_CHEST
                        ? world.enderChestAnims.get(World.blockKey(wx, ly, wz))
                        : world.chests.get(World.blockKey(wx, ly, wz));
                float open = cd != null ? lerp(cd.prevLidAngle, cd.lidAngle, partial) : 0f;
                float eased = 1f - (1f - open) * (1f - open) * (1f - open);
                float lidRad = eased * (float) (Math.PI * 0.5);

                float lit = entityLit(world, wx + 0.5, ly + 0.5, wz + 0.5, sunBright);
                Matrix4f baseM = new Matrix4f().translate(wx + 0.5f, ly, wz + 0.5f).rotateY(rotY);
                Matrix4f lidM = new Matrix4f(baseM)
                        .translate(0f, 9f * px, 7f * px)
                        .rotateX(lidRad)
                        .translate(0f, -9f * px, -7f * px);

                dynVB.reset();
                // Vanilla Minecraft 1.21.1 64x64 entity/chest/normal.png UV layout (14x14x14 px = 0.875 block, NO duplicate flat latch!)
                // 1. Hollow Base (14x10x14): outer walls, recessed textured bottom (y=2px), 4 inner plank walls & 1px top rims
                int[][] baseOuterUV = {
                        {42, 43, 56, 33}, {14, 43, 28, 33}, {0, 43, 14, 33}, {28, 43, 42, 33}, null, {14, 19, 28, 33}
                };
                emitSheetRectBox(baseM, -7 * px, 0f, -7 * px, 14 * px, 10 * px, 14 * px, 64f, 64f, baseOuterUV, 1f);
                float inv = 1f / 64f;
                // Recessed inner bottom floor (12x12 at y=2px)
                emitQuadM(baseM, 6 * px, 2 * px, 6 * px, 6 * px, 2 * px, -6 * px, -6 * px, 2 * px, -6 * px, -6 * px, 2 * px, 6 * px,
                        29 * inv, 20 * inv, 41 * inv, 32 * inv, 0.72f);
                // 4 textured inner wooden walls (y=2..10 px)
                emitQuadM(baseM, -6 * px, 10 * px, -6 * px, -6 * px, 2 * px, -6 * px, 6 * px, 2 * px, -6 * px, 6 * px, 10 * px, -6 * px,
                        15 * inv, 42 * inv, 27 * inv, 34 * inv, 0.74f);
                emitQuadM(baseM, 6 * px, 10 * px, 6 * px, 6 * px, 2 * px, 6 * px, -6 * px, 2 * px, 6 * px, -6 * px, 10 * px, 6 * px,
                        43 * inv, 42 * inv, 55 * inv, 34 * inv, 0.76f);
                emitQuadM(baseM, -6 * px, 10 * px, 6 * px, -6 * px, 2 * px, 6 * px, -6 * px, 2 * px, -6 * px, -6 * px, 10 * px, -6 * px,
                        29 * inv, 42 * inv, 41 * inv, 34 * inv, 0.68f);
                emitQuadM(baseM, 6 * px, 10 * px, -6 * px, 6 * px, 2 * px, -6 * px, 6 * px, 2 * px, 6 * px, 6 * px, 10 * px, 6 * px,
                        1 * inv, 42 * inv, 13 * inv, 34 * inv, 0.68f);
                // 4 top 1px wood rim strips at y=10px
                emitQuadM(baseM, 7 * px, 10 * px, -6 * px, 7 * px, 10 * px, -7 * px, -7 * px, 10 * px, -7 * px, -7 * px, 10 * px, -6 * px,
                        28 * inv, 19 * inv, 42 * inv, 20 * inv, 0.92f);
                emitQuadM(baseM, 7 * px, 10 * px, 7 * px, 7 * px, 10 * px, 6 * px, -7 * px, 10 * px, 6 * px, -7 * px, 10 * px, 7 * px,
                        28 * inv, 32 * inv, 42 * inv, 33 * inv, 0.92f);
                emitQuadM(baseM, -6 * px, 10 * px, 6 * px, -6 * px, 10 * px, -6 * px, -7 * px, 10 * px, -6 * px, -7 * px, 10 * px, 6 * px,
                        28 * inv, 20 * inv, 29 * inv, 32 * inv, 0.92f);
                emitQuadM(baseM, 7 * px, 10 * px, 6 * px, 7 * px, 10 * px, -6 * px, 6 * px, 10 * px, -6 * px, 6 * px, 10 * px, 6 * px,
                        41 * inv, 20 * inv, 42 * inv, 32 * inv, 0.92f);
                // 2. Hinged Lid (14x5x14): outer oak lid top (28,0) + dark oak interior bottom (14,0) + sides (y=14, h=5)
                emitChestSheetBox(lidM, -7 * px, 9 * px, -7 * px, 14 * px, 5 * px, 14 * px,
                        28, 0, 14, 0, 42, 14, 14, 14, 0, 14, 28, 14, 14, 5, 14);
                // 3. Single 3D Metallic Latch (2x4x1) mapped directly from (0,0) on normal.png, swings UP with lid!
                emitChestSheetBox(lidM, -1 * px, 7 * px, -8 * px, 2 * px, 4 * px, 1 * px,
                        1, 0, 3, 0, 1, 1, 4, 1, 0, 1, 3, 1, 2, 4, 1);

                dynMesh.upload(dynVB, true);
                entityShader.set("uTint", lit, lit, lit, 1f);
                dynMesh.drawQuads();
            }
        }
    }

    /** Emits a box mapped directly from Minecraft 1.15-1.21.1's 64x64 entity/chest/normal.png. */
    private void emitChestSheetBox(Matrix4f m, float x0, float y0, float z0, float sx, float sy, float sz,
                                   int topU, int topV, int botU, int botV,
                                   int frU, int frV, int bkU, int bkV, int ltU, int ltV, int rtU, int rtV,
                                   int pw, int ph, int pd) {
        int[][] uv = {
                {frU, frV + ph, frU + pw, frV},
                {bkU, bkV + ph, bkU + pw, bkV},
                {ltU, ltV + ph, ltU + pd, ltV},
                {rtU, rtV + ph, rtU + pd, rtV},
                {topU, topV, topU + pw, topV + pd},
                {botU, botV, botU + pw, botV + pd}
        };
        emitSheetRectBox(m, x0, y0, z0, sx, sy, sz, 64f, 64f, uv, 1f);
    }

    private void emitSheetRectBox(Matrix4f m, float x0, float y0, float z0, float sx, float sy, float sz,
                                  float tw, float th, int[][] uv, float mul) {
        float x1 = x0 + sx, y1 = y0 + sy, z1 = z0 + sz;
        float iu = 1f / tw, iv = 1f / th;
        if (uv[0] != null) emitQuadM(m, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, uv[0][0] * iu, uv[0][1] * iv, uv[0][2] * iu, uv[0][3] * iv, 0.94f * mul);
        if (uv[1] != null) emitQuadM(m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, uv[1][0] * iu, uv[1][1] * iv, uv[1][2] * iu, uv[1][3] * iv, 0.85f * mul);
        if (uv[2] != null) emitQuadM(m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, uv[2][0] * iu, uv[2][1] * iv, uv[2][2] * iu, uv[2][3] * iv, 0.78f * mul);
        if (uv[3] != null) emitQuadM(m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, uv[3][0] * iu, uv[3][1] * iv, uv[3][2] * iu, uv[3][3] * iv, 0.78f * mul);
        if (uv[4] != null) emitQuadM(m, x1, y1, z1, x1, y1, z0, x0, y1, z0, x0, y1, z1, uv[4][0] * iu, uv[4][1] * iv, uv[4][2] * iu, uv[4][3] * iv, 1.00f * mul);
        if (uv[5] != null) emitQuadM(m, x1, y0, z0, x1, y0, z1, x0, y0, z1, x0, y0, z0, uv[5][0] * iu, uv[5][1] * iv, uv[5][2] * iu, uv[5][3] * iv, 0.65f * mul);
    }

    private void bindEntityPass(float camX, float camY, float camZ,
                                float fogR, float fogG, float fogB, float fogStart, float fogEnd, int useFog, int texId) {
        entityShader.use();
        entityShader.set("uMVP", vp);
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.set("uCam", camX, camY, camZ);
        entityShader.set("uFogCol", fogR, fogG, fogB);
        entityShader.set("uFogStart", fogStart);
        entityShader.set("uFogEnd", fogEnd);
        curEntityUseFog = useFog;
        entityShader.seti("uUseFog", useFog);
        entityShader.seti("uTex", 0);
        glBindTexture(GL_TEXTURE_2D, texId);
        glDisable(GL_CULL_FACE);
    }

    private static float facingRotY(int dir) {
        if (dir == 1) return (float) Math.PI;
        if (dir == 2) return (float) (Math.PI * 0.5);
        if (dir == 3) return (float) (-Math.PI * 0.5);
        return 0f;
    }

    // ---------------------------------------------------------------- Shared 3D Skulls / Heads, Placed Heads & Shulker Boxes
    private Textures.Tex skullTex(int headType) {
        switch (headType) {
            case 0: return getEntityTex("entity/skeleton/wither_skeleton");
            case 1: return getEntityTex("entity/creeper/creeper");
            case 2: return getEntityTex("entity/zombie/zombie");
            case 4: return getEntityTex("entity/piglin/piglin");
            case 5: return getEntityTex("entity/enderdragon/dragon");
            case 6: return steveTex;
            default: return getEntityTex("entity/skeleton/skeleton");
        }
    }

    private void emitSkullModel(Matrix4f sm, int headType, int tw, int th) {
        emitSkullModel(sm, headType, tw, th, 0f);
    }

    private void emitSkullModel(Matrix4f sm, int headType, int tw, int th, float jawAngle) {
        float px = 1f / 16f;
        if (headType == 4) {
            emitUVBox(sm, -5 * px, -4 * px, -4 * px, 10 * px, 8 * px, 8 * px, 0, 0, 10, 8, 8, tw, th);
            emitUVBox(sm, -2 * px, -4 * px, -5 * px, 4 * px, 4 * px, 1 * px, 31, 1, 4, 4, 1, tw, th);
            emitUVBox(new Matrix4f(sm).translate(5 * px, 2 * px, 0f).rotateZ(0.52f),
                    0f, -5 * px, -2 * px, 1 * px, 5 * px, 4 * px, 39, 6, 1, 5, 4, tw, th);
            emitUVBox(new Matrix4f(sm).translate(-5 * px, 2 * px, 0f).rotateZ(-0.52f),
                    -1 * px, -5 * px, -2 * px, 1 * px, 5 * px, 4 * px, 51, 6, 1, 5, 4, tw, th);
        } else if (headType == 5) {
            float dp = 0.75f * px;
            float liftY = 2f * px + Math.max(0f, jawAngle * 4f * dp);
            Matrix4f dm = new Matrix4f(sm).translate(0f, liftY, 0f);
            emitUVBox(dm, -8 * dp, -8 * dp, -8 * dp, 16 * dp, 16 * dp, 16 * dp, 112, 30, 16, 16, 16, tw, th);
            emitUVBox(dm, -6 * dp, -4 * dp, -24 * dp, 12 * dp, 5 * dp, 16 * dp, 176, 44, 12, 5, 16, tw, th);
            emitUVBox(dm, -5 * dp, 1 * dp, -22 * dp, 2 * dp, 2 * dp, 4 * dp, 112, 0, 2, 2, 4, tw, th);
            emitUVBox(dm, 3 * dp, 1 * dp, -22 * dp, 2 * dp, 2 * dp, 4 * dp, 112, 0, 2, 2, 4, tw, th);
            emitUVBox(dm, -5 * dp, 8 * dp, -2 * dp, 2 * dp, 4 * dp, 6 * dp, 0, 0, 2, 4, 6, tw, th);
            emitUVBox(dm, 3 * dp, 8 * dp, -2 * dp, 2 * dp, 4 * dp, 6 * dp, 0, 0, 2, 4, 6, tw, th);
            Matrix4f jawM = new Matrix4f(dm).translate(0f, -4.1f * dp, -8 * dp).rotateX(-jawAngle).translate(0f, 4.1f * dp, 8 * dp);
            emitUVBox(jawM, -6 * dp, -8.1f * dp, -24 * dp, 12 * dp, 4 * dp, 16 * dp, 176, 65, 12, 4, 16, tw, th);
        } else {
            emitUVBox(sm, -4 * px, -4 * px, -4 * px, 8 * px, 8 * px, 8 * px, 0, 0, 8, 8, 8, tw, th);
            if (headType == 6) {
                emitUVBox(sm, -4.25f * px, -4.25f * px, -4.25f * px, 8.5f * px, 8.5f * px, 8.5f * px, 32, 0, 8, 8, 8, tw, th);
            }
        }
    }

    private void drawSkull3D(int headType, float lit, Matrix4f mvp, float scale, float handRotY) {
        Textures.Tex tex = skullTex(headType);
        int tw = tex != null ? tex.w : 64, th = tex != null ? tex.h : 32;
        float sc = headType == 5 ? (scale * 0.72f) : scale;
        Matrix4f sm = new Matrix4f().scale(sc);
        if (headType == 5) sm.translate(0f, -0.05f, 0.25f);
        if (handRotY != 0f) sm.rotateY(handRotY);
        dynVB.reset();
        emitSkullModel(sm, headType, tw, th, headType == 5 ? 0.14f : 0f);
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", mvp);
        entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, tex != null ? tex.id : Textures.glId);
        dynMesh.drawQuads();
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
    }

    private void renderPlacedHeads(World world, float camX, float camY, float camZ,
                                 float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                                 float sunBright, int useFog) {
        boolean shaderBound = false;
        float px = 1f / 16f;
        for (int ci = 0, vn = visibleChunks.size(); ci < vn; ci++) {
            Chunk c = visibleChunks.get(ci);
            int[] locs = c.headPositions;
            if (locs == null || locs.length == 0) continue;
            if (!shaderBound) {
                shaderBound = true;
                bindEntityPass(camX, camY, camZ, fogR, fogG, fogB, fogStart, fogEnd, useFog, Textures.glId);
            }
            for (int loc : locs) {
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                if ((c.blocks[loc] & 0xFFFF) != Block.MOB_HEAD) continue;
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                int meta = c.meta[loc] & 0xFF;
                int headType = meta / 20;
                int orient = meta % 20;
                Textures.Tex tex = skullTex(headType);
                int tw = tex != null ? tex.w : 64, th = tex != null ? tex.h : 32;
                float offWall = headType == 5 ? 6f * px : 4f * px;
                Matrix4f m = new Matrix4f();
                if (orient < 16) {
                    m.translate(wx + 0.5f, ly + 0.25f, wz + 0.5f).rotateY((float) Math.toRadians(orient * 22.5));
                    if (headType == 5) m.translate(0f, 0f, 3f * px);
                } else if (orient == 16) {
                    m.translate(wx + offWall, ly + 0.5f - (headType == 5 ? 2f * px : 0f), wz + 0.5f).rotateY((float) (-Math.PI * 0.5));
                } else if (orient == 17) {
                    m.translate(wx + 1f - offWall, ly + 0.5f - (headType == 5 ? 2f * px : 0f), wz + 0.5f).rotateY((float) (Math.PI * 0.5));
                } else if (orient == 18) {
                    m.translate(wx + 0.5f, ly + 0.5f - (headType == 5 ? 2f * px : 0f), wz + offWall).rotateY((float) Math.PI);
                } else {
                    m.translate(wx + 0.5f, ly + 0.5f - (headType == 5 ? 2f * px : 0f), wz + 1f - offWall);
                }
                float jawAng = 0f;
                if (headType == 5 && world.redstone.isBlockPowered(world, wx, ly, wz)) {
                    jawAng = 0.22f + 0.18f * (float) Math.sin(animTime * 9.0);
                }
                dynVB.reset();
                emitSkullModel(m, headType, tw, th, jawAng);
                dynMesh.upload(dynVB, true);
                float lit = entityLit(world, wx + 0.5, ly + 0.5, wz + 0.5, sunBright);
                entityShader.set("uTint", lit, lit, lit, 1f);
                glBindTexture(GL_TEXTURE_2D, tex != null ? tex.id : Textures.glId);
                dynMesh.drawQuads();
            }
        }
    }

    private void renderAnimatedShulkerBoxes(World world, float partial,
                                            float camX, float camY, float camZ,
                                            float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                                            float sunBright, int useFog) {
        boolean shaderBound = false;
        float px = 1f / 16f;
        for (int ci = 0, vn = visibleChunks.size(); ci < vn; ci++) {
            Chunk c = visibleChunks.get(ci);
            int[] locs = c.shulkerPositions;
            if (locs == null || locs.length == 0) continue;
            if (!shaderBound) {
                shaderBound = true;
                bindEntityPass(camX, camY, camZ, fogR, fogG, fogB, fogStart, fogEnd, useFog, Textures.glId);
            }
            for (int loc : locs) {
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                int blk = c.blocks[loc] & 0xFFFF;
                if (!Block.isShulkerBox(blk)) continue;
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                int dir = c.meta[loc] & 7;
                World.ShulkerData sd = world.getShulker(wx, ly, wz);
                float open = sd != null ? lerp(sd.prevOpenProgress, sd.openProgress, partial) : 0f;

                Matrix4f baseM = new Matrix4f().translate(wx + 0.5f, ly + 0.5f, wz + 0.5f);
                if (dir == 0) baseM.rotateX((float) Math.PI);
                else if (dir == 2) baseM.rotateX((float) (-Math.PI * 0.5));
                else if (dir == 3) baseM.rotateX((float) (Math.PI * 0.5));
                else if (dir == 4) baseM.rotateZ((float) (Math.PI * 0.5));
                else if (dir == 5) baseM.rotateZ((float) (-Math.PI * 0.5));
                baseM.translate(0f, -0.5f, 0f);
                Matrix4f lidM = new Matrix4f(baseM)
                        .translate(0f, open * 0.5f, 0f)
                        .rotateY(open * (float) (Math.PI * 1.5));

                dynVB.reset();
                emitUVBox(baseM, -8 * px, 0f, -8 * px, 1f, 8 * px, 1f, 0, 28, 16, 8, 16, 64, 64);
                emitUVBox(lidM, -8 * px, 4 * px, -8 * px, 1f, 12 * px, 1f, 0, 0, 16, 12, 16, 64, 64);
                dynMesh.upload(dynVB, true);
                Textures.Tex st = shulkerTex[Block.shulkerTexIdx(blk)];
                float lit = entityLit(world, wx + 0.5, ly + 0.5, wz + 0.5, sunBright);
                entityShader.set("uTint", lit, lit, lit, 1f);
                glBindTexture(GL_TEXTURE_2D, st != null ? st.id : Textures.glId);
                dynMesh.drawQuads();
            }
        }
    }

    // ---------------------------------------------------------------- Vanilla 2-block Beds (16 colors in entity/bed/<color>.png 64x64)
    private void renderAnimatedBeds(World world, float camX, float camY, float camZ,
                                    float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                                    float sunBright, int useFog, int pcx, int pcz, int maxDist2) {
        boolean bound = false;
        float px = 1f / 16f;
        for (int ci = 0, vn = visibleChunks.size(); ci < vn; ci++) {
            Chunk c = visibleChunks.get(ci);
            int[] locs = c.bedPositions;
            if (locs == null || locs.length == 0) continue;
            if (!bound) {
                bound = true;
                bindEntityPass(camX, camY, camZ, fogR, fogG, fogB, fogStart, fogEnd, useFog, bedRedTex != null ? bedRedTex.id : Textures.glId);
            }
            for (int loc : locs) {
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                int blk = c.blocks[loc] & 0xFFFF;
                if (!Block.isBed(blk)) continue;
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                int meta = c.meta[loc] & 0xFF;
                boolean isHead = (meta & 4) != 0;
                Matrix4f m = new Matrix4f().translate(wx + 0.5f, ly, wz + 0.5f).rotateY(facingRotY(meta & 3));
                float lit = entityLit(world, wx + 0.5, ly + 0.5, wz + 0.5, sunBright);
                Textures.Tex bt = bedTex[Block.bedColorIdx(blk)];
                if (bt != null) glBindTexture(GL_TEXTURE_2D, bt.id);
                dynVB.reset();
                emitBedHalf(m, isHead, px);
                dynMesh.upload(dynVB, true);
                entityShader.set("uTint", lit, lit, lit, 1f);
                dynMesh.drawQuads();
            }
        }
    }

    private void emitQuadMUV(Matrix4f mat,
                             float x0, float y0, float z0, float u0, float v0,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3, float shade) {
        int c = Math.max(0, Math.min(255, (int) (255 * shade)));
        dynVB.ensure(4 * 24);
        emitMV(mat, x0, y0, z0, u0, v0, c);
        emitMV(mat, x1, y1, z1, u1, v1, c);
        emitMV(mat, x2, y2, z2, u2, v2, c);
        emitMV(mat, x3, y3, z3, u3, v3, c);
        dynVB.verts += 4;
    }

    private void emitBedHalf(Matrix4f m, boolean isHead, float px) {
        float x0 = -8 * px, x1 = 8 * px, y0 = 3 * px, y1 = 9 * px, z0 = -8 * px, z1 = 8 * px;
        float s = 1f / 64f;
        if (isHead) {
            // Top (+Y): pillow at headboard end z0 (v=6), blanket seam at z1 (v=22)
            emitQuadMUV(m, x0, y1, z0, 6 * s, 6 * s, x0, y1, z1, 6 * s, 22 * s, x1, y1, z1, 22 * s, 22 * s, x1, y1, z0, 22 * s, 6 * s, 1.0f);
            // Bottom (-Y)
            emitQuadMUV(m, x0, y0, z1, 28 * s, 22 * s, x0, y0, z0, 28 * s, 6 * s, x1, y0, z0, 44 * s, 6 * s, x1, y0, z1, 44 * s, 22 * s, 0.65f);
            // Headboard (-Z): v=6 top pillow rim, v=0 bottom wood trim
            emitQuadMUV(m, x1, y1, z0, 6 * s, 6 * s, x1, y0, z0, 6 * s, 0 * s, x0, y0, z0, 22 * s, 0 * s, x0, y1, z0, 22 * s, 6 * s, 0.94f);
            // Left (-X) & Right (+X) sides: texture stores height along U (0..6 & 22..28) and length along V (6..22)
            emitQuadMUV(m, x0, y1, z0, 6 * s, 6 * s, x0, y0, z0, 0 * s, 6 * s, x0, y0, z1, 0 * s, 22 * s, x0, y1, z1, 6 * s, 22 * s, 0.80f);
            emitQuadMUV(m, x1, y1, z1, 22 * s, 22 * s, x1, y0, z1, 28 * s, 22 * s, x1, y0, z0, 28 * s, 6 * s, x1, y1, z0, 22 * s, 6 * s, 0.80f);
            int[][] legL = {{50, 3, 53, 6}, {56, 3, 59, 6}, {53, 3, 56, 6}, {59, 3, 62, 6}, {53, 0, 56, 3}, {56, 0, 59, 3}};
            int[][] legR = {{50, 9, 53, 12}, {56, 9, 59, 12}, {53, 9, 56, 12}, {59, 9, 62, 12}, {53, 6, 56, 9}, {56, 6, 59, 9}};
            emitSheetRectBox(m, -8 * px, 0, -8 * px, 3 * px, 3 * px, 3 * px, 64f, 64f, legL, 0.9f);
            emitSheetRectBox(m, 5 * px, 0, -8 * px, 3 * px, 3 * px, 3 * px, 64f, 64f, legR, 0.9f);
        } else {
            // Top (+Y): blanket from z0 (v=28 seam) to z1 (v=44 footboard)
            emitQuadMUV(m, x0, y1, z0, 6 * s, 28 * s, x0, y1, z1, 6 * s, 44 * s, x1, y1, z1, 22 * s, 44 * s, x1, y1, z0, 22 * s, 28 * s, 1.0f);
            // Bottom (-Y)
            emitQuadMUV(m, x0, y0, z1, 28 * s, 44 * s, x0, y0, z0, 28 * s, 28 * s, x1, y0, z0, 44 * s, 28 * s, x1, y0, z1, 44 * s, 44 * s, 0.65f);
            // Footboard (+Z): v=28 top blanket edge, v=22 bottom wood trim
            emitQuadMUV(m, x0, y1, z1, 22 * s, 28 * s, x0, y0, z1, 22 * s, 22 * s, x1, y0, z1, 38 * s, 22 * s, x1, y1, z1, 38 * s, 28 * s, 0.88f);
            // Left (-X) & Right (+X) sides: U=(0..6 / 22..28) across height, V=(28..44) along Z
            emitQuadMUV(m, x0, y1, z0, 6 * s, 28 * s, x0, y0, z0, 0 * s, 28 * s, x0, y0, z1, 0 * s, 44 * s, x0, y1, z1, 6 * s, 44 * s, 0.80f);
            emitQuadMUV(m, x1, y1, z1, 22 * s, 44 * s, x1, y0, z1, 28 * s, 44 * s, x1, y0, z0, 28 * s, 28 * s, x1, y1, z0, 22 * s, 28 * s, 0.80f);
            int[][] legL = {{50, 15, 53, 18}, {56, 15, 59, 18}, {53, 15, 56, 18}, {59, 15, 62, 18}, {53, 12, 56, 15}, {56, 12, 59, 15}};
            int[][] legR = {{50, 21, 53, 24}, {56, 21, 59, 24}, {53, 21, 56, 24}, {59, 21, 62, 24}, {53, 18, 56, 21}, {56, 18, 59, 21}};
            emitSheetRectBox(m, -8 * px, 0, 5 * px, 3 * px, 3 * px, 3 * px, 64f, 64f, legL, 0.9f);
            emitSheetRectBox(m, 5 * px, 0, 5 * px, 3 * px, 3 * px, 3 * px, 64f, 64f, legR, 0.9f);
        }
    }

    // ---------------------------------------------------------------- Vanilla 3D Signs + 4-line 3D Text (entity/signs/oak.png 64x32)
    private void renderSigns(World world, float camX, float camY, float camZ,
                             float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                             float sunBright, int useFog, int pcx, int pcz, int maxDist2) {
        boolean bound = false;
        float px = 1f / 16f;
        int[][] boardUV = {
                {2, 2, 26, 14}, {28, 2, 52, 14}, {0, 2, 2, 14}, {26, 2, 28, 14}, {2, 0, 26, 2}, {26, 0, 50, 2}
        };
        int[][] postUV = {
                {2, 16, 4, 30}, {6, 16, 8, 30}, {0, 16, 2, 30}, {4, 16, 6, 30}, {2, 14, 4, 16}, {4, 14, 6, 16}
        };
        for (int vci = 0, vn = visibleChunks.size(); vci < vn; vci++) {
            Chunk c = visibleChunks.get(vci);
            int[] locs = c.signPositions;
            if (locs == null || locs.length == 0) continue;
            if (!bound) {
                bound = true;
                bindEntityPass(camX, camY, camZ, fogR, fogG, fogB, fogStart, fogEnd, useFog, signOakTex != null ? signOakTex.id : Textures.glId);
            }
            for (int loc : locs) {
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                int signId=c.blocks[loc] & 0xFFFF;
                if (!Block.isSign(signId)) continue;
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                int meta = c.meta[loc] & 0xFF;
                boolean wall = (meta & 4) != 0;
                boolean glow = (meta & 8) != 0;
                Matrix4f m = new Matrix4f().translate(wx + 0.5f, ly, wz + 0.5f).rotateY(facingRotY(meta & 3));
                float lit = entityLit(world, wx + 0.5, ly + 0.5, wz + 0.5, sunBright);

                String species=Block.key[signId].replace("_hanging_sign","").replace("_sign","");
                Textures.Tex board = Textures.loadTex("entity/signs/"+species+".png");
                glBindTexture(GL_TEXTURE_2D, board != null ? board.id : Textures.glId);
                dynVB.reset();
                float boardY = wall || Variants.hanging(signId) ? 4 * px : 8 * px;
                float boardZ = wall ? 6 * px : -1 * px;
                if (!wall) emitSheetRectBox(m, -1 * px, Variants.hanging(signId)?12*px:0f, -1 * px, 2 * px, Variants.hanging(signId)?4*px:8*px, 2 * px, 64f, 32f, postUV, 0.92f);
                emitSheetRectBox(m, -0.5f, boardY, boardZ, 1.0f, 8 * px, 2 * px, 64f, 32f, boardUV, 1.0f);
                dynMesh.upload(dynVB, true);
                entityShader.set("uTint", lit, lit, lit, 1f);
                dynMesh.drawQuads();

                // Render 4 lines of 3D text on front face (-Z) of the sign board
                World.SignData sd = world.signs.get(World.blockKey(wx, ly, wz));
                if (sd != null) {
                    boolean any = false;
                    for (int li = 0; li < 4; li++) if (sd.lines[li] != null && !sd.lines[li].isEmpty()) { any = true; break; }
                    if (any) {
                        glBindTexture(GL_TEXTURE_2D, Font.atlasTexId());
                        dynVB.reset();
                        float textZ = boardZ - 0.003f;
                        float chScale = 0.0115f;
                        for (int li = 0; li < 4; li++) {
                            String ln = sd.lines[li];
                            if (ln == null || ln.isEmpty()) continue;
                            float lineW = Font.width(ln, chScale);
                            float curX = -lineW * 0.5f;
                            float topY = boardY + 7.2f * px - li * (1.72f * px);
                            for (int ci = 0; ci < ln.length(); ci++) {
                                float[] g = Font.glyphInfo(ln.charAt(ci));
                                if (g == null || g[4] == 0) { curX += (g != null ? g[6] : 4) * chScale; continue; }
                                float gw = g[4] * chScale, gh = g[5] * chScale;
                                float yOff = g[5] > 8 ? 1.5f * chScale : 0f;
                                // On -Z face viewed from -Z, +X is viewer's LEFT and -X is viewer's RIGHT
                                float xL = -curX, xR = -(curX + gw);
                                float yT = topY + yOff, yB = topY + yOff - gh;
                                dynVB.ensure(4 * 24);
                                emitTextV(m, xL, yT, textZ, g[0], g[1], glow ? 255 : 24, glow ? 248 : 16, glow ? 205 : 10);
                                emitTextV(m, xL, yB, textZ, g[0], g[3], glow ? 255 : 24, glow ? 248 : 16, glow ? 205 : 10);
                                emitTextV(m, xR, yB, textZ, g[2], g[3], glow ? 255 : 24, glow ? 248 : 16, glow ? 205 : 10);
                                emitTextV(m, xR, yT, textZ, g[2], g[1], glow ? 255 : 24, glow ? 248 : 16, glow ? 205 : 10);
                                dynVB.verts += 4;
                                curX += g[6] * chScale;
                            }
                        }
                        if (dynVB.verts > 0) {
                            dynMesh.upload(dynVB, true);
                            entityShader.set("uTint", lit, lit, lit, 1f);
                            dynMesh.drawQuads();
                        }
                    }
                }
            }
        }
    }

    private void emitTextV(Matrix4f mat, float x, float y, float z, float u, float v, int r, int g, int b) {
        tmpV.set(x, y, z, 1f).mul(mat);
        dynVB.f(tmpV.x).f(tmpV.y).f(tmpV.z).f(u).f(v).b(r).b(g).b(b).b(255);
    }

    // ---------------------------------------------------------------- Dynamic Swinging Village Bells (entity/bell/bell_body.png 32x32)
    private void renderAnimatedBells(World world, float partial, float camX, float camY, float camZ,
                                     float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                                     float sunBright, int useFog, int pcx, int pcz, int maxDist2) {
        boolean bound = false;
        float px = 1f / 16f;
        // Upper body (6x7x6 px): top(6,0..6) has brown hanger lug, sides(6..13) have dark rim at v=12? Let's map v0..v1 with top at v=6 and flared rim at v=13
        int[][] upperUV = {
                {6, 6, 12, 13}, {18, 6, 24, 13}, {12, 6, 18, 13}, {0, 6, 6, 13}, {6, 0, 12, 6}, {12, 0, 18, 6}
        };
        // Skirt rim (8x2x8 px): top rim {8,13,16,21}, bottom hollow+clapper {16,13,24,21}, sides {..21..23}
        int[][] skirtUV = {
                {8, 21, 16, 23}, {24, 21, 32, 23}, {16, 21, 24, 23}, {0, 21, 8, 23}, {8, 13, 16, 21}, {16, 13, 24, 21}
        };
        for (int ci = 0, vn = visibleChunks.size(); ci < vn; ci++) {
            Chunk c = visibleChunks.get(ci);
            int[] locs = c.bellPositions;
            if (locs == null || locs.length == 0) continue;
            if (!bound) {
                bound = true;
                bindEntityPass(camX, camY, camZ, fogR, fogG, fogB, fogStart, fogEnd, useFog, bellBodyTex != null ? bellBodyTex.id : Textures.glId);
            }
            for (int loc : locs) {
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                if ((c.blocks[loc] & 0xFFFF) != Block.BELL) continue;
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                int dir = c.meta[loc] & 3;
                World.BellData bd = world.bells.get(World.blockKey(wx, ly, wz));
                float swing = 0f;
                if (bd != null && bd.ringTicks > 0) {
                    float t = (50 - bd.ringTicks) + partial;
                    swing = (float) (Math.sin(t * Math.PI / 4.2) * Math.exp(-t * 0.055) * 0.62);
                }
                Matrix4f m = new Matrix4f().translate(wx + 0.5f, ly + 13.5f * px, wz + 0.5f)
                        .rotateY(facingRotY(dir))
                        .rotateX(swing);
                float lit = entityLit(world, wx + 0.5, ly + 0.5, wz + 0.5, sunBright);
                dynVB.reset();
                emitSheetRectBox(m, -3 * px, -7.5f * px, -3 * px, 6 * px, 7 * px, 6 * px, 32f, 32f, upperUV, 1f);
                emitSheetRectBox(m, -4 * px, -9.5f * px, -4 * px, 8 * px, 2 * px, 8 * px, 32f, 32f, skirtUV, 0.96f);
                dynMesh.upload(dynVB, true);
                entityShader.set("uTint", lit, lit, lit, 1f);
                dynMesh.drawQuads();
            }
        }
    }

    // ---------------------------------------------------------------- Dynamic Wiggling Sculk Sensor Tendrils
    private void renderSculkSensors(World world, float camX, float camY, float camZ,
                                    float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                                    float sunBright, int useFog, int pcx, int pcz, int maxDist2) {
        boolean bound = false;
        float px = 1f / 16f;
        float[][] tendrilPos = {
                {3f, 3f, (float) (Math.PI * 0.25)},
                {13f, 3f, (float) (-Math.PI * 0.25)},
                {13f, 13f, (float) (Math.PI * 0.25)},
                {3f, 13f, (float) (-Math.PI * 0.25)}
        };
        for (int ci = 0, vn = visibleChunks.size(); ci < vn; ci++) {
            Chunk c = visibleChunks.get(ci);
            int[] locs = c.sculkSensorPositions;
            if (locs == null || locs.length == 0) continue;
            if (!bound) {
                bound = true;
                bindEntityPass(camX, camY, camZ, fogR, fogG, fogB, fogStart, fogEnd, useFog, Textures.glId);
                glDisable(GL_CULL_FACE);
            }
            for (int loc : locs) {
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                if (!Variants.sensor(c.blocks[loc] & 0xFFFF)) continue;
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                boolean active = world.sculkSensorTimers.getOrDefault(World.blockKey(wx, ly, wz), 0) > 0
                        || (c.meta[loc] & 1) != 0;
                int tid = active ? Block.texSculkTendrilActive : Block.texSculkTendrilInactive;
                float u0 = Textures.u(tid) + Textures.TS * (4f / 16f);
                float u1 = Textures.u(tid) + Textures.TS * (12f / 16f);
                float v0 = Textures.v(tid) + Textures.TS * (8f / 16f);
                float v1 = Textures.v(tid) + Textures.TS * 0.999f;
                float lit = active ? 1.0f : entityLit(world, wx + 0.5, ly + 0.7, wz + 0.5, sunBright);
                dynVB.reset();
                for (int i = 0; i < 4; i++) {
                    float[] tp = tendrilPos[i];
                    float wiggle = active
                            ? (float) Math.sin(animTime * 22.0 + i * 1.57) * 0.42f
                            : (float) Math.sin(animTime * 2.4 + wx * 0.7 + wz * 1.1 + i) * 0.06f;
                    Matrix4f m = new Matrix4f()
                            .translate(wx + tp[0] * px, ly + 8f * px, wz + tp[1] * px)
                            .rotateY(tp[2])
                            .rotateX(wiggle);
                    emitQuadM(m, -4f * px, 8f * px, 0f, -4f * px, 0f, 0f, 4f * px, 0f, 0f, 4f * px, 8f * px, 0f,
                            u0, v0, u1, v1, 1.0f);
                }
                dynMesh.upload(dynVB, true);
                entityShader.set("uTint", lit, lit, lit, 1f);
                dynMesh.drawQuads();
            }
        }
    }

    // ---------------------------------------------------------------- Dynamic Animated Campfire Flames (16x128 multi-frame sprites)
    private void renderAnimatedCampfires(World world, float camX, float camY, float camZ,
                                         float fogR, float fogG, float fogB, float fogStart, float fogEnd,
                                         float sunBright, int useFog, int pcx, int pcz, int maxDist2) {
        if (campfireFireTex == null && soulCampfireFireTex == null) return;
        boolean bound = false;
        int boundTexId = -1;
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        for (int ci = 0, vn = visibleChunks.size(); ci < vn; ci++) {
            Chunk c = visibleChunks.get(ci);
            int[] locs = c.campfirePositions;
            if (locs == null || locs.length == 0) continue;
            if (!bound) {
                bound = true;
                entityShader.use();
                entityShader.set("uMVP", vp);
                entityShader.set("uOffset", 0, 0, 0);
                entityShader.set("uCam", camX, camY, camZ);
                entityShader.set("uFogCol", fogR, fogG, fogB);
                entityShader.set("uFogStart", fogStart);
                entityShader.set("uFogEnd", fogEnd);
                entityShader.seti("uUseFog", useFog);
                entityShader.seti("uTex", 0);
                entityShader.set("uTint", 1f, 1f, 1f, 1f);
                glDisable(GL_CULL_FACE);
            }
            for (int loc : locs) {
                int blk = c.blocks[loc] & 0xFFFF;
                if (blk != Block.CAMPFIRE && blk != Block.SOUL_CAMPFIRE) continue;
                if ((c.meta[loc] & 4) != 0) continue; // extinguished
                Textures.Tex fTex = (blk == Block.SOUL_CAMPFIRE && soulCampfireFireTex != null) ? soulCampfireFireTex : campfireFireTex;
                if (fTex == null) continue;
                if (fTex.id != boundTexId) {
                    boundTexId = fTex.id;
                    glBindTexture(GL_TEXTURE_2D, boundTexId);
                }
                int lx = loc & 15, lz = (loc >> 4) & 15, ly = (loc >> 8) + Chunk.MIN_Y;
                int wx = (c.cx << 4) + lx, wz = (c.cz << 4) + lz;
                int frames = Math.max(1, fTex.h / Math.max(1, fTex.w));
                int fr = Math.floorMod((int) (animTime * 14.0f) + wx * 7 + wz * 13, frames);
                float v0 = fr / (float) frames, v1 = (fr + 1) / (float) frames;
                float y0 = ly + 1f / 16f, y1 = ly + 17f / 16f;
                dynVB.reset();
                dynVB.ensure(8 * 24);
                emitV(wx + 0.08f, y1, wz + 0.08f, 0f, v0, 255, 255, 255, 255);
                emitV(wx + 0.08f, y0, wz + 0.08f, 0f, v1, 255, 255, 255, 255);
                emitV(wx + 0.92f, y0, wz + 0.92f, 1f, v1, 255, 255, 255, 255);
                emitV(wx + 0.92f, y1, wz + 0.92f, 1f, v0, 255, 255, 255, 255);

                emitV(wx + 0.08f, y1, wz + 0.92f, 0f, v0, 255, 255, 255, 255);
                emitV(wx + 0.08f, y0, wz + 0.92f, 0f, v1, 255, 255, 255, 255);
                emitV(wx + 0.92f, y0, wz + 0.08f, 1f, v1, 255, 255, 255, 255);
                emitV(wx + 0.92f, y1, wz + 0.08f, 1f, v0, 255, 255, 255, 255);
                dynVB.verts += 8;
                dynMesh.upload(dynVB, true);
                dynMesh.drawQuads();
            }
        }
        glDisable(GL_BLEND);
    }

    Matrix4f billboardMatrix(float px, float py, float pz, float sc) {
        Matrix4f m = new Matrix4f().translate(px, py, pz);
        m.m00(view.m00() * sc); m.m01(view.m10() * sc); m.m02(view.m20() * sc);
        m.m10(view.m01() * sc); m.m11(view.m11() * sc); m.m12(view.m21() * sc);
        m.m20(view.m02() * sc); m.m21(view.m12() * sc); m.m22(view.m22() * sc);
        return m;
    }

    Textures.Tex getEntityTex(String pathWithoutPng) {
        return entityTexCache.computeIfAbsent(pathWithoutPng, p -> {
            Textures.Tex t = Textures.loadTex(p + ".png");
            return t != null ? t : steveTex;
        });
    }

    // ---------------------------------------------------------------- Entities, Textured Steve & Mobs, 3D Drops
    float entityLit(World w, double x, double y, double z, float sunBright) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        float sky = w.getSkyLight(bx, by, bz) / 15f * sunBright;
        float blk = w.getBlockLight(bx, by, bz) / 15f;
        float v = Math.max(sky, blk);
        float amb = lerp(0.16f, 0.36f, Settings.brightness);
        return Math.max(amb, Math.min(1f, v * 0.85f + 0.18f));
    }

    public float[] projectToScreen(double wx, double wy, double wz, float gw, float gh) {
        tmpV.set((float) wx, (float) wy, (float) wz, 1f).mul(lastViewProj);
        if (tmpV.w <= 0.05f) return null;
        float ndcX = tmpV.x / tmpV.w;
        float ndcY = tmpV.y / tmpV.w;
        if (ndcX < -1.1f || ndcX > 1.1f || ndcY < -1.1f || ndcY > 1.1f) return null;
        return new float[]{(ndcX * 0.5f + 0.5f) * gw, (0.5f - ndcY * 0.5f) * gh};
    }

    public void renderRemotePlayers(World world, Net net, float partial, double camX, double camY, double camZ, float sunBright) {
        if (net == null || !net.isActive() || net.remotePlayers.isEmpty()) return;
        entityShader.use();
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.set("uCam", (float) camX, (float) camY, (float) camZ);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);
        glDisable(GL_CULL_FACE);

        float sc = 1.80f / 32f;
        for (Net.RemotePlayer rp : net.remotePlayers.values()) {
            double rx = rp.prevX + (rp.x - rp.prevX) * partial;
            double ry = rp.prevY + (rp.y - rp.prevY) * partial;
            double rz = rp.prevZ + (rp.z - rp.prevZ) * partial;
            float lit = entityLit(world, rx, ry + 1.0, rz, sunBright);
            float walkPh = lerp(rp.prevWalkPhase, rp.walkPhase, partial);
            float walkAmt = lerp(rp.prevWalkAmount, rp.walkAmount, partial);
            float walkSw = (float) Math.sin(walkPh) * 1.05f * walkAmt;
            float punchSw = (float) Math.sin(rp.swingAnim * Math.PI) * 1.25f;
            float sneak = rp.sneaking ? 1f : 0f;
            float sneakTilt = -0.46f * sneak;
            float headRelYaw = wrapAngle(rp.yaw - rp.bodyYaw);

            Matrix4f root = new Matrix4f().translate((float) rx, (float) ry, (float) rz).rotateY(rp.bodyYaw);
            if (rp.gliding || rp.swimming) {
                float pitchPose = -(float) (Math.PI * 0.5) + rp.pitch;
                root.translate(0, 0.32f, 0).rotateX(pitchPose).translate(0, -16 * sc, 0);
            }
            float cosT = (float) Math.cos(sneakTilt), sinT = (float) Math.sin(sneakTilt);
            float shoulderY = 12 * sc + 12 * sc * cosT, shoulderZ = 12 * sc * sinT;
            float armY = 12 * sc + 10 * sc * cosT, armZ = 10 * sc * sinT;

            Matrix4f mHead = new Matrix4f(root).translate(0, shoulderY, shoulderZ).rotateY(headRelYaw).rotateX(rp.pitch);
            Matrix4f mBody = new Matrix4f(root).translate(0, 12 * sc, 0).rotateX(sneakTilt).translate(0, 12 * sc, 0);
            Matrix4f mRArm = new Matrix4f(root).translate(6.14f * sc, armY, armZ).rotateX(walkSw * 0.88f + punchSw - 0.30f * sneak).rotateZ(0.032f);
            Matrix4f mLArm = new Matrix4f(root).translate(-6.14f * sc, armY, armZ).rotateX(-walkSw * 0.88f - 0.30f * sneak).rotateZ(-0.032f);
            Matrix4f mRLeg = new Matrix4f(root).translate(2 * sc, 12 * sc, 0).rotateX(-walkSw);
            Matrix4f mLLeg = new Matrix4f(root).translate(-2 * sc, 12 * sc, 0).rotateX(walkSw);

            dynVB.reset();
            emitUVBox(mHead, -4 * sc, 0, -4 * sc, 8 * sc, 8 * sc, 8 * sc, 0, 0, 8, 8, 8, 64, 64);
            emitUVBox(mHead, -4.3f * sc, -0.3f * sc, -4.3f * sc, 8.6f * sc, 8.6f * sc, 8.6f * sc, 32, 0, 8, 8, 8, 64, 64);
            emitUVBox(mBody, -4 * sc, -12 * sc, -2 * sc, 8 * sc, 12 * sc, 4 * sc, 16, 16, 8, 12, 4, 64, 64);
            emitUVBox(mRArm, -2 * sc, -10 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 40, 16, 4, 12, 4, 64, 64);
            emitUVBox(mLArm, -2 * sc, -10 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 32, 48, 4, 12, 4, 64, 64);
            emitUVBox(mRLeg, -2 * sc, -12 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 0, 16, 4, 12, 4, 64, 64);
            emitUVBox(mLLeg, -2 * sc, -12 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 16, 48, 4, 12, 4, 64, 64);
            dynMesh.upload(dynVB, true);
            boolean hurt = rp.hurtTimer > 0;
            entityShader.set("uMVP", vp);
            entityShader.set("uTint", lit, hurt ? lit * 0.45f : lit, hurt ? lit * 0.45f : lit, 1f);
            glBindTexture(GL_TEXTURE_2D, steveTex != null ? steveTex.id : Textures.glId);
            dynMesh.drawQuads();

            renderArmorAndWearables(rp.armor, mHead, mBody, mRArm, mLArm, mRLeg, mLLeg, sc, lit, vp, null, rp.gliding ? 0.32f : 0.22f, rp.gliding ? 0.22f : 0.06f, rp.gliding ? 1.28f : 0.14f);
            if (rp.heldItemId > 0 && rp.heldItemId < Item.exists.length && Item.exists[rp.heldItemId]) {
                renderThirdPersonItem(mRArm, null, Item.icon[rp.heldItemId], rp.heldItemId, false, sc, lit, vp);
            }
        }
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
    }

    private void renderEntities(World world, Player player, Entities entities, float partial,
                                float camX, float camY, float camZ,
                                float fogR, float fogG, float fogB, float fogStart, float fogEnd, float sunBright, int useFog) {
        entityShader.use();
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.set("uCam", camX, camY, camZ);
        entityShader.set("uFogCol", fogR, fogG, fogB);
        entityShader.set("uFogStart", fogStart);
        entityShader.set("uFogEnd", fogEnd);
        curEntityUseFog = useFog;
        entityShader.seti("uUseFog", useFog);
        entityShader.seti("uTex", 0);
        glDisable(GL_CULL_FACE);

        // 1. Detailed Textured Steve + 3D Armor + Held Item (in F5 third-person modes; hidden in Spectator!)
        if (player != null && cameraMode != 0 && world.gameMode != 3) {
            double px = player.prevX + (player.x - player.prevX) * partial;
            double py = player.prevY + (player.y - player.prevY) * partial;
            double pz = player.prevZ + (player.z - player.prevZ) * partial;
            float bYaw = lerpAngle(player.prevBodyYaw, player.bodyYaw, partial);
            float lit = entityLit(world, px, py + 1.0, pz, sunBright);
            renderPlayerModel(player, px, py, pz, bYaw, player.yaw, player.pitch, lit, vp, partial);
            if (player.fireTicks > 0) renderEntityFlames(px, py, pz, Player.HW * 1.15f, player.curHeight() * 0.9f);
        }
        if (world.boundNet != null && world.boundNet.isActive()) {
            renderRemotePlayers(world, world.boundNet, partial, camX, camY, camZ, sunBright);
            entityShader.set("uMVP", vp);
            entityShader.set("uOffset", 0, 0, 0);
            entityShader.set("uCam", camX, camY, camZ);
            entityShader.set("uFogCol", fogR, fogG, fogB);
            entityShader.set("uFogStart", fogStart);
            entityShader.set("uFogEnd", fogEnd);
            entityShader.seti("uUseFog", useFog);
        }

        // 2. Textured Mobs (all 78 Minecraft 1.21.1 mobs via MobModels)
        double maxEntDist = 64.0 * (Settings.entityDistance / 100.0);
        double maxEntDist2 = maxEntDist * maxEntDist;
        for (Entities.Mob m : entities.mobs) {
            if (!m.alive() && m.deathTime == 0) continue;
            double mx = m.prevX + (m.x - m.prevX) * partial;
            double my = m.prevY + (m.y - m.prevY) * partial;
            double mz = m.prevZ + (m.z - m.prevZ) * partial;
            double edx = mx - camX, edy = my - camY, edz = mz - camZ;
            if (!MobRegistry.get(m.type).boss && edx * edx + edy * edy + edz * edz > maxEntDist2) continue;
            float lit = entityLit(world, mx, my + 0.6, mz, sunBright);
            MobModels.renderMob(this, entities, m, mx, my, mz, lerpAngle(m.prevYaw, m.yaw, partial),
                    lerp(m.prevWalkAnim, m.walkAnim, partial), lerp(m.prevWalkSpeed, m.walkSpeed, partial),
                    lerp(m.prevWingPhase, m.wingPhase, partial), lit, partial);
            if (m.fireTicks > 0 || m.burning) renderEntityFlames(mx, my, mz, m.hw * 1.1f, m.height * 0.95f);
        }
        MobModels.renderProjectiles(this, world, player, entities, partial, sunBright);
        MobModels.renderGuardianLasers(this, entities, player);
        entityShader.seti("uUseFog", useFog);

        // 2a. End Crystals & Dragon Healing Beams (Official 64x32 end_crystal.png & scrolling beam!)
        if (!entities.endCrystals.isEmpty() && endCrystalTex != null) {
            float px = 1f / 16f, csc = 1.4f * px;
            Vector3f tiltAxis = new Vector3f(0.70710677f, 0f, 0.70710677f);
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            entityShader.use();
            entityShader.set("uMVP", vp);
            entityShader.set("uOffset", 0, 0, 0);
            entityShader.set("uTint", 1f, 1f, 1f, 1f);
            glBindTexture(GL_TEXTURE_2D, endCrystalTex.id);
            for (Entities.EndCrystal ec : entities.endCrystals) {
                if (!ec.alive) continue;
                float t = ec.age + partial;
                float bob = (float) Math.sin(t * 0.2f) * 0.18f + 0.22f;
                float spin = (float) Math.toRadians(t * 3.0f);
                dynVB.reset();
                Matrix4f baseM = new Matrix4f().translate((float) ec.x, (float) ec.y, (float) ec.z);
                emitUVBox(baseM, -6f * px, 0f, -6f * px, 12f * px, 4f * px, 12f * px, 0, 16, 12, 4, 12, 64, 32);
                Matrix4f g1 = new Matrix4f().translate((float) ec.x, (float) ec.y + 0.85f + bob, (float) ec.z)
                        .rotateY(spin).rotate(1.0472f, tiltAxis);
                emitUVBox(g1, -4f * csc, -4f * csc, -4f * csc, 8f * csc, 8f * csc, 8f * csc, 0, 0, 8, 8, 8, 64, 32);
                Matrix4f g2 = new Matrix4f(g1).scale(0.875f).rotate(1.0472f, tiltAxis).rotateY(spin);
                emitUVBox(g2, -4f * csc, -4f * csc, -4f * csc, 8f * csc, 8f * csc, 8f * csc, 0, 0, 8, 8, 8, 64, 32);
                Matrix4f core = new Matrix4f(g2).scale(0.875f).rotate(1.0472f, tiltAxis).rotateY(spin);
                emitUVBox(core, -4f * csc, -4f * csc, -4f * csc, 8f * csc, 8f * csc, 8f * csc, 32, 0, 8, 8, 8, 64, 32);
                dynMesh.upload(dynVB, true);
                dynMesh.drawQuads();
            }
            if (endCrystalBeamTex != null) {
                glBindTexture(GL_TEXTURE_2D, endCrystalBeamTex.id);
                for (Entities.Mob m : entities.mobs) {
                    if (m.type != Entities.MOB_ENDER_DRAGON || !m.alive() || m.linkedCrystal == null || !m.linkedCrystal.alive) continue;
                    Entities.EndCrystal ec = m.linkedCrystal;
                    float t = ec.age + partial;
                    float bob = (float) Math.sin(t * 0.2f) * 0.18f + 0.22f;
                    float x0 = (float) ec.x, y0 = (float) ec.y + 0.85f + bob, z0 = (float) ec.z;
                    float x1 = (float) lerp((float) m.prevX, (float) m.x, partial);
                    float y1 = (float) lerp((float) m.prevY, (float) m.y, partial) + 2.2f;
                    float z1 = (float) lerp((float) m.prevZ, (float) m.z, partial);
                    Vector3f bDir = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
                    float len = Math.max(0.1f, bDir.length());
                    bDir.div(len);
                    Vector3f up = Math.abs(bDir.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
                    Vector3f s1 = new Vector3f(bDir).cross(up).normalize().mul(0.22f);
                    Vector3f s2 = new Vector3f(bDir).cross(s1).normalize().mul(0.22f);
                    float v0 = -animTime * 2.5f, v1 = v0 + len * 0.65f;
                    dynVB.reset();
                    dynVB.ensure(8 * 24);
                    emitV(x0 - s1.x, y0 - s1.y, z0 - s1.z, 0f, v0, 255, 220, 255, 220);
                    emitV(x0 + s1.x, y0 + s1.y, z0 + s1.z, 1f, v0, 255, 220, 255, 220);
                    emitV(x1 + s1.x, y1 + s1.y, z1 + s1.z, 1f, v1, 255, 220, 255, 220);
                    emitV(x1 - s1.x, y1 - s1.y, z1 - s1.z, 0f, v1, 255, 220, 255, 220);
                    emitV(x0 - s2.x, y0 - s2.y, z0 - s2.z, 0f, v0, 255, 220, 255, 220);
                    emitV(x0 + s2.x, y0 + s2.y, z0 + s2.z, 1f, v0, 255, 220, 255, 220);
                    emitV(x1 + s2.x, y1 + s2.y, z1 + s2.z, 1f, v1, 255, 220, 255, 220);
                    emitV(x1 - s2.x, y1 - s2.y, z1 - s2.z, 0f, v1, 255, 220, 255, 220);
                    dynVB.verts += 8;
                    dynMesh.upload(dynVB, true);
                    dynMesh.drawQuads();
                }
            }
            glDisable(GL_BLEND);
        }

        // 2b. Flying & Stuck 3D Arrows (Skeletons & Player Bow)
        if (!entities.arrows.isEmpty()) {
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            float uW = Textures.u(whiteTex) + Textures.TS * 0.5f, vW = Textures.v(whiteTex) + Textures.TS * 0.5f;
            for (Entities.Arrow a : entities.arrows) {
                double ax = a.prevX + (a.x - a.prevX) * partial;
                double ay = a.prevY + (a.y - a.prevY) * partial;
                double az = a.prevZ + (a.z - a.prevZ) * partial;
                float lit = entityLit(world, ax, ay, az, sunBright);
                Matrix4f am = new Matrix4f().translate((float) ax, (float) ay, (float) az)
                        .rotateY(a.yaw).rotateX(-a.pitch);
                dynVB.reset();
                // Wooden arrow shaft + dark gray flint tip + white feather fletching
                emitSolidBoxM(am, -0.025f, -0.025f, -0.32f, 0.05f, 0.05f, 0.56f, uW, vW, 138, 102, 62);
                emitSolidBoxM(am, -0.045f, -0.045f, 0.22f, 0.09f, 0.09f, 0.14f, uW, vW, 72, 72, 78);
                emitSolidBoxM(am, -0.075f, -0.015f, -0.36f, 0.15f, 0.03f, 0.14f, uW, vW, 232, 232, 238);
                emitSolidBoxM(am, -0.015f, -0.075f, -0.36f, 0.03f, 0.15f, 0.14f, uW, vW, 232, 232, 238);
                dynMesh.upload(dynVB, true);
                entityShader.set("uMVP", vp);
                entityShader.set("uTint", lit, lit, lit, 1f);
                dynMesh.drawQuads();
            }
        }

        // 3. Soft ground contact shadows under mobs & player (F5)
        renderEntityShadows(world, player, entities, partial);

        // 3.5. Smoothly Falling Sand & Gravel Blocks (interpolated at full framerate!)
        if (!entities.fallingBlocks.isEmpty()) {
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            for (Entities.FallingBlock fb : entities.fallingBlocks) {
                double fy = fb.prevY + (fb.y - fb.prevY) * partial;
                float lit = entityLit(world, fb.x, fy + 0.5, fb.z, sunBright);
                model.identity().translate((float) fb.x, (float) (fy + 0.5), (float) fb.z);
                Matrix4f fallingMvp = new Matrix4f(vp).mul(model);
                if (fb.blockId == Block.POINTED_DRIPSTONE) renderFallingDripstone(fb.dripLength,lit,fallingMvp);
                else renderMiniBlock(fb.blockId,1.0f,lit,fallingMvp);
            }
        }

        // 3.6. Thrown Splash Potions, Experience Bottles & Flying Eyes of Ender (non-spinning camera billboards)
        if (!entities.potions.isEmpty()) {
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            for (Entities.ThrownPotion tp : entities.potions) {
                double px = tp.prevX + (tp.x - tp.prevX) * partial;
                double py = tp.prevY + (tp.y - tp.prevY) * partial;
                double pz = tp.prevZ + (tp.z - tp.prevZ) * partial;
                float lit = entityLit(world, px, py, pz, sunBright);
                entityShader.set("uMVP", new Matrix4f(vp).mul(billboardMatrix((float) px, (float) py, (float) pz, 0.45f)));
                entityShader.set("uTint", lit, lit, lit, 1f);
                getItemMesh3D(tp.itemId).drawQuads();
            }
        }
        if (!entities.enderEyes.isEmpty()) {
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            for (Entities.EyeOfEnder ee : entities.enderEyes) {
                double ex = ee.prevX + (ee.x - ee.prevX) * partial;
                double ey = ee.prevY + (ee.y - ee.prevY) * partial;
                double ez = ee.prevZ + (ee.z - ee.prevZ) * partial;
                entityShader.set("uMVP", new Matrix4f(vp).mul(billboardMatrix((float) ex, (float) ey, (float) ez, 0.58f)));
                entityShader.set("uTint", 1f, 1f, 1f, 1f);
                getItemMesh3D(Item.ENDER_EYE).drawQuads();
            }
        }

        // 3.7. Primed TNT entities (flashing & swelling before explosion!)
        if (!entities.primedTnts.isEmpty()) {
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            for (Entities.PrimedTnt pt : entities.primedTnts) {
                double tx = pt.prevX + (pt.x - pt.prevX) * partial;
                double ty = pt.prevY + (pt.y - pt.prevY) * partial;
                double tz = pt.prevZ + (pt.z - pt.prevZ) * partial;
                boolean flash = ((pt.fuse / 5) & 1) == 0;
                float lit = flash ? 1.85f : entityLit(world, tx, ty + 0.5, tz, sunBright);
                float sc = pt.fuse <= 5 ? (1.0f + (5 - pt.fuse + partial) * 0.055f) : 0.98f;
                model.identity().translate((float) tx, (float) (ty + sc * 0.5f), (float) tz);
                renderMiniBlock(Block.TNT, sc, lit, new Matrix4f(vp).mul(model));
            }
        }

        // 3.8. Fishing Bobber (official fishing_hook.png sprite) & curved 16-segment fishing line
        if (entities.activeBobber != null) {
            Entities.FishingBobber fb = entities.activeBobber;
            double bx = fb.prevX + (fb.x - fb.prevX) * partial;
            double by = fb.prevY + (fb.y - fb.prevY) * partial;
            double bz = fb.prevZ + (fb.z - fb.prevZ) * partial;
            float uW = Textures.u(whiteTex) + Textures.TS * 0.5f, vW = Textures.v(whiteTex) + Textures.TS * 0.5f;
            float lit = entityLit(world, bx, by, bz, sunBright);

            if (fishingHookTex != null) {
                dynVB.reset();
                dynVB.ensure(4 * 24);
                emitV(-0.5f, -0.5f, 0f, 0f, 1f, 255, 255, 255, 255);
                emitV(-0.5f,  0.5f, 0f, 0f, 0f, 255, 255, 255, 255);
                emitV( 0.5f,  0.5f, 0f, 1f, 0f, 255, 255, 255, 255);
                emitV( 0.5f, -0.5f, 0f, 1f, 1f, 255, 255, 255, 255);
                dynVB.verts += 4;
                dynMesh.upload(dynVB, true);
                entityShader.set("uMVP", new Matrix4f(vp).mul(billboardMatrix((float) bx, (float) (by + 0.08), (float) bz, 0.36f)));
                entityShader.set("uOffset", 0, 0, 0);
                entityShader.set("uTint", lit, lit, lit, 1f);
                glBindTexture(GL_TEXTURE_2D, fishingHookTex.id);
                dynMesh.drawQuads();
            } else {
                dynVB.reset();
                Matrix4f bm = new Matrix4f().translate((float) bx, (float) by, (float) bz);
                emitSolidBoxM(bm, -0.09f, -0.09f, -0.09f, 0.18f, 0.11f, 0.18f, uW, vW, 240, 240, 240);
                emitSolidBoxM(bm, -0.09f, 0.02f, -0.09f, 0.18f, 0.08f, 0.18f, uW, vW, 215, 36, 36);
                dynMesh.upload(dynVB, true);
                entityShader.set("uMVP", vp);
                entityShader.set("uOffset", 0, 0, 0);
                entityShader.set("uTint", lit, lit, lit, 1f);
                glBindTexture(GL_TEXTURE_2D, Textures.glId);
                dynMesh.drawQuads();
            }

            // Compute exact 1st-person rod tip via handProj * model unprojection, or 3rd-person hand anchor
            double sideSign = ((Settings.mainHand == 0) ? -1.0 : 1.0) * (fb.castOffhand ? -1.0 : 1.0);
            double hx = player.prevX + (player.x - player.prevX) * partial + Math.cos(player.yaw) * 0.36 * sideSign - Math.sin(player.yaw) * 0.48;
            double hy = player.prevY + (player.y - player.prevY) * partial + (player.sneaking ? 1.02 : 1.24);
            double hz = player.prevZ + (player.z - player.prevZ) * partial - Math.sin(player.yaw) * 0.36 * sideSign - Math.cos(player.yaw) * 0.48;
            if (cameraMode == 0 && Settings.showHand && world.gameMode != 3) {
                float hSign = (float) sideSign;
                Matrix4f handProj = new Matrix4f().perspective((float) Math.toRadians(70f), Math.max(0.1f, Main.width / (float) Main.height), 0.05f, 10f);
                float bobPh = lerp(player.prevBobPhase, player.bobPhase, partial);
                float bobAmt = lerp(player.prevBobAmount, player.bobAmount, partial);
                float bobX = Settings.viewBobbing ? (float) Math.sin(bobPh) * 0.022f * bobAmt : 0f;
                float bobY = Settings.viewBobbing ? (float) Math.abs(Math.cos(bobPh)) * 0.022f * bobAmt : 0f;
                float eqOff = !fb.castOffhand ? -(1.0f - lerp(player.prevEquippedProgress, player.equippedProgress, partial)) * 0.6f : 0f;
                float effSwing = (!fb.castOffhand && player.swingAnim > 0f) ? (1.0f - player.swingAnim) : 0f;
                float sf = effSwing > 0f ? (float) Math.sqrt(effSwing) : 0f;
                float swTx = effSwing > 0f ? -0.40f * (float) Math.sin(sf * Math.PI) : 0f;
                float swTy = effSwing > 0f ? 0.20f * (float) Math.sin(sf * Math.PI * 2.0) : 0f;
                float swTz = effSwing > 0f ? -0.20f * (float) Math.sin(effSwing * Math.PI) : 0f;
                Matrix4f rodM = new Matrix4f().translate((0.56f + bobX + swTx) * hSign, -0.52f - bobY + eqOff + swTy, -0.72f + swTz);
                if (effSwing > 0.0001f) {
                    float fSq = (float) Math.sin(effSwing * effSwing * Math.PI);
                    float fRt = (float) Math.sin(sf * Math.PI);
                    rodM.rotateY((float) Math.toRadians(hSign * (45f + fSq * -20f)))
                        .rotateZ((float) Math.toRadians(hSign * fRt * -20f))
                        .rotateX((float) Math.toRadians(fRt * -80f))
                        .rotateY((float) Math.toRadians(hSign * -45f));
                }
                rodM.translate(0f, 1.6f / 16f, -0.8f / 16f)
                    .rotateY((float) Math.toRadians(90f))
                    .rotateZ((float) Math.toRadians(25f))
                    .scale(0.68f, 0.68f, 0.68f);
                Vector4f clip = new Vector4f(0.36f, 0.40f, 0f, 1f).mul(rodM).mul(handProj);
                if (Math.abs(clip.w) > 1e-4f && Math.abs(vp.determinant()) > 1e-8f) {
                    float nx = clip.x / clip.w, ny = clip.y / clip.w;
                    Matrix4f invVP = new Matrix4f(vp).invert();
                    Vector4f nearW = new Vector4f(nx, ny, -1f, 1f).mul(invVP);
                    Vector4f farW = new Vector4f(nx, ny, 1f, 1f).mul(invVP);
                    if (Math.abs(nearW.w) > 1e-4f && Math.abs(farW.w) > 1e-4f) {
                        nearW.div(nearW.w); farW.div(farW.w);
                        Vector3f ray = new Vector3f(farW.x - nearW.x, farW.y - nearW.y, farW.z - nearW.z).normalize();
                        hx = camX + ray.x * 0.85;
                        hy = camY + ray.y * 0.85;
                        hz = camZ + ray.z * 0.85;
                    }
                }
            }

            // 16-segment parabolic catenary fishing line
            double endY = by + 0.06;
            double dist = Math.sqrt((bx - hx) * (bx - hx) + (endY - hy) * (endY - hy) + (bz - hz) * (bz - hz));
            double sagMax = Math.min(0.65, dist * 0.045);
            float lrx = view.m00() * 0.008f, lry = view.m10() * 0.008f, lrz = view.m20() * 0.008f;
            dynVB.reset();
            dynVB.ensure(16 * 4 * 24);
            for (int si = 0; si < 16; si++) {
                double t0 = si / 16.0, t1 = (si + 1) / 16.0;
                double x0 = hx + (bx - hx) * t0, y0 = hy + (endY - hy) * t0 - (t0 - t0 * t0) * sagMax, z0 = hz + (bz - hz) * t0;
                double x1 = hx + (bx - hx) * t1, y1 = hy + (endY - hy) * t1 - (t1 - t1 * t1) * sagMax, z1 = hz + (bz - hz) * t1;
                emitV((float) x0 - lrx, (float) y0 - lry, (float) z0 - lrz, uW, vW, 24, 24, 24, 245);
                emitV((float) x0 + lrx, (float) y0 + lry, (float) z0 + lrz, uW, vW, 24, 24, 24, 245);
                emitV((float) x1 + lrx, (float) y1 + lry, (float) z1 + lrz, uW, vW, 24, 24, 24, 245);
                emitV((float) x1 - lrx, (float) y1 - lry, (float) z1 - lrz, uW, vW, 24, 24, 24, 245);
                dynVB.verts += 4;
            }
            entityShader.set("uMVP", vp);
            entityShader.set("uOffset", 0, 0, 0);
            entityShader.set("uTint", lit, lit, lit, 1f);
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            dynMesh.upload(dynVB, true);
            dynMesh.drawQuads();
        }

        // 4. Spinning 3D Drops (interpolated, culled by Entity Distance)
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        for (Entities.Drop d : entities.drops) {
            double dx = d.prevX + (d.x - d.prevX) * partial;
            double dy = d.prevY + (d.y - d.prevY) * partial;
            double dz = d.prevZ + (d.z - d.prevZ) * partial;
            double edx = dx - camX, edy = dy - camY, edz = dz - camZ;
            if (edx * edx + edy * edy + edz * edz > maxEntDist2) continue;
            float lit = entityLit(world, dx, dy + 0.2, dz, sunBright);
            float bob = (float) Math.sin(animTime * 3.0 + d.age) * 0.08f;
            float ang = animTime * 1.9f + d.age;
            model.identity().translate((float) dx, (float) dy + 0.16f + bob, (float) dz).rotateY(ang);
            if (d.stack.id == Item.SHIELD) {
                render3DShield(new Matrix4f(vp).mul(model).scale(0.28f), lit);
            } else if (hasHeld3DModel(d.stack.id)) {
                renderHeld3DModel(d.stack.id, 0.28f, 0f, lit, new Matrix4f(vp).mul(model));
            } else if (Item.isBlock(d.stack.id) && Block.cubeIcon(d.stack.id)) {
                renderMiniBlock(d.stack.id, 0.26f, lit, new Matrix4f(vp).mul(model));
            } else {
                model.scale(0.45f, 0.45f, 0.45f);
                entityShader.set("uMVP", new Matrix4f(vp).mul(model));
                int tint = 0xffffff;
                if (Item.isBlock(d.stack.id)) {
                    int biome = world.getBiome((int)Math.floor(dx), (int)Math.floor(dz));
                    if (Block.tint[d.stack.id] == Block.TINT_GRASS) tint = WorldGen.grassTint(biome);
                    if (Block.tint[d.stack.id] == Block.TINT_FOLIAGE) tint = WorldGen.foliageTint(biome);
                }
                entityShader.set("uTint", lit*((tint>>16)&255)/255f, lit*((tint>>8)&255)/255f, lit*(tint&255)/255f, 1f);
                getItemMesh3D(d.stack.id).drawQuads();
            }
        }

        // 4.5. Physical Experience Orbs
        if (!entities.xpOrbs.isEmpty()) {
            glBindTexture(GL_TEXTURE_2D, xpOrbTex != null ? xpOrbTex.id : Textures.glId);
            entityShader.set("uOffset", 0f, 0f, 0f);
            entityShader.set("uMVP", vp);
            entityShader.set("uTint", 1f, 1f, 1f, 1f);
            float rx = view.m00(), ry = view.m10(), rz = view.m20();
            float ux = view.m01(), uy = view.m11(), uz = view.m21();
            dynVB.reset();
            for (Entities.XpOrb orb : entities.xpOrbs) {
                double ox = orb.prevX + (orb.x - orb.prevX) * partial;
                double oy = orb.prevY + (orb.y - orb.prevY) * partial;
                double oz = orb.prevZ + (orb.z - orb.prevZ) * partial;
                double edx = ox - camX, edy = oy - camY, edz = oz - camZ;
                if (edx * edx + edy * edy + edz * edz > maxEntDist2) continue;
                int tier = orb.value >= 10 ? 3 : (orb.value >= 5 ? 2 : (orb.value >= 2 ? 1 : 0));
                float u0, v0, u1, v1;
                if (xpOrbTex != null) {
                    int tx = tier & 3, ty = tier >> 2;
                    u0 = tx * 0.25f; v0 = ty * 0.25f; u1 = u0 + 0.25f; v1 = v0 + 0.25f;
                } else {
                    u0 = Textures.u(whiteTex) + Textures.TS * 0.5f;
                    v0 = Textures.v(whiteTex) + Textures.TS * 0.5f;
                    u1 = u0; v1 = v0;
                }
                float pulse = 0.72f + 0.28f * (float) Math.sin(animTime * 8.0 + orb.age * 0.4);
                int rC = (int) (185 + 70 * pulse), gC = 255, bC = (int) (45 * pulse);
                float hs = 0.16f + tier * 0.025f;
                float fx = (float) ox, fy = (float) oy + hs, fz = (float) oz;
                dynVB.ensure(4 * 24);
                emitV(fx - rx * hs - ux * hs, fy - ry * hs - uy * hs, fz - rz * hs - uz * hs, u0, v1, rC, gC, bC, 240);
                emitV(fx + rx * hs - ux * hs, fy + ry * hs - uy * hs, fz + rz * hs - uz * hs, u1, v1, rC, gC, bC, 240);
                emitV(fx + rx * hs + ux * hs, fy + ry * hs + uy * hs, fz + rz * hs + uz * hs, u1, v0, rC, gC, bC, 240);
                emitV(fx - rx * hs + ux * hs, fy - ry * hs + uy * hs, fz - rz * hs + uz * hs, u0, v0, rC, gC, bC, 240);
                dynVB.verts += 4;
            }
            if (dynVB.verts > 0) {
                dynMesh.upload(dynVB, true);
                dynMesh.drawQuads();
            }
        }

        // 3.9. Minecarts (official 64x32 entity/minecart.png tub + optional cargo block)
        if (!entities.minecarts.isEmpty()) {
            entityShader.use();
            entityShader.set("uMVP", vp);
            entityShader.set("uOffset", 0f, 0f, 0f);
            float px = 1f / 16f;
            for (Entities.Minecart mc : entities.minecarts) {
                double mx = mc.prevX + (mc.x - mc.prevX) * partial;
                double my = mc.prevY + (mc.y - mc.prevY) * partial;
                double mz = mc.prevZ + (mc.z - mc.prevZ) * partial;
                if ((mx - camX) * (mx - camX) + (my - camY) * (my - camY) + (mz - camZ) * (mz - camZ) > maxEntDist2) continue;
                float lit = entityLit(world, mx, my + 0.4, mz, sunBright);
                entityShader.set("uTint", lit, lit, lit, 1f);
                float shake = mc.hurtTime > 0 ? (float) Math.sin(mc.hurtTime * 1.6f) * 0.12f : 0f;
                float mcYaw = lerpAngle(mc.prevYaw, mc.yaw, partial);
                Matrix4f mcBase = new Matrix4f().translate((float) mx, (float) my, (float) mz)
                        .rotateY(mcYaw).rotateZ(shake);
                if (minecartTex != null) {
                    dynVB.reset();
                    Matrix4f flM = new Matrix4f(mcBase).translate(0, 2f * px, 0)
                            .rotateY((float) (Math.PI * 0.5)).rotateX((float) (Math.PI * 0.5));
                    emitUVBox(flM, -10 * px, -8 * px, -2 * px, 20 * px, 16 * px, 2 * px, 0, 10, 20, 16, 2, 64, 32);
                    emitUVBox(mcBase, -8 * px, 2 * px, -10 * px, 16 * px, 8 * px, 2 * px, 0, 0, 16, 8, 2, 64, 32);
                    emitUVBox(mcBase, -8 * px, 2 * px, 8 * px, 16 * px, 8 * px, 2 * px, 0, 0, 16, 8, 2, 64, 32);
                    Matrix4f sideL = new Matrix4f(mcBase).translate(-8 * px, 2 * px, 0).rotateY((float) (Math.PI * 0.5));
                    emitUVBox(sideL, -10 * px, 0, 0, 20 * px, 8 * px, 2 * px, 0, 0, 16, 8, 2, 64, 32);
                    Matrix4f sideR = new Matrix4f(mcBase).translate(6 * px, 2 * px, 0).rotateY((float) (Math.PI * 0.5));
                    emitUVBox(sideR, -10 * px, 0, 0, 20 * px, 8 * px, 2 * px, 0, 0, 16, 8, 2, 64, 32);
                    glBindTexture(GL_TEXTURE_2D, minecartTex.id);
                    if (dynVB.verts > 0) { dynMesh.upload(dynVB, true); dynMesh.drawQuads(); }
                    glBindTexture(GL_TEXTURE_2D, Textures.glId);
                }
                int cargoBlock = mc.itemId == Item.CHEST_MINECART ? Block.CHEST
                        : mc.itemId == Item.FURNACE_MINECART ? Block.FURNACE
                        : mc.itemId == Item.TNT_MINECART ? Block.TNT
                        : mc.itemId == Item.HOPPER_MINECART ? Block.DEEPSLATE : 0;
                if (cargoBlock > 0) {
                    dynVB.reset();
                    Matrix4f mm = new Matrix4f(mcBase).translate(0.5f, 0.5f, 0.5f);
                    int nf = Block.facing[cargoBlock] ? Block.frontTex[cargoBlock] : Block.tex[cargoBlock][2];
                    emitAtlasBoxFull(mm, -0.34f, 0.16f, -0.34f, 0.34f, 0.84f, 0.34f,
                            Block.tex[cargoBlock][0], Block.tex[cargoBlock][1], nf,
                            Block.tex[cargoBlock][3], Block.tex[cargoBlock][4], Block.tex[cargoBlock][5]);
                    if (dynVB.verts > 0) { dynMesh.upload(dynVB, true); dynMesh.drawQuads(); }
                }
            }
            entityShader.set("uTint", 1f, 1f, 1f, 1f);
        }

        // 3.92. Boats & Bamboo Rafts (official 128x64 / 128x128 UV textures, animated oars & optional chest)
        if (!entities.boats.isEmpty()) {
            entityShader.use();
            entityShader.set("uMVP", vp);
            entityShader.set("uOffset", 0f, 0f, 0f);
            float bPx = 1f / 16f;
            for (Entities.Boat b : entities.boats) {
                double bx = b.prevX + (b.x - b.prevX) * partial;
                double by = b.prevY + (b.y - b.prevY) * partial;
                double bz = b.prevZ + (b.z - b.prevZ) * partial;
                if ((bx - camX) * (bx - camX) + (by - camY) * (by - camY) + (bz - camZ) * (bz - camZ) > maxEntDist2) continue;
                float lit = entityLit(world, bx, by + 0.35, bz, sunBright);
                entityShader.set("uTint", lit, lit, lit, 1f);
                int boatId=Item.baseBoat(b.itemId);
                String wood = boatId == Item.SPRUCE_BOAT ? "spruce"
                        : boatId == Item.BIRCH_BOAT ? "birch"
                        : boatId == Item.JUNGLE_BOAT ? "jungle"
                        : boatId == Item.ACACIA_BOAT ? "acacia"
                        : boatId == Item.DARK_OAK_BOAT ? "dark_oak"
                        : boatId == Item.MANGROVE_BOAT ? "mangrove"
                        : boatId == Item.CHERRY_BOAT ? "cherry"
                        : boatId == Item.BAMBOO_RAFT ? "bamboo" : "oak";
                String texKey = (b.hasChest ? "entity/chest_boat/" : "entity/boat/") + wood;
                Textures.Tex bTex = getEntityTex(texKey);
                int tw = bTex != null ? bTex.w : 128;
                int th = bTex != null ? bTex.h : (b.hasChest ? 128 : 64);

                float dyaw = b.yaw - b.prevYaw;
                while (dyaw > (float) Math.PI) dyaw -= (float) (Math.PI * 2);
                while (dyaw < (float) -Math.PI) dyaw += (float) (Math.PI * 2);
                float byaw = b.prevYaw + dyaw * partial;
                float shake = b.hurtTime > 0 ? (float) Math.sin(b.hurtTime * 1.6f) * 0.12f : 0f;
                Matrix4f bm = new Matrix4f().translate((float) bx, (float) by, (float) bz)
                        .rotateY(byaw).rotateZ(shake);
                dynVB.reset();
                int padLU, padLV, padRU, padRV;
                float padY;
                if (boatId == Item.BAMBOO_RAFT) {
                    Matrix4f mRB = new Matrix4f(bm).translate(0f, 2f * bPx, 0f)
                            .rotateX((float) (Math.PI * 0.5)).rotateZ((float) (Math.PI * 0.5));
                    emitUVBox(mRB, -14 * bPx, -10 * bPx, -2 * bPx, 28 * bPx, 20 * bPx, 4 * bPx, 0, 0, 28, 20, 4, tw, th);
                    Matrix4f mRT = new Matrix4f(bm).translate(0f, 5f * bPx, 0f)
                            .rotateX((float) (Math.PI * 0.5)).rotateZ((float) (Math.PI * 0.5));
                    emitUVBox(mRT, -14 * bPx, -8 * bPx, -2 * bPx, 28 * bPx, 16 * bPx, 4 * bPx, 0, 0, 28, 16, 4, tw, th);
                    padLU = 0; padLV = 24; padRU = 40; padRV = 24; padY = 7f * bPx;
                } else {
                    Matrix4f mBot = new Matrix4f(bm).translate(0f, 1.5f * bPx, 0f)
                            .rotateX((float) (Math.PI * 0.5)).rotateZ((float) (Math.PI * 0.5));
                    emitUVBox(mBot, -14 * bPx, -8 * bPx, -1.5f * bPx, 28 * bPx, 16 * bPx, 3 * bPx, 0, 0, 28, 16, 3, tw, th);
                    Matrix4f mL = new Matrix4f(bm).translate(-9f * bPx, 3f * bPx, 0f).rotateY((float) (Math.PI * 0.5));
                    emitUVBox(mL, -14 * bPx, 0f, -1 * bPx, 28 * bPx, 6 * bPx, 2 * bPx, 0, 43, 28, 6, 2, tw, th);
                    Matrix4f mR = new Matrix4f(bm).translate(9f * bPx, 3f * bPx, 0f).rotateY((float) (-Math.PI * 0.5));
                    emitUVBox(mR, -14 * bPx, 0f, -1 * bPx, 28 * bPx, 6 * bPx, 2 * bPx, 0, 35, 28, 6, 2, tw, th);
                    emitUVBox(bm, -8 * bPx, 3 * bPx, -16 * bPx, 16 * bPx, 6 * bPx, 2 * bPx, 0, 27, 16, 6, 2, tw, th);
                    emitUVBox(bm, -9 * bPx, 3 * bPx,  14 * bPx, 18 * bPx, 6 * bPx, 2 * bPx, 0, 19, 18, 6, 2, tw, th);
                    padLU = 62; padLV = 0; padRU = 62; padRV = 20; padY = 9.5f * bPx;
                }
                if (b.hasChest) {
                    emitUVBox(bm, -6 * bPx,  3 * bPx, 2 * bPx, 12 * bPx, 8 * bPx, 12 * bPx, 0, 76, 12, 8, 12, tw, th);
                    emitUVBox(bm, -6 * bPx, 11 * bPx, 2 * bPx, 12 * bPx, 4 * bPx, 12 * bPx, 0, 59, 12, 4, 12, tw, th);
                    emitUVBox(bm, -1 * bPx,  9 * bPx, 1 * bPx,  2 * bPx, 4 * bPx,  1 * bPx, 0, 59,  2, 4,  1, tw, th);
                }
                float pL = lerp(b.prevPaddleL, b.paddleL, partial);
                float pR = lerp(b.prevPaddleR, b.paddleR, partial);
                float swL = (float) Math.sin(pL) * 0.45f, dipL = (float) Math.cos(pL) * 0.22f;
                float swR = (float) Math.sin(pR) * 0.45f, dipR = (float) Math.cos(pR) * 0.22f;
                Matrix4f mPL = new Matrix4f(bm).translate(-9f * bPx, padY, -2f * bPx)
                        .rotateY((float) (-Math.PI * 0.5) - swL).rotateX(0.50f + dipL);
                emitUVBox(mPL, -1 * bPx, -1 * bPx, -5 * bPx, 2 * bPx, 2 * bPx, 18 * bPx, padLU, padLV, 2, 2, 18, tw, th);
                emitUVBox(mPL, -0.5f * bPx, -3 * bPx, 8 * bPx, 1 * bPx, 6 * bPx, 7 * bPx, padLU, padLV, 1, 6, 7, tw, th);
                Matrix4f mPR = new Matrix4f(bm).translate(9f * bPx, padY, -2f * bPx)
                        .rotateY((float) (Math.PI * 0.5) + swR).rotateX(0.50f + dipR);
                emitUVBox(mPR, -1 * bPx, -1 * bPx, -5 * bPx, 2 * bPx, 2 * bPx, 18 * bPx, padRU, padRV, 2, 2, 18, tw, th);
                emitUVBox(mPR, -0.5f * bPx, -3 * bPx, 8 * bPx, 1 * bPx, 6 * bPx, 7 * bPx, padRU, padRV, 1, 6, 7, tw, th);

                glBindTexture(GL_TEXTURE_2D, bTex != null ? bTex.id : Textures.glId);
                if (dynVB.verts > 0) { dynMesh.upload(dynVB, true); dynMesh.drawQuads(); }
            }
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            entityShader.set("uTint", 1f, 1f, 1f, 1f);
        }

        // 3.93. Decorative Entities (Armor Stand, 50 Paintings, Item Frame, Glow Item Frame)
        if (!entities.decors.isEmpty()) {
            entityShader.use();
            entityShader.set("uOffset", 0f, 0f, 0f);
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            int birchT = Block.tex[Block.BIRCH_PLANKS][0];
            float px = 1f / 16f;
            for (Entities.DecorEntity d : entities.decors) {
                if ((d.x - camX) * (d.x - camX) + (d.y - camY) * (d.y - camY) + (d.z - camZ) * (d.z - camZ) > maxEntDist2) continue;
                float lit = (d.itemId == Item.GLOW_ITEM_FRAME) ? 1.0f : entityLit(world, d.x, d.y + 0.5, d.z, sunBright);
                entityShader.set("uMVP", vp);
                entityShader.set("uTint", lit, lit, lit, 1f);
                dynVB.reset();
                if (d.itemId == Item.ARMOR_STAND) {
                    float sc = 1.80f / 32f;
                    Matrix4f root = new Matrix4f().translate((float) d.x, (float) d.y, (float) d.z).rotateY(d.yaw);
                    float rArmP = d.rot == 1 ? -0.45f : (d.rot == 2 ? -1.10f : (d.rot == 3 ? -0.15f : 0f));
                    float lArmP = d.rot == 1 ? -0.15f : (d.rot == 2 ? -0.75f : (d.rot == 3 ? -0.15f : 0f));
                    float armSplay = d.rot == 3 ? 0.55f : 0.05f;
                    float bodyYawOff = d.rot == 2 ? 0.14f : 0f;
                    Matrix4f mHead = new Matrix4f(root).translate(0f, 24f * sc, 0f).rotateY(bodyYawOff);
                    Matrix4f mBody = new Matrix4f(root).translate(0f, 24f * sc, 0f).rotateY(bodyYawOff);
                    Matrix4f mRArm = new Matrix4f(root).translate(6.14f * sc, 22f * sc, 0f).rotateX(rArmP).rotateZ(armSplay);
                    Matrix4f mLArm = new Matrix4f(root).translate(-6.14f * sc, 22f * sc, 0f).rotateX(lArmP).rotateZ(-armSplay);
                    Matrix4f mRLeg = new Matrix4f(root).translate(1.9f * sc, 12f * sc, 0f);
                    Matrix4f mLLeg = new Matrix4f(root).translate(-1.9f * sc, 12f * sc, 0f);

                    emitUVBox(root, -6 * sc, 0f, -6 * sc, 12 * sc, 1 * sc, 12 * sc, 0, 32, 12, 1, 12, 64, 64);
                    emitUVBox(mRLeg, -1 * sc, -11 * sc, -1 * sc, 2 * sc, 11 * sc, 2 * sc, 8, 0, 2, 11, 2, 64, 64);
                    emitUVBox(mLLeg, -1 * sc, -11 * sc, -1 * sc, 2 * sc, 11 * sc, 2 * sc, 40, 16, 2, 11, 2, 64, 64);
                    emitUVBox(mBody, -4 * sc, -12 * sc, -1 * sc, 8 * sc, 2 * sc, 2 * sc, 0, 48, 8, 2, 2, 64, 64);
                    emitUVBox(mBody, 1 * sc, -10 * sc, -1 * sc, 2 * sc, 7 * sc, 2 * sc, 16, 0, 2, 7, 2, 64, 64);
                    emitUVBox(mBody, -3 * sc, -10 * sc, -1 * sc, 2 * sc, 7 * sc, 2 * sc, 48, 16, 2, 7, 2, 64, 64);
                    emitUVBox(mBody, -6 * sc, -3 * sc, -1.5f * sc, 12 * sc, 3 * sc, 3 * sc, 0, 26, 12, 3, 3, 64, 64);
                    emitUVBox(mHead, -1 * sc, 0f, -1 * sc, 2 * sc, 7 * sc, 2 * sc, 0, 0, 2, 7, 2, 64, 64);
                    emitUVBox(mRArm, -1 * sc, -10 * sc, -1 * sc, 2 * sc, 12 * sc, 2 * sc, 24, 0, 2, 12, 2, 64, 64);
                    emitUVBox(mLArm, -1 * sc, -10 * sc, -1 * sc, 2 * sc, 12 * sc, 2 * sc, 32, 16, 2, 12, 2, 64, 64);
                    if (dynVB.verts > 0) {
                        glBindTexture(GL_TEXTURE_2D, armorStandTex != null ? armorStandTex.id : Textures.glId);
                        dynMesh.upload(dynVB, true);
                        dynMesh.drawQuads();
                    }
                    renderArmorAndWearables(d.armor, mHead, mBody, mRArm, mLArm, mRLeg, mLLeg, sc, lit, vp, null, 0.22f, 0.06f, 0.14f);
                    int heldId = !Item.empty(d.heldStack) ? d.heldStack.id : d.heldItemId;
                    if (heldId > 0) {
                        renderThirdPersonItem(mRArm, null, Item.icon[heldId], heldId, false, sc, lit, vp);
                    }
                    entityShader.set("uMVP", vp);
                    entityShader.set("uTint", lit, lit, lit, 1f);
                    glBindTexture(GL_TEXTURE_2D, Textures.glId);
                } else {
                    float fYaw = (d.nz == 1) ? 0f : (d.nx == 1) ? (float) (Math.PI * 0.5)
                            : (d.nz == -1) ? (float) Math.PI : (float) (-Math.PI * 0.5);
                    float fPitch = (d.ny == 1) ? (float) (-Math.PI * 0.5) : (d.ny == -1) ? (float) (Math.PI * 0.5) : 0f;
                    if (d.itemId == Item.PAINTING) {
                        int pid = Math.max(0, Math.min(Entities.PAINTING_NAMES.length - 1, d.paintingId));
                        float pw = Math.max(1, d.width), ph = Math.max(1, d.height);
                        float hw = pw * 0.5f, hh = ph * 0.5f, ht = 1f / 32f;
                        Matrix4f pm = new Matrix4f().translate((float) d.x, (float) d.y, (float) d.z).rotateY(fYaw);
                        Textures.Tex artTex = getEntityTex("painting/" + Entities.PAINTING_NAMES[pid]);
                        dynVB.reset();
                        emitQuadM(pm, -hw, hh, ht, -hw, -hh, ht, hw, -hh, ht, hw, hh, ht, 0f, 0f, 1f, 1f, 0.96f);
                        glBindTexture(GL_TEXTURE_2D, artTex != null ? artTex.id : Textures.glId);
                        dynMesh.upload(dynVB, true);
                        dynMesh.drawQuads();

                        dynVB.reset();
                        emitQuadM(pm, hw, hh, -ht, hw, -hh, -ht, -hw, -hh, -ht, -hw, hh, -ht, 0f, 0f, pw, ph, 0.72f);
                        emitQuadM(pm, -hw, hh, -ht, -hw, hh, ht, hw, hh, ht, hw, hh, -ht, 0f, 0f, pw, 1f / 16f, 0.90f);
                        emitQuadM(pm, -hw, -hh, ht, -hw, -hh, -ht, hw, -hh, -ht, hw, -hh, ht, 0f, 0f, pw, 1f / 16f, 0.65f);
                        emitQuadM(pm, -hw, hh, -ht, -hw, -hh, -ht, -hw, -hh, ht, -hw, hh, ht, 0f, 0f, 1f / 16f, ph, 0.80f);
                        emitQuadM(pm, hw, hh, ht, hw, -hh, ht, hw, -hh, -ht, hw, hh, -ht, 0f, 0f, 1f / 16f, ph, 0.80f);
                        glBindTexture(GL_TEXTURE_2D, paintBackTex != null ? paintBackTex.id : Textures.glId);
                        dynMesh.upload(dynVB, true);
                        dynMesh.drawQuads();
                        glBindTexture(GL_TEXTURE_2D, Textures.glId);
                    } else {
                        int frameHeldId = !Item.empty(d.heldStack) ? d.heldStack.id : d.heldItemId;
                        Matrix4f fm = new Matrix4f().translate((float) d.x, (float) d.y, (float) d.z)
                                .rotateY(fYaw).rotateX(fPitch).translate(0.5f, 0.5f, 0.5f);
                        if (frameHeldId == Item.FILLED_MAP) {
                            emitAtlasBoxFull(fm, -7.5f * px, -7.5f * px, -0.5f * px, 7.5f * px, 7.5f * px, 0.15f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm, -8 * px,  7.5f * px, -0.5f * px, 8 * px,  8 * px,    0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm, -8 * px, -8 * px,    -0.5f * px, 8 * px, -7.5f * px, 0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm, -8 * px, -7.5f * px, -0.5f * px, -7.5f * px, 7.5f * px, 0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm,  7.5f * px, -7.5f * px, -0.5f * px, 8 * px, 7.5f * px, 0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            glBindTexture(GL_TEXTURE_2D, Textures.glId);
                            if (dynVB.verts > 0) { dynMesh.upload(dynVB, true); dynMesh.drawQuads(); }
                            World.MapData md = (!Item.empty(d.heldStack) && d.heldStack.mapId >= 0) ? world.maps.get(d.heldStack.mapId) : null;
                            Matrix4f mm = new Matrix4f().translate((float) d.x, (float) d.y, (float) d.z)
                                    .rotateY(fYaw).rotateX(fPitch).translate(0f, 0f, 0.55f * px)
                                    .rotateZ((float) Math.toRadians(-(d.rot & 3) * 90f));
                            renderMapSurface(mm, vp, md, null, world.dimension, lit);
                        } else {
                            emitAtlasBoxFull(fm, -5 * px, -5 * px, -0.5f * px, 5 * px, 5 * px, 0.10f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm, -6 * px,  5 * px, -0.5f * px, 6 * px, 6 * px, 0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm, -6 * px, -6 * px, -0.5f * px, 6 * px, -5 * px, 0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm, -6 * px, -5 * px, -0.5f * px, -5 * px, 5 * px, 0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            emitAtlasBoxFull(fm,  5 * px, -5 * px, -0.5f * px,  6 * px, 5 * px, 0.50f * px, birchT, birchT, birchT, birchT, birchT, birchT);
                            glBindTexture(GL_TEXTURE_2D, Textures.glId);
                            if (dynVB.verts > 0) { dynMesh.upload(dynVB, true); dynMesh.drawQuads(); }

                            Matrix4f bpM = new Matrix4f().translate((float) d.x, (float) d.y, (float) d.z).rotateY(fYaw).rotateX(fPitch);
                            dynVB.reset();
                            emitQuadM(bpM, -5 * px, 5 * px, 0.12f * px, -5 * px, -5 * px, 0.12f * px,
                                    5 * px, -5 * px, 0.12f * px, 5 * px, 5 * px, 0.12f * px, 0f, 0f, 1f, 1f, 0.94f);
                            Textures.Tex fpTex = (d.itemId == Item.GLOW_ITEM_FRAME) ? glowItemFrameTex : itemFrameTex;
                            glBindTexture(GL_TEXTURE_2D, fpTex != null ? fpTex.id : Textures.glId);
                            dynMesh.upload(dynVB, true);
                            dynMesh.drawQuads();
                            glBindTexture(GL_TEXTURE_2D, Textures.glId);

                            if (frameHeldId > 0) {
                                Matrix4f im = new Matrix4f().translate((float) d.x, (float) d.y, (float) d.z)
                                        .rotateY(fYaw).rotateX(fPitch).translate(0f, 0f, 0.06f)
                                        .rotateZ((float) Math.toRadians(-d.rot * 45f));
                                if (hasHeld3DModel(frameHeldId)) {
                                    im.scale(1f, 1f, 0.20f);
                                    renderHeld3DModel(frameHeldId, 0.36f, 0f, lit, new Matrix4f(vp).mul(im));
                                } else if (Item.isBlock(frameHeldId) && Block.cubeIcon(frameHeldId)) {
                                    im.scale(1f, 1f, 0.16f);
                                    renderMiniBlock(frameHeldId, 0.38f, lit, new Matrix4f(vp).mul(im));
                                } else {
                                    im.scale(0.46f, 0.46f, 0.46f);
                                    entityShader.set("uMVP", new Matrix4f(vp).mul(im));
                                    if (!Item.empty(d.heldStack) && d.heldStack.hasEnchants()) {
                                        float gl = 0.20f + 0.10f * (float) Math.sin(animTime * 4.5f);
                                        entityShader.set("uTint", lit * (1f + gl * 0.30f), lit * (1f - gl * 0.25f), lit * (1f + gl * 0.85f), 1f);
                                    } else {
                                        entityShader.set("uTint", lit, lit, lit, 1f);
                                    }
                                    glBindTexture(GL_TEXTURE_2D, Textures.glId);
                                    getItemMesh3D(frameHeldId).drawQuads();
                                }
                                glBindTexture(GL_TEXTURE_2D, Textures.glId);
                            }
                        }
                    }
                }
            }
            entityShader.set("uTint", 1f, 1f, 1f, 1f);
        }

        // 3.95. Flying Firework Rockets (spinning 3D red/white rocket body with glowing tip)
        if (!entities.fireworks.isEmpty()) {
            entityShader.use();
            entityShader.set("uMVP", vp);
            entityShader.set("uOffset", 0f, 0f, 0f);
            entityShader.set("uTint", 1f, 1f, 1f, 1f);
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            int redT = Block.tex[Block.WOOL_BY_COLOR[14]][1];
            int whiteT = Block.tex[Block.WOOL][2];
            for (Entities.FireworkRocket fw : entities.fireworks) {
                if (fw.attached) continue;
                double fx = fw.prevX + (fw.x - fw.prevX) * partial;
                double fy = fw.prevY + (fw.y - fw.prevY) * partial;
                double fz = fw.prevZ + (fw.z - fw.prevZ) * partial;
                float spin = (fw.age + partial) * 0.45f;
                Matrix4f fm = new Matrix4f().translate((float) fx, (float) fy, (float) fz)
                        .rotateY((float)Math.atan2(fw.vx,fw.vz))
                        .rotateX((float)Math.atan2(Math.hypot(fw.vx,fw.vz),fw.vy))
                        .rotateY(spin).translate(0.5f, 0.5f, 0.5f);
                dynVB.reset();
                emitAtlasBoxFull(fm, -0.07f, -0.22f, -0.07f, 0.07f, 0.12f, 0.07f,
                        whiteT, whiteT, whiteT, whiteT, whiteT, whiteT);
                emitAtlasBoxFull(fm, -0.08f,  0.12f, -0.08f, 0.08f, 0.26f, 0.08f,
                        redT, redT, redT, redT, redT, redT);
                if (dynVB.verts > 0) { dynMesh.upload(dynVB, true); dynMesh.drawQuads(); }
            }
        }

        // 4. Particles (textured block chips + custom redesigned procedural particle spritesheet!)
        if (!entities.particles.isEmpty()) {
            float uW = Textures.u(whiteTex) + Textures.TS * 0.5f, vW = Textures.v(whiteTex) + Textures.TS * 0.5f;
            float rx = view.m00(), ry = view.m10(), rz = view.m20();
            float ux = view.m01(), uy = view.m11(), uz = view.m21();

            // 4a. Block chips & food crumbs (from main Textures atlas)
            dynVB.reset();
            for (Entities.Particle p : entities.particles) {
                if (p.kind > ParticleArt.P_BLOCK || (p.critSprite && p.kind == ParticleArt.P_BLOCK)) continue;
                float px = p.prevX + (p.x - p.prevX) * partial;
                float py = p.prevY + (p.y - p.prevY) * partial;
                float pz = p.prevZ + (p.z - p.prevZ) * partial;
                float s = p.size * (1f - p.age / p.life * 0.45f);
                float pl = entityLit(world, px, py, pz, sunBright);
                int r = (int) (((p.color >> 16) & 255) * pl);
                int g = (int) (((p.color >> 8) & 255) * pl);
                int b = (int) ((p.color & 255) * pl);
                float u0 = p.textured ? p.u0 : uW, v0 = p.textured ? p.v0 : vW;
                float u1 = p.textured ? p.u1 : uW, v1 = p.textured ? p.v1 : vW;
                dynVB.ensure(4 * 24);
                emitV(px - rx * s - ux * s, py - ry * s - uy * s, pz - rz * s - uz * s, u0, v1, r, g, b, 255);
                emitV(px - rx * s + ux * s, py - ry * s + uy * s, pz - rz * s + uz * s, u0, v0, r, g, b, 255);
                emitV(px + rx * s + ux * s, py + ry * s + uy * s, pz + rz * s + uz * s, u1, v0, r, g, b, 255);
                emitV(px + rx * s - ux * s, py + ry * s - uy * s, pz + rz * s - uz * s, u1, v1, r, g, b, 255);
                dynVB.verts += 4;
            }
            if (dynVB.verts > 0) {
                dynMesh.upload(dynVB, true);
                entityShader.set("uMVP", vp);
                entityShader.set("uTint", 1, 1, 1, 1);
                glBindTexture(GL_TEXTURE_2D, Textures.glId);
                dynMesh.drawQuads();
            }

            // 4b. Custom redesigned procedural particles (smoke, flame, portal, sparkle, crit, heart, bubble, redstone, glow)
            dynVB.reset();
            float[] puv = new float[4];
            for (Entities.Particle p : entities.particles) {
                int pKind = (p.kind > 0) ? p.kind : (p.critSprite ? ParticleArt.P_CRIT : 0);
                if (pKind == 0) continue;
                float px = p.prevX + (p.x - p.prevX) * partial;
                float py = p.prevY + (p.y - p.prevY) * partial;
                float pz = p.prevZ + (p.z - p.prevZ) * partial;
                float t = Math.max(0f, Math.min(1f, p.age / Math.max(0.01f, p.life)));
                float s = p.size * ((pKind == ParticleArt.P_SMOKE || pKind == ParticleArt.P_EXPLOSION) ? (0.85f + t * 0.55f) : (1f - t * 0.35f));
                float pl = p.fullBright ? 1.0f : entityLit(world, px, py, pz, sunBright);
                int r = (int) (((p.color >> 16) & 255) * pl);
                int g = (int) (((p.color >> 8) & 255) * pl);
                int b = (int) ((p.color & 255) * pl);
                int a = (int) (255f * Math.max(0.05f, 1f - t * t * 0.75f));
                ParticleArt.uv(pKind, t, puv);
                dynVB.ensure(4 * 24);
                emitV(px - rx * s - ux * s, py - ry * s - uy * s, pz - rz * s - uz * s, puv[0], puv[3], r, g, b, a);
                emitV(px - rx * s + ux * s, py - ry * s + uy * s, pz - rz * s + uz * s, puv[0], puv[1], r, g, b, a);
                emitV(px + rx * s + ux * s, py + ry * s + uy * s, pz + rz * s + uz * s, puv[2], puv[1], r, g, b, a);
                emitV(px + rx * s - ux * s, py + ry * s - uy * s, pz + rz * s - uz * s, puv[2], puv[3], r, g, b, a);
                dynVB.verts += 4;
            }
            if (dynVB.verts > 0) {
                glEnable(GL_BLEND);
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                glDepthMask(false);
                dynMesh.upload(dynVB, true);
                entityShader.set("uMVP", vp);
                entityShader.set("uTint", 1, 1, 1, 1);
                glBindTexture(GL_TEXTURE_2D, ParticleArt.texId());
                dynMesh.drawQuads();
                glDepthMask(true);
                glDisable(GL_BLEND);
            }
        }
    }

    /**
     * Renders full Minecraft 64x64 UV-mapped Steve with independent head yaw/pitch,
     * shoulder-pivoted arms, hip-pivoted legs, 3D armor layers, and held 3D item/block.
     * Also used for the live 3D interactive preview inside the Survival Inventory!
     */
    private void renderEntityShadows(World world, Player player, Entities entities, float partial) {
        if (!Settings.entityShadows) return;
        dynVB.reset();
        float u = Textures.u(whiteTex) + Textures.TS * 0.5f, v = Textures.v(whiteTex) + Textures.TS * 0.5f;
        if (player != null && cameraMode != 0) {
            double px = player.prevX + (player.x - player.prevX) * partial;
            double py = player.prevY + (player.y - player.prevY) * partial;
            double pz = player.prevZ + (player.z - player.prevZ) * partial;
            emitGroundShadow(world, px, py, pz, 0.44f, u, v);
        }
        for (Entities.Mob m : entities.mobs) {
            double mx = m.prevX + (m.x - m.prevX) * partial;
            double my = m.prevY + (m.y - m.prevY) * partial;
            double mz = m.prevZ + (m.z - m.prevZ) * partial;
            emitGroundShadow(world, mx, my, mz, m.hw * 1.22f, u, v);
        }
        for (Entities.Drop d : entities.drops) {
            double dx = d.prevX + (d.x - d.prevX) * partial;
            double dy = d.prevY + (d.y - d.prevY) * partial;
            double dz = d.prevZ + (d.z - d.prevZ) * partial;
            emitGroundShadow(world, dx, dy, dz, 0.22f, u, v);
        }
        if (dynVB.verts == 0) return;
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", vp);
        entityShader.set("uTint", 1, 1, 1, 1);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        dynMesh.drawQuads();
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    /** Soft 2-ring feathered Gaussian-falloff Minecraft 1.21.1 ground shadow (fades smoothly with height and distance). */
    private void emitGroundShadow(World world, double x, double y, double z, float rad, float u, float v) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int topY = (int) Math.floor(y);
        for (int dy = 0; dy < 3; dy++) {
            int gy = topY - dy;
            if (gy > Chunk.MIN_Y + 1 && Block.solid[world.getBlock(bx, gy - 1, bz)] && !Block.solid[world.getBlock(bx, gy, bz)]) {
                float dist = (float) (y - gy);
                if (dist < -0.1f || dist > 2.5f) return;
                float lit = entityLit(world, bx + 0.5, gy + 0.5, bz + 0.5, world.sunBrightness());
                float heightFade = Math.max(0f, 1f - dist / 2.5f);
                int aCenter = (int) (74f * heightFade * heightFade * Math.min(1f, 0.35f + lit * 0.75f));
                if (aCenter <= 2) return;
                int aMid = Math.max(1, (int) (aCenter * 0.45f));
                float sy = gy + 0.012f;
                float rOuter = rad * (1f - dist * 0.14f);
                float rInner = rOuter * 0.52f;
                int segs = 14;
                dynVB.ensure(segs * 8 * 24);
                for (int i = 0; i < segs; i++) {
                    double a0 = (i * Math.PI * 2.0) / segs;
                    double a1 = ((i + 1) * Math.PI * 2.0) / segs;
                    float ca0 = (float) Math.cos(a0), sa0 = (float) Math.sin(a0);
                    float ca1 = (float) Math.cos(a1), sa1 = (float) Math.sin(a1);
                    float ix0 = (float) x + ca0 * rInner, iz0 = (float) z + sa0 * rInner;
                    float ix1 = (float) x + ca1 * rInner, iz1 = (float) z + sa1 * rInner;
                    float ox0 = (float) x + ca0 * rOuter, oz0 = (float) z + sa0 * rOuter;
                    float ox1 = (float) x + ca1 * rOuter, oz1 = (float) z + sa1 * rOuter;
                    // Inner soft core
                    emitV((float) x, sy, (float) z, u, v, 0, 0, 0, aCenter);
                    emitV((float) x, sy, (float) z, u, v, 0, 0, 0, aCenter);
                    emitV(ix0, sy, iz0, u, v, 0, 0, 0, aMid);
                    emitV(ix1, sy, iz1, u, v, 0, 0, 0, aMid);
                    // Feathered outer rim fading smoothly to alpha=0
                    emitV(ix0, sy, iz0, u, v, 0, 0, 0, aMid);
                    emitV(ox0, sy, oz0, u, v, 0, 0, 0, 0);
                    emitV(ox1, sy, oz1, u, v, 0, 0, 0, 0);
                    emitV(ix1, sy, iz1, u, v, 0, 0, 0, aMid);
                    dynVB.verts += 8;
                }
                return;
            }
        }
    }

    public void renderPlayerModel(Player p, double px, double py, double pz,
                                  float bodyYaw, float headYaw, float headPitch, float lit, Matrix4f viewProj, float partial) {
        renderPlayerModel(p, px, py, pz, bodyYaw, headYaw, headPitch, lit, viewProj, partial, true);
    }

    public void renderPlayerModel(Player p, double px, double py, double pz,
                                  float bodyYaw, float headYaw, float headPitch, float lit, Matrix4f viewProj, float partial, boolean allowSit) {
        float sc = 1.80f / 32f; // Exact vanilla Minecraft 1.80-block standing height!
        float walkPh = lerp(p.prevWalkPhase, p.walkPhase, partial);
        float walkAmt = lerp(p.prevWalkAmount, p.walkAmount, partial);
        float swAnim = p.swingAnim;
        float walkSw = (float) Math.sin(walkPh) * 1.05f * walkAmt; // Wide ~60-degree stride at full sprint/flight!
        float punchSw = (float) Math.sin(swAnim * Math.PI) * 1.25f;
        boolean sitting = allowSit && (p.sittingInVehicle || p.ridingMob != null) && !p.gliding;
        float sneak = sitting ? 0f : p.sneakAnim;
        float sneakTilt = -0.46f * sneak; // Lean forward (-Z) smoothly around the HIPS (y = 12*sc)!
        float headRelYaw = wrapAngle(headYaw - bodyYaw);
        if (sitting) headRelYaw = Math.max(-1.75f, Math.min(1.75f, headRelYaw));

        // Hip-pivoted crouch, seated vehicle/mount pose, OR horizontal Elytra flight / fast swimming crawl pose!
        Matrix4f root = new Matrix4f().translate((float) px, (float) py, (float) pz).rotateY(bodyYaw);
        float swimA = sitting ? 0f : lerp(p.prevSwimAnim, p.swimAnim, partial);
        float swimArmOffR = 0f, swimArmOffL = 0f;
        if (!sitting && p.glidePose > .001f) {
            float pose = p.glidePose;
            float roll = lerp(p.prevGlideRoll, p.glideRoll, partial);
            float flightPitch = -(float) (Math.PI * 0.5) + headPitch;
            root.translate(0, .32f*pose, 0).rotateZ(roll*pose).rotateX(flightPitch*pose).translate(0, -16*sc*pose, 0);
            walkSw *= 1f - .88f*pose; // Limbs trail smoothly along body in flight
        } else if (sitting) {
            root.translate(0, p.sittingInVehicle ? -0.42f : -0.32f, 0);
            walkSw = 0f;
        } else if (swimA > 0.01f) {
            float swimPitch = (-(float) (Math.PI * 0.5) + headPitch) * swimA;
            root.translate(0, 0.32f * swimA, 0).rotateX(swimPitch).translate(0, -16 * sc * swimA, 0);
            walkSw = lerp(walkSw, (float) Math.sin(animTime * 9.5) * 0.45f, swimA);
            float stroke = (float) Math.sin(animTime * 7.5) * 0.95f * swimA;
            swimArmOffR = (float) Math.PI * 0.95f * swimA + stroke;
            swimArmOffL = (float) Math.PI * 0.95f * swimA - stroke;
        }

        float cosT = (float) Math.cos(sneakTilt), sinT = (float) Math.sin(sneakTilt);
        float shoulderY = 12 * sc + 12 * sc * cosT;
        float shoulderZ = 12 * sc * sinT; // sin(-0.46) < 0 -> shifts shoulders forward (-Z) along exact spine arc!
        float armY = 12 * sc + 10 * sc * cosT;
        float armZ = 10 * sc * sinT;

        boolean leftMain = (Settings.mainHand == 0);
        float rSwing = leftMain ? 0f : punchSw;
        float lSwing = leftMain ? punchSw : 0f;
        float sitArmOff = sitting ? 0.62f : 0f;
        Matrix4f mHead = new Matrix4f(root).translate(0, shoulderY, shoulderZ).rotateY(headRelYaw).rotateX(lerp(headPitch, .45f, p.glidePose));
        Matrix4f mBody = new Matrix4f(root).translate(0, 12 * sc, 0).rotateX(sneakTilt).translate(0, 12 * sc, 0);
        float rightGuard = p.shieldPose(!leftMain), leftGuard = p.shieldPose(leftMain);
        float rightPitch = walkSw * 0.88f + rSwing + swimArmOffR + sitArmOff - 0.30f * sneak;
        float leftPitch = -walkSw * 0.88f + lSwing + swimArmOffL + sitArmOff - 0.30f * sneak;
        Matrix4f mRArm = new Matrix4f(root).translate(6.14f * sc, armY, armZ)
                .rotateY(.42f * rightGuard).rotateX(lerp(rightPitch, .88f, rightGuard)).rotateZ(.032f);
        Matrix4f mLArm = new Matrix4f(root).translate(-6.14f * sc, armY, armZ)
                .rotateY(-.42f * leftGuard).rotateX(lerp(leftPitch, .88f, leftGuard)).rotateZ(-.032f);
        Matrix4f mRLeg, mLLeg;
        if (sitting) {
            float legSplay = p.sittingInVehicle ? 0.22f : 0.38f;
            mRLeg = new Matrix4f(root).translate(2 * sc, 12 * sc, 0).rotateY(-legSplay).rotateX(1.41f);
            mLLeg = new Matrix4f(root).translate(-2 * sc, 12 * sc, 0).rotateY(legSplay).rotateX(1.41f);
        } else {
            mRLeg = new Matrix4f(root).translate(2 * sc, 12 * sc, 0).rotateX(-walkSw);
            mLLeg = new Matrix4f(root).translate(-2 * sc, 12 * sc, 0).rotateX(walkSw);
        }

        // 1. Base Steve Skin (64x64) + customizable 2nd overlay layers (hidden under Invisibility while armor/items stay visible!)
        if (p.invisibilityTicks <= 0) {
            dynVB.reset();
            emitUVBox(mHead, -4 * sc, 0, -4 * sc, 8 * sc, 8 * sc, 8 * sc, 0, 0, 8, 8, 8, 64, 64);         // Head
            if (Settings.skinHat) emitUVBox(mHead, -4.3f * sc, -0.3f * sc, -4.3f * sc, 8.6f * sc, 8.6f * sc, 8.6f * sc, 32, 0, 8, 8, 8, 64, 64); // Hat layer
            emitUVBox(mBody, -4 * sc, -12 * sc, -2 * sc, 8 * sc, 12 * sc, 4 * sc, 16, 16, 8, 12, 4, 64, 64); // Torso
            if (Settings.skinJacket) emitUVBox(mBody, -4.3f * sc, -12.3f * sc, -2.3f * sc, 8.6f * sc, 12.6f * sc, 4.6f * sc, 16, 32, 8, 12, 4, 64, 64);
            emitUVBox(mRArm, -2 * sc, -10 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 40, 16, 4, 12, 4, 64, 64); // Right Arm
            if (Settings.skinRightSleeve) emitUVBox(mRArm, -2.28f * sc, -10.28f * sc, -2.28f * sc, 4.56f * sc, 12.56f * sc, 4.56f * sc, 40, 32, 4, 12, 4, 64, 64);
            emitUVBox(mLArm, -2 * sc, -10 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 32, 48, 4, 12, 4, 64, 64); // Left Arm
            if (Settings.skinLeftSleeve) emitUVBox(mLArm, -2.28f * sc, -10.28f * sc, -2.28f * sc, 4.56f * sc, 12.56f * sc, 4.56f * sc, 48, 48, 4, 12, 4, 64, 64);
            emitUVBox(mRLeg, -2 * sc, -12 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 0, 16, 4, 12, 4, 64, 64);  // Right Leg
            if (Settings.skinRightPants) emitUVBox(mRLeg, -2.28f * sc, -12.28f * sc, -2.28f * sc, 4.56f * sc, 12.56f * sc, 4.56f * sc, 0, 32, 4, 12, 4, 64, 64);
            emitUVBox(mLLeg, -2 * sc, -12 * sc, -2 * sc, 4 * sc, 12 * sc, 4 * sc, 16, 48, 4, 12, 4, 64, 64); // Left Leg
            if (Settings.skinLeftPants) emitUVBox(mLLeg, -2.28f * sc, -12.28f * sc, -2.28f * sc, 4.56f * sc, 12.56f * sc, 4.56f * sc, 0, 48, 4, 12, 4, 64, 64);

            dynMesh.upload(dynVB, true);
            entityShader.use();
            entityShader.set("uMVP", viewProj);
            entityShader.set("uOffset", 0, 0, 0);
            boolean hurt = p.hurtTimer > 0;
            entityShader.set("uTint", hurt ? lit : lit, hurt ? lit * 0.45f : lit, hurt ? lit * 0.45f : lit, 1f);
            glBindTexture(GL_TEXTURE_2D, steveTex != null ? steveTex.id : Textures.glId);
            dynMesh.drawQuads();
        } else {
            entityShader.use();
            entityShader.set("uMVP", viewProj);
            entityShader.set("uOffset", 0, 0, 0);
        }

        // 2. 3D Equipped Armor Layers, Wearable Heads/Pumpkins & Articulated Elytra Wings
        renderArmorAndWearables(p.armor, mHead, mBody, mRArm, mLArm, mRLeg, mLLeg, sc, lit, viewProj, p, 0.22f, 0.06f, 0.14f);

        // 3. Held Item / Block in Main Hand + Offhand Item in Secondary Hand
        Matrix4f mMainArm = leftMain ? mLArm : mRArm;
        Matrix4f mOffArm = leftMain ? mRArm : mLArm;
        Item.Stack held = p.held();
        if (!Item.empty(held)) {
            renderThirdPersonItem(mMainArm, p, p.dynamicItemIcon(held, true, false), held.id, leftMain, sc, lit, viewProj);
        }
        Item.Stack off = p.offhand[0];
        if (!Item.empty(off)) {
            renderThirdPersonItem(mOffArm, p, p.dynamicItemIcon(off, false, true), off.id, !leftMain, sc, lit, viewProj);
        }
    }

    private void renderArmorAndWearables(Item.Stack[] armor, Matrix4f mHead, Matrix4f mBody,
                                         Matrix4f mRArm, Matrix4f mLArm, Matrix4f mRLeg, Matrix4f mLLeg,
                                         float sc, float lit, Matrix4f viewProj,
                                         Player animPlayer, float defaultEX, float defaultEY, float defaultEZ) {
        if (armor == null) return;
        for (int slot = 0; slot < 4; slot++) {
            Item.Stack ast = armor[slot];
            if (Item.empty(ast) || !Item.isArmor(ast.id)) continue;
            int mat = Item.armorMat(ast.id);
            Textures.Tex aTex;
            if (ast.id == Item.TURTLE_HELMET) aTex = turtleArmorTex;
            else if (mat >= 0 && mat < armorL1.length) aTex = (slot == Item.AS_LEGS) ? armorL2[mat] : armorL1[mat];
            else continue;
            if (aTex == null) continue;

            float pad = (slot == Item.AS_LEGS ? 0.55f : 0.85f) * sc;
            dynVB.reset();
            if (slot == Item.AS_HELMET) {
                emitUVBox(mHead, -4 * sc - pad, -pad, -4 * sc - pad, 8 * sc + 2 * pad, 8 * sc + 2 * pad, 8 * sc + 2 * pad, 0, 0, 8, 8, 8, 64, 32);
            } else if (slot == Item.AS_CHEST) {
                emitUVBox(mBody, -4 * sc - pad, -12 * sc - pad, -2 * sc - pad, 8 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 16, 16, 8, 12, 4, 64, 32);
                emitUVBox(mRArm, -2 * sc - pad, -10 * sc - pad, -2 * sc - pad, 4 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 40, 16, 4, 12, 4, 64, 32);
                emitUVBox(mLArm, -2 * sc - pad, -10 * sc - pad, -2 * sc - pad, 4 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 40, 16, 4, 12, 4, 64, 32);
            } else if (slot == Item.AS_LEGS) {
                emitUVBox(mBody, -4 * sc - pad, -12 * sc - pad, -2 * sc - pad, 8 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 16, 16, 8, 12, 4, 64, 32);
                emitUVBox(mRLeg, -2 * sc - pad, -12 * sc - pad, -2 * sc - pad, 4 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 0, 16, 4, 12, 4, 64, 32);
                emitUVBox(mLLeg, -2 * sc - pad, -12 * sc - pad, -2 * sc - pad, 4 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 0, 16, 4, 12, 4, 64, 32);
            } else if (slot == Item.AS_BOOTS) {
                emitUVBox(mRLeg, -2 * sc - pad, -12 * sc - pad, -2 * sc - pad, 4 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 0, 16, 4, 12, 4, 64, 32);
                emitUVBox(mLLeg, -2 * sc - pad, -12 * sc - pad, -2 * sc - pad, 4 * sc + 2 * pad, 12 * sc + 2 * pad, 4 * sc + 2 * pad, 0, 16, 4, 12, 4, 64, 32);
            }
            dynMesh.upload(dynVB, true);
            float tr = mat == 0 ? 0.63f : 1f, tg = mat == 0 ? 0.40f : 1f, tb = mat == 0 ? 0.25f : 1f;
            entityShader.set("uMVP", viewProj);
            entityShader.set("uTint", lit * tr, lit * tg, lit * tb, 1f);
            glBindTexture(GL_TEXTURE_2D, aTex.id);
            dynMesh.drawQuads();
        }

        Item.Stack helmSt = armor[Item.AS_HELMET];
        if (!Item.empty(helmSt)) {
            if (Item.isMobHead(helmSt.id)) {
                int hType = Item.mobHeadType(helmSt.id);
                Textures.Tex hTex = skullTex(hType);
                int tw = hTex != null ? hTex.w : 64, th = hTex != null ? hTex.h : 32;
                float hScale = 1.12f * (sc / (1f / 16f));
                Matrix4f hm = new Matrix4f(mHead).translate(0f, (hType == 5 ? 2f : 4f) * sc, 0f).scale(hScale);
                float jawAng = (hType == 5 && animPlayer != null)
                        ? Math.max(0f, (float) Math.abs(Math.sin(animPlayer.walkPhase * 1.4f))) * 0.35f : 0f;
                dynVB.reset();
                emitSkullModel(hm, hType, tw, th, jawAng);
                dynMesh.upload(dynVB, true);
                entityShader.set("uMVP", viewProj);
                entityShader.set("uTint", lit, lit, lit, 1f);
                glBindTexture(GL_TEXTURE_2D, hTex != null ? hTex.id : Textures.glId);
                dynMesh.drawQuads();
                glBindTexture(GL_TEXTURE_2D, Textures.glId);
            } else if (helmSt.id == Block.CARVED_PUMPKIN || helmSt.id == Block.PUMPKIN) {
                renderCarvedPumpkin(8.8f * sc, lit, new Matrix4f(viewProj).mul(mHead).translate(0f, 4 * sc, 0f));
            }
        }

        Item.Stack chestSt = armor[Item.AS_CHEST];
        if (!Item.empty(chestSt) && chestSt.id == Item.ELYTRA && elytraTex != null) {
            float erx = defaultEX, ery = defaultEY, erz = defaultEZ;
            if (animPlayer != null) {
                erx = animPlayer.elytraRotX;
                ery = animPlayer.elytraRotY;
                erz = animPlayer.elytraRotZ;
            }
            Matrix4f mLWing = new Matrix4f(mBody)
                    .translate(-1.5f * sc, -0.6f * sc, 2.5f * sc)
                    .rotateX(-erx)
                    .rotateY(ery)
                    .rotateZ(-erz);
            Matrix4f mRWing = new Matrix4f(mBody)
                    .translate(1.5f * sc, -0.6f * sc, 2.5f * sc)
                    .rotateX(-erx)
                    .rotateY(-ery)
                    .rotateZ(erz);
            dynVB.reset();
            emitElytraWing(mLWing, -8.5f * sc, -20f * sc, -0.5f * sc, 10f * sc, 20f * sc, 2f * sc, true);
            emitElytraWing(mRWing, -1.5f * sc, -20f * sc, -0.5f * sc, 10f * sc, 20f * sc, 2f * sc, false);
            dynMesh.upload(dynVB, true);
            boolean broken = chestSt.damage >= Item.maxDamage[Item.ELYTRA] - 1;
            entityShader.set("uMVP", viewProj);
            entityShader.set("uTint", broken ? lit * 0.65f : lit, broken ? lit * 0.62f : lit, broken ? lit * 0.68f : lit, 1f);
            glBindTexture(GL_TEXTURE_2D, elytraTex.id);
            dynMesh.drawQuads();
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
        }
    }

    private void renderThirdPersonItem(Matrix4f mArm, Player p, int dynTile, int itemId, boolean isLeftArm, float sc, float lit, Matrix4f viewProj) {
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        if (itemId == Item.TRIDENT) {
            Matrix4f mTr = new Matrix4f(mArm).translate(0, -9 * sc, -1 * sc)
                    .rotateX((float) Math.toRadians(p != null && p.usingTrident ? -90f : 12f))
                    .scale(0.85f);
            render3DTrident(new Matrix4f(viewProj).mul(mTr), lit);
            return;
        }
        if (hasHeld3DModel(itemId)) {
            Matrix4f mItem = new Matrix4f(mArm).translate(0, -9 * sc, -3 * sc).rotateY((float) Math.toRadians(45));
            renderHeld3DModel(itemId, 0.30f, 0f, lit, new Matrix4f(viewProj).mul(mItem));
            return;
        }
        if (Item.isBlock(itemId) && Block.cubeIcon(itemId)) {
            Matrix4f mItem = new Matrix4f(mArm).translate(0, -9 * sc, -3 * sc).rotateY((float) Math.toRadians(45));
            renderMiniBlock(itemId, 0.30f, lit, new Matrix4f(viewProj).mul(mItem));
            return;
        }
        if (itemId == Item.SHIELD) {
            float guard = p == null ? 0f : p.shieldPose(isLeftArm == (Settings.mainHand == 0));
            float side = isLeftArm ? -1f : 1f;
            // Pivot at the fist and counter the raised arm so the plate stays upright.
            Matrix4f mItem = new Matrix4f(mArm).translate(0, -8 * sc, 0)
                    .rotateX(-.88f * guard)
                    .rotateY(-side * lerp(1.15f, .42f, guard))
                    .scale(15f * sc).translate(0, 0, -3f / 16f);
            render3DShield(new Matrix4f(viewProj).mul(mItem), lit);
            return;
        }
        Matrix4f mItem;
        if (Item.isHandheldRod(itemId)) {
            mItem = new Matrix4f(mArm).translate(0, -9 * sc, -3 * sc)
                    .rotateY((float) Math.toRadians(90f))
                    .rotateZ((float) Math.toRadians(-5f))
                    .scale(0.68f, 0.68f, 0.68f)
                    .translate(0.25f, 0.25f, 0f);
        } else if (itemId == Item.BOW || itemId == Item.CROSSBOW) {
            mItem = new Matrix4f(mArm).translate(0, -9 * sc, -3.5f * sc)
                    .rotateY((float) Math.toRadians(-90f))
                    .rotateZ((float) Math.toRadians(45f))
                    .scale(0.62f, 0.62f, 0.62f);
        } else if (Item.isHandheld(itemId)) {
            mItem = new Matrix4f(mArm).translate(0, -9 * sc, -2.5f * sc)
                    .rotateY((float) Math.toRadians(-90f))
                    .rotateZ((float) Math.toRadians(80f))
                    .scale(0.68f, 0.68f, 0.68f)
                    .translate(0.28f, 0.28f, 0f);
        } else {
            mItem = new Matrix4f(mArm).translate(0, -9 * sc, -2.5f * sc)
                    .scale(0.45f, 0.45f, 0.45f);
        }
        entityShader.set("uMVP", new Matrix4f(viewProj).mul(mItem));
        entityShader.set("uTint", lit, lit, lit, 1f);
        getTileMesh3D(dynTile).drawQuads();
    }

    /** Render live interactive 3D Steve inside the Survival Inventory GUI box! */
    public void renderInventoryPreview(Player p, float cxPx, float cyPx, float sizePx, float lookOffsetX, float lookOffsetY) {
        glClear(GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);

        Matrix4f guiProj = new Matrix4f().ortho(0, Main.width, Main.height, 0, -200, 200);
        // Translate to preview box center, flip Y for 3D up, scale up
        Matrix4f guiView = new Matrix4f()
                .translate(cxPx, cyPx, 0)
                .scale(sizePx, -sizePx, sizePx)
                .rotateX((float) Math.toRadians(-8));
        Matrix4f mvp = guiProj.mul(guiView);

        entityShader.use();
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);

        float bodyY = (float) Math.PI + Math.max(-0.55f, Math.min(0.55f, lookOffsetX * 0.004f));
        float headY = (float) Math.PI + Math.max(-1.05f, Math.min(1.05f, lookOffsetX * 0.009f));
        float headP = Math.max(-0.65f, Math.min(0.65f, -lookOffsetY * 0.008f));
        renderPlayerModel(p, 0, -0.95, 0, bodyY, headY, headP, 1.0f, mvp, 1f, false);
        glDisable(GL_DEPTH_TEST);
    }

    Textures.Tex villagerCompositeTex(Entities.Mob m) { return getVillagerCompositeTex(m); }

    private String[] villagerLayerPaths(Entities.Mob m, String[] outKey) {
        boolean zv = (m.type == Entities.MOB_ZOMBIE_VILLAGER);
        String dir = zv ? "entity/zombie_villager/" : "entity/villager/";
        String base = dir + (zv ? "zombie_villager.png" : "villager.png");
        int bi = Math.max(0, Math.min(VillagerTrades.BIOME_KEYS.length - 1, m.villagerBiome));
        String biomePath = dir + "type/" + VillagerTrades.BIOME_KEYS[bi] + ".png";
        int pi = Math.max(0, Math.min(VillagerTrades.PROF_KEYS.length - 1, m.profession));
        String profKey = VillagerTrades.PROF_KEYS[pi];
        String profPath = profKey != null ? (dir + "profession/" + profKey + ".png") : null;
        int li = Math.max(0, Math.min(4, m.villagerLevel - 1));
        String lvlPath = (pi >= VillagerTrades.PROF_FARMER) ? (dir + "profession_level/" + VillagerTrades.LEVEL_KEYS[li] + ".png") : null;
        outKey[0] = (zv ? "zv7_" : "v7_") + bi + "_" + pi + "_" + (lvlPath != null ? li : -1);
        return new String[]{base, biomePath, profPath, lvlPath};
    }

    private Textures.Tex getVillagerCompositeTex(Entities.Mob m) {
        String[] k = new String[1];
        String[] p = villagerLayerPaths(m, k);
        Textures.Tex t = Textures.compositeVillagerTex(k[0], p[0], p[1], p[2], p[3]);
        return t != null ? t : mobTex[m.type];
    }

    java.awt.image.BufferedImage villagerCompositeImage(Entities.Mob m) {
        String[] k = new String[1];
        String[] p = villagerLayerPaths(m, k);
        return Textures.compositeVillagerImage(k[0], p[0], p[1], p[2], p[3]);
    }

    /** Official UV-mapped Minecraft mob rendering using texstures/entity/*.png! */
    private void renderTexturedMob(Entities.Mob m, double mx, double my, double mz, float mYaw, float mWalk, float mWalkSpd, float lit) {
        boolean isVil = (m.type == Entities.MOB_VILLAGER || m.type == Entities.MOB_ZOMBIE_VILLAGER);
        Textures.Tex tex = isVil ? getVillagerCompositeTex(m) : mobTex[m.type];
        float px = 1f / 16f;
        float swing = (float) Math.sin(mWalk) * 0.65f * mWalkSpd;
        // Curing tremble jitter on Zombie Villager!
        if (m.curingTicks > 0) {
            mx += Math.sin(animTime * 68.0) * 0.042;
            mz += Math.cos(animTime * 61.0) * 0.042;
        }
        // Entities.java moves along (-sin(yaw), +cos(yaw)). In JOML rotateY(a), model forward -Z maps to
        // (-sin(a), -cos(a)). Thus a = PI - mYaw gives (-sin(mYaw), +cos(mYaw)) -> mobs ALWAYS walk forward!
        Matrix4f root = new Matrix4f().translate((float) mx, (float) my, (float) mz).rotateY((float) Math.PI - mYaw);
        if (m.sleeping) root.translate(0, 0.25f, 0).rotateX((float) (Math.PI * 0.5));
        // Subtle 18% vanilla Creeper pre-explosion swell (no giant 3-block balloon!)
        float swell = m.type == Entities.MOB_CREEPER && m.fuseTimer > 0 ? (1f + Math.min(1f, m.fuseTimer / 30f) * 0.18f) : 1f;
        if (swell != 1f) root.scale(swell, swell, swell);
        // -PI/2 puts local +Z (back/spine UV) on TOP (+Y), local -Z (belly/udder/nipples UV) on BOTTOM (-Y),
        // local +Y (chest) at FRONT (-Z), and local -Y (tail/rear) at BACK (+Z)!
        float bodyPitch = (float) (-Math.PI * 0.5);

        dynVB.reset();
        int tw = tex != null ? tex.w : 64, th = tex != null ? tex.h : 32;
        if (m.type == Entities.MOB_PIG) {
            emitUVBox(new Matrix4f(root).translate(0, 12 * px, -8 * px), -4 * px, -4 * px, -4 * px, 8 * px, 8 * px, 8 * px, 0, 0, 8, 8, 8, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 11 * px, -12.5f * px), -2 * px, -1.5f * px, -0.5f * px, 4 * px, 3 * px, 1 * px, 16, 16, 4, 3, 1, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 10 * px, 0).rotateX(bodyPitch), -5 * px, -8 * px, -4 * px, 10 * px, 16 * px, 8 * px, 28, 8, 10, 16, 8, tw, th);
            emitUVBox(new Matrix4f(root).translate(-3 * px, 6 * px, -5 * px).rotateX(swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(3 * px, 6 * px, -5 * px).rotateX(-swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(-3 * px, 6 * px, 6 * px).rotateX(-swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(3 * px, 6 * px, 6 * px).rotateX(swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
        } else if (m.type == Entities.MOB_COW) {
            emitUVBox(new Matrix4f(root).translate(0, 20 * px, -10 * px), -4 * px, -4 * px, -3 * px, 8 * px, 8 * px, 6 * px, 0, 0, 8, 8, 6, tw, th);
            emitUVBox(new Matrix4f(root).translate(-4.5f * px, 24 * px, -10.5f * px), -0.5f * px, -1.5f * px, -0.5f * px, 1 * px, 3 * px, 1 * px, 22, 0, 1, 3, 1, tw, th);
            emitUVBox(new Matrix4f(root).translate(4.5f * px, 24 * px, -10.5f * px), -0.5f * px, -1.5f * px, -0.5f * px, 1 * px, 3 * px, 1 * px, 22, 0, 1, 3, 1, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 17 * px, 0).rotateX(bodyPitch), -6 * px, -9 * px, -5 * px, 12 * px, 18 * px, 10 * px, 18, 4, 12, 18, 10, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 11.5f * px, 5 * px).rotateX(bodyPitch), -2 * px, -3 * px, -0.5f * px, 4 * px, 6 * px, 1 * px, 52, 0, 4, 6, 1, tw, th);
            emitUVBox(new Matrix4f(root).translate(-4 * px, 12 * px, -6 * px).rotateX(swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(4 * px, 12 * px, -6 * px).rotateX(-swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(-4 * px, 12 * px, 7 * px).rotateX(-swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(4 * px, 12 * px, 7 * px).rotateX(swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
        } else if (m.type == Entities.MOB_SHEEP) {
            // Sheep head shifted forward along -Z so muzzle clearly protrudes in front of wool coat!
            emitUVBox(new Matrix4f(root).translate(0, 18 * px, -10.5f * px), -3 * px, -3 * px, -4 * px, 6 * px, 6 * px, 8 * px, 0, 0, 6, 6, 8, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 15 * px, 0).rotateX(bodyPitch), -4 * px, -8 * px, -3 * px, 8 * px, 16 * px, 6 * px, 28, 8, 8, 16, 6, tw, th);
            emitUVBox(new Matrix4f(root).translate(-3 * px, 12 * px, -5 * px).rotateX(swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(3 * px, 12 * px, -5 * px).rotateX(-swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(-3 * px, 12 * px, 6 * px).rotateX(-swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(3 * px, 12 * px, 6 * px).rotateX(swing), -2 * px, -12 * px, -2 * px, 4 * px, 12 * px, 4 * px, 0, 16, 4, 12, 4, tw, th);
        } else if (m.type == Entities.MOB_CHICKEN) {
            emitUVBox(new Matrix4f(root).translate(0, 9 * px, -4 * px), -2 * px, 0, -1.5f * px, 4 * px, 6 * px, 3 * px, 0, 0, 4, 6, 3, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 11 * px, -6.5f * px), -2 * px, 0, -1 * px, 4 * px, 2 * px, 2 * px, 14, 0, 4, 2, 2, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 9 * px, -5.5f * px), -1 * px, 0, -1 * px, 2 * px, 2 * px, 2 * px, 14, 4, 2, 2, 2, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 8 * px, 0).rotateX(bodyPitch), -3 * px, -4 * px, -3 * px, 6 * px, 8 * px, 6 * px, 0, 9, 6, 8, 6, tw, th);
            emitUVBox(new Matrix4f(root).translate(-3.5f * px, 9 * px, 0), -0.5f * px, -2 * px, -3 * px, 1 * px, 4 * px, 6 * px, 24, 13, 1, 4, 6, tw, th);
            emitUVBox(new Matrix4f(root).translate(3.5f * px, 9 * px, 0), -0.5f * px, -2 * px, -3 * px, 1 * px, 4 * px, 6 * px, 24, 13, 1, 4, 6, tw, th);
            emitUVBox(new Matrix4f(root).translate(-1.5f * px, 5 * px, 0).rotateX(swing), -1 * px, -5 * px, -1 * px, 2 * px, 5 * px, 2 * px, 26, 0, 3, 5, 3, tw, th);
            emitUVBox(new Matrix4f(root).translate(1.5f * px, 5 * px, 0).rotateX(-swing), -1 * px, -5 * px, -1 * px, 2 * px, 5 * px, 2 * px, 26, 0, 3, 5, 3, tw, th);
        } else if (m.type == Entities.MOB_CREEPER) {
            emitUVBox(new Matrix4f(root).translate(0, 18 * px, 0), -4 * px, 0, -4 * px, 8 * px, 8 * px, 8 * px, 0, 0, 8, 8, 8, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 18 * px, 0), -4 * px, -12 * px, -2 * px, 8 * px, 12 * px, 4 * px, 16, 16, 8, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(-2 * px, 6 * px, -4 * px).rotateX(swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(2 * px, 6 * px, -4 * px).rotateX(-swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(-2 * px, 6 * px, 4 * px).rotateX(-swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(2 * px, 6 * px, 4 * px).rotateX(swing), -2 * px, -6 * px, -2 * px, 4 * px, 6 * px, 4 * px, 0, 16, 4, 6, 4, tw, th);
        } else if (m.type == Entities.MOB_SPIDER) {
            emitUVBox(new Matrix4f(root).translate(0, 6 * px, -7 * px), -4 * px, -4 * px, -4 * px, 8 * px, 8 * px, 8 * px, 32, 4, 8, 8, 8, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 6 * px, 0), -3 * px, -3 * px, -3 * px, 6 * px, 6 * px, 6 * px, 0, 0, 6, 6, 6, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 7 * px, 9 * px), -5 * px, -4 * px, -6 * px, 10 * px, 8 * px, 12 * px, 0, 12, 10, 8, 12, tw, th);
            for (int i = 0; i < 4; i++) {
                float a = -0.55f + i * 0.36f + ((i & 1) == 0 ? swing : -swing) * 0.25f;
                emitUVBox(new Matrix4f(root).translate(3 * px, 5 * px, -2 * px + i * 2 * px).rotateY(a).rotateZ(-0.35f), 0, -1 * px, -1 * px, 14 * px, 2 * px, 2 * px, 18, 0, 16, 2, 2, tw, th);
                emitUVBox(new Matrix4f(root).translate(-3 * px, 5 * px, -2 * px + i * 2 * px).rotateY(-a).rotateZ(0.35f), -14 * px, -1 * px, -1 * px, 14 * px, 2 * px, 2 * px, 18, 0, 16, 2, 2, tw, th);
            }
        } else if (m.type == Entities.MOB_VILLAGER || m.type == Entities.MOB_ZOMBIE_VILLAGER) {
            // Official 1.95-block Minecraft Villager / Zombie Villager model: tall 8x10x8 head, protruding nose,
            // layered biome + profession robe, crossed arms (Villager) or outstretched zombie arms (Zombie Villager)!
            float vp = 1.95f / 34f;
            float headShake = m.headShakeTimer > 0 ? (float) Math.sin(animTime * 28.0) * 0.45f : 0f;
            float headNod = m.nodTimer > 0 ? (float) Math.sin(animTime * 16.0) * 0.16f : 0f;
            Matrix4f mHead = new Matrix4f(root).translate(0, 24 * vp, 0).rotateY(headShake).rotateX(headNod);
            emitUVBox(mHead, -4 * vp, 0, -4 * vp, 8 * vp, 10 * vp, 8 * vp, 0, 0, 8, 10, 8, 64, 64);        // Head
            emitUVBox(mHead, -1 * vp, -1 * vp, -6 * vp, 2 * vp, 4 * vp, 2 * vp, 24, 0, 2, 4, 2, 64, 64);   // Villager Nose!
            emitUVBox(mHead, -4.4f * vp, -0.3f * vp, -4.4f * vp, 8.8f * vp, 10.6f * vp, 8.8f * vp, 32, 0, 8, 10, 8, 64, 64); // Hat / Hood
            // Torso + Long Robe
            emitUVBox(new Matrix4f(root).translate(0, 24 * vp, 0), -4 * vp, -12 * vp, -3 * vp, 8 * vp, 12 * vp, 6 * vp, 16, 20, 8, 12, 6, 64, 64);
            emitUVBox(new Matrix4f(root).translate(0, 24 * vp, 0), -4.5f * vp, -18 * vp, -3.5f * vp, 9 * vp, 18 * vp, 7 * vp, 0, 38, 8, 18, 6, 64, 64);
            if (m.type == Entities.MOB_VILLAGER) {
                // Iconic folded/crossed villager arms across chest!
                Matrix4f mArms = new Matrix4f(root).translate(0, 21.5f * vp, -1 * vp).rotateX((float) Math.toRadians(42));
                emitUVBox(mArms, -8 * vp, -7 * vp, -2 * vp, 4 * vp, 8 * vp, 4 * vp, 44, 22, 4, 8, 4, 64, 64);
                emitUVBox(mArms, 4 * vp, -7 * vp, -2 * vp, 4 * vp, 8 * vp, 4 * vp, 44, 22, 4, 8, 4, 64, 64);
                emitUVBox(mArms, -4 * vp, -7 * vp, -2 * vp, 8 * vp, 4 * vp, 4 * vp, 40, 38, 8, 4, 4, 64, 64);
            } else {
                // Zombie Villager outstretched arms!
                emitUVBox(new Matrix4f(root).translate(6 * vp, 22 * vp, 0).rotateX((float) Math.toRadians(88)), -2 * vp, -10 * vp, -2 * vp, 4 * vp, 12 * vp, 4 * vp, 44, 22, 4, 12, 4, 64, 64);
                emitUVBox(new Matrix4f(root).translate(-6 * vp, 22 * vp, 0).rotateX((float) Math.toRadians(88)), -2 * vp, -10 * vp, -2 * vp, 4 * vp, 12 * vp, 4 * vp, 44, 22, 4, 12, 4, 64, 64);
            }
            // Legs
            emitUVBox(new Matrix4f(root).translate(2 * vp, 12 * vp, 0).rotateX(-swing), -2 * vp, -12 * vp, -2 * vp, 4 * vp, 12 * vp, 4 * vp, 0, 22, 4, 12, 4, 64, 64);
            emitUVBox(new Matrix4f(root).translate(-2 * vp, 12 * vp, 0).rotateX(swing), -2 * vp, -12 * vp, -2 * vp, 4 * vp, 12 * vp, 4 * vp, 0, 22, 4, 12, 4, 64, 64);
        } else {
            // Zombie (full vanilla 1.95-block humanoid scale!) / Skeleton
            boolean skel = m.type == Entities.MOB_SKELETON;
            float hp = skel ? (1.92f / 32f) : (1.95f / 32f);
            float lw = skel ? 2 * hp : 4 * hp;
            float armOff = skel ? 5 * hp : 6 * hp;
            int lu = skel ? 2 : 4;
            emitUVBox(new Matrix4f(root).translate(0, 24 * hp, 0), -4 * hp, 0, -4 * hp, 8 * hp, 8 * hp, 8 * hp, 0, 0, 8, 8, 8, tw, th);
            emitUVBox(new Matrix4f(root).translate(0, 24 * hp, 0), -4 * hp, -12 * hp, -2 * hp, 8 * hp, 12 * hp, 4 * hp, 16, 16, 8, 12, 4, tw, th);
            emitUVBox(new Matrix4f(root).translate(armOff, 22 * hp, 0).rotateX((float) Math.toRadians(88)), -lw * 0.5f, -10 * hp, -lw * 0.5f, lw, 12 * hp, lw, 40, 16, lu, 12, lu, tw, th);
            emitUVBox(new Matrix4f(root).translate(-armOff, 22 * hp, 0).rotateX((float) Math.toRadians(88)), -lw * 0.5f, -10 * hp, -lw * 0.5f, lw, 12 * hp, lw, 40, 16, lu, 12, lu, tw, th);
            emitUVBox(new Matrix4f(root).translate(2 * hp, 12 * hp, 0).rotateX(-swing), -lw * 0.5f, -12 * hp, -lw * 0.5f, lw, 12 * hp, lw, 0, 16, lu, 12, lu, tw, th);
            emitUVBox(new Matrix4f(root).translate(-2 * hp, 12 * hp, 0).rotateX(swing), -lw * 0.5f, -12 * hp, -lw * 0.5f, lw, 12 * hp, lw, 0, 16, lu, 12, lu, tw, th);
        }

        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", vp);
        boolean fuseWhite = m.type == Entities.MOB_CREEPER && m.fuseTimer > 0 && ((m.fuseTimer / 3) & 1) == 1;
        if (fuseWhite) entityShader.set("uTint", 1.85f, 1.85f, 1.85f, 1f);
        else if (m.hurtTimer > 0) entityShader.set("uTint", lit * 1.12f, lit * 0.66f, lit * 0.66f, 1f); // Soft translucent red hurt flash
        else entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, tex != null ? tex.id : Textures.glId);
        dynMesh.drawQuads();

        // Fluffy white wool outer coat for Sheep using official sheep_fur.png!
        if (m.type == Entities.MOB_SHEEP && sheepFurTex != null) {
            int fw = sheepFurTex.w, fh = sheepFurTex.h;
            float hp = 0.6f * px, bp = 1.75f * px, lp = 0.5f * px;
            dynVB.reset();
            emitUVBox(new Matrix4f(root).translate(0, 18 * px, -9.5f * px),
                    -3 * px - hp, -3 * px - hp, -3 * px - hp, 6 * px + 2 * hp, 6 * px + 2 * hp, 6 * px + 2 * hp, 0, 0, 6, 6, 6, fw, fh);
            emitUVBox(new Matrix4f(root).translate(0, 15 * px, 0).rotateX(bodyPitch),
                    -4 * px - bp, -8 * px - bp, -3 * px - bp, 8 * px + 2 * bp, 16 * px + 2 * bp, 6 * px + 2 * bp, 28, 8, 8, 16, 6, fw, fh);
            emitUVBox(new Matrix4f(root).translate(-3 * px, 12 * px, -5 * px).rotateX(swing),
                    -2 * px - lp, -6 * px - lp, -2 * px - lp, 4 * px + 2 * lp, 6 * px + 2 * lp, 4 * px + 2 * lp, 0, 16, 4, 6, 4, fw, fh);
            emitUVBox(new Matrix4f(root).translate(3 * px, 12 * px, -5 * px).rotateX(-swing),
                    -2 * px - lp, -6 * px - lp, -2 * px - lp, 4 * px + 2 * lp, 6 * px + 2 * lp, 4 * px + 2 * lp, 0, 16, 4, 6, 4, fw, fh);
            emitUVBox(new Matrix4f(root).translate(-3 * px, 12 * px, 6 * px).rotateX(-swing),
                    -2 * px - lp, -6 * px - lp, -2 * px - lp, 4 * px + 2 * lp, 6 * px + 2 * lp, 4 * px + 2 * lp, 0, 16, 4, 6, 4, fw, fh);
            emitUVBox(new Matrix4f(root).translate(3 * px, 12 * px, 6 * px).rotateX(swing),
                    -2 * px - lp, -6 * px - lp, -2 * px - lp, 4 * px + 2 * lp, 6 * px + 2 * lp, 4 * px + 2 * lp, 0, 16, 4, 6, 4, fw, fh);
            dynMesh.upload(dynVB, true);
            glBindTexture(GL_TEXTURE_2D, sheepFurTex.id);
            dynMesh.drawQuads();
        }

        // Skeleton 3D Bow aimed forward in its right hand!
        if (m.type == Entities.MOB_SKELETON) {
            Matrix4f bowMat = new Matrix4f(root)
                    .translate(5 * px, 22 * px, -11 * px)
                    .rotateY((float) Math.toRadians(-90))
                    .rotateZ((float) Math.toRadians(45))
                    .scale(0.62f, 0.62f, 0.62f);
            entityShader.set("uMVP", new Matrix4f(vp).mul(bowMat));
            entityShader.set("uTint", lit, lit, lit, 1f);
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            getItemMesh3D(Item.BOW).drawQuads();
        }
    }

    /** Animated 3D flames wrapping any burning Player (in F5) or burning Mob! */
    private void renderEntityFlames(double ex, double ey, double ez, float hw, float h) {
        int texId = Block.tex[Block.FIRE][2];
        float u0 = Textures.u(texId), v0 = Textures.v(texId), u1 = u0 + Textures.TS, v1 = v0 + Textures.TS;
        float x0 = (float) ex - hw, x1 = (float) ex + hw;
        float y0 = (float) ey, y1 = (float) ey + h;
        float z0 = (float) ez - hw, z1 = (float) ez + hw;
        dynVB.reset();
        dynVB.ensure(16 * 24);
        emitV(x0, y1, z0, u0, v0, 255, 255, 255, 255); emitV(x0, y0, z0, u0, v1, 255, 255, 255, 255);
        emitV(x1, y0, z0, u1, v1, 255, 255, 255, 255); emitV(x1, y1, z0, u1, v0, 255, 255, 255, 255);
        emitV(x1, y1, z1, u0, v0, 255, 255, 255, 255); emitV(x1, y0, z1, u0, v1, 255, 255, 255, 255);
        emitV(x0, y0, z1, u1, v1, 255, 255, 255, 255); emitV(x0, y1, z1, u1, v0, 255, 255, 255, 255);
        emitV(x0, y1, z1, u0, v0, 255, 255, 255, 255); emitV(x0, y0, z1, u0, v1, 255, 255, 255, 255);
        emitV(x0, y0, z0, u1, v1, 255, 255, 255, 255); emitV(x0, y1, z0, u1, v0, 255, 255, 255, 255);
        emitV(x1, y1, z0, u0, v0, 255, 255, 255, 255); emitV(x1, y0, z0, u0, v1, 255, 255, 255, 255);
        emitV(x1, y0, z1, u1, v1, 255, 255, 255, 255); emitV(x1, y1, z1, u1, v0, 255, 255, 255, 255);
        dynVB.verts += 16;
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", vp);
        entityShader.set("uTint", 1f, 1f, 1f, 1f);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        dynMesh.drawQuads();
    }

    void emitSolidBoxM(Matrix4f mat, float x0, float y0, float z0, float sx, float sy, float sz,
                               float u, float v, int r, int g, int b) {
        float x1 = x0 + sx, y1 = y0 + sy, z1 = z0 + sz;
        emitSolidQuadM(mat, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u, v, r, g, b, 0.92f);
        emitSolidQuadM(mat, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u, v, r, g, b, 0.85f);
        emitSolidQuadM(mat, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u, v, r, g, b, 0.78f);
        emitSolidQuadM(mat, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u, v, r, g, b, 0.78f);
        emitSolidQuadM(mat, x1, y1, z1, x1, y1, z0, x0, y1, z0, x0, y1, z1, u, v, r, g, b, 1.00f);
        emitSolidQuadM(mat, x1, y0, z0, x1, y0, z1, x0, y0, z1, x0, y0, z0, u, v, r, g, b, 0.65f);
    }

    private void emitSolidQuadM(Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                                float x2, float y2, float z2, float x3, float y3, float z3,
                                float u, float v, int r, int g, int b, float shade) {
        int cr = (int) (r * shade), cg = (int) (g * shade), cb = (int) (b * shade);
        dynVB.ensure(4 * 24);
        tmpV.set(x0, y0, z0, 1f).mul(mat); dynVB.f(tmpV.x).f(tmpV.y).f(tmpV.z).f(u).f(v).b(cr).b(cg).b(cb).b(255);
        tmpV.set(x1, y1, z1, 1f).mul(mat); dynVB.f(tmpV.x).f(tmpV.y).f(tmpV.z).f(u).f(v).b(cr).b(cg).b(cb).b(255);
        tmpV.set(x2, y2, z2, 1f).mul(mat); dynVB.f(tmpV.x).f(tmpV.y).f(tmpV.z).f(u).f(v).b(cr).b(cg).b(cb).b(255);
        tmpV.set(x3, y3, z3, 1f).mul(mat); dynVB.f(tmpV.x).f(tmpV.y).f(tmpV.z).f(u).f(v).b(cr).b(cg).b(cb).b(255);
        dynVB.verts += 4;
    }

    private void emitElytraWing(Matrix4f mat, float x0, float y0, float z0, float sx, float sy, float sz, boolean mirror) {
        float x1 = x0 + sx, y1 = y0 + sy, z1 = z0 + sz;
        int u0 = mirror ? 46 : 36, u1 = mirror ? 36 : 46;
        // Both rear (+Z) and chest-facing (-Z) faces render the feathered wing region symmetrically
        emitUVQuad(mat, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, 2, u1, 22, 64, 32, 0.90f);
        emitUVQuad(mat, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, 2, u1, 22, 64, 32, 0.98f);
        emitUVQuad(mat, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 34, 2, 36, 22, 64, 32, 0.78f);
        emitUVQuad(mat, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, 34, 2, 36, 22, 64, 32, 0.78f);
        emitUVQuad(mat, x1, y1, z1, x1, y1, z0, x0, y1, z0, x0, y1, z1, 35, 0, 43, 2, 64, 32, 1.0f);
        emitUVQuad(mat, x1, y0, z1, x1, y0, z0, x0, y0, z0, x0, y0, z1, 39, 20, 45, 22, 64, 32, 0.68f);
    }

    /** Emit a Minecraft box-UV mapped cuboid transformed by `mat` (-Z front, +Z back, +X right, -X left, +Y top). */
    void emitUVBox(Matrix4f mat, float x0, float y0, float z0, float sx, float sy, float sz,
                           int u, int v, int pw, int ph, int pd, int tw, int th) {
        emitUVBoxEx(mat, x0, y0, z0, sx, sy, sz, u, v, pw, ph, pd, tw, th, false);
    }

    /** Emit a Minecraft box-UV cuboid with optional horizontal UV mirroring (`mirror = true`). */
    void emitUVBoxEx(Matrix4f mat, float x0, float y0, float z0, float sx, float sy, float sz,
                     int u, int v, int pw, int ph, int pd, int tw, int th, boolean mirror) {
        float x1 = x0 + sx, y1 = y0 + sy, z1 = z0 + sz;
        float iu = 1f / tw, iv = 1f / th;
        float fU0 = (u + pd) * iu, fU1 = (u + pd + pw) * iu;
        float bU0 = (u + pd + pw + pd) * iu, bU1 = (u + pd + pw + pd + pw) * iu;
        float rU0 = u * iu, rU1 = (u + pd) * iu;
        float lU0 = (u + pd + pw) * iu, lU1 = (u + pd + pw + pd) * iu;
        float tU0 = fU0, tU1 = fU1;
        float dU0 = (u + pd + pw) * iu, dU1 = (u + pd + pw + pw) * iu;
        if (mirror) {
            float t;
            t = fU0; fU0 = fU1; fU1 = t;
            t = bU0; bU0 = bU1; bU1 = t;
            float nr0 = lU1, nr1 = lU0;
            float nl0 = rU1, nl1 = rU0;
            rU0 = nr0; rU1 = nr1; lU0 = nl0; lU1 = nl1;
            t = tU0; tU0 = tU1; tU1 = t;
            t = dU0; dU0 = dU1; dU1 = t;
        }
        float vMid = (v + pd) * iv, vBot = (v + pd + ph) * iv, vTop = v * iv;
        // Front (-Z)
        emitQuadM(mat, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, fU0, vMid, fU1, vBot, 0.94f);
        // Back (+Z)
        emitQuadM(mat, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, bU0, vMid, bU1, vBot, 0.85f);
        // Right (+X)
        emitQuadM(mat, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, rU0, vMid, rU1, vBot, 0.78f);
        // Left (-X)
        emitQuadM(mat, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, lU0, vMid, lU1, vBot, 0.78f);
        // Top (+Y)
        emitQuadM(mat, x1, y1, z1, x1, y1, z0, x0, y1, z0, x0, y1, z1, tU0, vTop, tU1, vMid, 1.0f);
        // Bottom (-Y)
        emitQuadM(mat, x1, y0, z1, x1, y0, z0, x0, y0, z0, x0, y0, z1, dU0, vTop, dU1, vMid, 0.62f);
    }

    /** Emit a single UV-mapped quad using pixel coordinates on a tw x th texture. */
    void emitUVQuad(Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                    float x2, float y2, float z2, float x3, float y3, float z3,
                    int pu0, int pv0, int pu1, int pv1, int tw, int th, float shade) {
        emitQuadM(mat, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3,
                pu0 / (float) tw, pv0 / (float) th, pu1 / (float) tw, pv1 / (float) th, shade);
    }

    private void emitQuadM(Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                           float x2, float y2, float z2, float x3, float y3, float z3,
                           float u0, float v0, float u1, float v1, float shade) {
        int c = Math.max(0, Math.min(255, (int) (255 * shade)));
        dynVB.ensure(4 * 24);
        emitMV(mat, x0, y0, z0, u0, v0, c);
        emitMV(mat, x1, y1, z1, u0, v1, c);
        emitMV(mat, x2, y2, z2, u1, v1, c);
        emitMV(mat, x3, y3, z3, u1, v0, c);
        dynVB.verts += 4;
    }

    private void emitMV(Matrix4f mat, float x, float y, float z, float u, float v, int c) {
        tmpV.set(x, y, z, 1f).mul(mat);
        dynVB.f(tmpV.x).f(tmpV.y).f(tmpV.z).f(u).f(v).b(c).b(c).b(c).b(255);
    }

    // ---------------------------------------------------------------- Cached 3D Pixel-Extruded Voxel Items!
    GL.Mesh itemMesh3D(int itemId) { return getItemMesh3D(itemId); }

    private GL.Mesh getItemMesh3D(int itemId) {
        return getTileMesh3D(Item.icon[itemId]);
    }

    private GL.Mesh getTileMesh3D(int tex) {
        GL.Mesh cached = tileMeshes3D.get(tex);
        if (cached != null) return cached;

        int[] px = Textures.pixels(tex);
        float u0 = Textures.u(tex), v0 = Textures.v(tex);
        float du = Textures.TS / 16f, dv = Textures.TS / 16f;
        float half = 0.5f, depth = 1f / 16f, zF = depth * 0.5f, zB = -depth * 0.5f;
        float step = 1f / 16f;

        GL.VB vb = new GL.VB(1 << 14);
        // Front & Back full item quads
        vb.ensure(8 * 24);
        vb.f(-half).f(half).f(zF).f(u0).f(v0).b(255).b(255).b(255).b(255);
        vb.f(-half).f(-half).f(zF).f(u0).f(v0 + Textures.TS).b(255).b(255).b(255).b(255);
        vb.f(half).f(-half).f(zF).f(u0 + Textures.TS).f(v0 + Textures.TS).b(255).b(255).b(255).b(255);
        vb.f(half).f(half).f(zF).f(u0 + Textures.TS).f(v0).b(255).b(255).b(255).b(255);

        vb.f(half).f(half).f(zB).f(u0 + Textures.TS).f(v0).b(250).b(250).b(250).b(255);
        vb.f(half).f(-half).f(zB).f(u0 + Textures.TS).f(v0 + Textures.TS).b(250).b(250).b(250).b(255);
        vb.f(-half).f(-half).f(zB).f(u0).f(v0 + Textures.TS).b(250).b(250).b(250).b(255);
        vb.f(-half).f(half).f(zB).f(u0).f(v0).b(250).b(250).b(250).b(255);
        vb.verts += 8;

        // Side extrusions wherever an opaque pixel touches transparency
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (((px[y * 16 + x] >>> 24) & 255) < 128) continue;
                float xL = -half + x * step, xR = xL + step;
                float yT = half - y * step, yB = yT - step;
                float pu = u0 + (x + 0.5f) * du, pv = v0 + (y + 0.5f) * dv;
                // Left edge
                if (x == 0 || ((px[y * 16 + x - 1] >>> 24) & 255) < 128)
                    emitEdgeQuad(vb, xL, yT, zB, xL, yB, zB, xL, yB, zF, xL, yT, zF, pu, pv, 190);
                // Right edge
                if (x == 15 || ((px[y * 16 + x + 1] >>> 24) & 255) < 128)
                    emitEdgeQuad(vb, xR, yT, zF, xR, yB, zF, xR, yB, zB, xR, yT, zB, pu, pv, 190);
                // Top edge
                if (y == 0 || ((px[(y - 1) * 16 + x] >>> 24) & 255) < 128)
                    emitEdgeQuad(vb, xL, yT, zB, xL, yT, zF, xR, yT, zF, xR, yT, zB, pu, pv, 240);
                // Bottom edge
                if (y == 15 || ((px[(y + 1) * 16 + x] >>> 24) & 255) < 128)
                    emitEdgeQuad(vb, xL, yB, zF, xL, yB, zB, xR, yB, zB, xR, yB, zF, pu, pv, 155);
            }
        }

        GL.Mesh m = new GL.Mesh(new int[][]{{3, 0}, {2, 0}, {4, 1}}, true);
        m.upload(vb, true);
        vb.free();
        tileMeshes3D.put(tex, m);
        return m;
    }

    private static void emitEdgeQuad(GL.VB vb, float x0, float y0, float z0, float x1, float y1, float z1,
                                     float x2, float y2, float z2, float x3, float y3, float z3, float u, float v, int c) {
        vb.ensure(4 * 24);
        vb.f(x0).f(y0).f(z0).f(u).f(v).b(c).b(c).b(c).b(255);
        vb.f(x1).f(y1).f(z1).f(u).f(v).b(c).b(c).b(c).b(255);
        vb.f(x2).f(y2).f(z2).f(u).f(v).b(c).b(c).b(c).b(255);
        vb.f(x3).f(y3).f(z3).f(u).f(v).b(c).b(c).b(c).b(255);
        vb.verts += 4;
    }

    private void renderFallingDripstone(int length,float lit,Matrix4f mvp) {
        dynVB.reset();
        for(int part=0;part<length;part++){
            for(float[] box:Dripstone.fallingBoxes(part,length)){
                dynVB.ensure(24*24);
                for(int face=0;face<6;face++){
                    int tile=Block.tex[Block.DRIPSTONE_BLOCK][face];
                    int shade=(int)(255*Chunk.FACE_SHADE[face]);
                    for(float[] corner:Chunk.FACE_VERTS[face]){
                        float x=box[corner[0]==0?0:3], y=box[corner[1]==0?1:4], z=box[corner[2]==0?2:5];
                        float u=face==2?1-x:face==4?z:face==5?1-z:x;
                        float v=face==0?1-z:face==1?z:1-y;
                        emitV(x-0.5f,y+part-0.5f,z-0.5f,
                                Textures.u(tile)+(0.001f+0.998f*u)*Textures.TS,
                                Textures.v(tile)+(0.001f+0.998f*v)*Textures.TS,shade,shade,shade,255);
                    }
                    dynVB.verts+=4;
                }
            }
        }
        dynMesh.upload(dynVB,true);
        entityShader.set("uMVP",mvp);
        entityShader.set("uTint",lit,lit,lit,1f);
        glBindTexture(GL_TEXTURE_2D,Textures.glId);
        dynMesh.drawQuads();
    }

    void renderMiniBlock(int blockId, float s, float lit, Matrix4f mvp) {
        renderMiniBlockEx(blockId, s, lit, mvp, -1);
    }

    /** Renders a carved pumpkin cube with the carved face on front (-Z). */
    void renderCarvedPumpkin(float s, float lit, Matrix4f mvp) {
        renderMiniBlockEx(Block.PUMPKIN, s, lit, mvp, Block.texCarvedPumpkin);
    }

    private void renderMiniBlockEx(int blockId, float s, float lit, Matrix4f mvp, int frontTexOverride) {
        dynVB.reset();
        boolean cactus = (blockId == Block.CACTUS);
        boolean endFrame = (blockId == Block.END_PORTAL_FRAME);
        boolean dirtPath = (blockId == Block.DIRT_PATH);
        float hScale = dirtPath ? (15f / 16f) : (endFrame ? (13f / 16f) : 1f);
        float sideV0 = dirtPath ? (Textures.TS / 16f) : (endFrame ? (3f * Textures.TS / 16f) : 0f);
        float xzInset = cactus ? (1f / 16f) : 0f;
        float uvPad = cactus ? (Textures.TS / 16f) : 0f;
        for (int f = 0; f < 6; f++) {
            int tex = (f == 2 && frontTexOverride >= 0) ? frontTexOverride : Block.tex[blockId][f];
            float u0 = Textures.u(tex), v0 = Textures.v(tex);
            int tint = 0xFFFFFF;
            if (Block.tint[blockId] == Block.TINT_GRASS && f == 1) tint = Textures.GRASS;
            else if (Block.tint[blockId] == Block.TINT_FOLIAGE) tint = Textures.FOLIAGE;
            else if (Block.tint[blockId] == Block.TINT_BIRCH) tint = Textures.BIRCH;
            else if (Block.tint[blockId] == Block.TINT_SPRUCE) tint = Textures.SPRUCE;
            float k = Chunk.FACE_SHADE[f];
            int r = (int) (((tint >> 16) & 255) * k), g = (int) (((tint >> 8) & 255) * k), b = (int) ((tint & 255) * k);
            dynVB.ensure(4 * 24);
            for (int i = 0; i < 4; i++) {
                float[] fv = Chunk.FACE_VERTS[f][i];
                float lx = xzInset + fv[0] * (1f - 2f * xzInset);
                float lz = xzInset + fv[2] * (1f - 2f * xzInset);
                float vy = ((fv[1] > 0.5f ? hScale : 0f) - 0.5f) * s;
                float tu = u0 + uvPad + Chunk.FACE_UV[i][0] * (Textures.TS - 2f * uvPad);
                float tv = (f >= 2 && Chunk.FACE_UV[i][1] < 0.5f)
                        ? (v0 + sideV0)
                        : (v0 + (f < 2 ? uvPad : 0f) + Chunk.FACE_UV[i][1] * (Textures.TS - (f < 2 ? 2f * uvPad : 0f)));
                emitV((lx - 0.5f) * s, vy, (lz - 0.5f) * s, tu, tv, r, g, b, 255);
            }
            dynVB.verts += 4;
        }
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", mvp);
        entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        dynMesh.drawQuads();
    }

    public static boolean hasHeld3DModel(int id) {
        id = Variants.type(id);
        if (Item.isMobHead(id) || Block.isBed(id) || Block.isPressurePlate(id)
                || Block.isCarpet(id) || Block.isSlab(id) || Block.isStairs(id) || Block.isWall(id)) return true;
        switch (id) {
            case Block.OAK_FENCE:
            case Block.NETHER_BRICK_FENCE:
            case Block.OAK_FENCE_GATE:
            case Block.GRINDSTONE:
            case Block.ANVIL:
            case Block.CHIPPED_ANVIL:
            case Block.DAMAGED_ANVIL:
            case Block.DRAGON_EGG:
            case Variants.SENSOR:
            case Block.SCULK_SENSOR:
            case Block.SCULK_SHRIEKER:
            case Block.STONE_BUTTON:
            case Block.OAK_BUTTON:
            case Block.OAK_TRAPDOOR:
            case Block.IRON_TRAPDOOR:
            case Block.SNOW_LAYER:
            case Block.COMPOSTER:
            case Block.LECTERN:
            case Block.STONECUTTER:
            case Block.AZALEA:
            case Block.FLOWERING_AZALEA:
            case Block.DAYLIGHT_DETECTOR:
            case Block.LIGHTNING_ROD:
            case Block.END_ROD:
            case Block.BEACON:
            case Block.CONDUIT:
            case Block.DECORATED_POT:
            case Block.HEAVY_CORE_BLK:
            case Item.HEAVY_CORE:
            case Block.SCAFFOLDING:
                return true;
            default:
                return false;
        }
    }

    private void emitAtlasBox(Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                              int botT, int topT, int northT, int southT, int westT, int eastT,
                              float uBot0, float vBot0, float uBot1, float vBot1,
                              float uTop0, float vTop0, float uTop1, float vTop1,
                              float uNS0, float vNS0, float uNS1, float vNS1,
                              float uWE0, float vWE0, float uWE1, float vWE1) {
        int[] tex = {botT, topT, northT, southT, westT, eastT};
        float[][] uv = {
                {uBot0, vBot0, uBot1, vBot1},
                {uTop0, vTop0, uTop1, vTop1},
                {uNS0, vNS0, uNS1, vNS1},
                {uNS0, vNS0, uNS1, vNS1},
                {uWE0, vWE0, uWE1, vWE1},
                {uWE0, vWE0, uWE1, vWE1}
        };
        float sx = x1 - x0, sy = y1 - y0, sz = z1 - z0;
        for (int f = 0; f < 6; f++) {
            if (tex[f] < 0) continue;
            float au = Textures.u(tex[f]), av = Textures.v(tex[f]), ts = Textures.TS;
            float fu0 = au + Math.max(0.001f, uv[f][0]) * ts;
            float fv0 = av + Math.max(0.001f, uv[f][1]) * ts;
            float fu1 = au + Math.min(0.999f, uv[f][2]) * ts;
            float fv1 = av + Math.min(0.999f, uv[f][3]) * ts;
            int sh = (int) (255 * Chunk.FACE_SHADE[f]);
            dynVB.ensure(4 * 24);
            for (int i = 0; i < 4; i++) {
                float[] fv = Chunk.FACE_VERTS[f][i];
                float lx = (x0 + fv[0] * sx) - 0.5f;
                float ly = (y0 + fv[1] * sy) - 0.5f;
                float lz = (z0 + fv[2] * sz) - 0.5f;
                tmpV.set(lx, ly, lz, 1f).mul(mat);
                float u = Chunk.FACE_UV[i][0] > 0.5f ? fu1 : fu0;
                float v = Chunk.FACE_UV[i][1] > 0.5f ? fv1 : fv0;
                dynVB.f(tmpV.x).f(tmpV.y).f(tmpV.z).f(u).f(v).b(sh).b(sh).b(sh).b(255);
            }
            dynVB.verts += 4;
        }
    }

    private void emitAtlasBoxFull(Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                                  int botT, int topT, int northT, int southT, int westT, int eastT) {
        emitAtlasBox(mat, x0, y0, z0, x1, y1, z1, botT, topT, northT, southT, westT, eastT,
                0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1);
    }

    private void renderHeld3DModel(int id, float s, float handSign, float lit, Matrix4f mvp) {
        float px = 1f / 16f;
        int headType = Item.mobHeadType(id);
        if (headType >= 0) {
            float hRot = handSign != 0f ? (float) (Math.PI * 0.5f * handSign) : 0f;
            drawSkull3D(headType, lit, new Matrix4f(mvp).scale(s), 1.18f, hRot);
            return;
        }
        if (Block.isBed(id)) {
            dynVB.reset();
            Matrix4f headM = new Matrix4f().scale(0.62f).translate(0, -0.25f, -0.5f);
            Matrix4f footM = new Matrix4f().scale(0.62f).translate(0, -0.25f, 0.5f);
            emitBedHalf(headM, true, px);
            emitBedHalf(footM, false, px);
            dynMesh.upload(dynVB, true);
            entityShader.set("uMVP", new Matrix4f(mvp).scale(s));
            entityShader.set("uTint", lit, lit, lit, 1f);
            Textures.Tex bt = bedTex[Block.bedColorIdx(id)];
            glBindTexture(GL_TEXTURE_2D, bt != null ? bt.id : (bedRedTex != null ? bedRedTex.id : Textures.glId));
            dynMesh.drawQuads();
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            return;
        }

        dynVB.reset();
        Matrix4f iden = new Matrix4f();
        if (Variants.type(id) == Block.OAK_FENCE || id == Block.NETHER_BRICK_FENCE) {
            int t = Block.tex[id][0];
            emitAtlasBox(iden, 0, 0, 6 * px, 4 * px, 1, 10 * px, t, t, t, t, t, t,
                    6 * px, 6 * px, 10 * px, 10 * px, 6 * px, 6 * px, 10 * px, 10 * px, 6 * px, 0, 10 * px, 1, 6 * px, 0, 10 * px, 1);
            emitAtlasBox(iden, 12 * px, 0, 6 * px, 1, 1, 10 * px, t, t, t, t, t, t,
                    6 * px, 6 * px, 10 * px, 10 * px, 6 * px, 6 * px, 10 * px, 10 * px, 6 * px, 0, 10 * px, 1, 6 * px, 0, 10 * px, 1);
            emitAtlasBox(iden, 4 * px, 6 * px, 7 * px, 12 * px, 9 * px, 9 * px, t, t, t, t, -1, -1,
                    4 * px, 7 * px, 12 * px, 9 * px, 4 * px, 7 * px, 12 * px, 9 * px, 4 * px, 7 * px, 12 * px, 10 * px, 0, 0, 1, 1);
            emitAtlasBox(iden, 4 * px, 12 * px, 7 * px, 12 * px, 15 * px, 9 * px, t, t, t, t, -1, -1,
                    4 * px, 7 * px, 12 * px, 9 * px, 4 * px, 7 * px, 12 * px, 9 * px, 4 * px, 1 * px, 12 * px, 4 * px, 0, 0, 1, 1);
        } else if (Variants.type(id) == Block.OAK_FENCE_GATE) {
            int t = Block.tex[id][0];
            emitAtlasBox(iden, 0, 2 * px, 7 * px, 2 * px, 14 * px, 9 * px, t, t, t, t, t, t,
                    0, 0, 2 * px, 2 * px, 0, 0, 2 * px, 2 * px, 0, 0, 2 * px, 12 * px, 7 * px, 0, 9 * px, 12 * px);
            emitAtlasBox(iden, 14 * px, 2 * px, 7 * px, 1, 14 * px, 9 * px, t, t, t, t, t, t,
                    14 * px, 0, 1, 2 * px, 14 * px, 0, 1, 2 * px, 14 * px, 0, 1, 12 * px, 7 * px, 0, 9 * px, 12 * px);
            emitAtlasBox(iden, 2 * px, 3 * px, 7 * px, 14 * px, 6 * px, 9 * px, t, t, t, t, -1, -1,
                    2 * px, 7 * px, 14 * px, 9 * px, 2 * px, 7 * px, 14 * px, 9 * px, 2 * px, 7 * px, 14 * px, 10 * px, 0, 0, 1, 1);
            emitAtlasBox(iden, 2 * px, 9 * px, 7 * px, 14 * px, 12 * px, 9 * px, t, t, t, t, -1, -1,
                    2 * px, 7 * px, 14 * px, 9 * px, 2 * px, 7 * px, 14 * px, 9 * px, 2 * px, 1 * px, 14 * px, 4 * px, 0, 0, 1, 1);
            emitAtlasBox(iden, 6 * px, 6 * px, 7 * px, 10 * px, 9 * px, 9 * px, t, t, t, t, t, t,
                    6 * px, 7 * px, 10 * px, 9 * px, 6 * px, 7 * px, 10 * px, 9 * px, 6 * px, 4 * px, 10 * px, 7 * px, 7 * px, 4 * px, 9 * px, 7 * px);
        } else if (Block.isPressurePlate(id)) {
            int t = Block.tex[id][0];
            emitAtlasBox(iden, 1 * px, 6 * px, 1 * px, 15 * px, 8 * px, 15 * px, t, t, t, t, t, t,
                    1 * px, 1 * px, 15 * px, 15 * px, 1 * px, 1 * px, 15 * px, 15 * px,
                    1 * px, 14 * px, 15 * px, 1, 1 * px, 14 * px, 15 * px, 1);
        } else if (Block.isCarpet(id)) {
            int t = Block.tex[id][1];
            emitAtlasBox(iden, 0, 6 * px, 0, 1, 7 * px, 1, t, t, t, t, t, t,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 15 * px, 1, 1, 0, 15 * px, 1, 1);
        } else if (Block.isSlab(id)) {
            int botT = Block.tex[id][0], topT = Block.tex[id][1], sideT = Block.tex[id][2];
            emitAtlasBox(iden, 0, 0, 0, 1, 0.5f, 1, botT, topT, sideT, sideT, sideT, sideT,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 0.5f, 1, 1, 0, 0.5f, 1, 1);
        } else if (Block.isStairs(id)) {
            int botT = Block.tex[id][0], topT = Block.tex[id][1], sideT = Block.tex[id][2];
            emitAtlasBox(iden, 0, 0, 0, 1, 0.5f, 1, botT, topT, sideT, sideT, sideT, sideT,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 0.5f, 1, 1, 0, 0.5f, 1, 1);
            emitAtlasBox(iden, 0, 0.5f, 0.5f, 1, 1, 1, botT, topT, sideT, sideT, sideT, sideT,
                    0, 0.5f, 1, 1, 0, 0.5f, 1, 1, 0, 0, 1, 0.5f, 0.5f, 0, 1, 0.5f);
        } else if (Block.isWall(id)) {
            int t = Block.tex[id][2];
            emitAtlasBox(iden, 4 * px, 0, 4 * px, 12 * px, 1, 12 * px, t, t, t, t, t, t,
                    4 * px, 4 * px, 12 * px, 12 * px, 4 * px, 4 * px, 12 * px, 12 * px, 4 * px, 0, 12 * px, 1, 4 * px, 0, 12 * px, 1);
            emitAtlasBox(iden, 0, 0, 5 * px, 4 * px, 13 * px, 11 * px, t, t, t, t, t, t,
                    0, 5 * px, 4 * px, 11 * px, 0, 5 * px, 4 * px, 11 * px, 0, 3 * px, 4 * px, 1, 5 * px, 3 * px, 11 * px, 1);
            emitAtlasBox(iden, 12 * px, 0, 5 * px, 1, 13 * px, 11 * px, t, t, t, t, t, t,
                    12 * px, 5 * px, 1, 11 * px, 12 * px, 5 * px, 1, 11 * px, 12 * px, 3 * px, 1, 1, 5 * px, 3 * px, 11 * px, 1);
        } else if (id == Block.DAYLIGHT_DETECTOR) {
            emitAtlasBox(iden, 0, 0, 0, 1, 6 * px, 1, Block.tex[id][0], Block.tex[id][1], Block.tex[id][2], Block.tex[id][2], Block.tex[id][2], Block.tex[id][2],
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 10 * px, 1, 1, 0, 10 * px, 1, 1);
        } else if (id == Block.LIGHTNING_ROD) {
            int t = Block.tex[id][2];
            emitAtlasBox(iden, 7 * px, 0, 7 * px, 9 * px, 12 * px, 9 * px, t, t, t, t, t, t,
                    0, 4 * px, 2 * px, 6 * px, 0, 4 * px, 2 * px, 6 * px, 0, 4 * px, 2 * px, 1, 0, 4 * px, 2 * px, 1);
            emitAtlasBox(iden, 6 * px, 12 * px, 6 * px, 10 * px, 1, 10 * px, t, t, t, t, t, t,
                    0, 0, 4 * px, 4 * px, 0, 0, 4 * px, 4 * px, 0, 0, 4 * px, 4 * px, 0, 0, 4 * px, 4 * px);
        } else if (id == Block.END_ROD) {
            int t = Block.tex[id][2];
            emitAtlasBox(iden, 6 * px, 0, 6 * px, 10 * px, 1 * px, 10 * px, t, t, t, t, t, t,
                    2 * px, 2 * px, 6 * px, 6 * px, 2 * px, 2 * px, 6 * px, 6 * px, 2 * px, 6 * px, 6 * px, 7 * px, 2 * px, 6 * px, 6 * px, 7 * px);
            emitAtlasBox(iden, 7 * px, 1 * px, 7 * px, 9 * px, 1, 9 * px, t, t, t, t, t, t,
                    2 * px, 0, 4 * px, 2 * px, 2 * px, 0, 4 * px, 2 * px, 0, 0, 2 * px, 14 * px, 0, 0, 2 * px, 14 * px);
        } else if (id == Block.BEACON) {
            int gT = Block.tex[Block.GLASS][2], oT = Block.tex[Block.OBSIDIAN][2], cT = Block.texBeaconCore;
            emitAtlasBox(iden, 2 * px, 0, 2 * px, 14 * px, 3 * px, 14 * px, oT, oT, oT, oT, oT, oT,
                    2 * px, 2 * px, 14 * px, 14 * px, 2 * px, 2 * px, 14 * px, 14 * px,
                    2 * px, 13 * px, 14 * px, 1, 2 * px, 13 * px, 14 * px, 1);
            emitAtlasBoxFull(iden, 3 * px, 3 * px, 3 * px, 13 * px, 13 * px, 13 * px, cT, cT, cT, cT, cT, cT);
            emitAtlasBoxFull(iden, 0, 0, 0, 1, 1, 1, gT, gT, gT, gT, gT, gT);
        } else if (id == Block.CONDUIT) {
            int t = Block.tex[id][2];
            emitAtlasBox(iden, 5 * px, 5 * px, 5 * px, 11 * px, 11 * px, 11 * px, t, t, t, t, t, t,
                    2 * px, 2 * px, 14 * px, 14 * px, 2 * px, 2 * px, 14 * px, 14 * px,
                    2 * px, 2 * px, 14 * px, 14 * px, 2 * px, 2 * px, 14 * px, 14 * px);
        } else if (id == Block.DECORATED_POT) {
            emitAtlasBox(iden, 1 * px, 0, 1 * px, 15 * px, 14 * px, 15 * px,
                    Block.texDecoratedPotBase, Block.texDecoratedPotBase, Block.texDecoratedPotSide, Block.texDecoratedPotSide, Block.texDecoratedPotSide, Block.texDecoratedPotSide,
                    1 * px, 1 * px, 15 * px, 15 * px, 1 * px, 1 * px, 15 * px, 15 * px, 1 * px, 0, 15 * px, 1, 1 * px, 0, 15 * px, 1);
            emitAtlasBoxFull(iden, 5 * px, 14 * px, 5 * px, 11 * px, 15 * px, 11 * px,
                    Block.texDecoratedPotNeck, Block.texDecoratedPotNeck, Block.texDecoratedPotNeck, Block.texDecoratedPotNeck, Block.texDecoratedPotNeck, Block.texDecoratedPotNeck);
            emitAtlasBoxFull(iden, 4 * px, 15 * px, 4 * px, 12 * px, 1, 12 * px,
                    Block.texDecoratedPotCap, Block.texDecoratedPotCap, Block.texDecoratedPotCollar, Block.texDecoratedPotCollar, Block.texDecoratedPotCollar, Block.texDecoratedPotCollar);
        } else if (id == Item.HEAVY_CORE || id == Block.HEAVY_CORE_BLK) {
            int t = Block.tex[Block.HEAVY_CORE_BLK][2];
            emitAtlasBox(iden, 4 * px, 0, 4 * px, 12 * px, 8 * px, 12 * px, t, t, t, t, t, t,
                    0, 8 * px, 8 * px, 1, 8 * px, 0, 1, 8 * px, 0, 0, 8 * px, 8 * px, 0, 0, 8 * px, 8 * px);
        } else if (id == Block.SCAFFOLDING) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2];
            emitAtlasBox(iden, 0, 14 * px, 0, 1, 1, 1, topT, topT, sideT, sideT, sideT, sideT,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 2 * px, 0, 0, 1, 2 * px);
            emitAtlasBox(iden, 0, 0, 0, 2 * px, 14 * px, 2 * px, -1, -1, sideT, sideT, sideT, sideT, 0, 0, 1, 1, 0, 0, 1, 1, 0, 2 * px, 2 * px, 1, 0, 2 * px, 2 * px, 1);
            emitAtlasBox(iden, 14 * px, 0, 0, 1, 14 * px, 2 * px, -1, -1, sideT, sideT, sideT, sideT, 0, 0, 1, 1, 0, 0, 1, 1, 14 * px, 2 * px, 1, 1, 14 * px, 2 * px, 1, 1);
            emitAtlasBox(iden, 0, 0, 14 * px, 2 * px, 14 * px, 1, -1, -1, sideT, sideT, sideT, sideT, 0, 0, 1, 1, 0, 0, 1, 1, 0, 2 * px, 2 * px, 1, 0, 2 * px, 2 * px, 1);
            emitAtlasBox(iden, 14 * px, 0, 14 * px, 1, 14 * px, 1, -1, -1, sideT, sideT, sideT, sideT, 0, 0, 1, 1, 0, 0, 1, 1, 14 * px, 2 * px, 1, 1, 14 * px, 2 * px, 1, 1);
        } else if (id == Block.GRINDSTONE) {
            int legT = Block.tex[Block.DARK_OAK_LOG][2], roundT = Block.texGrindstoneRound,
                    sideT = Block.tex[id][2], pivT = Block.texGrindstonePivot;
            emitAtlasBox(iden, 2 * px, 0, 6 * px, 4 * px, 7 * px, 10 * px, legT, legT, legT, legT, legT, legT,
                    0, 0, 2 * px, 4 * px, 0, 0, 2 * px, 4 * px, 0, 0, 2 * px, 7 * px, 0, 0, 4 * px, 7 * px);
            emitAtlasBox(iden, 12 * px, 0, 6 * px, 14 * px, 7 * px, 10 * px, legT, legT, legT, legT, legT, legT,
                    0, 0, 2 * px, 4 * px, 0, 0, 2 * px, 4 * px, 0, 0, 2 * px, 7 * px, 0, 0, 4 * px, 7 * px);
            emitAtlasBox(iden, 2 * px, 7 * px, 5 * px, 4 * px, 13 * px, 11 * px, pivT, pivT, pivT, pivT, pivT, pivT,
                    0, 0, 2 * px, 6 * px, 0, 0, 2 * px, 6 * px, 0, 0, 2 * px, 6 * px, 4 * px, 0, 10 * px, 6 * px);
            emitAtlasBox(iden, 12 * px, 7 * px, 5 * px, 14 * px, 13 * px, 11 * px, pivT, pivT, pivT, pivT, pivT, pivT,
                    0, 0, 2 * px, 6 * px, 0, 0, 2 * px, 6 * px, 0, 0, 2 * px, 6 * px, 4 * px, 0, 10 * px, 6 * px);
            emitAtlasBox(iden, 4 * px, 4 * px, 2 * px, 12 * px, 1, 14 * px, roundT, roundT, roundT, roundT, sideT, sideT,
                    0, 0, 8 * px, 12 * px, 0, 0, 8 * px, 12 * px, 0, 0, 8 * px, 12 * px, 0, 0, 12 * px, 12 * px);
        } else if (Block.isAnvil(id)) {
            int sideT = Block.tex[id][2], topT = Block.tex[id][1];
            emitAtlasBox(iden, 2 * px, 0, 2 * px, 14 * px, 4 * px, 14 * px, sideT, sideT, sideT, sideT, sideT, sideT,
                    2 * px, 2 * px, 14 * px, 14 * px, 2 * px, 2 * px, 14 * px, 14 * px, 2 * px, 12 * px, 14 * px, 1, 2 * px, 12 * px, 14 * px, 1);
            emitAtlasBox(iden, 4 * px, 4 * px, 3 * px, 12 * px, 5 * px, 13 * px, sideT, sideT, sideT, sideT, sideT, sideT,
                    4 * px, 3 * px, 12 * px, 13 * px, 4 * px, 3 * px, 12 * px, 13 * px, 4 * px, 11 * px, 12 * px, 12 * px, 3 * px, 11 * px, 13 * px, 12 * px);
            emitAtlasBox(iden, 6 * px, 5 * px, 4 * px, 10 * px, 10 * px, 12 * px, sideT, sideT, sideT, sideT, sideT, sideT,
                    6 * px, 4 * px, 10 * px, 12 * px, 6 * px, 4 * px, 10 * px, 12 * px, 6 * px, 6 * px, 10 * px, 11 * px, 4 * px, 6 * px, 12 * px, 11 * px);
            emitAtlasBox(iden, 3 * px, 10 * px, 0, 13 * px, 1, 1, sideT, topT, sideT, sideT, sideT, sideT,
                    3 * px, 0, 13 * px, 1, 3 * px, 0, 13 * px, 1, 3 * px, 0, 13 * px, 6 * px, 0, 0, 1, 6 * px);
        } else if (id == Block.DRAGON_EGG) {
            int t = Block.tex[id][2];
            emitAtlasBoxFull(iden, 1 * px, 0, 1 * px, 15 * px, 8 * px, 15 * px, t, t, t, t, t, t);
            emitAtlasBoxFull(iden, 2 * px, 8 * px, 2 * px, 14 * px, 12 * px, 14 * px, t, t, t, t, t, t);
            emitAtlasBoxFull(iden, 4 * px, 12 * px, 4 * px, 12 * px, 15 * px, 12 * px, t, t, t, t, t, t);
            emitAtlasBoxFull(iden, 6 * px, 15 * px, 6 * px, 10 * px, 1, 10 * px, t, t, t, t, t, t);
        } else if (Variants.sensor(id)) {
            int botT = Block.tex[id][0], topT = Block.tex[id][1], sideT = Block.tex[id][2], tenT = Block.texSculkTendrilInactive;
            emitAtlasBox(iden, 0, 0, 0, 1, 0.5f, 1, botT, topT, sideT, sideT, sideT, sideT,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 0.5f, 1, 1, 0, 0.5f, 1, 1);
            float tu0 = Textures.u(tenT) + Textures.TS * (4f / 16f), tu1 = Textures.u(tenT) + Textures.TS * (12f / 16f);
            float tv0 = Textures.v(tenT) + Textures.TS * (8f / 16f), tv1 = Textures.v(tenT) + Textures.TS * 0.999f;
            float[][] tpos = {{3f * px, 3f * px, 0.78f}, {13f * px, 3f * px, -0.78f}, {13f * px, 13f * px, 0.78f}, {3f * px, 13f * px, -0.78f}};
            for (float[] tp : tpos) {
                Matrix4f tm = new Matrix4f().translate(tp[0] - 0.5f, 0f, tp[1] - 0.5f).rotateY(tp[2]);
                emitQuadM(tm, -4 * px, 0.5f, 0, -4 * px, 0, 0, 4 * px, 0, 0, 4 * px, 0.5f, 0, tu0, tv0, tu1, tv1, 0.96f);
            }
        } else if (id == Block.SCULK_SHRIEKER) {
            int botT = Block.tex[id][0], topT = Block.tex[id][1], sideT = Block.tex[id][2], inT = Block.texSculkShriekerInner;
            emitAtlasBox(iden, 0, 0, 0, 1, 8 * px, 1, botT, inT, sideT, sideT, sideT, sideT,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 0.5f, 1, 1, 0, 0.5f, 1, 1);
            emitAtlasBox(iden, 1 * px, 8 * px, 1 * px, 15 * px, 15 * px, 15 * px, -1, topT, sideT, sideT, sideT, sideT,
                    0, 0, 1, 1, 1 * px, 1 * px, 15 * px, 15 * px, 1 * px, 1 * px, 15 * px, 8 * px, 1 * px, 1 * px, 15 * px, 8 * px);
        } else if (Variants.type(id) == Block.STONE_BUTTON || Variants.type(id) == Block.OAK_BUTTON) {
            int t = Block.tex[id][0];
            emitAtlasBox(iden, 4 * px, 6 * px, 5 * px, 12 * px, 10 * px, 11 * px, t, t, t, t, t, t,
                    5 * px, 6 * px, 11 * px, 10 * px, 5 * px, 6 * px, 11 * px, 10 * px,
                    5 * px, 6 * px, 11 * px, 8 * px, 6 * px, 6 * px, 10 * px, 8 * px);
        } else if (Variants.type(id) == Block.STONE_PRESSURE_PLATE) {
            int t = Block.tex[id][0];
            emitAtlasBox(iden, 1 * px, 6 * px, 1 * px, 15 * px, 8 * px, 15 * px, t, t, t, t, t, t,
                    1 * px, 1 * px, 15 * px, 15 * px, 1 * px, 1 * px, 15 * px, 15 * px,
                    1 * px, 14 * px, 15 * px, 1, 1 * px, 14 * px, 15 * px, 1);
        } else if (Variants.type(id) == Block.OAK_TRAPDOOR || id == Block.IRON_TRAPDOOR) {
            int t = Block.tex[id][0];
            emitAtlasBox(iden, 0, 6 * px, 0, 1, 9 * px, 1, t, t, t, t, t, t,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 13 * px, 1, 1, 0, 13 * px, 1, 1);
        } else if (id == Block.SNOW_LAYER) {
            int t = Block.tex[id][1];
            emitAtlasBoxFull(iden, 0, 0, 0, 1, 2 * px, 1, t, t, t, t, t, t);
        } else if (id == Block.COMPOSTER) {
            int sT = Block.tex[id][2], tT = Block.texComposterTop, bT = Block.tex[id][0];
            emitAtlasBoxFull(iden, 2 * px, 0, 2 * px, 14 * px, 2 * px, 14 * px, bT, bT, -1, -1, -1, -1);
            emitAtlasBoxFull(iden, 0, 0, 0, 2 * px, 1, 1, sT, tT, sT, sT, sT, sT);
            emitAtlasBoxFull(iden, 14 * px, 0, 0, 1, 1, 1, sT, tT, sT, sT, sT, sT);
            emitAtlasBoxFull(iden, 2 * px, 0, 0, 14 * px, 1, 2 * px, sT, tT, sT, sT, -1, -1);
            emitAtlasBoxFull(iden, 2 * px, 0, 14 * px, 14 * px, 1, 1, sT, tT, sT, sT, -1, -1);
        } else if (id == Block.LECTERN) {
            int topT = Block.tex[id][1], sideT = Block.tex[id][2], baseT = Block.texLecternBase, pT = Block.tex[Block.OAK_PLANKS][0];
            emitAtlasBoxFull(iden, 0, 0, 0, 1, 2 * px, 1, baseT, baseT, sideT, sideT, sideT, sideT);
            emitAtlasBoxFull(iden, 4 * px, 2 * px, 4 * px, 12 * px, 12 * px, 12 * px, pT, pT, Block.texLecternFront, sideT, sideT, sideT);
            emitAtlasBoxFull(iden, 0, 12 * px, 1 * px, 1, 15 * px, 15 * px, baseT, topT, sideT, sideT, sideT, sideT);
        } else if (id == Block.STONECUTTER) {
            int botT = Block.tex[id][0], topT = Block.tex[id][1], sideT = Block.tex[id][2], sawT = Block.texStonecutterSaw;
            emitAtlasBox(iden, 0, 0, 0, 1, 9 * px, 1, botT, topT, sideT, sideT, sideT, sideT,
                    0, 0, 1, 1, 0, 0, 1, 1, 0, 7 * px, 1, 1, 0, 7 * px, 1, 1);
            float su = Textures.u(sawT), sv = Textures.v(sawT), ts = Textures.TS;
            emitQuadM(iden, -7 * px, 0.5f, 0, -7 * px, 9 * px - 0.5f, 0, 7 * px, 9 * px - 0.5f, 0, 7 * px, 0.5f, 0,
                    su + ts * 0.06f, sv + ts * 0.35f, su + ts * 0.94f, sv + ts * 0.999f, 0.96f);
        } else if (id == Block.AZALEA || id == Block.FLOWERING_AZALEA) {
            int stem = Block.tex[id][0];
            for (float angle : new float[]{-0.7853982f, 0.7853982f}) {
                Matrix4f plane = new Matrix4f(iden).translate(0.5f,0,0.5f).rotateY(angle);
                emitAtlasBoxFull(plane,-0.5f,0,0,0.5f,1,0,-1,-1,stem,stem,-1,-1);
            }
            emitAtlasBoxFull(iden,0,0,0,1,1,1,-1,Block.tex[id][1],Block.tex[id][2],Block.tex[id][3],Block.tex[id][4],Block.tex[id][5]);
        }
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", new Matrix4f(mvp).scale(s));
        entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        dynMesh.drawQuads();
    }

    /** Official Minecraft 1.21.1 3D Totem of Undying activation curve over 40 ticks. */
    private void renderTotemActivation(Player player, float partial) {
        glClear(GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);

        Matrix4f handProj = new Matrix4f().perspective((float) Math.toRadians(70f),
                Math.max(0.1f, Main.width / (float) Main.height), 0.05f, 10f);
        float f = Math.max(0f, Math.min(1f, (40.0f - player.totemAnimTicks + partial) / 40.0f));
        float f1 = f * f;
        float f2 = f * f1;
        float f3 = 10.25f * f2 * f1 - 24.95f * f1 * f1 + 25.5f * f2 - 13.8f * f1 + 4.0f * f;
        float s4 = (float) Math.sin(f3 * (float) Math.PI);
        float ox = player.totemOffX * s4;
        float oy = player.totemOffY * s4;
        float sc = 0.25f + 1.05f * s4;

        model.identity()
                .translate(ox, oy - (1f - s4) * 0.35f, -2.1f)
                .rotateY((float) Math.toRadians(900.0f * Math.abs(s4)))
                .rotateX((float) Math.toRadians(6.0f * (float) Math.cos(f * 8.0f)))
                .rotateZ((float) Math.toRadians(6.0f * (float) Math.cos(f * 8.0f)))
                .scale(sc, sc, sc);

        entityShader.use();
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);
        entityShader.set("uMVP", new Matrix4f(handProj).mul(model));
        entityShader.set("uTint", 1f, 1f, 1f, 1f);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        getItemMesh3D(Item.TOTEM_OF_UNDYING).drawQuads();
    }

    // ---------------------------------------------------------------- First-Person Hand, 3D Block & 3D Extruded Item (Fixed 70 deg FOV!)
    private void renderHeldItem(Player player, World world, float partial) {
        glClear(GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);

        float lit = Math.max(0.42f, entityLit(world, player.x, player.eyeY(), player.z, world.sunBrightness()));
        // Fixed 70-degree projection matrix strictly independent of world FOV (never stretches in Quake Pro!)
        Matrix4f handProj = new Matrix4f().perspective((float) Math.toRadians(70f), Math.max(0.1f, Main.width / (float) Main.height), 0.05f, 10f);

        float p = player.swingAnim > 0f ? (1.0f - player.swingAnim) : 0f;
        float f = (float) Math.sqrt(p);
        float swingArcX = -0.18f * (float) Math.sin(f * Math.PI);
        float swingArcY = 0.12f * (float) Math.sin(f * Math.PI * 2.0);
        float swingArcZ = -0.14f * (float) Math.sin(p * Math.PI);
        float swingRotY = (float) Math.sin(p * p * Math.PI) * -16f;
        float swingRotZ = (float) Math.sin(f * Math.PI) * -14f;
        float swingRotX = (float) Math.sin(f * Math.PI) * -32f;

        float bobPh = lerp(player.prevBobPhase, player.bobPhase, partial);
        float bobAmt = lerp(player.prevBobAmount, player.bobAmount, partial);
        float eatT = lerp(player.prevEatTimer, player.eatTimer, partial);

        float bobX = Settings.viewBobbing ? (float) Math.sin(bobPh) * 0.022f * bobAmt : 0f;
        float bobY = Settings.viewBobbing ? (float) Math.abs(Math.cos(bobPh)) * 0.022f * bobAmt : 0f;
        float eatBlend = eatT > 0f ? Math.min(1f, eatT * 5.0f) : 0f;
        float eatBounce = eatT > 0f ? (float) Math.sin(eatT * 32f) * 0.042f : 0f;
        float eq = lerp(player.prevEquippedProgress, player.equippedProgress, partial);
        float eqY = -(1.0f - eq) * 0.6f;

        entityShader.use();
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);

        // 1. Main Hand (respects Settings.mainHand: 1=Right, 0=Left)
        float hSign = (Settings.mainHand == 0) ? -1f : 1f;
        Item.Stack st = player.held();
        if (Item.empty(st)) {
            renderFirstPersonHand(player, hSign, lit, handProj, bobX, bobY, eqY, p);
        } else if (st.id == Item.FILLED_MAP) {
            renderFirstPersonMap(player, world, st, hSign, true, lit, handProj, bobX, bobY, eqY, swingArcX, swingArcY, swingArcZ);
        } else if (hasHeld3DModel(st.id)) {
            float extraY = Block.isBed(st.id) ? 0.15f : 0f;
            float extraX = Block.isBed(st.id) ? -0.23f : 0f;
            float extraZ = Block.isBed(st.id) ? 0.15f : 0f;
            model.identity()
                    .translate((1.18f + extraX + bobX + swingArcX * 0.92f) * hSign, -1.00f + extraY - bobY + eqY + swingArcY * 0.72f, -1.50f + extraZ + swingArcZ * 0.72f)
                    .rotateX((float) Math.toRadians(18 + swingRotX * 0.75f))
                    .rotateY((float) Math.toRadians((45 + swingRotY) * hSign))
                    .rotateZ((float) Math.toRadians(swingRotZ * 0.65f * hSign));
            renderHeld3DModel(st.id, 0.58f, hSign, lit, new Matrix4f(handProj).mul(model));
        } else if (Item.isBlock(st.id) && Block.cubeIcon(st.id)) {
            model.identity()
                    .translate((1.18f + bobX + swingArcX * 0.92f) * hSign, -1.00f - bobY + eqY + swingArcY * 0.72f, -1.50f + swingArcZ * 0.72f)
                    .rotateX((float) Math.toRadians(18 + swingRotX * 0.75f))
                    .rotateY((float) Math.toRadians((45 + swingRotY) * hSign))
                    .rotateZ((float) Math.toRadians(swingRotZ * 0.65f * hSign));
            renderMiniBlock(st.id, 0.58f, lit, new Matrix4f(handProj).mul(model));
        } else {
            renderFirstPersonItem(player, st, hSign, true, lit, handProj, bobX, bobY, eqY, p, eatBlend, eatBounce);
        }

        // 2. Offhand (opposite side of main hand)
        Item.Stack off = player.offhand[0];
        if (!Item.empty(off)) {
            if (off.id == Item.FILLED_MAP) {
                renderFirstPersonMap(player, world, off, -hSign, false, lit, handProj, bobX, bobY, eqY, 0f, 0f, 0f);
            } else if (hasHeld3DModel(off.id)) {
                float extraY = Block.isBed(off.id) ? 0.15f : 0f;
                float extraX = Block.isBed(off.id) ? -0.23f : 0f;
                float extraZ = Block.isBed(off.id) ? 0.15f : 0f;
                model.identity()
                        .translate((-1.18f - extraX - bobX) * hSign, -1.00f + extraY - bobY, -1.50f + extraZ)
                        .rotateX((float) Math.toRadians(18))
                        .rotateY((float) Math.toRadians(-45 * hSign));
                renderHeld3DModel(off.id, 0.58f, -hSign, lit, new Matrix4f(handProj).mul(model));
            } else if (Item.isBlock(off.id) && Block.cubeIcon(off.id)) {
                model.identity()
                        .translate((-1.18f - bobX) * hSign, -1.00f - bobY, -1.50f)
                        .rotateX((float) Math.toRadians(18))
                        .rotateY((float) Math.toRadians(-45 * hSign));
                renderMiniBlock(off.id, 0.58f, lit, new Matrix4f(handProj).mul(model));
            } else {
                renderFirstPersonItem(player, off, -hSign, false, lit, handProj, bobX, bobY, eqY, p, eatBlend, eatBounce);
            }
        }
    }

    private int ensureMapTex(World.MapData md) {
        if (md == null) return 0;
        if (md.glTexId == 0) {
            md.glTexId = GL.texture(md.pixels, 128, 128, false);
            md.dirty = false;
        } else if (md.dirty) {
            GL.updateTexture(md.glTexId, md.pixels, 128, 128);
            md.dirty = false;
        }
        return md.glTexId;
    }

    private void renderMapSurface(Matrix4f mat, Matrix4f proj, World.MapData md, Player markerPlayer, int worldDim, float lit) {
        entityShader.use();
        entityShader.set("uOffset", 0f, 0f, 0f);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);
        entityShader.set("uMVP", new Matrix4f(proj).mul(mat));
        entityShader.set("uTint", lit, lit, lit, 1f);

        dynVB.reset();
        emitQuadM(new Matrix4f(), -0.5f, 0.5f, 0f, -0.5f, -0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 0.96f);
        glBindTexture(GL_TEXTURE_2D, mapBgTex != null ? mapBgTex.id : Textures.glId);
        dynMesh.upload(dynVB, true);
        dynMesh.drawQuads();

        boolean wasBlend = glIsEnabled(GL_BLEND);
        if (!wasBlend) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        }
        glDepthMask(false);

        int mt = ensureMapTex(md);
        if (mt != 0) {
            dynVB.reset();
            emitQuadM(new Matrix4f(), -0.4375f, 0.4375f, 0.004f, -0.4375f, -0.4375f, 0.004f,
                    0.4375f, -0.4375f, 0.004f, 0.4375f, 0.4375f, 0.004f, 0f, 0f, 1f, 1f, 1f);
            glBindTexture(GL_TEXTURE_2D, mt);
            dynMesh.upload(dynVB, true);
            dynMesh.drawQuads();
        }

        if (markerPlayer != null && md != null && md.dimension == worldDim && mapPlayerTex != null) {
            float rx = Math.max(-1f, Math.min(1f, (float) ((markerPlayer.x - md.centerX) / 64.0)));
            float rz = Math.max(-1f, Math.min(1f, (float) ((markerPlayer.z - md.centerZ) / 64.0)));
            Matrix4f icM = new Matrix4f()
                    .translate(rx * 0.4375f, -rz * 0.4375f, 0.009f)
                    .rotateZ(markerPlayer.yaw);
            float hs = 0.068f;
            dynVB.reset();
            emitQuadM(icM, -hs, hs, 0f, -hs, -hs, 0f, hs, -hs, 0f, hs, hs, 0f, 0f, 0f, 1f, 1f, 1f);
            glBindTexture(GL_TEXTURE_2D, mapPlayerTex.id);
            dynMesh.upload(dynVB, true);
            dynMesh.drawQuads();
        }

        glDepthMask(true);
        if (!wasBlend) glDisable(GL_BLEND);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        entityShader.seti("uUseFog", curEntityUseFog);
        entityShader.set("uMVP", proj);
    }

    private void renderFirstPersonMap(Player player, World world, Item.Stack st, float hSign, boolean isMainHand,
                                      float lit, Matrix4f handProj, float bobX, float bobY, float eqY,
                                      float swingArcX, float swingArcY, float swingArcZ) {
        boolean twoHanded = isMainHand && Item.empty(player.offhand[0]);
        float tiltY = (float) Math.max(-0.18, Math.min(0.28, -player.pitch * 0.35));
        float eqOff = isMainHand ? eqY : 0f;
        float tx = (twoHanded ? 0.0f : 0.48f * hSign) + bobX * hSign * 0.6f + swingArcX * 0.6f * hSign;
        float ty = (twoHanded ? -0.34f : -0.36f) - bobY + eqOff + swingArcY * 0.6f + tiltY;
        float tz = (twoHanded ? -1.16f : -1.20f) + swingArcZ * 0.6f;
        float sc = twoHanded ? 0.88f : 0.72f;

        Matrix4f mapM = new Matrix4f().translate(tx, ty, tz)
                .rotateY((float) Math.toRadians(twoHanded ? 0f : -12f * hSign))
                .rotateX((float) Math.toRadians(-16f))
                .scale(sc);

        float px = 1f / 16f;
        float pad = 0.25f * px;
        dynVB.reset();
        if (twoHanded) {
            // y=0 is the hand/fist (gripping the map edges), y=12*px is the shoulder/sleeve extending down & back toward the player
            Matrix4f rArm = new Matrix4f(mapM).translate(0.58f, -0.32f, -0.06f)
                    .rotateY((float) Math.toRadians(22f))
                    .rotateX((float) Math.toRadians(116f))
                    .rotateZ((float) Math.toRadians(-14f));
            Matrix4f lArm = new Matrix4f(mapM).translate(-0.58f, -0.32f, -0.06f)
                    .rotateY((float) Math.toRadians(-22f))
                    .rotateX((float) Math.toRadians(116f))
                    .rotateZ((float) Math.toRadians(14f));
            emitUVBox(rArm, -2 * px, 0, -2 * px, 4 * px, 12 * px, 4 * px, 40, 16, 4, 12, 4, 64, 64);
            if (Settings.skinRightSleeve) {
                emitUVBox(rArm, -2 * px - pad, -pad, -2 * px - pad, 4 * px + 2 * pad, 12 * px + 2 * pad, 4 * px + 2 * pad, 40, 32, 4, 12, 4, 64, 64);
            }
            emitUVBox(lArm, -2 * px, 0, -2 * px, 4 * px, 12 * px, 4 * px, 32, 48, 4, 12, 4, 64, 64);
            if (Settings.skinLeftSleeve) {
                emitUVBox(lArm, -2 * px - pad, -pad, -2 * px - pad, 4 * px + 2 * pad, 12 * px + 2 * pad, 4 * px + 2 * pad, 48, 48, 4, 12, 4, 64, 64);
            }
        } else {
            boolean isRight = hSign > 0;
            int au = isRight ? 40 : 32, av = isRight ? 16 : 48;
            int su = isRight ? 40 : 48, sv = isRight ? 32 : 48;
            boolean showSlv = isRight ? Settings.skinRightSleeve : Settings.skinLeftSleeve;
            Matrix4f sArm = new Matrix4f(mapM).translate(0.54f * hSign, -0.36f, -0.06f)
                    .rotateY((float) Math.toRadians(22f * hSign))
                    .rotateX((float) Math.toRadians(116f))
                    .rotateZ((float) Math.toRadians(-14f * hSign));
            emitUVBox(sArm, -2 * px, 0, -2 * px, 4 * px, 12 * px, 4 * px, au, av, 4, 12, 4, 64, 64);
            if (showSlv) {
                emitUVBox(sArm, -2 * px - pad, -pad, -2 * px - pad, 4 * px + 2 * pad, 12 * px + 2 * pad, 4 * px + 2 * pad, su, sv, 4, 12, 4, 64, 64);
            }
        }
        entityShader.set("uMVP", handProj);
        entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, steveTex != null ? steveTex.id : Textures.glId);
        dynMesh.upload(dynVB, true);
        dynMesh.drawQuads();

        World.MapData md = (st.mapId >= 0) ? world.maps.get(st.mapId) : null;
        renderMapSurface(mapM, handProj, md, player, world.dimension, lit);
    }

    private void emit3DShield(Matrix4f mat) {
        float px = 1f / 16f;
        // Official Minecraft 64x64 ShieldModel: 12x22x1 front/back plate + 2x6x6 rear grip handle
        emitUVBox(mat, -6 * px, -11 * px, -2 * px, 12 * px, 22 * px, 1 * px, 0, 0, 12, 22, 1, 64, 64);
        emitUVBox(mat, -1 * px, -3 * px, -1 * px, 2 * px, 6 * px, 6 * px, 26, 0, 2, 6, 6, 64, 64);
    }

    private void render3DShield(Matrix4f mvp, float lit) {
        dynVB.reset();
        emit3DShield(new Matrix4f());
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", mvp);
        entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, shieldTex != null ? shieldTex.id : Textures.glId);
        dynMesh.drawQuads();
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
    }

    void render3DTrident(Matrix4f mvp, float lit) {
        float px = 1f / 16f;
        Matrix4f idM = new Matrix4f();
        dynVB.reset();
        emitUVBox(idM, -0.5f * px, -18f * px, -0.5f * px, 1f * px, 25f * px, 1f * px, 0, 6, 1, 25, 1, 32, 32);
        emitUVBox(idM, -1.5f * px, 7f * px, -0.5f * px, 3f * px, 2f * px, 1f * px, 4, 0, 3, 2, 1, 32, 32);
        emitUVBox(idM, -2.5f * px, 8f * px, -0.5f * px, 1f * px, 4f * px, 1f * px, 4, 3, 1, 4, 1, 32, 32);
        emitUVBox(idM, -0.5f * px, 9f * px, -0.5f * px, 1f * px, 4f * px, 1f * px, 0, 0, 1, 4, 1, 32, 32);
        emitUVBoxEx(idM, 1.5f * px, 8f * px, -0.5f * px, 1f * px, 4f * px, 1f * px, 4, 3, 1, 4, 1, 32, 32, true);
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", mvp);
        entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, tridentTex != null ? tridentTex.id : Textures.glId);
        dynMesh.drawQuads();
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
    }

    private void renderFirstPersonItem(Player player, Item.Stack st, float handSign, boolean isMainHand,
                                       float lit, Matrix4f handProj, float bobX, float bobY, float eqY,
                                       float swingP, float eatBlend, float eatBounce) {
        int itemId = st.id;
        int dynTile = player.dynamicItemIcon(st, isMainHand, !isMainHand);
        float eqOff = isMainHand ? eqY : 0f;
        if (itemId == Item.TRIDENT) {
            boolean charging = player.usingTrident && ((isMainHand && st == player.held()) || (!isMainHand && st == player.offhand[0]));
            if (charging) {
                float pull = Math.min(1f, player.tridentUseTicks / 10f);
                float jx = player.tridentUseTicks >= 10 ? (float) Math.sin(animTime * 48f) * 0.006f : 0f;
                float jy = player.tridentUseTicks >= 10 ? (float) Math.cos(animTime * 44f) * 0.007f : 0f;
                model.identity()
                        .translate((0.54f - 0.08f * pull) * handSign + jx, -0.44f + 0.42f * pull + jy, -0.84f + 0.24f * pull)
                        .rotateX((float) Math.toRadians(lerp(-14f, -68f, pull)))
                        .rotateY((float) Math.toRadians(16f * handSign))
                        .rotateZ((float) Math.toRadians(-12f * pull * handSign))
                        .scale(0.68f);
            } else {
                float sf = isMainHand ? (float) Math.sqrt(swingP) : 0f;
                float swTx = isMainHand ? -0.26f * (float) Math.sin(sf * Math.PI) : 0f;
                float swTy = isMainHand ? 0.16f * (float) Math.sin(sf * Math.PI * 2.0) : 0f;
                float swTz = isMainHand ? -0.18f * (float) Math.sin(swingP * Math.PI) : 0f;
                float swRotX = isMainHand ? (float) Math.sin(sf * Math.PI) * -55f : 0f;
                model.identity()
                        .translate((0.56f + bobX + swTx) * handSign, -0.44f - bobY + eqOff + swTy, -0.82f + swTz)
                        .rotateX((float) Math.toRadians(-12f + swRotX))
                        .rotateY((float) Math.toRadians(16f * handSign))
                        .scale(0.68f);
            }
            render3DTrident(new Matrix4f(handProj).mul(model), lit);
            return;
        }
        if (itemId == Item.SHIELD) {
            float b = player.shieldPose(isMainHand);
            float sway = 1f - .85f * b;
            float swing = isMainHand ? (float)Math.sin(Math.sqrt(swingP) * Math.PI) * sway : 0f;
            // +Z is the grip side. Keep the inner edge clear of the crosshair.
            float aspect = Main.width / (float)Math.max(1, Main.height);
            float reach = Math.min(1f, aspect / 1.5f);
            float x = lerp(.94f * reach, .51f, b) + bobX * sway - .16f * swing;
            float y = lerp(-.87f, -.61f, b) - bobY * sway + eqOff + .07f * swing;
            model.identity()
                    .translate(x * handSign, y, lerp(-1.05f, -.76f, b) - .14f * swing)
                    .rotateY(-handSign * lerp(.42f, .34f, b))
                    .rotateX(lerp(-.08f, -.12f, b) - .38f * swing)
                    .rotateZ(handSign * lerp(.055f, .012f, b))
                    .scale(.92f);
            render3DShield(new Matrix4f(handProj).mul(model), lit);
            return;
        } else if (isMainHand && eatBlend > 0.01f && Item.edible[itemId]) {
            float eb = eatBlend;
            float tx = lerp(0.56f + 1.13f / 16f, 0.14f, eb) * handSign + bobX * (1f - eb) * handSign;
            float ty = lerp(-0.52f + 3.2f / 16f, -0.28f, eb) - bobY * (1f - eb) + eqOff * (1f - eb) + eatBounce;
            float tz = lerp(-0.72f - 1.13f / 16f, -0.68f, eb);
            float rotY = lerp(-90f, -90f + 72f * handSign, eb);
            float rotZ = lerp(25f, 12f, eb);
            float rotX = lerp(0f, Item.isDrink[itemId] ? -18f : 12f, eb);
            float scItem = lerp(0.68f, 0.56f, eb);
            model.identity()
                    .translate(tx, ty, tz)
                    .rotateX((float) Math.toRadians(rotX))
                    .rotateY((float) Math.toRadians(rotY))
                    .rotateZ((float) Math.toRadians(rotZ))
                    .scale(scItem, scItem, scItem);
        } else {
            boolean isRanged = (itemId == Item.BOW || itemId == Item.CROSSBOW);
            float effSwing = (isMainHand && !isRanged) ? swingP : 0f;
            float sf = effSwing > 0f ? (float) Math.sqrt(effSwing) : 0f;
            float swTx = effSwing > 0f ? -0.40f * (float) Math.sin(sf * Math.PI) : 0f;
            float swTy = effSwing > 0f ? 0.20f * (float) Math.sin(sf * Math.PI * 2.0) : 0f;
            float swTz = effSwing > 0f ? -0.20f * (float) Math.sin(effSwing * Math.PI) : 0f;
            float drawTx = 0f, drawTy = 0f, drawTz = 0f;
            boolean drawingBow = (itemId == Item.BOW && player.usingBow && dynTile != Item.icon[Item.BOW]);
            boolean drawingCb = (itemId == Item.CROSSBOW && ((player.usingCrossbow && dynTile != Item.icon[Item.CROSSBOW]) || st.crossbowCharged));
            if (drawingBow) {
                float pull = Math.min(1f, player.bowUseTicks / 20f);
                drawTx = -0.15f * pull;
                drawTy = 0.08f * pull;
                drawTz = 0.11f * pull;
                if (player.bowUseTicks >= 20) {
                    drawTx += (float) Math.sin(animTime * 52f) * 0.005f;
                    drawTy += (float) Math.cos(animTime * 46f) * 0.006f;
                }
            } else if (drawingCb) {
                drawTx = -0.10f;
                drawTy = 0.06f;
                drawTz = 0.08f;
            }
            model.identity()
                    .translate((0.56f + bobX + swTx + drawTx) * handSign, -0.52f - bobY + eqOff + swTy + drawTy, -0.72f + swTz + drawTz);
            if (effSwing > 0.0001f) {
                float fSq = (float) Math.sin(effSwing * effSwing * Math.PI);
                float fRt = (float) Math.sin(sf * Math.PI);
                model.rotateY((float) Math.toRadians(handSign * (45f + fSq * -20f)))
                     .rotateZ((float) Math.toRadians(handSign * fRt * -20f))
                     .rotateX((float) Math.toRadians(fRt * -80f))
                     .rotateY((float) Math.toRadians(handSign * -45f));
            }
            if (Item.isHandheldRod(itemId)) {
                model.translate(0f, 1.6f / 16f, -0.8f / 16f)
                     .rotateY((float) Math.toRadians(90f))
                     .rotateZ((float) Math.toRadians(25f))
                     .scale(0.68f, 0.68f, 0.68f);
            } else {
                model.translate((1.13f / 16f) * handSign, 3.2f / 16f, -1.13f / 16f)
                     .rotateY((float) Math.toRadians(-90f))
                     .rotateZ((float) Math.toRadians(25f))
                     .scale(0.68f, 0.68f, 0.68f);
            }
        }
        entityShader.set("uMVP", new Matrix4f(handProj).mul(model));
        if (itemId == Item.ENCHANTED_GOLDEN_APPLE) {
            float gl = 0.22f + 0.12f * (float) Math.sin(animTime * 4.5f);
            entityShader.set("uTint", lit * (1f + gl * 0.35f), lit * (1f - gl * 0.35f), lit * (1f + gl * 0.95f), 1f);
        } else {
            entityShader.set("uTint", lit, lit, lit, 1f);
        }
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        getTileMesh3D(dynTile).drawQuads();
    }

    private void renderFirstPersonHand(Player player, float hSign, float lit, Matrix4f handProj,
                                       float bobX, float bobY, float eqY, float swingP) {
        float f = hSign; // +1 right hand, -1 left hand
        float g = (float) Math.sqrt(swingP);
        float swX = -0.3f * (float) Math.sin(g * Math.PI);
        float swY =  0.4f * (float) Math.sin(g * Math.PI * 2.0);
        float swZ = -0.4f * (float) Math.sin(swingP * Math.PI);
        float k = (float) Math.sin(swingP * swingP * Math.PI);
        float l = (float) Math.sin(g * Math.PI);

        model.identity()
                .translate(f * (swX + 0.64000005f) + bobX * f, swY - 0.60f + eqY - bobY, swZ - 0.71999997f)
                .rotateY((float) Math.toRadians(f * 45.0f))
                .rotateY((float) Math.toRadians(f * l * 70.0f))
                .rotateZ((float) Math.toRadians(f * k * -20.0f))
                .translate(f * -1.0f, 3.6f, 3.5f)
                .rotateZ((float) Math.toRadians(f * 120.0f))
                .rotateX((float) Math.toRadians(200.0f))
                .rotateY((float) Math.toRadians(f * -135.0f))
                .translate(f * 5.6f, 0.0f, 0.0f)
                .scale(-1f, -1f, 1f);

        float px = 1f / 16f;
        boolean leftHand = (Settings.mainHand == 0);
        float ax0 = leftHand ? -8f * px : 4f * px;
        int armU = leftHand ? 32 : 40, armV = leftHand ? 48 : 16;
        int slvU = leftHand ? 48 : 40, slvV = leftHand ? 48 : 32;
        boolean showSleeve = leftHand ? Settings.skinLeftSleeve : Settings.skinRightSleeve;

        dynVB.reset();
        emitUVBox(model, ax0, -12f * px, -2f * px, 4f * px, 12f * px, 4f * px, armU, armV, 4, 12, 4, 64, 64);
        if (showSleeve) {
            float pad = 0.25f * px;
            emitUVBox(model, ax0 - pad, -12f * px - pad, -2f * px - pad,
                    4f * px + 2 * pad, 12f * px + 2 * pad, 4f * px + 2 * pad, slvU, slvV, 4, 12, 4, 64, 64);
        }
        dynMesh.upload(dynVB, true);
        entityShader.set("uMVP", handProj);
        entityShader.set("uTint", lit, lit, lit, 1f);
        glBindTexture(GL_TEXTURE_2D, steveTex != null ? steveTex.id : Textures.glId);
        dynMesh.drawQuads();
    }

    private void renderBreakOverlay(World world, int bx, int by, int bz, World.RayHit hit, float progress, float sunBright) {
        int stage = Math.max(0, Math.min(9, (int) (progress * 10)));
        int tex = destroyTex[stage];
        float u0 = Textures.u(tex), v0 = Textures.v(tex);
        int maxSky = 0, maxBlk = 0;
        if (hit != null && hit.x == bx && hit.y == by && hit.z == bz && (hit.nx != 0 || hit.ny != 0 || hit.nz != 0)) {
            maxSky = world.getSkyLight(bx + hit.nx, by + hit.ny, bz + hit.nz);
            maxBlk = world.getBlockLight(bx + hit.nx, by + hit.ny, bz + hit.nz);
        } else {
            int[][] dirs = {{0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
            for (int[] d : dirs) {
                maxSky = Math.max(maxSky, world.getSkyLight(bx + d[0], by + d[1], bz + d[2]));
                maxBlk = Math.max(maxBlk, world.getBlockLight(bx + d[0], by + d[1], bz + d[2]));
            }
        }
        float sky = (maxSky / 15f) * sunBright;
        float blk = maxBlk / 15f;
        float lit = Math.max(0.06f, Math.min(0.75f, Math.max(sky, blk) * 0.72f));
        float[] b = world.blockBounds(bx, by, bz);
        dynVB.reset();
        float e = 0.004f;
        emitBox(bx + b[0] - e, by + b[1] - e, bz + b[2] - e,
                (b[3] - b[0]) + 2 * e, (b[4] - b[1]) + 2 * e, (b[5] - b[2]) + 2 * e,
                u0, v0, Textures.TS, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 210);
        dynMesh.upload(dynVB, true);
        entityShader.use();
        entityShader.set("uMVP", vp);
        entityShader.set("uOffset", 0, 0, 0);
        entityShader.set("uTint", lit, lit, lit, 0.85f);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);
        glEnable(GL_BLEND);
        glBlendFunc(GL_DST_COLOR, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        dynMesh.drawQuads();
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    private void renderBlockOutline(World world, World.RayHit hit) {
        lineVB.reset();
        float[][] boxes = world.blockBoxes(hit.x, hit.y, hit.z);
        float e = 0.003f;
        lineVB.ensure(boxes.length * 24 * 16);
        for (float[] b : boxes) {
            float x0 = hit.x + b[0] - e, y0 = hit.y + b[1] - e, z0 = hit.z + b[2] - e;
            float x1 = hit.x + b[3] + e, y1 = hit.y + b[4] + e, z1 = hit.z + b[5] + e;
            float[][] segs = {
                    {x0, y0, z0, x1, y0, z0}, {x1, y0, z0, x1, y0, z1}, {x1, y0, z1, x0, y0, z1}, {x0, y0, z1, x0, y0, z0},
                    {x0, y1, z0, x1, y1, z0}, {x1, y1, z0, x1, y1, z1}, {x1, y1, z1, x0, y1, z1}, {x0, y1, z1, x0, y1, z0},
                    {x0, y0, z0, x0, y1, z0}, {x1, y0, z0, x1, y1, z0}, {x1, y0, z1, x1, y1, z1}, {x0, y0, z1, x0, y1, z1},
            };
            for (float[] s : segs) {
                lineVB.f(s[0]).f(s[1]).f(s[2]).b(0).b(0).b(0).b(170);
                lineVB.f(s[3]).f(s[4]).f(s[5]).b(0).b(0).b(0).b(170);
                lineVB.verts += 2;
            }
        }
        lineMesh.upload(lineVB, false);
        lineShader.use();
        lineShader.set("uMVP", vp);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glLineWidth(1.0f);
        lineMesh.draw(GL_LINES);
        glDisable(GL_BLEND);
    }

    private void emitBox(float x, float y, float z, float w, float h, float d, float u0, float v0, float ts,
                         int topCol, int sideCol, int botCol, int alpha) {
        int[] cols = {botCol, topCol, sideCol, sideCol, sideCol, sideCol};
        dynVB.ensure(6 * 4 * 24);
        for (int f = 0; f < 6; f++) {
            int c = cols[f];
            int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            for (int i = 0; i < 4; i++) {
                float[] fv = Chunk.FACE_VERTS[f][i];
                emitV(x + fv[0] * w, y + fv[1] * h, z + fv[2] * d,
                        u0 + Chunk.FACE_UV[i][0] * ts, v0 + Chunk.FACE_UV[i][1] * ts, r, g, b, alpha);
            }
            dynVB.verts += 4;
        }
    }

    private void renderWeather(World world, float camX, float camY, float camZ,
                               float fogR, float fogG, float fogB, float fogStart, float fogEnd, int useFog) {
        if (--rainAudioCooldown <= 0) {
            int pbx = (int) Math.floor(camX), pby = (int) Math.floor(camY), pbz = (int) Math.floor(camZ);
            if (world.precipitationAt(pbx, pby, pbz) == 1) {
                Audio.weatherRain(camX, camY + 1.0, camZ);
                rainAudioCooldown = 36;
            } else {
                rainAudioCooldown = 12;
            }
        }
        glDisable(GL_CULL_FACE);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);

        entityShader.use();
        entityShader.set("uMVP", vp);
        entityShader.set("uOffset", 0f, 0f, 0f);
        entityShader.set("uCam", camX, camY, camZ);
        entityShader.set("uFogCol", fogR, fogG, fogB);
        entityShader.set("uFogStart", fogStart);
        entityShader.set("uFogEnd", fogEnd);
        curEntityUseFog = useFog;
        entityShader.seti("uUseFog", useFog);
        entityShader.seti("uTex", 0);

        int cx0 = (int) Math.floor(camX), cy0 = (int) Math.floor(camY), cz0 = (int) Math.floor(camZ);
        int alpha = Math.max(40, Math.min(220, (int) (190f * world.rainLevel)));

        if (rainTex != null) {
            dynVB.reset();
            for (int dz = -6; dz <= 6; dz++) {
                for (int dx = -6; dx <= 6; dx++) {
                    if (dx * dx + dz * dz > 42) continue;
                    int wx = cx0 + dx, wz = cz0 + dz;
                    Chunk c = world.getChunk(wx >> 4, wz >> 4);
                    int topY = (c != null) ? (c.topY(wx & 15, wz & 15) + 1) : Chunk.MIN_Y;
                    int yMin = Math.max(topY, cy0 - 8), yMax = Math.max(yMin, cy0 + 11);
                    if (yMax <= yMin || world.precipitationAt(wx, yMax, wz) != 1) continue;
                    float phase = ((wx * 734287 + wz * 912931) & 1023) / 1024f;
                    float scroll = animTime * 2.8f + phase;
                    float vTop = -yMax * 0.25f - scroll;
                    float vBot = -yMin * 0.25f - scroll;
                    dynVB.ensure(8 * 24);
                    emitV(wx + 0.1f, yMin, wz + 0.1f, 0f, vBot, 210, 225, 255, alpha);
                    emitV(wx + 0.9f, yMin, wz + 0.9f, 1f, vBot, 210, 225, 255, alpha);
                    emitV(wx + 0.9f, yMax, wz + 0.9f, 1f, vTop, 210, 225, 255, alpha);
                    emitV(wx + 0.1f, yMax, wz + 0.1f, 0f, vTop, 210, 225, 255, alpha);
                    emitV(wx + 0.9f, yMin, wz + 0.1f, 0f, vBot, 210, 225, 255, alpha);
                    emitV(wx + 0.1f, yMin, wz + 0.9f, 1f, vBot, 210, 225, 255, alpha);
                    emitV(wx + 0.1f, yMax, wz + 0.9f, 1f, vTop, 210, 225, 255, alpha);
                    emitV(wx + 0.9f, yMax, wz + 0.1f, 0f, vTop, 210, 225, 255, alpha);
                    dynVB.verts += 8;
                }
            }
            if (dynVB.verts > 0) {
                entityShader.set("uTint", 0.85f, 0.90f, 1.0f, 1.0f);
                glBindTexture(GL_TEXTURE_2D, rainTex.id);
                dynMesh.upload(dynVB, true);
                dynMesh.drawQuads();
            }
        }

        if (snowTex != null) {
            dynVB.reset();
            for (int dz = -6; dz <= 6; dz++) {
                for (int dx = -6; dx <= 6; dx++) {
                    if (dx * dx + dz * dz > 42) continue;
                    int wx = cx0 + dx, wz = cz0 + dz;
                    Chunk c = world.getChunk(wx >> 4, wz >> 4);
                    int topY = (c != null) ? (c.topY(wx & 15, wz & 15) + 1) : Chunk.MIN_Y;
                    int yMin = Math.max(topY, cy0 - 8), yMax = Math.max(yMin, cy0 + 11);
                    if (yMax <= yMin || world.precipitationAt(wx, yMax, wz) != 2) continue;
                    float phase = ((wx * 517619 + wz * 331777) & 1023) / 1024f;
                    float scroll = animTime * 0.45f + phase;
                    float sway = (float) Math.sin(animTime * 1.4f + phase * 6.283f) * 0.25f;
                    float u0 = sway, u1 = 1f + sway;
                    float vTop = -yMax * 0.25f - scroll;
                    float vBot = -yMin * 0.25f - scroll;
                    dynVB.ensure(8 * 24);
                    emitV(wx + 0.1f, yMin, wz + 0.1f, u0, vBot, 255, 255, 255, alpha);
                    emitV(wx + 0.9f, yMin, wz + 0.9f, u1, vBot, 255, 255, 255, alpha);
                    emitV(wx + 0.9f, yMax, wz + 0.9f, u1, vTop, 255, 255, 255, alpha);
                    emitV(wx + 0.1f, yMax, wz + 0.1f, u0, vTop, 255, 255, 255, alpha);
                    emitV(wx + 0.9f, yMin, wz + 0.1f, u0, vBot, 255, 255, 255, alpha);
                    emitV(wx + 0.1f, yMin, wz + 0.9f, u1, vBot, 255, 255, 255, alpha);
                    emitV(wx + 0.1f, yMax, wz + 0.9f, u1, vTop, 255, 255, 255, alpha);
                    emitV(wx + 0.9f, yMax, wz + 0.1f, u0, vTop, 255, 255, 255, alpha);
                    dynVB.verts += 8;
                }
            }
            if (dynVB.verts > 0) {
                entityShader.set("uTint", 0.96f, 0.98f, 1.0f, 1.0f);
                glBindTexture(GL_TEXTURE_2D, snowTex.id);
                dynMesh.upload(dynVB, true);
                dynMesh.drawQuads();
            }
        }

        glDepthMask(true);
        glDisable(GL_BLEND);
        glEnable(GL_CULL_FACE);
    }

    private void renderLightning(Entities entities, float camX, float camY, float camZ) {
        glDisable(GL_CULL_FACE);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glDepthMask(false);

        entityShader.use();
        entityShader.set("uMVP", vp);
        entityShader.set("uOffset", 0f, 0f, 0f);
        entityShader.set("uCam", camX, camY, camZ);
        entityShader.set("uTint", 1f, 1f, 1f, 1f);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);

        float u = Textures.u(whiteTex) + Textures.TS * 0.5f;
        float v = Textures.v(whiteTex) + Textures.TS * 0.5f;
        dynVB.reset();
        for (Entities.LightningBolt lb : entities.lightningBolts) {
            float dx = (float) lb.x - camX, dz = (float) lb.z - camZ;
            float len = (float) Math.hypot(dx, dz);
            float px = (len > 0.01f) ? (-dz / len) : 1f;
            float pz = (len > 0.01f) ? (dx / len) : 0f;
            float[] ox = new float[9], oz = new float[9];
            long s = lb.seed ^ ((lb.ticks >> 1) * 0x9E3779B97F4A7C15L);
            for (int i = 1; i <= 8; i++) {
                s = s * 6364136223846793005L + 1442695040888963407L;
                ox[i] = ox[i - 1] + ((((s >> 16) & 255) / 255f) - 0.5f) * 3.0f;
                oz[i] = oz[i - 1] + ((((s >> 24) & 255) / 255f) - 0.5f) * 3.0f;
            }
            for (int i = 0; i < 8; i++) {
                float y0 = (float) lb.y + i * 10.5f, y1 = y0 + 10.5f;
                float x0 = (float) lb.x + ox[i], z0 = (float) lb.z + oz[i];
                float x1 = (float) lb.x + ox[i + 1], z1 = (float) lb.z + oz[i + 1];
                dynVB.ensure(8 * 24);
                float wGlow = 0.72f, wCore = 0.28f;
                emitV(x0 - px * wGlow, y0, z0 - pz * wGlow, u, v, 140, 210, 255, 110);
                emitV(x0 + px * wGlow, y0, z0 + pz * wGlow, u, v, 140, 210, 255, 110);
                emitV(x1 + px * wGlow, y1, z1 + pz * wGlow, u, v, 140, 210, 255, 110);
                emitV(x1 - px * wGlow, y1, z1 - pz * wGlow, u, v, 140, 210, 255, 110);
                emitV(x0 - px * wCore, y0, z0 - pz * wCore, u, v, 255, 255, 255, 240);
                emitV(x0 + px * wCore, y0, z0 + pz * wCore, u, v, 255, 255, 255, 240);
                emitV(x1 + px * wCore, y1, z1 + pz * wCore, u, v, 255, 255, 255, 240);
                emitV(x1 - px * wCore, y1, z1 - pz * wCore, u, v, 255, 255, 255, 240);
                dynVB.verts += 8;
            }
        }
        if (dynVB.verts > 0) {
            dynMesh.upload(dynVB, true);
            dynMesh.drawQuads();
        }
        glDepthMask(true);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_BLEND);
        glEnable(GL_CULL_FACE);
    }

    private void renderWorldBorder(World world, float camX, float camY, float camZ) {
        double half = world.borderSize * 0.5;
        double minX = world.borderCenterX - half, maxX = world.borderCenterX + half;
        double minZ = world.borderCenterZ - half, maxZ = world.borderCenterZ + half;
        if (Math.abs(camX - minX) > 48.0 && Math.abs(camX - maxX) > 48.0
                && Math.abs(camZ - minZ) > 48.0 && Math.abs(camZ - maxZ) > 48.0) {
            return;
        }
        glDisable(GL_CULL_FACE);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);

        entityShader.use();
        entityShader.set("uMVP", vp);
        entityShader.set("uOffset", 0f, 0f, 0f);
        entityShader.set("uCam", camX, camY, camZ);
        entityShader.set("uTint", 0.25f, 0.72f, 1.0f, 0.42f);
        entityShader.seti("uUseFog", 0);
        entityShader.seti("uTex", 0);
        glBindTexture(GL_TEXTURE_2D, Textures.glId);

        float u = Textures.u(whiteTex) + Textures.TS * 0.5f;
        float v = Textures.v(whiteTex) + Textures.TS * 0.5f;
        float y0 = Chunk.MIN_Y, y1 = Chunk.MAX_Y;
        float cx0 = (float) Math.max(minX, camX - 64.0), cx1 = (float) Math.min(maxX, camX + 64.0);
        float cz0 = (float) Math.max(minZ, camZ - 64.0), cz1 = (float) Math.min(maxZ, camZ + 64.0);
        dynVB.reset();
        dynVB.ensure(16 * 24);
        if (Math.abs(camX - minX) <= 48.0 && cz1 > cz0) {
            float wx = (float) minX;
            emitV(wx, y0, cz0, u, v, 80, 190, 255, 110);
            emitV(wx, y0, cz1, u, v, 80, 190, 255, 110);
            emitV(wx, y1, cz1, u, v, 80, 190, 255, 110);
            emitV(wx, y1, cz0, u, v, 80, 190, 255, 110);
            dynVB.verts += 4;
        }
        if (Math.abs(camX - maxX) <= 48.0 && cz1 > cz0) {
            float wx = (float) maxX;
            emitV(wx, y0, cz0, u, v, 80, 190, 255, 110);
            emitV(wx, y0, cz1, u, v, 80, 190, 255, 110);
            emitV(wx, y1, cz1, u, v, 80, 190, 255, 110);
            emitV(wx, y1, cz0, u, v, 80, 190, 255, 110);
            dynVB.verts += 4;
        }
        if (Math.abs(camZ - minZ) <= 48.0 && cx1 > cx0) {
            float wz = (float) minZ;
            emitV(cx0, y0, wz, u, v, 80, 190, 255, 110);
            emitV(cx1, y0, wz, u, v, 80, 190, 255, 110);
            emitV(cx1, y1, wz, u, v, 80, 190, 255, 110);
            emitV(cx0, y1, wz, u, v, 80, 190, 255, 110);
            dynVB.verts += 4;
        }
        if (Math.abs(camZ - maxZ) <= 48.0 && cx1 > cx0) {
            float wz = (float) maxZ;
            emitV(cx0, y0, wz, u, v, 80, 190, 255, 110);
            emitV(cx1, y0, wz, u, v, 80, 190, 255, 110);
            emitV(cx1, y1, wz, u, v, 80, 190, 255, 110);
            emitV(cx0, y1, wz, u, v, 80, 190, 255, 110);
            dynVB.verts += 4;
        }
        if (dynVB.verts > 0) {
            dynMesh.upload(dynVB, true);
            dynMesh.drawQuads();
        }
        glDepthMask(true);
        glDisable(GL_BLEND);
        glEnable(GL_CULL_FACE);
    }

    private void emitV(float x, float y, float z, float u, float v, int r, int g, int b, int a) {
        dynVB.f(x).f(y).f(z).f(u).f(v).b(r).b(g).b(b).b(a);
    }

    static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    private static float wrapAngle(float a) {
        while (a > Math.PI) a -= (float) (Math.PI * 2.0);
        while (a < -Math.PI) a += (float) (Math.PI * 2.0);
        return a;
    }
    static float lerpAngle(float a, float b, float t) { return a + wrapAngle(b - a) * t; }

    public void shutdown() {
        lighting.close();
        if (dynMesh != null) dynMesh.delete();
        if (lineMesh != null) lineMesh.delete();
        if (skyMesh != null) skyMesh.delete();
        if (starMesh != null) starMesh.delete();
        if (fancyCloudsMesh != null) fancyCloudsMesh.delete();
        if (fastCloudsMesh != null) fastCloudsMesh.delete();
        for (GL.Mesh m : itemMeshes3D.values()) m.delete();
        itemMeshes3D.clear();
        for (GL.Mesh m : tileMeshes3D.values()) m.delete();
        tileMeshes3D.clear();
        if (chunkShader != null) { chunkShader.delete(); chunkShader = null; }
        if (entityShader != null) { entityShader.delete(); entityShader = null; }
        if (lineShader != null) { lineShader.delete(); lineShader = null; }
        if (skyShader != null) { skyShader.delete(); skyShader = null; }
        if (dynVB != null) dynVB.free();
        if (lineVB != null) lineVB.free();
    }
}
