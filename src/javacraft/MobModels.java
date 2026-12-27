package javacraft;

import org.joml.Matrix4f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import static org.lwjgl.opengl.GL11.*;

/** Renders all 78 Minecraft 1.21.1 mob models (with overlays/variants), projectiles, Guardian lasers, and model verifier. */
public final class MobModels {
    static final float PX = 1f / 16f;
    static final float PI = (float) Math.PI;

    private static final String[] DYE_KEYS = {
            "white", "orange", "magenta", "light_blue",
            "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue",
            "brown", "green", "red", "black"
    };

    private MobModels() {}

    static Matrix4f mcRoot(Matrix4f base) {
        return new Matrix4f(base).translate(0f, 24f * PX, 0f);
    }

    static Matrix4f mcPart(Matrix4f parent, float px, float py, float pz) {
        return new Matrix4f(parent).translate(px * PX, -py * PX, pz * PX);
    }

    static void mcBox(Renderer ren, Matrix4f mat, float ox, float oy, float oz,
                      int pw, int ph, int pd, int u, int v, int tw, int th) {
        mcBoxInf(ren, mat, ox, oy, oz, pw, ph, pd, 0f, u, v, tw, th, false);
    }

    static void mcBoxM(Renderer ren, Matrix4f mat, float ox, float oy, float oz,
                       int pw, int ph, int pd, int u, int v, int tw, int th, boolean mirror) {
        mcBoxInf(ren, mat, ox, oy, oz, pw, ph, pd, 0f, u, v, tw, th, mirror);
    }

    static void mcBoxInf(Renderer ren, Matrix4f mat, float ox, float oy, float oz,
                         int pw, int ph, int pd, float inflate, int u, int v, int tw, int th, boolean mirror) {
        float x0 = (ox - inflate) * PX;
        float y0 = (-(oy + ph) - inflate) * PX;
        float z0 = (oz - inflate) * PX;
        float sx = (pw + 2f * inflate) * PX;
        float sy = (ph + 2f * inflate) * PX;
        float sz = (pd + 2f * inflate) * PX;
        ren.emitUVBoxEx(mat, x0, y0, z0, sx, sy, sz, u, v, pw, ph, pd, tw, th, mirror);
    }

    static void mcCardX(Renderer ren, Matrix4f mat, float ox, float oy, float oz,
                        float sy, float sz, int u0, int v0, int u1, int v1, int tw, int th) {
        float x = ox * PX, yT = -oy * PX, yB = -(oy + sy) * PX, z0 = oz * PX, z1 = (oz + sz) * PX;
        ren.emitUVQuad(mat, x, yT, z0, x, yB, z0, x, yB, z1, x, yT, z1, u0, v0, u1, v1, tw, th, 0.86f);
    }

    static void mcCardY(Renderer ren, Matrix4f mat, float ox, float oy, float oz,
                        float sx, float sz, int u0, int v0, int u1, int v1, int tw, int th) {
        float x0 = ox * PX, x1 = (ox + sx) * PX, y = -oy * PX, z0 = oz * PX, z1 = (oz + sz) * PX;
        ren.emitUVQuad(mat, x1, y, z1, x1, y, z0, x0, y, z0, x0, y, z1, u0, v0, u1, v1, tw, th, 0.96f);
    }

    static void mcCardZ(Renderer ren, Matrix4f mat, float ox, float oy, float oz,
                        float sx, float sy, int u0, int v0, int u1, int v1, int tw, int th) {
        float x0 = ox * PX, x1 = (ox + sx) * PX, yT = -oy * PX, yB = -(oy + sy) * PX, z = oz * PX;
        ren.emitUVQuad(mat, x1, yT, z, x1, yB, z, x0, yB, z, x0, yT, z, u0, v0, u1, v1, tw, th, 0.94f);
    }

    static void mcQuadBody(Renderer ren, Matrix4f parent, float px, float py, float pz,
                           float ox, float oy, float oz, int pw, int ph, int pd, int u, int v, int tw, int th) {
        Matrix4f b = mcPart(parent, px, py, pz).rotateX(-PI * 0.5f);
        mcBox(ren, b, ox, oy, oz, pw, ph, pd, u, v, tw, th);
    }

    private static float wrapAngle(float a) {
        while (a > PI) a -= PI * 2f;
        while (a < -PI) a += PI * 2f;
        return a;
    }

    private static float sampleDragonRingYaw(Entities.Mob m, int lag, float partial) {
        int i1 = (m.dragonRingPtr - Math.min(62, Math.max(0, lag))) & 63;
        int i0 = (i1 - 1) & 63;
        return Renderer.lerpAngle(m.dragonRingYaw[i0], m.dragonRingYaw[i1], partial);
    }

    private static float sampleDragonRingY(Entities.Mob m, int lag, float partial) {
        int i1 = (m.dragonRingPtr - Math.min(62, Math.max(0, lag))) & 63;
        int i0 = (i1 - 1) & 63;
        return Renderer.lerp(m.dragonRingY[i0], m.dragonRingY[i1], partial);
    }

    public static void renderMob(Renderer ren, Entities entities, Entities.Mob m,
                                 double mx, double my, double mz, float yaw,
                                 float walkAnim, float walkSpeed, float wing, float lit, float partial) {
        float hYaw = Renderer.lerp(m.prevHeadYaw, m.headYaw, partial);
        float hPitch = Renderer.lerp(m.prevHeadPitch, m.headPitch, partial);
        float atk = Renderer.lerp(m.prevAttackAnim, m.attackAnim, partial);
        float sit = Renderer.lerp(m.prevSitAmount, m.sitAmount, partial);
        float squish = Renderer.lerp(m.prevSquish, m.squish, partial);
        float age = m.ageTicks + partial;

        boolean sleeping = (m.type == Entities.MOB_VILLAGER || m.type == Entities.MOB_ZOMBIE_VILLAGER) && m.sleeping;
        float bobY = 0f;
        if (m.type == Entities.MOB_BEE || m.type == Entities.MOB_ALLAY || m.type == Entities.MOB_VEX
                || m.type == Entities.MOB_BREEZE || m.type == Entities.MOB_BLAZE || m.type == Entities.MOB_WITHER
                || m.type == Entities.MOB_PHANTOM) {
            bobY = (float) Math.sin(age * 0.14f) * 0.08f;
        }
        float swell = m.type == Entities.MOB_CREEPER && m.fuseTimer > 0
                ? (1f + Math.min(1f, m.fuseTimer / 30f) * 0.18f) : 1f;

        Matrix4f root = new Matrix4f().translate((float) mx, (float) my + (sleeping ? 0.25f : bobY), (float) mz)
                .rotateY(PI - yaw);
        if (sleeping) {
            root.rotateX(-PI * 0.5f).translate(0f, -0.7f, 0f);
        }
        if (swell != 1f) {
            root.scale(swell, 1f / (0.85f + swell * 0.15f), swell);
        }
        if (m.type == Entities.MOB_SLIME || m.type == Entities.MOB_MAGMA_CUBE) {
            float sc = Math.max(0.45f, 0.52f * m.size);
            float sxz = sc * (1f - squish * 0.35f);
            float sy = sc * (1f + squish * 0.55f);
            root.scale(sxz, sy, sxz);
        } else if (m.type == Entities.MOB_STRIDER && m.ambientTimer > 0) {
            root.rotateZ((float) Math.sin(age * 1.1f) * 0.04f);
        }

        boolean isVil = (m.type == Entities.MOB_VILLAGER || m.type == Entities.MOB_ZOMBIE_VILLAGER);
        Textures.Tex entTex = isVil ? ren.villagerCompositeTex(m) : ren.getEntityTex(MobRegistry.textureFor(m));
        ren.dynVB.reset();
        emitMobGeometry(ren, m, root, walkAnim, walkSpeed, wing, hYaw, hPitch, atk, sit, squish, age, yaw, partial);
        if (ren.dynVB.verts <= 0) return;

        ren.dynMesh.upload(ren.dynVB, true);
        ren.entityShader.use();
        ren.entityShader.set("uMVP", ren.vp);
        boolean fuseWhite = m.type == Entities.MOB_CREEPER && m.fuseTimer > 0 && ((m.fuseTimer / 3) & 1) == 1;
        float alpha = (m.type == Entities.MOB_WANDERING_TRADER && m.stateFlag) ? 0.25f : 1f;
        if (m.type == Entities.MOB_GLOW_SQUID) lit = Math.max(lit, 0.92f);

        if (fuseWhite) ren.entityShader.set("uTint", 1.85f, 1.85f, 1.85f, alpha);
        else if (m.hurtTimer > 0) ren.entityShader.set("uTint", lit * 1.12f, lit * 0.66f, lit * 0.66f, alpha);
        else ren.entityShader.set("uTint", lit, lit, lit, alpha);

        if (alpha < 0.99f) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        }
        glBindTexture(GL_TEXTURE_2D, entTex != null ? entTex.id : Textures.glId);
        ren.dynMesh.drawQuads();
        if (alpha < 0.99f) glDisable(GL_BLEND);

        if (m.type == Entities.MOB_ENDER_DRAGON) {
            Textures.Tex eyes = ren.getEntityTex("entity/enderdragon/dragon_eyes");
            if (eyes != null) {
                glDepthFunc(GL_EQUAL);
                ren.entityShader.set("uTint", 1f, 1f, 1f, 1f);
                glBindTexture(GL_TEXTURE_2D, eyes.id);
                ren.dynMesh.drawQuads();
                glDepthFunc(GL_LEQUAL);
            }
        }
        renderMobExtrasAndOverlays(ren, root, m, walkAnim, walkSpeed, wing, hYaw, hPitch, atk, sit, squish, age, lit);
    }

    static void emitMobGeometry(Renderer ren, Entities.Mob m, Matrix4f root,
                                float walkAnim, float walkSpeed, float wing,
                                float hYaw, float hPitch, float atk, float sit, float squish, float age) {
        emitMobGeometry(ren, m, root, walkAnim, walkSpeed, wing, hYaw, hPitch, atk, sit, squish, age, m.yaw, 1f);
    }

    static void emitMobGeometry(Renderer ren, Entities.Mob m, Matrix4f root,
                                float walkAnim, float walkSpeed, float wing,
                                float hYaw, float hPitch, float atk, float sit, float squish, float age,
                                float yaw, float partial) {
        if (MobModelsAnimals.emitAnimalOrAquatic(ren, m, root, walkAnim, walkSpeed, wing, hYaw, hPitch, atk, sit, age)) {
            return;
        }
        float legSw = (float) Math.sin(walkAnim * 0.6662f) * 1.1f * walkSpeed;
        float armSw = legSw * 0.85f;
        float idleBreath = (float) Math.sin(age * 0.09f) * 0.04f;
        Matrix4f mr = mcRoot(root);

        switch (m.type) {
            case Entities.MOB_ZOMBIE, Entities.MOB_HUSK, Entities.MOB_DROWNED -> {
                Matrix4f zr = m.type == Entities.MOB_HUSK ? mcRoot(new Matrix4f(root).scale(1.0625f)) : mr;
                boolean sepLeft = (m.type == Entities.MOB_DROWNED);
                emitHumanoid(ren, zr, hYaw, hPitch, legSw, PI * 0.45f - atk * 0.55f + idleBreath,
                        PI * 0.45f - atk * 0.35f - idleBreath, false, sepLeft, false, 64, 64);
            }
            case Entities.MOB_ZOMBIE_VILLAGER -> {
                Matrix4f hd = emitVillagerHead(ren, mr, hYaw, hPitch, false);
                Textures.Tex vt = ren.villagerCompositeTex(m);
                if (vt != null && vt.hasHat) mcBoxInf(ren, hd, -4f, -10f, -4f, 8, 10, 8, 0.5f, 32, 0, 64, 64, false);
                if (vt != null && vt.hasBrim) mcBox(ren, new Matrix4f(hd).rotateX(PI * 0.5f), -8f, -8f, -6f, 16, 16, 1, 30, 47, 64, 64);
                mcBox(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 12, 6, 16, 20, 64, 64);
                mcBoxInf(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 18, 6, 0.5f, 0, 38, 64, 64, false);
                float aFwd = PI * 0.45f - atk * 0.55f + idleBreath;
                mcBox(ren, mcPart(mr, 5f, 2f, 0f).rotateX(aFwd), -1f, -2f, -2f, 4, 12, 4, 44, 22, 64, 64);
                mcBoxM(ren, mcPart(mr, -5f, 2f, 0f).rotateX(aFwd), -3f, -2f, -2f, 4, 12, 4, 44, 22, 64, 64, true);
                mcBox(ren, mcPart(mr, 2f, 12f, 0f).rotateX(legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64);
                mcBoxM(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64, true);
            }
            case Entities.MOB_SKELETON, Entities.MOB_STRAY, Entities.MOB_BOGGED, Entities.MOB_WITHER_SKELETON -> {
                Matrix4f sr = m.type == Entities.MOB_WITHER_SKELETON ? mcRoot(new Matrix4f(root).scale(1.2f)) : mr;
                if (m.type == Entities.MOB_WITHER_SKELETON) {
                    emitHumanoid(ren, sr, hYaw, hPitch, legSw, -armSw + atk * 1.15f, armSw, false, false, true, 64, 32);
                } else {
                    Matrix4f hd = mcPart(sr, 0f, 0f, 0f).rotateY(-hYaw).rotateX(hPitch);
                    mcBox(ren, hd, -4f, -8f, -4f, 8, 8, 8, 0, 0, 64, 32);
                    mcBox(ren, mcPart(sr, 0f, 0f, 0f), -4f, 0f, -2f, 8, 12, 4, 16, 16, 64, 32);
                    float rArm = PI * 0.48f + hPitch * 0.5f - atk * 0.2f;
                    float lArm = PI * 0.46f + hPitch * 0.45f;
                    mcBox(ren, mcPart(sr, 5f, 2f, 0f).rotateY(0.08f).rotateX(rArm), -1f, -2f, -1f, 2, 12, 2, 40, 16, 64, 32);
                    mcBoxM(ren, mcPart(sr, -5f, 2f, 0f).rotateY(-0.38f).rotateX(lArm), -1f, -2f, -1f, 2, 12, 2, 40, 16, 64, 32, true);
                    mcBox(ren, mcPart(sr, 2f, 12f, 0f).rotateX(legSw), -1f, 0f, -1f, 2, 12, 2, 0, 16, 64, 32);
                    mcBoxM(ren, mcPart(sr, -2f, 12f, 0f).rotateX(-legSw), -1f, 0f, -1f, 2, 12, 2, 0, 16, 64, 32, true);
                }
            }
            case Entities.MOB_VILLAGER -> {
                Matrix4f hd = emitVillagerHead(ren, mr, hYaw, hPitch, false);
                Textures.Tex vt = ren.villagerCompositeTex(m);
                if (vt != null && vt.hasHat) mcBoxInf(ren, hd, -4f, -10f, -4f, 8, 10, 8, 0.5f, 32, 0, 64, 64, false);
                if (vt != null && vt.hasBrim) mcBox(ren, new Matrix4f(hd).rotateX(PI * 0.5f), -8f, -8f, -6f, 16, 16, 1, 30, 47, 64, 64);
                mcBox(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 12, 6, 16, 20, 64, 64);
                mcBoxInf(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 18, 6, 0.5f, 0, 38, 64, 64, false);
                emitFoldedArms(ren, mr, 64, 64);
                mcBox(ren, mcPart(mr, 2f, 12f, 0f).rotateX(legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64);
                mcBoxM(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64, true);
            }
            case Entities.MOB_WANDERING_TRADER -> {
                Matrix4f hd = emitVillagerHead(ren, mr, hYaw, hPitch, false);
                mcBoxInf(ren, hd, -4f, -10f, -4f, 8, 10, 8, 0.5f, 32, 0, 64, 64, false);
                mcBox(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 12, 6, 16, 20, 64, 64);
                mcBoxInf(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 18, 6, 0.5f, 0, 38, 64, 64, false);
                emitFoldedArms(ren, mr, 64, 64);
                mcBox(ren, mcPart(mr, 2f, 12f, 0f).rotateX(legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64);
                mcBoxM(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64, true);
            }
            case Entities.MOB_WITCH -> {
                Matrix4f hd = emitVillagerHead(ren, mr, hYaw, hPitch, true);
                mcBox(ren, hd, -5f, -10.05f, -5f, 10, 2, 10, 0, 64, 64, 128);
                Matrix4f h1 = mcPart(hd, -3.25f, -14.05f, -3f).rotateX(0.05f).rotateZ(-0.03f);
                mcBox(ren, h1, 0f, 0f, 0f, 7, 4, 7, 0, 76, 64, 128);
                Matrix4f h2 = mcPart(h1, 1.75f, -4f, 2f).rotateX(0.10f).rotateZ(-0.05f);
                mcBox(ren, h2, 0f, 0f, 0f, 4, 4, 4, 0, 87, 64, 128);
                Matrix4f h3 = mcPart(h2, 1.75f, -2f, 2f).rotateX(0.20f).rotateZ(-0.10f);
                mcBox(ren, h3, 0f, 0f, 0f, 1, 2, 1, 0, 95, 64, 128);
                mcBox(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 12, 6, 16, 20, 64, 128);
                mcBoxInf(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 20, 6, 0.5f, 0, 38, 64, 128, false);
                emitFoldedArms(ren, mr, 64, 128);
                mcBox(ren, mcPart(mr, 2f, 12f, 0f).rotateX(legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 128);
                mcBoxM(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 128, true);
            }
            case Entities.MOB_PILLAGER, Entities.MOB_VINDICATOR, Entities.MOB_EVOKER -> {
                emitVillagerHead(ren, mr, hYaw, hPitch, false);
                mcBox(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 12, 6, 16, 20, 64, 64);
                mcBoxInf(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -3f, 8, 18, 6, 0.5f, 0, 38, 64, 64, false);
                boolean hostilePose = m.type == Entities.MOB_PILLAGER || m.aggroTimer > 0 || atk > 0.05f;
                if (m.type == Entities.MOB_PILLAGER) {
                    mcBox(ren, mcPart(mr, 5f, 2f, 0f).rotateY(0.32f).rotateX(1.48f + hPitch * 0.35f), -1f, -2f, -2f, 4, 12, 4, 40, 46, 64, 64);
                    mcBoxM(ren, mcPart(mr, -5f, 2f, 0f).rotateY(-0.52f).rotateX(1.45f + hPitch * 0.35f), -3f, -2f, -2f, 4, 12, 4, 40, 46, 64, 64, true);
                } else if (hostilePose) {
                    float rX = m.type == Entities.MOB_EVOKER ? (2.35f + (float) Math.sin(age * 0.6f) * 0.2f)
                            : (1.55f - atk * 1.15f);
                    float lX = m.type == Entities.MOB_EVOKER ? (2.35f - (float) Math.sin(age * 0.6f) * 0.2f)
                            : armSw;
                    mcBox(ren, mcPart(mr, 5f, 2f, 0f).rotateX(rX), -1f, -2f, -2f, 4, 12, 4, 40, 46, 64, 64);
                    mcBoxM(ren, mcPart(mr, -5f, 2f, 0f).rotateX(lX), -3f, -2f, -2f, 4, 12, 4, 40, 46, 64, 64, true);
                } else {
                    emitFoldedArms(ren, mr, 64, 64);
                }
                mcBox(ren, mcPart(mr, 2f, 12f, 0f).rotateX(legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64);
                mcBoxM(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -2f, 0f, -2f, 4, 12, 4, 0, 22, 64, 64, true);
            }
            case Entities.MOB_PIGLIN, Entities.MOB_PIGLIN_BRUTE, Entities.MOB_ZOMBIFIED_PIGLIN -> {
                Matrix4f hd = mcPart(mr, 0f, 0f, 0f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -5f, -8f, -4f, 10, 8, 8, 0, 0, 64, 64);
                mcBox(ren, hd, -2f, -4f, -5f, 4, 4, 1, 31, 1, 64, 64);
                float earWob = (float) Math.sin(age * 0.14f + walkAnim * 0.5f) * 0.14f;
                if (m.type != Entities.MOB_ZOMBIFIED_PIGLIN) {
                    mcBox(ren, mcPart(hd, 5f, -6f, 0f).rotateZ(0.52f + earWob), 0f, 0f, -2f, 1, 5, 4, 39, 6, 64, 64);
                }
                mcBox(ren, mcPart(hd, -5f, -6f, 0f).rotateZ(-0.52f - earWob), -1f, 0f, -2f, 1, 5, 4, 51, 6, 64, 64);
                Matrix4f body = mcPart(mr, 0f, 0f, 0f);
                mcBox(ren, body, -4f, 0f, -2f, 8, 12, 4, 16, 16, 64, 64);
                if (m.type == Entities.MOB_PIGLIN_BRUTE) {
                    mcBoxInf(ren, body, -4f, 0f, -2f, 8, 12, 4, 0.25f, 16, 32, 64, 64, false);
                }
                boolean zom = m.type == Entities.MOB_ZOMBIFIED_PIGLIN;
                float rA = zom ? (PI * 0.45f - atk * 0.55f) : (-armSw + atk * 1.15f);
                float lA = zom ? (PI * 0.45f - atk * 0.4f) : armSw;
                mcBox(ren, mcPart(mr, 5f, 2f, 0f).rotateX(rA), -1f, -2f, -2f, 4, 12, 4, 40, 16, 64, 64);
                mcBox(ren, mcPart(mr, -5f, 2f, 0f).rotateX(lA), -3f, -2f, -2f, 4, 12, 4, 32, 48, 64, 64);
                Matrix4f rLeg = mcPart(mr, 1.9f, 12f, 0f).rotateX(legSw);
                Matrix4f lLeg = mcPart(mr, -1.9f, 12f, 0f).rotateX(-legSw);
                mcBox(ren, rLeg, -2f, 0f, -2f, 4, 12, 4, 0, 16, 64, 64);
                mcBox(ren, lLeg, -2f, 0f, -2f, 4, 12, 4, 16, 48, 64, 64);
                if (m.type == Entities.MOB_PIGLIN_BRUTE || zom) {
                    mcBoxInf(ren, rLeg, -2f, 0f, -2f, 4, 12, 4, 0.25f, 0, 32, 64, 64, false);
                    mcBoxInf(ren, lLeg, -2f, 0f, -2f, 4, 12, 4, 0.25f, 0, 48, 64, 64, false);
                }
            }
            case Entities.MOB_ENDERMAN -> {
                float jitX = m.aggroTimer > 0 ? ((float) Math.sin(age * 45.0) * 0.45f) : 0f;
                Matrix4f er = mcPart(mr, jitX, -14f, 0f);
                Matrix4f hd = mcPart(er, 0f, 0f, 0f).rotateY(-hYaw).rotateX(hPitch);
                float jawOff = m.aggroTimer > 0 ? -4.2f : 0f;
                mcBox(ren, mcPart(hd, 0f, jawOff, 0f), -4f, -8f, -4f, 8, 8, 8, 0, 0, 64, 32);
                mcBoxInf(ren, hd, -4f, -8f, -4f, 8, 8, 8, -0.25f, 0, 16, 64, 32, false);
                mcBox(ren, mcPart(er, 0f, 0f, 0f), -4f, 0f, -2f, 8, 12, 4, 32, 16, 64, 32);
                float carryX = m.carryBlock > 0 ? 0.55f : 0f;
                mcBox(ren, mcPart(er, 5f, 2f, 0f).rotateX(-armSw * 0.5f + carryX), -1f, -2f, -1f, 2, 30, 2, 56, 0, 64, 32);
                mcBoxM(ren, mcPart(er, -5f, 2f, 0f).rotateX(armSw * 0.5f + carryX), -1f, -2f, -1f, 2, 30, 2, 56, 0, 64, 32, true);
                mcBox(ren, mcPart(er, 2f, 12f, 0f).rotateX(legSw * 0.5f), -1f, 0f, -1f, 2, 26, 2, 56, 0, 64, 32);
                mcBoxM(ren, mcPart(er, -2f, 12f, 0f).rotateX(-legSw * 0.5f), -1f, 0f, -1f, 2, 26, 2, 56, 0, 64, 32, true);
            }
            case Entities.MOB_CREEPER -> {
                Matrix4f hd = mcPart(mr, 0f, 6f, 0f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -4f, -8f, -4f, 8, 8, 8, 0, 0, 64, 32);
                mcBox(ren, mcPart(mr, 0f, 6f, 0f), -4f, 0f, -2f, 8, 12, 4, 16, 16, 64, 32);
                MobModelsAnimals.emitQuadLegs(ren, mr, 2f, 18f, -4f, 4f, -2f, 0f, -2f, 4, 6, 4, 0, 16, 64, 32, legSw);
            }
            case Entities.MOB_SPIDER, Entities.MOB_CAVE_SPIDER -> {
                Matrix4f sr = m.type == Entities.MOB_CAVE_SPIDER ? mcRoot(new Matrix4f(root).scale(0.7f)) : mr;
                Matrix4f hd = mcPart(sr, 0f, 17.5f, -3f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -4f, -4f, -8f, 8, 8, 8, 32, 4, 64, 32);
                mcBox(ren, mcPart(sr, 0f, 17.5f, 0f), -3f, -3f, -3f, 6, 6, 6, 0, 0, 64, 32);
                mcBox(ren, mcPart(sr, 0f, 17.5f, 9f), -5f, -4f, -6f, 10, 8, 12, 0, 12, 64, 32);
                float[] yA = {0.7854f, 0.3927f, -0.3927f, -0.7854f};
                float[] zSlope = {0.46f, 0.41f, 0.41f, 0.46f};
                for (int i = 0; i < 4; i++) {
                    float phase = (float) Math.sin(walkAnim * 0.9f + (i & 1) * PI) * walkSpeed;
                    float yS = phase * 0.32f;
                    float liftR = Math.max(0f, phase) * 0.28f;
                    float liftL = Math.max(0f, -phase) * 0.28f;
                    Matrix4f lR = mcPart(sr, 4f, 17.5f, 2f - i * 1.5f).rotateY(-yA[i] + yS).rotateZ(-zSlope[i] + liftR);
                    Matrix4f lL = mcPart(sr, -4f, 17.5f, 2f - i * 1.5f).rotateY(yA[i] + yS).rotateZ(zSlope[i] - liftL);
                    mcBox(ren, lR, -1f, -1f, -1f, 16, 2, 2, 18, 0, 64, 32);
                    mcBoxM(ren, lL, -15f, -1f, -1f, 16, 2, 2, 18, 0, 64, 32, true);
                }
            }
            case Entities.MOB_SLIME -> {
                mcBox(ren, mcPart(mr, 0f, 24f, 0f), -3f, -7f, -3f, 6, 6, 6, 0, 16, 64, 32);
                mcBox(ren, mcPart(mr, 0f, 24f, 0f), 1.25f, -6f, -3.5f, 2, 2, 2, 32, 0, 64, 32);
                mcBox(ren, mcPart(mr, 0f, 24f, 0f), -3.25f, -6f, -3.5f, 2, 2, 2, 32, 4, 64, 32);
                mcBox(ren, mcPart(mr, 0f, 24f, 0f), -0.5f, -3f, -3.5f, 1, 1, 1, 32, 8, 64, 32);
            }
            case Entities.MOB_MAGMA_CUBE -> {
                float gap = Math.max(0f, squish) * 1.6f + (m.onGround ? 0f : 0.45f);
                mcBox(ren, mcPart(mr, 0f, 24f - gap * 3.5f, 0f), -2f, -6f, -2f, 4, 4, 4, 0, 16, 64, 32);
                for (int i = 0; i < 8; i++) {
                    int u = (i == 2 || i == 3) ? 24 : 0;
                    int v = (i == 2) ? 10 : (i == 3) ? 19 : i;
                    float ySlice = 16f + i - gap * (7 - i);
                    mcBox(ren, mcPart(mr, 0f, ySlice, 0f), -4f, 0f, -4f, 8, 1, 8, u, v, 64, 32);
                }
            }
            case Entities.MOB_SILVERFISH -> {
                int[][] dims = {{3,2,2,0,0}, {4,3,2,0,4}, {6,4,3,0,9}, {3,3,3,0,16}, {2,2,3,0,22}, {2,1,2,11,0}, {1,1,2,13,4}};
                float zOff = -8.5f;
                for (int i = 0; i < dims.length; i++) {
                    int[] d = dims[i];
                    float slither = (float) Math.sin(age * 0.45f + i * 0.9f) * (0.4f + walkSpeed * 1.1f);
                    Matrix4f seg = mcPart(mr, slither, 24f, zOff);
                    mcBox(ren, seg, -d[0] * 0.5f, -d[1], 0f, d[0], d[1], d[2], d[3], d[4], 64, 32);
                    if (i == 2) mcBox(ren, seg, -5f, -8f, d[2] * 0.5f - 1f, 10, 8, 2, 20, 0, 64, 32);
                    if (i == 4) mcBox(ren, seg, -3f, -4f, d[2] * 0.5f - 1f, 6, 4, 2, 20, 11, 64, 32);
                    if (i == 1) mcBox(ren, seg, -2.5f, -5f, d[2] * 0.5f - 1f, 5, 5, 2, 20, 18, 64, 32);
                    zOff += d[2];
                }
            }
            case Entities.MOB_ENDERMITE -> {
                int[][] dims = {{4,3,2,0,0}, {6,4,5,0,5}, {3,3,1,0,14}, {2,2,1,0,18}};
                float zOff = -4.5f;
                for (int i = 0; i < dims.length; i++) {
                    int[] d = dims[i];
                    float slither = (float) Math.sin(age * 0.5f + i * 0.9f) * (0.25f + walkSpeed * 0.65f);
                    Matrix4f seg = mcPart(mr, slither, 24f, zOff);
                    mcBox(ren, seg, -d[0] * 0.5f, -d[1], 0f, d[0], d[1], d[2], d[3], d[4], 64, 32);
                    zOff += d[2];
                }
            }
            case Entities.MOB_IRON_GOLEM -> {
                Matrix4f hd = mcPart(mr, 0f, -7f, -2f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -4f, -12f, -5.5f, 8, 10, 8, 0, 0, 128, 128);
                mcBox(ren, hd, -1f, -5f, -7.5f, 2, 4, 2, 24, 0, 128, 128);
                mcBox(ren, mcPart(mr, 0f, -7f, 0f), -9f, -2f, -6f, 18, 12, 11, 0, 40, 128, 128);
                mcBox(ren, mcPart(mr, 0f, -7f, 0f), -4.5f, 10f, -3f, 9, 5, 6, 0, 70, 128, 128);
                float aSwing = atk > 0f ? (1.9f * atk) : -armSw * 0.7f;
                float aOther = atk > 0f ? (1.9f * atk) : armSw * 0.7f;
                mcBox(ren, mcPart(mr, 0f, -7f, 0f).rotateX(aSwing), 9f, -2.5f, -3f, 4, 30, 6, 60, 21, 128, 128);
                mcBox(ren, mcPart(mr, 0f, -7f, 0f).rotateX(aOther), -13f, -2.5f, -3f, 4, 30, 6, 60, 58, 128, 128);
                mcBox(ren, mcPart(mr, 4f, 11f, 0f).rotateX(legSw * 0.75f), -2.5f, -3f, -3f, 6, 16, 5, 37, 0, 128, 128);
                mcBox(ren, mcPart(mr, -5f, 11f, 0f).rotateX(-legSw * 0.75f), -3.5f, -3f, -3f, 6, 16, 5, 60, 0, 128, 128);
            }
            case Entities.MOB_SNOW_GOLEM -> {
                Matrix4f hd = mcPart(mr, 0f, 3f, 0f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -4f, -8f, -4f, 8, 8, 8, 0, 0, 64, 64);
                mcBox(ren, mcPart(mr, 0f, 13f, 0f), -5f, -10f, -5f, 10, 10, 10, 0, 16, 64, 64);
                mcBox(ren, mcPart(mr, 0f, 24f, 0f), -6f, -12f, -6f, 12, 12, 12, 0, 36, 64, 64);
                mcBox(ren, mcPart(mr, 5f, 6f, 0f).rotateZ(-0.55f + armSw * 0.25f), 0f, -1f, -1f, 12, 2, 2, 32, 0, 64, 64);
                mcBox(ren, mcPart(mr, -5f, 6f, 0f).rotateZ(0.55f - armSw * 0.25f), -12f, -1f, -1f, 12, 2, 2, 32, 0, 64, 64);
            }
            case Entities.MOB_HOGLIN, Entities.MOB_ZOGLIN -> {
                Matrix4f body = mcPart(mr, 0f, 6.5f, 2f);
                mcBox(ren, body, -8f, -7f, -13f, 16, 14, 26, 1, 1, 128, 64);
                mcCardX(ren, body, 0f, -15f, -11.5f, 10f, 18f, 100, 52, 118, 62, 128, 64);
                Matrix4f hd = mcPart(mr, 0f, 7.5f, -10.5f).rotateX(-0.87f + atk * 1.1f + hPitch * 0.35f).rotateY(-hYaw * 0.5f);
                mcBox(ren, hd, -7f, -3f, -19f, 14, 6, 19, 61, 1, 128, 64);
                mcBox(ren, hd, 6f, -9f, -15f, 2, 11, 2, 1, 13, 128, 64);
                mcBox(ren, hd, -8f, -9f, -15f, 2, 11, 2, 10, 13, 128, 64);
                mcBox(ren, mcPart(hd, 6f, -2f, -3f).rotateZ(-0.6f), 0f, -1f, -2f, 6, 1, 4, 1, 1, 128, 64);
                mcBox(ren, mcPart(hd, -6f, -2f, -3f).rotateZ(0.6f), -6f, -1f, -2f, 6, 1, 4, 1, 6, 128, 64);
                mcBox(ren, mcPart(mr, 4.5f, 10f, -11f).rotateX(legSw), -3f, 0f, -3f, 6, 14, 6, 66, 42, 128, 64);
                mcBox(ren, mcPart(mr, -4.5f, 10f, -11f).rotateX(-legSw), -3f, 0f, -3f, 6, 14, 6, 41, 42, 128, 64);
                mcBox(ren, mcPart(mr, 4.5f, 13f, 11f).rotateX(-legSw), -2.5f, 0f, -2.5f, 5, 11, 5, 21, 45, 128, 64);
                mcBox(ren, mcPart(mr, -4.5f, 13f, 11f).rotateX(legSw), -2.5f, 0f, -2.5f, 5, 11, 5, 0, 45, 128, 64);
            }
            case Entities.MOB_RAVAGER -> {
                Matrix4f bd = mcPart(mr, 0f, 1f, 3.5f).rotateX(0.04f);
                mcBox(ren, bd, -7f, -7f, -18f, 14, 16, 20, 0, 55, 128, 128);
                mcBox(ren, bd, -6f, -6f, 2f, 12, 13, 18, 0, 91, 128, 128);
                float lunge = -atk * 6f;
                Matrix4f neck = mcPart(mr, 0f, -6f, 8f + lunge);
                mcBox(ren, neck, -5f, -1f, -18f, 10, 10, 18, 68, 73, 128, 128);
                Matrix4f hd = mcPart(neck, 0f, 6f, -22f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -8f, -10f, -14f, 16, 20, 16, 0, 0, 128, 128);
                mcBox(ren, hd, -2f, 2f, -18f, 4, 8, 4, 0, 0, 128, 128);
                mcBox(ren, mcPart(hd, 5f, -10f, -4f).rotateX(-1.05f), 0f, -14f, -2f, 2, 14, 4, 74, 55, 128, 128);
                mcBoxM(ren, mcPart(hd, -5f, -10f, -4f).rotateX(-1.05f), -2f, -14f, -2f, 2, 14, 4, 74, 55, 128, 128, true);
                Matrix4f jaw = mcPart(hd, 0f, 8f, -2f).rotateX(-atk * 0.55f);
                mcBox(ren, jaw, -8f, 0f, -14f, 16, 3, 16, 0, 36, 128, 128);
                mcBox(ren, mcPart(mr, 8f, -13f, -7f).rotateX(legSw * 0.25f), -4f, 0f, -4f, 8, 37, 8, 64, 0, 128, 128);
                mcBoxM(ren, mcPart(mr, -8f, -13f, -7f).rotateX(-legSw * 0.25f), -4f, 0f, -4f, 8, 37, 8, 64, 0, 128, 128, true);
                mcBox(ren, mcPart(mr, 8f, -13f, 16f).rotateX(-legSw * 0.25f), -4f, 0f, -4f, 8, 37, 8, 96, 0, 128, 128);
                mcBoxM(ren, mcPart(mr, -8f, -13f, 16f).rotateX(legSw * 0.25f), -4f, 0f, -4f, 8, 37, 8, 96, 0, 128, 128, true);
            }
            case Entities.MOB_STRIDER -> {
                float wobble = (float) Math.sin(walkAnim * 0.8f) * 0.08f * walkSpeed;
                Matrix4f body = mcPart(mr, 0f, 1f, 0f).rotateZ(wobble);
                mcBox(ren, body, -8f, -6f, -8f, 16, 14, 16, 0, 0, 64, 128);
                float[] by = {-5f, 0f, 5f};
                int[] vRow = {33, 40, 44};
                for (int i = 0; i < 3; i++) {
                    float brFlap = 1.15f + (float) Math.sin(age * 0.25f + i) * 0.18f;
                    Matrix4f bR = mcPart(body, 8f, by[i], -6f).rotateZ(-brFlap);
                    Matrix4f bL = mcPart(body, -8f, by[i], -6f).rotateZ(brFlap);
                    mcCardY(ren, bR, 0f, 0f, 0f, 10f, 12f, 32, vRow[i], 42, vRow[i] + 3, 64, 128);
                    mcCardY(ren, bL, -10f, 0f, 0f, 10f, 12f, 42, vRow[i], 32, vRow[i] + 3, 64, 128);
                }
                mcBox(ren, mcPart(mr, 4f, 7f, 0f).rotateX(legSw), -2f, 0f, -2f, 4, 17, 4, 0, 32, 64, 128);
                mcBox(ren, mcPart(mr, -4f, 7f, 0f).rotateX(-legSw), -2f, 0f, -2f, 4, 17, 4, 0, 55, 64, 128);
            }
            case Entities.MOB_SHULKER -> {
                float open = m.stateFlag ? 1f : 0f;
                mcBox(ren, mcPart(mr, 0f, 24f, 0f), -8f, -8f, -8f, 16, 8, 16, 0, 28, 64, 64);
                Matrix4f lid = mcPart(mr, 0f, 20f - open * 7f, 0f).rotateY(open * 0.55f);
                mcBox(ren, lid, -8f, -12f, -8f, 16, 12, 16, 0, 0, 64, 64);
                mcBox(ren, mcPart(mr, 0f, 13f, 0f).rotateY(-hYaw), -3f, -3f, -3f, 6, 6, 6, 0, 52, 64, 64);
            }
            case Entities.MOB_WARDEN -> {
                Matrix4f bd = mcPart(mr, 0f, 3f, 0f);
                mcBox(ren, bd, -9f, -13f, -4f, 18, 21, 11, 0, 0, 128, 128);
                mcCardZ(ren, bd, -9f, -11f, -4.15f, 9f, 10f, 90, 11, 99, 21, 128, 128);
                mcCardZ(ren, bd, 0f, -11f, -4.15f, 9f, 10f, 99, 11, 90, 21, 128, 128);
                Matrix4f hd = mcPart(bd, 0f, -13f, 0f).rotateY(-hYaw * 0.7f).rotateX(hPitch * 0.6f);
                mcBox(ren, hd, -8f, -16f, -5f, 16, 16, 10, 0, 32, 128, 128);
                float tWag = (float) Math.sin(age * 0.35f) * 0.25f;
                mcCardZ(ren, mcPart(hd, 8f, -12f, 0f).rotateZ(-tWag), 0f, -8f, 0f, 16f, 16f, 58, 0, 74, 16, 128, 128);
                mcCardZ(ren, mcPart(hd, -8f, -12f, 0f).rotateZ(tWag), -16f, -8f, 0f, 16f, 16f, 58, 32, 74, 48, 128, 128);
                float wArm = atk > 0f ? (1.85f * atk) : -armSw * 0.7f;
                float wArmL = atk > 0f ? (1.85f * atk) : armSw * 0.7f;
                mcBox(ren, mcPart(bd, 13f, -11f, 0f).rotateX(wArm), -4f, 0f, -4f, 8, 28, 8, 44, 50, 128, 128);
                mcBox(ren, mcPart(bd, -13f, -11f, 0f).rotateX(wArmL), -4f, 0f, -4f, 8, 28, 8, 0, 58, 128, 128);
                mcBox(ren, mcPart(mr, 6f, 11f, 0f).rotateX(legSw * 0.75f), -3f, 0f, -3f, 6, 13, 6, 76, 48, 128, 128);
                mcBox(ren, mcPart(mr, -6f, 11f, 0f).rotateX(-legSw * 0.75f), -3f, 0f, -3f, 6, 13, 6, 76, 76, 128, 128);
            }
            case Entities.MOB_BREEZE -> {
                Matrix4f hd = mcPart(mr, 0f, 4f, 0f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -4f, -8f, -4f, 8, 8, 8, 0, 0, 32, 32);
                mcCardZ(ren, hd, -4.5f, -4.6f, -4.15f, 4.8f, 2.6f, 4, 28, 12, 31, 32, 32);
                mcCardZ(ren, hd, -0.3f, -4.6f, -4.15f, 4.8f, 2.6f, 14, 28, 22, 31, 32, 32);
                Matrix4f core = mcPart(mr, 0f, 7f, 0f).rotateY(age * 0.14f);
                for (int i = 0; i < 3; i++) {
                    float a = i * (PI * 2f / 3f);
                    Matrix4f rod = mcPart(core, (float) Math.sin(a) * 4.5f, (float) Math.sin(age * 0.2f + i) * 1.2f,
                            (float) Math.cos(a) * 4.5f).rotateX(-0.15f);
                    mcBox(ren, rod, -1f, 0f, -1f, 2, 8, 2, 0, 17, 32, 32);
                }
            }
            case Entities.MOB_BLAZE -> {
                mcBox(ren, mcPart(mr, 0f, 4f, 0f).rotateY(-hYaw).rotateX(hPitch), -4f, -4f, -4f, 8, 8, 8, 0, 0, 64, 32);
                for (int i = 0; i < 12; i++) {
                    int ring = i / 4;
                    float rad = ring == 0 ? 9f : ring == 1 ? 7f : 4.5f;
                    float py = ring == 0 ? 6f : ring == 1 ? 11f : 16f;
                    float spd = (ring == 1 ? -0.14f : 0.12f);
                    float a = age * spd + i * (PI * 0.5f) + ring * 0.4f;
                    float bob = (float) Math.sin(age * 0.18f + i) * (ring == 2 ? 0.8f : 1.3f);
                    mcBox(ren, mcPart(mr, (float) Math.sin(a) * rad, py + bob,
                            (float) Math.cos(a) * rad), -1f, 0f, -1f, 2, 8, 2, 0, 16, 64, 32);
                }
            }
            case Entities.MOB_GHAST -> {
                Matrix4f gr = new Matrix4f(root).scale(4.0f).translate(0f, 24f * PX, 0f);
                mcBox(ren, mcPart(gr, 0f, 16f, 0f), -8f, -8f, -8f, 16, 16, 16, 0, 0, 64, 32);
                for (int i = 0; i < 9; i++) {
                    float tx = ((i % 3) - 1) * 4.5f;
                    float tz = ((i / 3) - 1) * 4.5f;
                    float sway = 0.25f * (float) Math.sin(age * 0.18f + i * 0.7f);
                    mcBox(ren, mcPart(gr, tx, 23f, tz).rotateX(sway), -1f, 0f, -1f, 2, 10, 2, 0, 0, 64, 32);
                }
            }
            case Entities.MOB_PHANTOM -> {
                Matrix4f body = mcPart(mr, 0f, 18f, 0f).rotateY(0.05f * (float) Math.sin(age * 0.1f));
                mcBox(ren, body, -2.5f, -1.5f, -4.5f, 5, 3, 9, 0, 8, 64, 64);
                mcBox(ren, mcPart(body, 0f, 0.5f, -5.5f).rotateY(-hYaw * 0.4f), -3.5f, -1.5f, -3f, 7, 3, 5, 0, 0, 64, 64);
                float flap = (float) Math.sin(wing * 0.85f) * 0.45f;
                Matrix4f wRb = mcPart(body, 2.5f, -1.5f, -3f).rotateZ(flap);
                Matrix4f wRt = mcPart(wRb, 6f, 0f, 0f).rotateZ(flap * 0.8f);
                Matrix4f wLb = mcPart(body, -2.5f, -1.5f, -3f).rotateZ(-flap);
                Matrix4f wLt = mcPart(wLb, -6f, 0f, 0f).rotateZ(-flap * 0.8f);
                mcBox(ren, wRb, 0f, 0f, 0f, 6, 2, 9, 23, 12, 64, 64);
                mcBox(ren, wRt, 0f, 0f, 0f, 13, 1, 9, 16, 24, 64, 64);
                mcBoxM(ren, wLb, -6f, 0f, 0f, 6, 2, 9, 23, 12, 64, 64, true);
                mcBoxM(ren, wLt, -13f, 0f, 0f, 13, 1, 9, 16, 24, 64, 64, true);
                Matrix4f tb = mcPart(body, 0f, -1f, 4.5f).rotateX(flap * 0.35f);
                mcBox(ren, tb, -1.5f, 0f, 0f, 3, 2, 6, 3, 20, 64, 64);
                mcBox(ren, mcPart(tb, 0f, 0.5f, 6f).rotateX(flap * 0.45f), -0.5f, 0f, 0f, 1, 1, 6, 4, 29, 64, 64);
            }
            case Entities.MOB_BEE -> {
                Matrix4f bee = mcPart(mr, 0f, 17f, 0f);
                mcBox(ren, bee, -3.5f, -3.5f, -5f, 7, 7, 10, 0, 0, 64, 64);
                mcCardX(ren, bee, 0f, -0.5f, 5f, 1f, 2f, 26, 7, 28, 8, 64, 64);
                mcCardX(ren, bee, 1.5f, -2f, -8f, 2f, 3f, 2, 0, 5, 2, 64, 64);
                mcCardX(ren, bee, -1.5f, -2f, -8f, 2f, 3f, 2, 3, 5, 5, 64, 64);
                float buzz = 0.25f + (float) Math.sin(age * 2.1f) * 0.48f;
                mcCardY(ren, mcPart(bee, 1.5f, -3.6f, -1f).rotateZ(buzz), 0f, 0f, -3f, 8f, 6f, 9, 18, 16, 24, 64, 64);
                mcCardY(ren, mcPart(bee, -1.5f, -3.6f, -1f).rotateZ(-buzz), -8f, 0f, -3f, 8f, 6f, 16, 18, 9, 24, 64, 64);
                for (int i = -1; i <= 1; i++) {
                    mcCardZ(ren, mcPart(bee, 0f, 3.5f, i * 2f), -2.5f, 0f, 0f, 5f, 2f, 27, 1 + (i + 1) * 2, 32, 3 + (i + 1) * 2, 64, 64);
                }
            }
            case Entities.MOB_BAT -> {
                Matrix4f hd = mcPart(mr, 0f, 14f, 0f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, hd, -2f, -3f, -1f, 4, 3, 2, 0, 7, 32, 32);
                mcCardZ(ren, hd, 1f, -6f, 0f, 3f, 5f, 1, 15, 4, 20, 32, 32);
                mcCardZ(ren, hd, -4f, -6f, 0f, 3f, 5f, 8, 15, 11, 20, 32, 32);
                Matrix4f bd = mcPart(mr, 0f, 17f, 0f);
                mcBox(ren, bd, -1.5f, -3f, -1f, 3, 5, 2, 0, 0, 32, 32);
                mcCardZ(ren, bd, -1.5f, 2f, 0f, 3f, 2f, 16, 16, 19, 18, 32, 32);
                float flap = (float) Math.sin(wing * 1.4f) * 0.7f;
                Matrix4f wRi = mcPart(bd, 1.5f, -2.5f, 0f).rotateY(-flap);
                Matrix4f wLi = mcPart(bd, -1.5f, -2.5f, 0f).rotateY(flap);
                mcCardZ(ren, wRi, 0f, -1.5f, 0f, 2f, 7f, 12, 0, 14, 7, 32, 32);
                mcCardZ(ren, wLi, -2f, -1.5f, 0f, 2f, 7f, 12, 7, 14, 14, 32, 32);
                mcCardZ(ren, mcPart(wRi, 2f, 0f, 0f).rotateY(-flap * 0.7f), 0f, -2f, 0f, 6f, 8f, 16, 0, 22, 8, 32, 32);
                mcCardZ(ren, mcPart(wLi, -2f, 0f, 0f).rotateY(flap * 0.7f), -6f, -2f, 0f, 6f, 8f, 16, 8, 22, 16, 32, 32);
            }
            case Entities.MOB_ALLAY, Entities.MOB_VEX -> {
                boolean vex = m.type == Entities.MOB_VEX;
                float aFwd = vex ? (atk > 0f ? 1.55f : 0.35f) : (m.carryItem > 0 ? 0.75f : 0.25f);
                mcBox(ren, mcPart(mr, 0f, 16f, 0f).rotateY(-hYaw).rotateX(hPitch), -2.5f, -5f, -2.5f, 5, 5, 5, 0, 0, 32, 32);
                Matrix4f bd = mcPart(mr, 0f, 16f, 0f).rotateX(-0.15f);
                mcBox(ren, bd, -1.5f, 0f, -1f, 3, 5, 2, 0, 10, 32, 32);
                mcBox(ren, bd, -1.5f, 4f, -1f, 3, 4, 2, 0, 16, 32, 32);
                int aw = vex ? 2 : 1;
                mcBox(ren, mcPart(bd, 2f, 0.5f, 0f).rotateX(aFwd), -aw * 0.5f, 0f, -1f, aw, 4, 2, 23, 0, 32, 32);
                mcBox(ren, mcPart(bd, -2f, 0.5f, 0f).rotateX(vex ? 0.2f : aFwd), -aw * 0.5f, 0f, -1f, aw, 4, 2, 23, 6, 32, 32);
                float flap = 0.45f + (float) Math.sin(wing * 1.6f) * 0.5f;
                mcCardX(ren, mcPart(bd, 0.5f, 1f, 1f).rotateY(-flap), 0f, 0f, 0f, 5f, 8f, 16, 22, 24, 27, 32, 32);
                mcCardX(ren, mcPart(bd, -0.5f, 1f, 1f).rotateY(flap), 0f, 0f, 0f, 5f, 8f, 24, 22, 16, 27, 32, 32);
            }
            case Entities.MOB_WITHER -> {
                Matrix4f wr = mcRoot(new Matrix4f(root).scale(3.0f));
                Matrix4f cH = mcPart(wr, 0f, 0f, 0f).rotateY(-hYaw).rotateX(hPitch);
                mcBox(ren, cH, -4f, -4f, -4f, 8, 8, 8, 0, 0, 64, 64);
                mcBox(ren, mcPart(wr, 9f, 4f, -1f).rotateY(-hYaw * 0.6f), -3f, -4f, -4f, 6, 6, 6, 32, 0, 64, 64);
                mcBox(ren, mcPart(wr, -9f, 4f, -1f).rotateY(-hYaw * 0.6f), -3f, -4f, -4f, 6, 6, 6, 32, 0, 64, 64);
                mcBox(ren, mcPart(wr, 0f, 2f, 0f), -10f, 1.9f, -0.5f, 20, 3, 3, 0, 16, 64, 64);
                Matrix4f sp = mcPart(wr, -2f, 6.9f, -0.5f).rotateX(-0.22f);
                mcBox(ren, sp, 0f, 0f, 0f, 3, 10, 3, 0, 22, 64, 64);
                for (int r = 0; r < 3; r++) {
                    mcBox(ren, sp, -4f, 1.5f + r * 2.5f, 0.5f, 11, 2, 2, 24, 22, 64, 64);
                }
                mcBox(ren, mcPart(sp, 0f, 10f, 0f).rotateX(-0.45f), 0f, 0f, 0f, 3, 6, 3, 12, 22, 64, 64);
            }
            case Entities.MOB_ENDER_DRAGON -> {
                float roll = Renderer.lerp(m.prevDragonRoll, m.dragonRoll, partial);
                float dPitch = Renderer.lerp(m.prevDragonPitch, m.dragonPitch, partial);
                float perch = Renderer.lerp(m.prevDragonPerch, m.dragonPerch, partial);
                float beat = wing * .7f;
                float air = 1 - perch;
                float lift = .15f * air * (float)Math.cos(beat - .45f);
                Matrix4f dr = new Matrix4f(root).translate(0, 2.55f + lift + perch * .54f, 0)
                        .rotateX(dPitch + .026f * air * (float)Math.sin(beat)).rotateZ(-roll).scale(1.65f);
                Matrix4f body = mcPart(dr, 0f, 4f, 8f);
                mcBox(ren, body, -12f, 0f, -16f, 24, 24, 64, 0, 0, 256, 256);
                mcBox(ren, body, -1f, -6f, -10f, 2, 6, 12, 0, 0, 256, 256);
                mcBox(ren, body, -1f, -6f, 10f, 2, 6, 12, 0, 0, 256, 256);
                mcBox(ren, body, -1f, -6f, 30f, 2, 6, 12, 0, 0, 256, 256);
                Matrix4f cur = mcPart(body, 0f, 8f, -16f);
                for (int i = 0; i < 5; i++) {
                    float turn = m.dragonRingInit ? wrapAngle(sampleDragonRingYaw(m, 5, partial) - yaw) : 0;
                    float bend = .024f * (float)Math.sin(beat - i * .53f) + (.038f - i * .019f) * (1 + perch);
                    cur.rotateY(turn * .17f + .012f * (float)Math.sin(age * .06f + i * .45f)).rotateX(bend);
                    cur = mcPart(cur, 0f, 0f, -9.35f);
                    mcBox(ren, cur, -5f, -5f, 0f, 10, 10, 10, 192, 104, 256, 256);
                    mcBox(ren, cur, -1f, -9f, 2f, 2, 4, 6, 48, 0, 256, 256);
                }
                Matrix4f hd = mcPart(cur, 0f, 0f, -8f).rotateY(-hYaw * .25f).rotateX(-dPitch * .45f - .15f * perch).rotateZ(roll * .65f);
                mcBox(ren, hd, -8f, -8f, -8f, 16, 16, 16, 112, 30, 256, 256);
                mcBox(ren, hd, -6f, -1f, -24f, 12, 5, 16, 176, 44, 256, 256);
                float jawOpen = .055f + (.055f + .21f * perch) * (1 + (float)Math.sin(age * .15f))
                        + .26f * Math.min(1f, m.attackCooldown / 38f);
                mcBox(ren, mcPart(hd, 0f, 4f, -8f).rotateX(-jawOpen),
                        -6f, 0f, -16f, 12, 4, 16, 176, 65, 256, 256);
                mcBox(ren, hd, 3f, -12f, -4f, 2, 4, 6, 0, 0, 256, 256);
                mcBox(ren, hd, -5f, -12f, -4f, 2, 4, 6, 0, 0, 256, 256);
                for (int side : new int[]{-1,1}) {
                    Matrix4f horn = mcPart(hd, side * 5, -6, 3).rotateX(.74f).rotateZ(-side * .23f);
                    mcBox(ren,horn,-1.5f,-8,-2,3,9,4,48,0,256,256);
                    mcBox(ren,horn,-1,-12,-1,2,5,3,48,0,256,256);
                }
                // Attached tapered tail following ring-buffer trail with smooth segment overlap
                Matrix4f tCur = mcPart(body, 0f, 9f, 44f);
                float prevTailYaw = yaw, prevTailY = sampleDragonRingY(m, 0, partial);
                for (int i = 0; i < 12; i++) {
                    float sc = 1.07f - i * .064f;
                    float segYaw = m.dragonRingInit ? sampleDragonRingYaw(m, (i + 1) * 3, partial) : yaw;
                    float segY = m.dragonRingInit ? sampleDragonRingY(m, (i + 1) * 3, partial) : prevTailY;
                    float dYawSeg = wrapAngle(prevTailYaw - segYaw);
                    float dPitchSeg = Math.max(-0.08f, Math.min(0.08f, (prevTailY - segY) * .028f));
                    prevTailYaw = segYaw;
                    prevTailY = segY;
                    tCur = new Matrix4f(tCur).rotateY(dYawSeg * .62f + (float) Math.sin(age * 0.10f - i * 0.35f) * 0.045f)
                            .rotateX(dPitchSeg + .026f - .006f * i + .018f * (float)Math.sin(beat - i * .44f));
                    Matrix4f tDraw = new Matrix4f(tCur).scale(sc, sc, sc);
                    mcBox(ren, tDraw, -5f, -5f, 0f, 10, 10, 10, 192, 104, 256, 256);
                    mcBox(ren, tDraw, -1f, -9f, 2f, 2, 4, 6, 48, 0, 256, 256);
                    tCur = mcPart(tCur, 0f, 0f, 9.2f * sc);
                }
                float stroke = (float)Math.sin(beat);
                float wFlap = .14f + .62f * perch + stroke * (.065f + air * .53f);
                float elbow = -.28f - perch * 1.50f + air * .46f * (float)Math.sin(beat - 1.18f);
                for (int side = -1; side <= 1; side += 2) {
                    Matrix4f wIn = mcPart(body, side * 11f, 1f, -8f).rotateZ(side * (wFlap + side * roll * .28f));
                    if (side > 0) {
                        mcBox(ren, wIn, 0f, -4f, -4f, 56, 4, 4, 112, 88, 256, 256);
                        mcCardY(ren, wIn, 0f, -1f, 0f, 56f, 56f, 0, 89, 56, 145, 256, 256);
                    } else {
                        mcBoxM(ren, wIn, -56f, -4f, -4f, 56, 4, 4, 112, 88, 256, 256, true);
                        mcCardY(ren, wIn, -56f, -1f, 0f, 56f, 56f, 56, 89, 0, 145, 256, 256);
                    }
                    Matrix4f wOut = mcPart(wIn, side * 56f, 0f, 0f).rotateZ(side * elbow);
                    if (side > 0) {
                        mcBox(ren, wOut, 0f, -2f, -2f, 56, 2, 2, 112, 136, 256, 256);
                        mcCardY(ren, wOut, 0f, -1f, 0f, 56f, 55f, 0, 145, 56, 200, 256, 256);
                    } else {
                        mcBoxM(ren, wOut, -56f, -2f, -2f, 56, 2, 2, 112, 136, 256, 256, true);
                        mcCardY(ren, wOut, -56f, -1f, 0f, 56f, 55f, 56, 145, 0, 200, 256, 256);
                    }
                }
                float legFlap = (float) Math.sin(wing * 0.7f) * 0.08f * (1f - perch * 0.6f);
                float fThAng = Renderer.lerp(-1.38f, .52f, perch) + legFlap;
                float fShAng = Renderer.lerp(.22f, -.86f, perch);
                float fFtAng = Renderer.lerp(-0.42f, 0.15f, perch);
                float rThAng = Renderer.lerp(-1.26f, -.91f, perch) - legFlap;
                float rShAng = Renderer.lerp(-.28f, 1.51f, perch);
                float rFtAng = Renderer.lerp(-.14f, -.60f, perch);
                for (int side = -1; side <= 1; side += 2) {
                    boolean mir = side < 0;
                    Matrix4f fThigh = mcPart(body, side * 12f, 20f, -6f).rotateX(fThAng);
                    mcBoxM(ren, fThigh, -4f, -4f, -4f, 8, 24, 8, 112, 104, 256, 256, mir);
                    Matrix4f fShin = mcPart(fThigh, 0f, 20f, 0f).rotateX(fShAng);
                    mcBoxM(ren, fShin, -3f, -1f, -3f, 6, 24, 6, 226, 138, 256, 256, mir);
                    Matrix4f fFoot = mcPart(fShin, 0f, 23f, 0f).rotateX(fFtAng);
                    mcBoxM(ren, fFoot, -4f, 0f, -12f, 8, 4, 16, 144, 104, 256, 256, mir);

                    Matrix4f rThigh = mcPart(body, side * 16f, 18f, 34f).rotateX(rThAng);
                    mcBoxM(ren, rThigh, -8f, -4f, -8f, 16, 32, 16, 0, 0, 256, 256, mir);
                    Matrix4f rShin = mcPart(rThigh, 0f, 28f, 0f).rotateX(rShAng);
                    mcBoxM(ren, rShin, -6f, -2f, -6f, 12, 32, 12, 196, 0, 256, 256, mir);
                    Matrix4f rFoot = mcPart(rShin, 0f, 30f, 0f).rotateX(rFtAng);
                    mcBoxM(ren, rFoot, -8f, 0f, -18f, 16, 6, 24, 112, 0, 256, 256, mir);
                }
            }
            default -> emitHumanoid(ren, mr, hYaw, hPitch, legSw, -armSw, armSw, false, false, false, 64, 64);
        }
    }

    private static void emitHumanoid(Renderer ren, Matrix4f mr, float hYaw, float hPitch,
                                     float legSw, float rArmX, float lArmX,
                                     boolean hatLayer, boolean tex64x64, boolean slimSkeleton, int tw, int th) {
        Matrix4f hd = mcPart(mr, 0f, 0f, 0f).rotateY(-hYaw).rotateX(hPitch);
        mcBox(ren, hd, -4f, -8f, -4f, 8, 8, 8, 0, 0, tw, th);
        if (hatLayer) mcBoxInf(ren, hd, -4f, -8f, -4f, 8, 8, 8, 0.5f, 32, 0, tw, th, false);
        mcBox(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -2f, 8, 12, 4, 16, 16, tw, th);
        int aw = slimSkeleton ? 2 : 4;
        mcBox(ren, mcPart(mr, 5f, 2f, 0f).rotateX(rArmX), -1f, -2f, slimSkeleton ? -1f : -2f, aw, 12, aw, 40, 16, tw, th);
        if (tex64x64) {
            mcBox(ren, mcPart(mr, -5f, 2f, 0f).rotateX(lArmX), -3f, -2f, -2f, 4, 12, 4, 32, 48, tw, th);
        } else {
            mcBoxM(ren, mcPart(mr, -5f, 2f, 0f).rotateX(lArmX), slimSkeleton ? -1f : -3f, -2f, slimSkeleton ? -1f : -2f,
                    aw, 12, aw, 40, 16, tw, th, true);
        }
        float lOff = slimSkeleton ? 1f : 2f;
        mcBox(ren, mcPart(mr, 2f, 12f, 0f).rotateX(legSw), -lOff, 0f, -lOff, aw, 12, aw, 0, 16, tw, th);
        if (tex64x64) {
            mcBox(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -2f, 0f, -2f, 4, 12, 4, 16, 48, tw, th);
        } else {
            mcBoxM(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -lOff, 0f, -lOff, aw, 12, aw, 0, 16, tw, th, true);
        }
    }

    private static Matrix4f emitVillagerHead(Renderer ren, Matrix4f mr, float hYaw, float hPitch, boolean mole) {
        Matrix4f hd = mcPart(mr, 0f, 0f, 0f).rotateY(-hYaw).rotateX(hPitch);
        mcBox(ren, hd, -4f, -10f, -4f, 8, 10, 8, 0, 0, 64, mole ? 128 : 64);
        mcBox(ren, hd, -1f, -3f, -6f, 2, 4, 2, 24, 0, 64, mole ? 128 : 64);
        if (mole) mcBox(ren, hd, 0f, -1f, -6.75f, 1, 1, 1, 0, 0, 64, 128);
        return hd;
    }

    private static void emitFoldedArms(Renderer ren, Matrix4f mr, int tw, int th) {
        Matrix4f arms = mcPart(mr, 0f, 3f, -1f).rotateX(0.75f);
        mcBox(ren, arms, -4f, 2f, -2f, 8, 4, 4, 40, 38, tw, th);
        mcBox(ren, arms, 4f, -2f, -2f, 4, 8, 4, 44, 22, tw, th);
        mcBoxM(ren, arms, -8f, -2f, -2f, 4, 8, 4, 44, 22, tw, th, true);
    }

    private static void renderMobExtrasAndOverlays(Renderer ren, Matrix4f root, Entities.Mob m,
                                                   float walkAnim, float walkSpeed, float wing,
                                                   float hYaw, float hPitch, float atk, float sit, float squish, float age,
                                                   float lit) {
        float legSw = (float) Math.sin(walkAnim * 0.6662f) * 1.1f * walkSpeed;
        float armSw = legSw * 0.85f;
        Matrix4f mr = mcRoot(root);

        if (m.type == Entities.MOB_SHEEP && !m.sheared && ren.sheepFurTex != null) {
            int col = MobRegistry.DYE_COLORS[m.woolColor & 15];
            float wr = ((col >>> 16) & 255) / 255f * lit;
            float wg = ((col >>> 8) & 255) / 255f * lit;
            float wb = (col & 255) / 255f * lit;
            ren.dynVB.reset();
            Matrix4f bd = mcPart(mr, 0f, 5f, 2f).rotateX(-PI * 0.5f);
            mcBoxInf(ren, bd, -4f, -10f, -7f, 8, 16, 6, 1.75f, 28, 8, 64, 32, false);
            float graze = m.moving ? 0f : Math.max(0f, (float) Math.sin(age * 0.08f)) * 0.25f;
            Matrix4f hd = MobModelsAnimals.headMat(mr, 0f, 6f, -8f, hYaw, hPitch - graze);
            mcBoxInf(ren, hd, -3f, -4f, -4f, 6, 6, 6, 0.6f, 0, 0, 64, 32, false);
            for (int i = 0; i < 4; i++) {
                float lx = (i % 2 == 0) ? 3f : -3f;
                float lz = (i < 2) ? -5f : 7f;
                float sw = ((i == 0 || i == 3) ? legSw * 0.85f : -legSw * 0.85f);
                mcBoxInf(ren, mcPart(mr, lx, 12f, lz).rotateX(sw), -2f, 0f, -2f, 4, 6, 4, 0.5f, 0, 16, 64, 32, i % 2 != 0);
            }
            drawOverlayMesh(ren, ren.sheepFurTex, wr, wg, wb, 1f, false, false);
        } else if (m.type == Entities.MOB_MOOSHROOM) {
            int iid = m.variant == 1 ? Item.BROWN_MUSHROOM : Item.RED_MUSHROOM;
            GL.Mesh mushMesh = ren.itemMesh3D(iid);
            float[][] off = {{-0.15f, 1.38f, 0.25f}, {0.14f, 1.38f, -0.15f}, {0.0f, 1.56f, -0.58f}};
            ren.entityShader.use();
            ren.entityShader.set("uTint", lit, lit, lit, 1f);
            glBindTexture(GL_TEXTURE_2D, Textures.glId);
            for (float[] o : off) {
                Matrix4f mm = new Matrix4f(root).translate(o[0], o[1], o[2]).scale(0.38f);
                ren.entityShader.set("uMVP", new Matrix4f(ren.vp).mul(mm));
                mushMesh.drawQuads();
            }
        } else if (m.type == Entities.MOB_SNOW_GOLEM && !m.sheared) {
            Matrix4f hd = mcPart(mr, 0f, 3f, 0f).rotateY(-hYaw).rotateX(hPitch);
            Matrix4f pMat = new Matrix4f(hd).translate(0f, 5f * PX, 0f);
            ren.renderCarvedPumpkin(0.625f, lit, new Matrix4f(ren.vp).mul(pMat));
        } else if (m.type == Entities.MOB_DROWNED || m.type == Entities.MOB_STRAY || m.type == Entities.MOB_BOGGED) {
            String path = m.type == Entities.MOB_DROWNED ? "entity/zombie/drowned_outer_layer"
                    : m.type == Entities.MOB_STRAY ? "entity/skeleton/stray_overlay"
                    : "entity/skeleton/bogged_overlay";
            ren.dynVB.reset();
            boolean is64 = (m.type == Entities.MOB_DROWNED);
            int th = is64 ? 64 : 32;
            Matrix4f hd = mcPart(mr, 0f, 0f, 0f).rotateY(-hYaw).rotateX(hPitch);
            mcBoxInf(ren, hd, -4f, -8f, -4f, 8, 8, 8, 0.28f, 0, 0, 64, th, false);
            mcBoxInf(ren, mcPart(mr, 0f, 0f, 0f), -4f, 0f, -2f, 8, 12, 4, 0.28f, 16, 16, 64, th, false);
            float rA = is64 ? (PI * 0.45f - atk * 0.55f) : (PI * 0.48f + hPitch * 0.5f - atk * 0.2f);
            float lA = is64 ? (PI * 0.45f - atk * 0.35f) : (PI * 0.46f + hPitch * 0.45f);
            int aw = is64 ? 4 : 2;
            float aOx = is64 ? -1f : -1f;
            float aOz = is64 ? -2f : -1f;
            mcBoxInf(ren, mcPart(mr, 5f, 2f, 0f).rotateY(is64 ? 0f : 0.08f).rotateX(rA), aOx, -2f, aOz, aw, 12, aw, 0.28f, 40, 16, 64, th, false);
            mcBoxInf(ren, mcPart(mr, -5f, 2f, 0f).rotateY(is64 ? 0f : -0.38f).rotateX(lA), is64 ? -3f : -1f, -2f, aOz, aw, 12, aw, 0.28f,
                    is64 ? 32 : 40, is64 ? 48 : 16, 64, th, !is64);
            mcBoxInf(ren, mcPart(mr, 2f, 12f, 0f).rotateX(legSw), -aw * 0.5f, 0f, -aw * 0.5f, aw, 12, aw, 0.28f, 0, 16, 64, th, false);
            mcBoxInf(ren, mcPart(mr, -2f, 12f, 0f).rotateX(-legSw), -aw * 0.5f, 0f, -aw * 0.5f, aw, 12, aw, 0.28f,
                    is64 ? 16 : 0, is64 ? 48 : 16, 64, th, !is64);
            drawOverlayMesh(ren, ren.getEntityTex(path), lit, lit, lit, 1f, false, false);
            if (m.type == Entities.MOB_BOGGED) {
                ren.dynVB.reset();
                mcCardZ(ren, new Matrix4f(hd).translate(2f * PX, 8f * PX, -1f * PX).rotateY(0.7f), -3f, -4f, 0f, 6f, 4f, 50, 16, 56, 20, 64, 32);
                mcCardZ(ren, new Matrix4f(hd).translate(2f * PX, 8f * PX, -1f * PX).rotateY(2.27f), -3f, -4f, 0f, 6f, 4f, 50, 16, 56, 20, 64, 32);
                mcCardZ(ren, new Matrix4f(hd).translate(-2.5f * PX, 8f * PX, 2f * PX).rotateY(0.4f), -2f, -3f, 0f, 4f, 3f, 51, 23, 55, 26, 64, 32);
                drawOverlayMesh(ren, ren.getEntityTex("entity/skeleton/bogged"), lit, lit, lit, 1f, false, false);
            }
        } else if (m.type == Entities.MOB_SLIME) {
            ren.dynVB.reset();
            mcBox(ren, mcPart(mr, 0f, 24f, 0f), -4f, -8f, -4f, 8, 8, 8, 0, 0, 64, 32);
            drawOverlayMesh(ren, ren.getEntityTex("entity/slime/slime"), lit, lit, lit, 0.78f, true, true);
        } else if (m.type == Entities.MOB_SPIDER || m.type == Entities.MOB_CAVE_SPIDER) {
            ren.dynVB.reset();
            Matrix4f sr = m.type == Entities.MOB_CAVE_SPIDER ? mcRoot(new Matrix4f(root).scale(0.7f)) : mr;
            Matrix4f hd = mcPart(sr, 0f, 17.5f, -3f).rotateY(-hYaw).rotateX(hPitch);
            mcBoxInf(ren, hd, -4f, -4f, -8f, 8, 8, 8, 0.06f, 32, 4, 64, 32, false);
            drawOverlayMesh(ren, ren.getEntityTex("entity/spider_eyes"), 1f, 1f, 1f, 1f, true, true);
        } else if (m.type == Entities.MOB_ENDERMAN) {
            ren.dynVB.reset();
            Matrix4f hd = mcPart(mr, 0f, -14f, 0f).rotateY(-hYaw).rotateX(hPitch);
            float jawOff = m.aggroTimer > 0 ? -4.2f : 0f;
            mcBoxInf(ren, mcPart(hd, 0f, jawOff, 0f), -4f, -8f, -4f, 8, 8, 8, 0.06f, 0, 0, 64, 32, false);
            drawOverlayMesh(ren, ren.getEntityTex("entity/enderman/enderman_eyes"), 1f, 1f, 1f, 1f, true, true);
        } else if (m.type == Entities.MOB_PHANTOM) {
            ren.dynVB.reset();
            Matrix4f hd = mcPart(mr, 0f, 18.5f, -5.5f).rotateY(-hYaw * 0.4f);
            mcBoxInf(ren, hd, -3.5f, -1.5f, -3f, 7, 3, 5, 0.06f, 0, 0, 64, 64, false);
            drawOverlayMesh(ren, ren.getEntityTex("entity/phantom_eyes"), 1f, 1f, 1f, 1f, true, true);
        } else if (m.type == Entities.MOB_WARDEN) {
            float glow = 0.55f + 0.45f * (float) Math.sin(age * 0.12f);
            float heartPulse = 0.5f + 0.5f * (float) Math.sin(age * (m.aggroTimer > 0 ? 0.55f : 0.2f));
            ren.dynVB.reset();
            emitMobGeometry(ren, m, new Matrix4f(root).scale(1.004f), walkAnim, walkSpeed, wing, hYaw, hPitch, atk, sit, squish, age);
            drawOverlayMesh(ren, ren.getEntityTex("entity/warden/warden_bioluminescent_layer"), glow, glow, glow, glow, true, true);
            ren.dynVB.reset();
            mcBoxInf(ren, mcPart(mr, 0f, 3f, 0f), -9f, -13f, -4f, 18, 21, 11, 0.14f, 0, 0, 128, 128, false);
            drawOverlayMesh(ren, ren.getEntityTex("entity/warden/warden_heart"), heartPulse, heartPulse, heartPulse, heartPulse, true, true);
        } else if (m.type == Entities.MOB_BREEZE) {
            ren.dynVB.reset();
            mcBox(ren, mcPart(mr, 0f, 11f, 0f).rotateY(age * 0.25f), -9f, -4f, -9f, 18, 8, 18, 0, 0, 128, 128);
            mcBox(ren, mcPart(mr, 0f, 17f, 0f).rotateY(-age * 0.38f), -6f, -4f, -6f, 12, 8, 12, 0, 28, 128, 128);
            mcBox(ren, mcPart(mr, 0f, 22f, 0f).rotateY(age * 0.55f), -3f, -4f, -3f, 6, 8, 6, 0, 56, 128, 128);
            drawOverlayMesh(ren, ren.getEntityTex("entity/breeze/breeze_wind"), 1f, 1f, 1f, 0.72f, true, true);
        } else if (m.type == Entities.MOB_CREEPER && m.charged) {
            float ch = 0.7f + 0.3f * (float) Math.sin(age * 0.4f);
            ren.dynVB.reset();
            mcBoxInf(ren, mcPart(mr, 0f, 6f, 0f).rotateY(-hYaw).rotateX(hPitch), -4f, -8f, -4f, 8, 8, 8, 1.5f, 0, 0, 64, 32, false);
            mcBoxInf(ren, mcPart(mr, 0f, 6f, 0f), -4f, 0f, -2f, 8, 12, 4, 1.5f, 16, 16, 64, 32, false);
            drawOverlayMesh(ren, ren.getEntityTex("entity/creeper/creeper_armor"), ch, ch, 1f, 0.55f, true, true);
        } else if (m.type == Entities.MOB_IRON_GOLEM && m.health < m.maxHealth * 0.75f) {
            String cr = m.health < m.maxHealth * 0.25f ? "high" : m.health < m.maxHealth * 0.5f ? "medium" : "low";
            ren.dynVB.reset();
            emitMobGeometry(ren, m, new Matrix4f(root).scale(1.004f), walkAnim, walkSpeed, wing, hYaw, hPitch, atk, sit, squish, age);
            drawOverlayMesh(ren, ren.getEntityTex("entity/iron_golem/iron_golem_crackiness_" + cr), lit, lit, lit, 1f, true, true);
        } else if (m.type == Entities.MOB_WOLF && m.tamed) {
            int col = MobRegistry.DYE_COLORS[m.collarColor & 15];
            float cr = ((col >>> 16) & 255) / 255f * lit;
            float cg = ((col >>> 8) & 255) / 255f * lit;
            float cb = (col & 255) / 255f * lit;
            ren.dynVB.reset();
            Matrix4f mane = mcPart(mr, 0f, 14f + sit * 2.8f, -3f).rotateX(-PI * 0.5f + sit * 0.45f);
            mcBoxInf(ren, mane, -4f, -3f, -3f, 8, 6, 7, 0.14f, 21, 0, 64, 32, false);
            drawOverlayMesh(ren, ren.getEntityTex("entity/wolf/wolf_collar"), cr, cg, cb, 1f, true, false);
            if (m.armorItem > 0) {
                ren.dynVB.reset();
                MobModelsAnimals.emitAnimalOrAquatic(ren, m, new Matrix4f(root).scale(1.06f), walkAnim, walkSpeed, wing, hYaw, hPitch, atk, sit, age);
                drawOverlayMesh(ren, ren.getEntityTex("entity/wolf/wolf_armor"), lit, lit, lit, 1f, true, false);
            }
        } else if (m.type == Entities.MOB_CAT && m.tamed) {
            int col = MobRegistry.DYE_COLORS[m.collarColor & 15];
            float cr = ((col >>> 16) & 255) / 255f * lit;
            float cg = ((col >>> 8) & 255) / 255f * lit;
            float cb = (col & 255) / 255f * lit;
            ren.dynVB.reset();
            mcBoxInf(ren, mcPart(mr, 0f, 15f + sit * 2.5f, 0f).rotateX(-PI * 0.5f + sit * 0.58f),
                    -2f, -8f, -3f, 4, 16, 6, 0.14f, 20, 0, 64, 32, false);
            drawOverlayMesh(ren, ren.getEntityTex("entity/cat/cat_collar"), cr, cg, cb, 1f, true, false);
        } else if (m.type == Entities.MOB_TRADER_LLAMA || (m.type == Entities.MOB_LLAMA && m.tamed)) {
            String path = m.type == Entities.MOB_TRADER_LLAMA ? "entity/llama/decor/trader_llama"
                    : "entity/llama/decor/" + DYE_KEYS[m.woolColor & 15];
            ren.dynVB.reset();
            mcBoxInf(ren, mcPart(mr, 0f, 5f, 2f).rotateX(-PI * 0.5f), -6f, -10f, -7f, 12, 18, 10, 0.15f, 29, 0, 128, 64, false);
            drawOverlayMesh(ren, ren.getEntityTex(path), lit, lit, lit, 1f, true, false);
        }

        // Held items / carried blocks
        int heldItem = 0;
        if (m.type == Entities.MOB_SKELETON || m.type == Entities.MOB_STRAY || m.type == Entities.MOB_BOGGED) heldItem = Item.BOW;
        else if (m.type == Entities.MOB_PILLAGER) heldItem = Item.CROSSBOW;
        else if (m.type == Entities.MOB_VINDICATOR) heldItem = Item.tool(2, Item.TT_AXE);
        else if (m.type == Entities.MOB_DROWNED && m.variant == 1) heldItem = Item.TRIDENT;
        else if (m.type == Entities.MOB_WITHER_SKELETON) heldItem = Item.tool(1, Item.TT_SWORD);
        else if (m.type == Entities.MOB_ZOMBIFIED_PIGLIN || m.type == Entities.MOB_PIGLIN) heldItem = Item.tool(3, Item.TT_SWORD);
        else if (m.type == Entities.MOB_PIGLIN_BRUTE) heldItem = Item.tool(3, Item.TT_AXE);
        else if (m.type == Entities.MOB_VEX) heldItem = Item.tool(2, Item.TT_SWORD);
        else if (m.type == Entities.MOB_ENDERMAN && m.carryBlock > 0) heldItem = m.carryBlock;
        else if ((m.type == Entities.MOB_ALLAY || m.type == Entities.MOB_FOX) && m.carryItem > 0) heldItem = m.carryItem;

        if (heldItem > 0) {
            if (heldItem < Block.COUNT && Block.exists[heldItem]) {
                Matrix4f itemMat = new Matrix4f(root).translate(
                        m.type == Entities.MOB_ENDERMAN ? 0f : 5f * PX,
                        m.type == Entities.MOB_ENDERMAN ? 0.95f : m.height * 0.65f, -10f * PX);
                ren.renderMiniBlock(heldItem, 0.45f, lit, new Matrix4f(ren.vp).mul(itemMat));
            } else {
                GL.Mesh mesh = ren.itemMesh3D(heldItem);
                if (mesh != null) {
                    Matrix4f itemMat;
                    if (heldItem == Item.CROSSBOW) {
                        itemMat = mcPart(mr, 0.0f, 3.2f, -9.8f)
                                .rotateX(hPitch * 0.35f)
                                .rotateX(-PI * 0.5f)
                                .rotateZ(-PI * 0.25f)
                                .scale(0.62f);
                    } else if (heldItem == Item.BOW) {
                        Matrix4f handAnchor = mcPart(mr, 5f, 2f, 0f)
                                .rotateY(0.08f)
                                .rotateX(PI * 0.48f + hPitch * 0.5f - atk * 0.2f);
                        itemMat = new Matrix4f(handAnchor)
                                .translate(0f, -10.0f * PX, -1.5f * PX)
                                .rotateX(-PI * 0.48f)
                                .rotateY(-PI * 0.5f)
                                .rotateZ(PI * 0.25f)
                                .scale(0.62f);
                    } else {
                        float armAng = (m.type == Entities.MOB_VEX ? 0.4f : -armSw * 0.7f + atk * 1.15f);
                        Matrix4f handAnchor = mcPart(mr, m.type == Entities.MOB_VEX ? 2f : 5f,
                                m.type == Entities.MOB_VEX ? 16.5f : 2f, 0f).rotateX(armAng);
                        itemMat = new Matrix4f(handAnchor)
                                .translate(0.5f * PX, m.type == Entities.MOB_VEX ? -4f * PX : -10.5f * PX, -3.5f * PX)
                                .rotateY(PI * 0.5f)
                                .rotateZ(-0.25f)
                                .scale(m.type == Entities.MOB_VEX ? 0.35f : 0.55f);
                    }
                    ren.entityShader.use();
                    ren.entityShader.set("uMVP", new Matrix4f(ren.vp).mul(itemMat));
                    ren.entityShader.set("uTint", lit, lit, lit, 1f);
                    ren.entityShader.set("uOffset", 0, 0, 0);
                    ren.entityShader.seti("uUseFog", ren.curEntityUseFog);
                    ren.entityShader.seti("uTex", 0);
                    glBindTexture(GL_TEXTURE_2D, Textures.glId);
                    mesh.drawQuads();
                }
            }
        }
    }

    private static void drawOverlayMesh(Renderer ren, Textures.Tex tex, float r, float g, float b, float a,
                                        boolean blend, boolean depthNoWrite) {
        if (ren.dynVB.verts <= 0 || tex == null) return;
        ren.dynMesh.upload(ren.dynVB, true);
        ren.entityShader.use();
        ren.entityShader.set("uMVP", ren.vp);
        ren.entityShader.set("uTint", r, g, b, a);
        if (blend) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        }
        if (depthNoWrite) glDepthMask(false);
        glDepthFunc(GL_LEQUAL);
        glBindTexture(GL_TEXTURE_2D, tex.id);
        ren.dynMesh.drawQuads();
        glDepthFunc(GL_LEQUAL);
        if (depthNoWrite) glDepthMask(true);
        if (blend) glDisable(GL_BLEND);
    }

    /** Verify every one of the 78 mob models & key state overlays has opaque textures, grounded feet, finite vertices, and zero GL errors. */
    public static void verifyAll78Models(Renderer ren, Entities entities) {
        Matrix4f id = new Matrix4f();
        for (int t = 0; t < Entities.MOB_COUNT; t++) {
            Entities.Mob m = new Entities.Mob(t, 0, 64, 0);
            MobRegistry.Spec sp = MobRegistry.get(t);
            boolean checkGround = !sp.flying && !sp.aquatic && t != Entities.MOB_SHULKER
                    && t != Entities.MOB_SLIME && t != Entities.MOB_MAGMA_CUBE
                    && t != Entities.MOB_PARROT && t != Entities.MOB_TURTLE;
            m.onGround = true;
            ren.dynVB.reset();
            emitMobGeometry(ren, m, id, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f);
            auditModelPass(ren, m, checkGround);

            m.onGround = false;
            ren.dynVB.reset();
            emitMobGeometry(ren, m, id, 0.5f, 1.0f, 0.4f, 0.1f, 0.05f, 0.3f, 0f, 0.1f, 12.0f);
            auditModelPass(ren, m, false);

            Textures.Tex tex = ren.getEntityTex(MobRegistry.textureFor(m));
            if (tex == null) throw new AssertionError("Missing texture for mob type=" + t);
        }
        Entities.Mob st = new Entities.Mob(Entities.MOB_CAMEL, 0, 64, 0);
        st.sitting = true; st.saddled = true;
        ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 20f);
        auditModelPass(ren, st, true);

        st = new Entities.Mob(Entities.MOB_ARMADILLO, 0, 64, 0);
        st.stateFlag = true;
        ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 5f);
        auditModelPass(ren, st, true);

        st = new Entities.Mob(Entities.MOB_TROPICAL_FISH, 0, 64, 0);
        st.variant = 1;
        ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0.5f, 0f, 0f, 0f, 0f, 0f, 5f);
        auditModelPass(ren, st, false);

        for (int ps = 0; ps <= 2; ps++) {
            st = new Entities.Mob(Entities.MOB_PUFFERFISH, 0, 64, 0);
            st.puffStage = ps;
            ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0.5f, 0f, 0f, 0f, 0f, 0f, 5f);
            auditModelPass(ren, st, false);
        }
        for (int sqT : new int[]{Entities.MOB_SQUID, Entities.MOB_GLOW_SQUID}) {
            st = new Entities.Mob(sqT, 0, 64, 0);
            st.inWater = false;
            ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 10f);
            auditModelPass(ren, st, true);
            st.inWater = true;
            ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0.5f, 0f, 0f, 0f, 0f, 0f, 10f);
            auditModelPass(ren, st, false);
        }
        st = new Entities.Mob(Entities.MOB_SHULKER, 0, 64, 0);
        st.stateFlag = false;
        ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 5f);
        auditModelPass(ren, st, true);
        st.stateFlag = true;
        ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 5f);
        auditModelPass(ren, st, true);

        st = new Entities.Mob(Entities.MOB_CAT, 0, 64, 0);
        st.sitting = true;
        ren.dynVB.reset(); emitMobGeometry(ren, st, id, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 10f);
        auditModelPass(ren, st, true);

        for (int bi = 0; bi < VillagerTrades.BIOME_KEYS.length; bi++) {
            for (int prof : new int[]{VillagerTrades.PROF_NONE, VillagerTrades.PROF_FARMER, VillagerTrades.PROF_LIBRARIAN}) {
                Entities.Mob v = new Entities.Mob(Entities.MOB_VILLAGER, 0, 64, 0);
                v.villagerBiome = bi;
                v.profession = prof;
                ren.dynVB.reset(); emitMobGeometry(ren, v, id, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 5f);
                auditModelPass(ren, v, true);
            }
            Entities.Mob zv = new Entities.Mob(Entities.MOB_ZOMBIE_VILLAGER, 0, 64, 0);
            zv.villagerBiome = bi;
            zv.profession = VillagerTrades.PROF_CLERIC;
            ren.dynVB.reset(); emitMobGeometry(ren, zv, id, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 5f);
            auditModelPass(ren, zv, true);
        }

        if (glGetError() != GL_NO_ERROR) throw new AssertionError("GL error during verifyAll78Models");
        ren.dynVB.reset();
        if (entities == null) throw new AssertionError("Missing entities");
    }

    private static void auditModelPass(Renderer ren, Entities.Mob m, boolean checkGround) {
        if (ren.dynVB.verts < 24 || (ren.dynVB.verts & 3) != 0) {
            throw new AssertionError("Mob model type=" + m.type + " (" + MobRegistry.get(m.type).texPath + ") bad verts: " + ren.dynVB.verts);
        }
        String relPng = MobRegistry.textureFor(m) + ".png";
        BufferedImage img;
        if (m.type == Entities.MOB_VILLAGER || m.type == Entities.MOB_ZOMBIE_VILLAGER) {
            img = ren.villagerCompositeImage(m);
        } else {
            File png = Textures.findAsset(relPng);
            if (png == null || !png.exists()) {
                throw new AssertionError("Missing PNG asset for mob type=" + m.type + ": " + relPng);
            }
            try {
                img = ImageIO.read(png);
            } catch (IOException ex) {
                throw new AssertionError("Failed reading PNG for mob type=" + m.type + ": " + relPng, ex);
            }
        }
        if (img == null) throw new AssertionError("Null image for mob type=" + m.type + ": " + relPng);

        int iw = img.getWidth(), ih = img.getHeight();
        int quads = ren.dynVB.verts / 4;
        float minY = Float.POSITIVE_INFINITY;
        int emptyRun = 0;

        for (int q = 0; q < quads; q++) {
            float qMinU = Float.POSITIVE_INFINITY, qMaxU = Float.NEGATIVE_INFINITY;
            float qMinV = Float.POSITIVE_INFINITY, qMaxV = Float.NEGATIVE_INFINITY;
            for (int c = 0; c < 4; c++) {
                int off = (q * 4 + c) * 24;
                float x = ren.dynVB.buf.getFloat(off);
                float y = ren.dynVB.buf.getFloat(off + 4);
                float z = ren.dynVB.buf.getFloat(off + 8);
                float u = ren.dynVB.buf.getFloat(off + 12);
                float v = ren.dynVB.buf.getFloat(off + 16);
                if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)
                        || !Float.isFinite(u) || !Float.isFinite(v)) {
                    throw new AssertionError("Non-finite vertex in mob type=" + m.type);
                }
                if (u < -0.005f || u > 1.005f || v < -0.005f || v > 1.005f) {
                    throw new AssertionError("Out-of-bounds UV in mob type=" + m.type + " u=" + u + " v=" + v);
                }
                if (y < minY) minY = y;
                if (u < qMinU) qMinU = u; if (u > qMaxU) qMaxU = u;
                if (v < qMinV) qMinV = v; if (v > qMaxV) qMaxV = v;
            }
            int px0 = Math.max(0, Math.min(iw - 1, (int) Math.floor(qMinU * iw + 1e-4f)));
            int px1 = Math.max(px0 + 1, Math.min(iw, (int) Math.ceil(qMaxU * iw - 1e-4f)));
            int py0 = Math.max(0, Math.min(ih - 1, (int) Math.floor(qMinV * ih + 1e-4f)));
            int py1 = Math.max(py0 + 1, Math.min(ih, (int) Math.ceil(qMaxV * ih - 1e-4f)));
            boolean hasOpaque = false;
            for (int py = py0; py < py1 && !hasOpaque; py++) {
                for (int px = px0; px < px1; px++) {
                    if (((img.getRGB(px, py) >>> 24) & 255) >= 26) {
                        hasOpaque = true;
                        break;
                    }
                }
            }
            if (!hasOpaque) {
                emptyRun++;
                if (emptyRun >= 6) {
                    throw new AssertionError("Empty/transparent 6-quad box detected in mob type=" + m.type
                            + " (" + relPng + ") at quad=" + q + " uv=[" + px0 + "," + py0 + ".." + px1 + "," + py1 + "]");
                }
            } else {
                emptyRun = 0;
            }
        }
        if (checkGround && (minY < -0.10f || minY > 0.25f)) {
            throw new AssertionError("Mob minY out of ground bounds type=" + m.type
                    + " (" + MobRegistry.get(m.type).texPath + ") minY=" + minY);
        }
    }

    public static void renderProjectiles(Renderer ren, World w, Player p, Entities entities, float partial, float sunBright) {
        if (entities.projectiles.isEmpty()) return;
        ren.entityShader.use();
        ren.entityShader.set("uOffset", 0, 0, 0);
        ren.entityShader.seti("uUseFog", ren.curEntityUseFog);
        ren.entityShader.seti("uTex", 0);
        int wPu = (int) (Textures.u(ren.whiteTex) * Textures.SIZE);
        int wPv = (int) (Textures.v(ren.whiteTex) * Textures.SIZE);
        for (Entities.Projectile pr : entities.projectiles) {
            float px = Renderer.lerp((float) pr.prevX, (float) pr.x, partial);
            float py = Renderer.lerp((float) pr.prevY, (float) pr.y, partial);
            float pz = Renderer.lerp((float) pr.prevZ, (float) pr.z, partial);
            float lit = ren.entityLit(w, px, py, pz, sunBright);
            if (pr.kind == MobRegistry.PROJ_TRIDENT) {
                Matrix4f mat = new Matrix4f().translate(px, py, pz)
                        .rotateY(pr.yaw)
                        .rotateX(-pr.pitch + (float) (Math.PI * 0.5))
                        .scale(0.85f);
                ren.render3DTrident(new Matrix4f(ren.vp).mul(mat), lit);
            } else if (pr.kind == MobRegistry.PROJ_WIND_CHARGE && ren.windChargeTex != null) {
                float qpx = 1f / 16f;
                float spin = (pr.age + partial) * 0.55f;
                glEnable(GL_BLEND);
                glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
                ren.dynVB.reset();
                Matrix4f coreM = new Matrix4f().translate(px, py, pz).rotateY(spin).rotateX(spin * 0.7f);
                ren.emitUVBox(coreM, -2f * qpx, -2f * qpx, -2f * qpx, 4f * qpx, 4f * qpx, 4f * qpx, 0, 0, 4, 4, 4, 64, 32);
                Matrix4f windM = new Matrix4f().translate(px, py, pz).rotateY(-spin * 1.3f).rotateZ(spin * 0.4f);
                ren.emitUVBox(windM, -4f * qpx, -4f * qpx, -4f * qpx, 8f * qpx, 8f * qpx, 8f * qpx, 0, 8, 8, 8, 8, 64, 32);
                ren.dynMesh.upload(ren.dynVB, true);
                ren.entityShader.set("uMVP", ren.vp);
                ren.entityShader.set("uTint", 1f, 1f, 1f, 0.92f);
                glBindTexture(GL_TEXTURE_2D, ren.windChargeTex.id);
                ren.dynMesh.drawQuads();
                glDisable(GL_BLEND);
                glBindTexture(GL_TEXTURE_2D, Textures.glId);
            } else if (pr.kind == MobRegistry.PROJ_SNOWBALL || pr.kind == MobRegistry.PROJ_EGG || pr.kind == MobRegistry.PROJ_ENDER_PEARL || pr.kind == MobRegistry.PROJ_FIREBALL || pr.kind == MobRegistry.PROJ_WIND_CHARGE) {
                int iid = pr.kind == MobRegistry.PROJ_SNOWBALL ? Item.SNOWBALL
                        : pr.kind == MobRegistry.PROJ_EGG ? Item.EGG
                        : pr.kind == MobRegistry.PROJ_ENDER_PEARL ? Item.ENDER_PEARL
                        : pr.kind == MobRegistry.PROJ_WIND_CHARGE ? Item.WIND_CHARGE
                        : Item.FIRE_CHARGE;
                GL.Mesh mesh = ren.itemMesh3D(iid);
                Matrix4f mat = ren.billboardMatrix(px, py, pz, pr.kind == MobRegistry.PROJ_FIREBALL ? 0.85f : 0.45f);
                ren.entityShader.set("uMVP", new Matrix4f(ren.vp).mul(mat));
                ren.entityShader.set("uTint", lit, lit, lit, 1f);
                glBindTexture(GL_TEXTURE_2D, Textures.glId);
                mesh.drawQuads();
            } else {
                int col = pr.kind == MobRegistry.PROJ_SMALL_FIREBALL ? 0xFFFF8822
                        : pr.kind == MobRegistry.PROJ_WITHER_SKULL ? 0xFF282828
                        : pr.kind == MobRegistry.PROJ_BLUE_WITHER_SKULL ? 0xFF4488FF
                        : pr.kind == MobRegistry.PROJ_SHULKER_BULLET ? 0xFFF2EEFF
                        : pr.kind == MobRegistry.PROJ_DRAGON_FIREBALL ? 0xFFDD22FF : 0xFFEEEEEE;
                float r = ((col >>> 16) & 255) / 255f * lit;
                float g = ((col >>> 8) & 255) / 255f * lit;
                float b = (col & 255) / 255f * lit;
                boolean arrow = pr.kind <= MobRegistry.PROJ_SPECTRAL_ARROW;
                float hw = arrow ? 0.05f : 0.16f;
                float hl = arrow ? 0.35f : 0.16f;
                Matrix4f mat = new Matrix4f().translate(px, py, pz).rotateY(pr.yaw).rotateX(-pr.pitch);
                ren.dynVB.reset();
                ren.emitUVBox(mat, -hw, -hw, -hl, hw * 2f, hw * 2f, hl * 2f, wPu, wPv, 4, 4, 4, Textures.SIZE, Textures.SIZE);
                ren.dynMesh.upload(ren.dynVB, true);
                ren.entityShader.set("uMVP", ren.vp);
                ren.entityShader.set("uTint", r, g, b, 1f);
                glBindTexture(GL_TEXTURE_2D, Textures.glId);
                ren.dynMesh.drawQuads();
            }
        }
    }

    public static void renderGuardianLasers(Renderer ren, Entities entities, Player p) {
        if (p == null) return;
        boolean drewAny = false;
        for (Entities.Mob m : entities.mobs) {
            if ((m.type == Entities.MOB_GUARDIAN || m.type == Entities.MOB_ELDER_GUARDIAN) && m.beamActive) {
                ren.lineVB.reset();
                ren.lineVB.ensure(2 * 16);
                float sx = (float) m.x, sy = (float) (m.y + m.height * 0.55f), sz = (float) m.z;
                float ex = (float) p.x, ey = (float) (p.y + 1.15f), ez = (float) p.z;
                float pulse = (float) (0.5 + 0.5 * Math.sin(ren.animTime * 20.0));
                int cr = 255, cg = (int) ((0.25f + 0.65f * pulse) * 255f), cb = (int) ((0.1f + 0.4f * pulse) * 255f);
                ren.lineVB.f(sx).f(sy).f(sz).b(cr).b(cg).b(cb).b(255);
                ren.lineVB.f(ex).f(ey).f(ez).b(cr).b(cg).b(cb).b(255);
                ren.lineVB.verts += 2;
                ren.lineMesh.upload(ren.lineVB, false);
                ren.lineShader.use();
                ren.lineShader.set("uMVP", ren.vp);
                glLineWidth(1.0f);
                ren.lineMesh.draw(GL_LINES);
                drewAny = true;
            }
        }
        if (drewAny) {
            ren.entityShader.use();
        }
    }
}
