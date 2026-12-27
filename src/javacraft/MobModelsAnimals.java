package javacraft;

import org.joml.Matrix4f;

/** Authentic Minecraft 1.21.1 models & animations for animal, pet, mount, and aquatic mobs. */
final class MobModelsAnimals {
    private static final float PX = MobModels.PX;
    private static final float PI = MobModels.PI;

    private MobModelsAnimals() {}

    static boolean emitAnimalOrAquatic(Renderer ren, Entities.Mob m, Matrix4f root,
                                       float walkAnim, float walkSpeed, float wing,
                                       float hYaw, float hPitch, float atk, float sit, float age) {
        float legSw = (float) Math.sin(walkAnim * 0.6662f) * 1.15f * walkSpeed;
        Matrix4f mr = MobModels.mcRoot(root);

        switch (m.type) {
            case Entities.MOB_PIG -> {
                MobModels.mcQuadBody(ren, mr, 0f, 11f, 2f, -5f, -10f, -7f, 10, 16, 8, 28, 8, 64, 32);
                Matrix4f hd = headMat(mr, 0f, 12f, -6f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -4f, -4f, -8f, 8, 8, 8, 0, 0, 64, 32);
                MobModels.mcBox(ren, hd, -2f, 0f, -9f, 4, 3, 1, 16, 16, 64, 32);
                emitQuadLegs(ren, mr, 3f, 18f, -5f, 7f, -2f, 0f, -2f, 4, 6, 4, 0, 16, 64, 32, legSw);
                return true;
            }
            case Entities.MOB_COW, Entities.MOB_MOOSHROOM -> {
                MobModels.mcQuadBody(ren, mr, 0f, 5f, 2f, -6f, -10f, -7f, 12, 18, 10, 18, 4, 64, 32);
                Matrix4f udder = MobModels.mcPart(mr, 0f, 5f, 2f).rotateX(-PI * 0.5f);
                MobModels.mcBox(ren, udder, -2f, 2f, -8f, 4, 6, 1, 52, 0, 64, 32);
                Matrix4f hd = headMat(mr, 0f, 4f, -8f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -4f, -4f, -6f, 8, 8, 6, 0, 0, 64, 32);
                MobModels.mcBox(ren, hd, 4f, -5f, -4f, 1, 3, 1, 22, 0, 64, 32);
                MobModels.mcBox(ren, hd, -5f, -5f, -4f, 1, 3, 1, 22, 0, 64, 32);
                emitQuadLegs(ren, mr, 4f, 12f, -6f, 7f, -2f, 0f, -2f, 4, 12, 4, 0, 16, 64, 32, legSw * 0.85f);
                return true;
            }
            case Entities.MOB_SHEEP -> {
                MobModels.mcQuadBody(ren, mr, 0f, 5f, 2f, -4f, -10f, -7f, 8, 16, 6, 28, 8, 64, 32);
                float graze = m.moving ? 0f : Math.max(0f, (float) Math.sin(age * 0.08f)) * 0.25f;
                Matrix4f hd = headMat(mr, 0f, 6f, -8f, hYaw, hPitch - graze);
                MobModels.mcBox(ren, hd, -3f, -4f, -6f, 6, 6, 8, 0, 0, 64, 32);
                emitQuadLegs(ren, mr, 3f, 12f, -5f, 7f, -2f, 0f, -2f, 4, 12, 4, 0, 16, 64, 32, legSw * 0.85f);
                return true;
            }
            case Entities.MOB_CHICKEN -> {
                Matrix4f bd = MobModels.mcPart(mr, 0f, 16f, 0f).rotateX(-PI * 0.5f);
                MobModels.mcBox(ren, bd, -3f, -4f, -3f, 6, 8, 6, 0, 9, 64, 32);
                Matrix4f hd = headMat(mr, 0f, 15f, -4f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -2f, -6f, -2f, 4, 6, 3, 0, 0, 64, 32);
                MobModels.mcBox(ren, hd, -2f, -4f, -4f, 4, 2, 2, 14, 0, 64, 32);
                MobModels.mcBox(ren, hd, -1f, -2f, -3f, 2, 2, 2, 14, 4, 64, 32);
                float flap = m.onGround ? 0.04f : (0.35f + 0.55f * (float) Math.abs(Math.sin(wing)));
                Matrix4f wR = MobModels.mcPart(mr, 4f, 13f, 0f).rotateZ(flap);
                Matrix4f wL = MobModels.mcPart(mr, -4f, 13f, 0f).rotateZ(-flap);
                MobModels.mcBox(ren, wR, -1f, 0f, -3f, 1, 4, 6, 24, 13, 64, 32);
                MobModels.mcBoxM(ren, wL, 0f, 0f, -3f, 1, 4, 6, 24, 13, 64, 32, true);
                Matrix4f lR = MobModels.mcPart(mr, 1.5f, 19f, 1f).rotateX(legSw);
                Matrix4f lL = MobModels.mcPart(mr, -1.5f, 19f, 1f).rotateX(-legSw);
                MobModels.mcBox(ren, lR, -1f, 0f, -3f, 3, 5, 3, 26, 0, 64, 32);
                MobModels.mcBoxM(ren, lL, -2f, 0f, -3f, 3, 5, 3, 26, 0, 64, 32, true);
                return true;
            }
            case Entities.MOB_HORSE, Entities.MOB_DONKEY, Entities.MOB_MULE -> {
                float rear = atk * 0.45f;
                Matrix4f bodyPivot = MobModels.mcPart(mr, 0f, 11f, 5f).rotateX(rear);
                MobModels.mcBox(ren, bodyPivot, -5f, -8f, -17f, 10, 10, 22, 0, 32, 64, 64);
                float tailWag = (float) Math.sin(age * 0.14f) * 0.08f + walkSpeed * 0.25f;
                Matrix4f tail = MobModels.mcPart(bodyPivot, 0f, -6f, 5f).rotateX(-0.55f + tailWag);
                MobModels.mcBox(ren, tail, -1.5f, 0f, -1f, 3, 14, 4, 42, 36, 64, 64);
                Matrix4f neck = MobModels.mcPart(bodyPivot, 0f, -6f, -14f).rotateX(-0.52f + hPitch * 0.4f).rotateY(-hYaw * 0.6f);
                MobModels.mcBox(ren, neck, -2.05f, -6f, -2f, 4, 12, 7, 0, 35, 64, 64);
                if (m.type == Entities.MOB_HORSE) {
                    MobModels.mcBox(ren, neck, -1f, -11.5f, 5.01f, 2, 16, 2, 56, 36, 64, 64);
                }
                Matrix4f hd = MobModels.mcPart(neck, 0f, -7f, 0f).rotateX(0.32f + hPitch * 0.6f).rotateY(-hYaw * 0.4f);
                MobModels.mcBox(ren, hd, -3f, -5f, -5f, 6, 5, 7, 0, 13, 64, 64);
                MobModels.mcBox(ren, hd, -2f, -5f, -10f, 4, 5, 5, 0, 25, 64, 64);
                if (m.type == Entities.MOB_HORSE) {
                    MobModels.mcBox(ren, hd, 0.55f, -8f, 0.01f, 2, 3, 1, 19, 16, 64, 64);
                    MobModels.mcBoxM(ren, hd, -2.55f, -8f, 0.01f, 2, 3, 1, 19, 16, 64, 64, true);
                } else {
                    Matrix4f eR = MobModels.mcPart(hd, 1.5f, -5f, 0.01f).rotateZ(-0.26f);
                    Matrix4f eL = MobModels.mcPart(hd, -1.5f, -5f, 0.01f).rotateZ(0.26f);
                    MobModels.mcBox(ren, eR, -1f, -7f, 0f, 2, 7, 1, 0, 12, 64, 64);
                    MobModels.mcBoxM(ren, eL, -1f, -7f, 0f, 2, 7, 1, 0, 12, 64, 64, true);
                    if (m.hasChest) {
                        MobModels.mcBox(ren, bodyPivot, 5f, -8f, -3f, 3, 8, 8, 26, 21, 64, 64);
                        MobModels.mcBoxM(ren, bodyPivot, -8f, -8f, -3f, 3, 8, 8, 26, 21, 64, 64, true);
                    }
                }
                emitQuadLegs(ren, mr, 3.5f, 13f, -9f, 8f, -2f, 0f, -2f, 4, 11, 4, 48, 21, 64, 64, legSw);
                return true;
            }
            case Entities.MOB_CAMEL -> {
                float sitY = sit * 16f;
                float gSw = legSw * (1f - sit * 0.9f);
                Matrix4f body = MobModels.mcPart(mr, 0f, 4f + sitY, 9.5f);
                MobModels.mcBox(ren, body, -7.5f, -12f, -23.5f, 15, 12, 27, 0, 25, 128, 128);
                MobModels.mcBox(ren, body, -3.5f, -17f, -16f, 7, 5, 13, 74, 0, 128, 128);
                Matrix4f neck = MobModels.mcPart(body, 0f, -6f, -19.5f)
                        .rotateX(-0.08f * walkSpeed + hPitch * 0.45f)
                        .rotateY(-hYaw * 0.7f);
                MobModels.mcBox(ren, neck, -3.5f, -7f, -15f, 7, 8, 19, 60, 24, 128, 128);
                MobModels.mcBox(ren, neck, -3.5f, -21f, -15f, 7, 14, 7, 21, 0, 128, 128);
                MobModels.mcBox(ren, neck, -2.5f, -21f, -21f, 5, 5, 6, 50, 0, 128, 128);
                Matrix4f eR = MobModels.mcPart(neck, 3f, -20f, -9.5f).rotateZ(0.25f);
                Matrix4f eL = MobModels.mcPart(neck, -3f, -20f, -9.5f).rotateZ(-0.25f);
                MobModels.mcBox(ren, eR, 0f, -1f, -1f, 3, 1, 2, 45, 0, 128, 128);
                MobModels.mcBox(ren, eL, -3f, -1f, -1f, 3, 1, 2, 67, 0, 128, 128);
                Matrix4f tail = MobModels.mcPart(body, 0f, -10f, 3.6f).rotateX(-0.18f - (float) Math.sin(age * 0.12f) * 0.08f);
                MobModels.mcCardZ(ren, tail, -1.5f, 0f, 0f, 3f, 14f, 122, 0, 125, 14, 128, 128);

                float fFlex = sit * 1.48f;
                float hFlex = sit * -1.48f;
                Matrix4f rf = MobModels.mcPart(mr, 4.9f, 3f + sitY, -10.5f).rotateX(gSw - fFlex);
                Matrix4f lf = MobModels.mcPart(mr, -4.9f, 3f + sitY, -10.5f).rotateX(-gSw - fFlex);
                Matrix4f rh = MobModels.mcPart(mr, 4.9f, 3f + sitY, 10.5f).rotateX(-gSw - hFlex);
                Matrix4f lh = MobModels.mcPart(mr, -4.9f, 3f + sitY, 10.5f).rotateX(gSw - hFlex);
                MobModels.mcBox(ren, rf, -2.5f, 0f, -2.5f, 5, 21, 5, 0, 26, 128, 128);
                MobModels.mcBox(ren, lf, -2.5f, 0f, -2.5f, 5, 21, 5, 0, 0, 128, 128);
                MobModels.mcBox(ren, rh, -2.5f, 0f, -2.5f, 5, 21, 5, 58, 16, 128, 128);
                MobModels.mcBox(ren, lh, -2.5f, 0f, -2.5f, 5, 21, 5, 94, 16, 128, 128);
                return true;
            }
            case Entities.MOB_LLAMA, Entities.MOB_TRADER_LLAMA -> {
                MobModels.mcQuadBody(ren, mr, 0f, 5f, 2f, -6f, -10f, -7f, 12, 18, 10, 29, 0, 128, 64);
                Matrix4f hd = headMat(mr, 0f, 7f, -6f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -4f, -14f, -6f, 8, 18, 6, 0, 14, 128, 64);
                MobModels.mcBox(ren, hd, -2f, -14f, -10f, 4, 4, 9, 0, 0, 128, 64);
                MobModels.mcBox(ren, hd, 1f, -17f, -4f, 3, 3, 2, 17, 0, 128, 64);
                MobModels.mcBox(ren, hd, -4f, -17f, -4f, 3, 3, 2, 17, 0, 128, 64);
                if (m.hasChest) {
                    MobModels.mcBox(ren, mr, 5.5f, -2f, 2f, 3, 8, 8, 45, 28, 128, 64);
                    MobModels.mcBox(ren, mr, -8.5f, -2f, 2f, 3, 8, 8, 45, 41, 128, 64);
                }
                emitQuadLegs(ren, mr, 3.5f, 10f, -5f, 6f, -2f, 0f, -2f, 4, 14, 4, 29, 29, 128, 64, legSw);
                return true;
            }
            case Entities.MOB_POLAR_BEAR -> {
                float stand = atk;
                Matrix4f bodyP = MobModels.mcPart(mr, 0f, 9f, 12f).rotateX(stand * 0.9f);
                Matrix4f bodyRot = new Matrix4f(bodyP).rotateX(-PI * 0.5f);
                MobModels.mcBox(ren, bodyRot, -7f, -10f, -7f, 14, 14, 11, 0, 19, 128, 64);
                MobModels.mcBox(ren, bodyRot, -6f, -22f, -7f, 12, 12, 10, 39, 0, 128, 64);
                Matrix4f hd = MobModels.mcPart(bodyP, 0f, 1f, -24f).rotateY(-hYaw).rotateX(hPitch - stand * 0.45f);
                MobModels.mcBox(ren, hd, -3.5f, -3f, -3f, 7, 7, 7, 0, 0, 128, 64);
                MobModels.mcBox(ren, hd, -2.5f, 1f, -6f, 5, 3, 3, 0, 44, 128, 64);
                MobModels.mcBox(ren, hd, 2.5f, -4f, -1f, 2, 2, 1, 26, 0, 128, 64);
                MobModels.mcBoxM(ren, hd, -4.5f, -4f, -1f, 2, 2, 1, 26, 0, 128, 64, true);
                Matrix4f lRF = MobModels.mcPart(bodyP, 3.5f, 5f, -18f).rotateX(legSw * 0.55f - stand * 0.4f);
                Matrix4f lLF = MobModels.mcPart(bodyP, -3.5f, 5f, -18f).rotateX(-legSw * 0.55f - stand * 0.4f);
                Matrix4f lRH = MobModels.mcPart(mr, 4.5f, 14f, 10f).rotateX(-legSw * 0.55f);
                Matrix4f lLH = MobModels.mcPart(mr, -4.5f, 14f, 10f).rotateX(legSw * 0.55f);
                MobModels.mcBox(ren, lRF, -2f, 0f, -2f, 4, 10, 6, 50, 40, 128, 64);
                MobModels.mcBoxM(ren, lLF, -2f, 0f, -2f, 4, 10, 6, 50, 40, 128, 64, true);
                MobModels.mcBox(ren, lRH, -2f, 0f, -2f, 4, 10, 8, 50, 22, 128, 64);
                MobModels.mcBoxM(ren, lLH, -2f, 0f, -2f, 4, 10, 8, 50, 22, 128, 64, true);
                return true;
            }
            case Entities.MOB_PANDA -> {
                float sitP = m.sitting ? 1f : sit;
                Matrix4f bodyP = MobModels.mcPart(mr, 0f, 10f + sitP * 3f, 0f).rotateX(sitP * 0.9f);
                Matrix4f bodyRot = new Matrix4f(bodyP).rotateX(-PI * 0.5f);
                MobModels.mcBox(ren, bodyRot, -9.5f, -13f, -6.5f, 19, 26, 13, 0, 25, 64, 64);
                Matrix4f hd = MobModels.mcPart(bodyP, 0f, 1.5f, -15f).rotateY(-hYaw).rotateX(hPitch - sitP * 0.5f);
                MobModels.mcBox(ren, hd, -6.5f, -5f, -4.5f, 13, 10, 9, 0, 6, 64, 64);
                MobModels.mcBox(ren, hd, -3f, 0f, -7.5f, 6, 4, 3, 45, 16, 64, 64);
                MobModels.mcBox(ren, hd, 4.5f, -8f, -1f, 5, 4, 1, 52, 25, 64, 64);
                MobModels.mcBoxM(ren, hd, -9.5f, -8f, -1f, 5, 4, 1, 52, 25, 64, 64, true);
                emitQuadLegs(ren, mr, 5.5f, 15f, -8.5f, 8.5f, -3f, 0f, -3f, 6, 9, 6, 40, 0, 64, 64, legSw * 0.45f);
                return true;
            }
            case Entities.MOB_GOAT -> {
                float ram = atk * 0.55f;
                MobModels.mcBox(ren, MobModels.mcPart(mr, 0f, 17f, 0f), -4f, -11f, -7f, 9, 11, 16, 1, 1, 64, 64);
                Matrix4f hd = MobModels.mcPart(mr, 0.5f, 8f, -8f).rotateY(-hYaw).rotateX(hPitch - 0.8f - ram);
                MobModels.mcBox(ren, hd, -2.5f, -4f, -8f, 5, 7, 10, 34, 46, 64, 64);
                MobModels.mcBox(ren, hd, -2f, 2f, -9f, 3, 2, 1, 2, 61, 64, 64);
                MobModels.mcBox(ren, hd, 0.5f, -11f, -1f, 2, 7, 2, 12, 55, 64, 64);
                MobModels.mcBox(ren, hd, -2.5f, -11f, -1f, 2, 7, 2, 12, 55, 64, 64);
                MobModels.mcBox(ren, hd, 2.5f, -3f, -2f, 3, 2, 1, 2, 61, 64, 64);
                MobModels.mcBoxM(ren, hd, -5.5f, -3f, -2f, 3, 2, 1, 2, 61, 64, 64, true);
                MobModels.mcCardX(ren, hd, 0f, 3f, -7f, 7f, 5f, 23, 52, 28, 59, 64, 64);

                Matrix4f rf = MobModels.mcPart(mr, 3f, 18f, -5f).rotateX(legSw);
                Matrix4f lf = MobModels.mcPart(mr, -2f, 18f, -5f).rotateX(-legSw);
                Matrix4f rh = MobModels.mcPart(mr, 3f, 14f, 6f).rotateX(-legSw);
                Matrix4f lh = MobModels.mcPart(mr, -2f, 14f, 6f).rotateX(legSw);
                MobModels.mcBox(ren, rf, -1.5f, 0f, -1.5f, 3, 6, 3, 36, 29, 64, 64);
                MobModels.mcBox(ren, lf, -1.5f, 0f, -1.5f, 3, 6, 3, 49, 29, 64, 64);
                MobModels.mcBox(ren, rh, -1.5f, 0f, -1.5f, 3, 10, 3, 49, 2, 64, 64);
                MobModels.mcBox(ren, lh, -1.5f, 0f, -1.5f, 3, 10, 3, 36, 2, 64, 64);
                return true;
            }
            case Entities.MOB_WOLF -> {
                float sitY = sit * 2.8f;
                Matrix4f mane = MobModels.mcPart(mr, 0f, 14f + sitY, -3f).rotateX(-PI * 0.5f + sit * 0.45f);
                MobModels.mcBox(ren, mane, -4f, -3f, -3f, 8, 6, 7, 21, 0, 64, 32);
                Matrix4f body = MobModels.mcPart(mr, 0f, 14f + sitY * 1.4f, 2f).rotateX(-PI * 0.5f + sit * 0.6f);
                MobModels.mcBox(ren, body, -3f, -2f, -3f, 6, 9, 6, 18, 14, 64, 32);
                Matrix4f hd = headMat(mr, 0f, 13.5f + sitY * 0.7f, -7f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -3f, -3f, -2f, 6, 6, 4, 0, 0, 64, 32);
                MobModels.mcBox(ren, hd, 1f, -5f, 0f, 2, 2, 1, 16, 14, 64, 32);
                MobModels.mcBox(ren, hd, -3f, -5f, 0f, 2, 2, 1, 16, 14, 64, 32);
                MobModels.mcBox(ren, hd, -1.5f, 0f, -5f, 3, 3, 4, 0, 10, 64, 32);
                float wag = (float) Math.sin(age * (m.tamed ? 0.35f : 0.14f)) * 0.32f;
                Matrix4f tail = MobModels.mcPart(mr, 0f, 12f + sitY * 1.9f, 7.5f).rotateX(-0.95f).rotateY(wag);
                MobModels.mcBox(ren, tail, -1f, 0f, -1f, 2, 8, 2, 9, 18, 64, 32);

                float fSit = sit * 0.45f;
                float hSit = sit * 1.45f;
                float wSw = legSw * (1f - sit * 0.9f);
                Matrix4f lRF = MobModels.mcPart(mr, 1.5f, 16f + sitY * 0.3f, -4f).rotateX(wSw + fSit);
                Matrix4f lLF = MobModels.mcPart(mr, -1.5f, 16f + sitY * 0.3f, -4f).rotateX(-wSw + fSit);
                Matrix4f lRH = MobModels.mcPart(mr, 1.5f, 16f + sitY * 2.1f, 7f).rotateX(-wSw + hSit);
                Matrix4f lLH = MobModels.mcPart(mr, -1.5f, 16f + sitY * 2.1f, 7f).rotateX(wSw + hSit);
                MobModels.mcBox(ren, lRF, -1f, 0f, -1f, 2, 8, 2, 0, 18, 64, 32);
                MobModels.mcBoxM(ren, lLF, -1f, 0f, -1f, 2, 8, 2, 0, 18, 64, 32, true);
                MobModels.mcBox(ren, lRH, -1f, 0f, -1f, 2, 8, 2, 0, 18, 64, 32);
                MobModels.mcBoxM(ren, lLH, -1f, 0f, -1f, 2, 8, 2, 0, 18, 64, 32, true);
                return true;
            }
            case Entities.MOB_CAT, Entities.MOB_OCELOT -> {
                float sitY = sit * 2.5f;
                Matrix4f body = MobModels.mcPart(mr, 0f, 15f + sitY, 0f).rotateX(-PI * 0.5f + sit * 0.58f);
                MobModels.mcBox(ren, body, -2f, -8f, -3f, 4, 16, 6, 20, 0, 64, 32);
                Matrix4f hd = headMat(mr, 0f, 13.5f - sit * 1.5f, -9f + sit * 1.5f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -2.5f, -2f, -3f, 5, 4, 5, 0, 0, 64, 32);
                MobModels.mcBox(ren, hd, -1.5f, 0f, -4f, 3, 2, 2, 0, 24, 64, 32);
                MobModels.mcBox(ren, hd, 1f, -3f, 0f, 1, 1, 2, 6, 10, 64, 32);
                MobModels.mcBox(ren, hd, -2f, -3f, 0f, 1, 1, 2, 0, 10, 64, 32);
                float tSway = (float) Math.sin(age * 0.16f) * 0.22f;
                Matrix4f tail1 = MobModels.mcPart(mr, 0f, 14f + sit * 5.0f, 7.5f - sit * 1.2f).rotateX(-1.05f - sit * 0.30f).rotateZ(tSway);
                MobModels.mcBox(ren, tail1, -0.5f, 0f, -0.5f, 1, 8, 1, 0, 15, 64, 32);
                Matrix4f tail2 = MobModels.mcPart(tail1, 0f, 8f, 0f).rotateX(-0.42f + sit * 0.30f);
                MobModels.mcBox(ren, tail2, -0.5f, 0f, -0.5f, 1, 8, 1, 4, 15, 64, 32);

                float cSw = legSw * (1f - sit * 0.9f);
                Matrix4f lRF = MobModels.mcPart(mr, 1.2f, 14f, -5.5f).rotateX(cSw - sit * 0.15f);
                Matrix4f lLF = MobModels.mcPart(mr, -1.2f, 14f, -5.5f).rotateX(-cSw - sit * 0.15f);
                Matrix4f lRH = MobModels.mcPart(mr, 1.1f, 18f + sit * 3.0f, 6f).rotateX(-cSw + sit * 1.35f);
                Matrix4f lLH = MobModels.mcPart(mr, -1.1f, 18f + sit * 3.0f, 6f).rotateX(cSw + sit * 1.35f);
                MobModels.mcBox(ren, lRF, -1f, 0f, -1f, 2, 10, 2, 40, 0, 64, 32);
                MobModels.mcBoxM(ren, lLF, -1f, 0f, -1f, 2, 10, 2, 40, 0, 64, 32, true);
                MobModels.mcBox(ren, lRH, -1f, 0f, -1f, 2, 6, 2, 8, 13, 64, 32);
                MobModels.mcBoxM(ren, lLH, -1f, 0f, -1f, 2, 6, 2, 8, 13, 64, 32, true);
                return true;
            }
            case Entities.MOB_FOX -> {
                float pounce = atk * 0.45f;
                MobModels.mcQuadBody(ren, mr, 0f, 15f, 0f, -3f, -6f, -3f, 6, 11, 6, 24, 15, 48, 32);
                Matrix4f hd = headMat(mr, 0f, 14.5f, -5.5f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -4f, -3f, -5f, 8, 6, 6, 1, 5, 48, 32);
                MobModels.mcBox(ren, hd, -2f, 1f, -8f, 4, 2, 3, 6, 18, 48, 32);
                MobModels.mcBox(ren, hd, 2f, -5f, -4f, 2, 2, 1, 15, 1, 48, 32);
                MobModels.mcBox(ren, hd, -4f, -5f, -4f, 2, 2, 1, 8, 1, 48, 32);
                Matrix4f tail = MobModels.mcPart(mr, 0f, 15f, 5f).rotateX(-PI * 0.5f + 0.12f * (float) Math.sin(age * 0.18f));
                MobModels.mcBox(ren, tail, -2f, 0f, -2.5f, 4, 9, 5, 30, 0, 48, 32);
                Matrix4f lRF = MobModels.mcPart(mr, 1.5f, 18f, -4f).rotateX(legSw + pounce);
                Matrix4f lLF = MobModels.mcPart(mr, -1.5f, 18f, -4f).rotateX(-legSw + pounce);
                Matrix4f lRH = MobModels.mcPart(mr, 1.5f, 18f, 3.5f).rotateX(-legSw);
                Matrix4f lLH = MobModels.mcPart(mr, -1.5f, 18f, 3.5f).rotateX(legSw);
                MobModels.mcBox(ren, lRF, -1f, 0f, -1f, 2, 6, 2, 13, 24, 48, 32);
                MobModels.mcBox(ren, lLF, -1f, 0f, -1f, 2, 6, 2, 4, 24, 48, 32);
                MobModels.mcBox(ren, lRH, -1f, 0f, -1f, 2, 6, 2, 13, 24, 48, 32);
                MobModels.mcBox(ren, lLH, -1f, 0f, -1f, 2, 6, 2, 4, 24, 48, 32);
                return true;
            }
            case Entities.MOB_RABBIT -> {
                float hop = m.onGround ? 0f : (float) Math.sin(age * 0.35f) * 0.45f;
                Matrix4f body = MobModels.mcPart(mr, 0f, 19f, 5f).rotateX(0.32f + hop * 0.25f);
                MobModels.mcBox(ren, body, -3f, -2f, -10f, 6, 5, 10, 0, 0, 64, 32);
                MobModels.mcBox(ren, body, -1.5f, -1.5f, 0f, 3, 3, 2, 52, 6, 64, 32);
                Matrix4f hd = headMat(mr, 0f, 15.5f, -3.5f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -2.5f, -4f, -4.5f, 5, 4, 5, 32, 0, 64, 32);
                MobModels.mcBox(ren, hd, -0.5f, -2.5f, -5.0f, 1, 1, 1, 32, 9, 64, 32);
                Matrix4f eR = MobModels.mcPart(hd, 0f, -4f, -1f).rotateY(-0.24f).rotateX(-0.18f);
                Matrix4f eL = MobModels.mcPart(hd, 0f, -4f, -1f).rotateY(0.24f).rotateX(-0.18f);
                MobModels.mcBox(ren, eR, 0.5f, -5f, -0.5f, 2, 5, 1, 58, 0, 64, 32);
                MobModels.mcBox(ren, eL, -2.5f, -5f, -0.5f, 2, 5, 1, 52, 0, 64, 32);
                Matrix4f armR = MobModels.mcPart(mr, 2.5f, 17f, -2.5f).rotateX(-0.18f + hop);
                Matrix4f armL = MobModels.mcPart(mr, -2.5f, 17f, -2.5f).rotateX(-0.18f + hop);
                MobModels.mcBox(ren, armR, -1f, 0f, -1f, 2, 7, 2, 0, 15, 64, 32);
                MobModels.mcBox(ren, armL, -1f, 0f, -1f, 2, 7, 2, 8, 15, 64, 32);
                Matrix4f hR = MobModels.mcPart(mr, 3f, 18f, 3.5f).rotateX(-0.30f - hop * 0.5f);
                Matrix4f hL = MobModels.mcPart(mr, -3f, 18f, 3.5f).rotateX(-0.30f - hop * 0.5f);
                MobModels.mcBox(ren, hR, -1f, 0f, -4f, 2, 4, 5, 30, 15, 64, 32);
                MobModels.mcBox(ren, hL, -1f, 0f, -4f, 2, 4, 5, 16, 15, 64, 32);
                Matrix4f fR = MobModels.mcPart(mr, 3f, 23f, 3.5f).rotateX(-hop * 0.6f);
                Matrix4f fL = MobModels.mcPart(mr, -3f, 23f, 3.5f).rotateX(-hop * 0.6f);
                MobModels.mcBox(ren, fR, -1f, 0f, -6f, 2, 1, 7, 8, 24, 64, 32);
                MobModels.mcBox(ren, fL, -1f, 0f, -6f, 2, 1, 7, 26, 24, 64, 32);
                return true;
            }
            case Entities.MOB_ARMADILLO -> {
                if (m.stateFlag) {
                    MobModels.mcBox(ren, MobModels.mcPart(mr, 0f, 19f, 0f), -5f, -5f, -5f, 10, 10, 10, 0, 0, 64, 64);
                } else {
                    Matrix4f bd = MobModels.mcPart(mr, 0f, 21f, 0f);
                    MobModels.mcBox(ren, bd, -4f, -8f, -6f, 8, 8, 12, 0, 40, 64, 64);
                    MobModels.mcBoxInf(ren, bd, -4f, -8f, -6f, 8, 8, 12, 0.35f, 0, 20, 64, 64, false);
                    Matrix4f headAnchor = MobModels.mcPart(bd, 0f, -5.5f, -5.8f).rotateY(-hYaw);
                    Matrix4f hdTilt = new Matrix4f(headAnchor).rotateX(1.10f + hPitch * 0.4f);
                    MobModels.mcBox(ren, hdTilt, -1.5f, 0f, -1f, 3, 5, 2, 43, 15, 64, 64);
                    MobModels.mcCardZ(ren, MobModels.mcPart(headAnchor, 1.4f, -0.5f, -1.5f).rotateZ(-0.38f),
                            0f, -3.5f, 0f, 2f, 4f, 43, 10, 45, 14, 64, 64);
                    MobModels.mcCardZ(ren, MobModels.mcPart(headAnchor, -1.4f, -0.5f, -1.5f).rotateZ(0.38f),
                            -2f, -3.5f, 0f, 2f, 4f, 47, 10, 49, 14, 64, 64);
                    Matrix4f tail = MobModels.mcPart(bd, 0f, -2f, 6f).rotateX(-0.65f);
                    MobModels.mcBox(ren, tail, -0.5f, 0f, -0.5f, 1, 6, 1, 44, 53, 64, 64);
                    MobModels.mcBox(ren, MobModels.mcPart(mr, 2f, 21f, -3.5f).rotateX(legSw), -1f, 0f, -1f, 2, 3, 2, 42, 43, 64, 64);
                    MobModels.mcBox(ren, MobModels.mcPart(mr, -2f, 21f, -3.5f).rotateX(-legSw), -1f, 0f, -1f, 2, 3, 2, 51, 43, 64, 64);
                    MobModels.mcBox(ren, MobModels.mcPart(mr, 2f, 21f, 3.5f).rotateX(-legSw), -1f, 0f, -1f, 2, 3, 2, 42, 31, 64, 64);
                    MobModels.mcBox(ren, MobModels.mcPart(mr, -2f, 21f, 3.5f).rotateX(legSw), -1f, 0f, -1f, 2, 3, 2, 51, 31, 64, 64);
                }
                return true;
            }
            case Entities.MOB_SNIFFER -> {
                float sniffBob = m.sniffTimer > 0 ? (float) Math.sin(age * 0.55f) * 0.22f : 0f;
                Matrix4f body = MobModels.mcPart(mr, 0f, 3.5f, 0f);
                MobModels.mcBox(ren, body, -12.5f, -14f, -20f, 25, 29, 40, 62, 68, 192, 192);
                MobModels.mcBoxInf(ren, body, -12.5f, -14.2f, -20f, 25, 24, 40, 0.35f, 62, 0, 192, 192, false);
                Matrix4f hd = MobModels.mcPart(body, 0f, 3.5f, -19.5f).rotateY(-hYaw).rotateX(hPitch - sniffBob);
                MobModels.mcBox(ren, hd, -6.5f, -7.5f, -11.5f, 13, 18, 11, 8, 15, 192, 192);
                MobModels.mcBox(ren, hd, -6.5f, -7.5f, -20.5f, 13, 2, 9, 10, 45, 192, 192);
                MobModels.mcBox(ren, hd, -6.5f, -5.5f, -20.5f, 13, 12, 9, 10, 57, 192, 192);
                float earFlap = 0.08f + (float) Math.sin(age * 0.2f) * 0.06f + sniffBob * 0.4f;
                Matrix4f eR = MobModels.mcPart(hd, 6.51f, -5.5f, -4.5f).rotateZ(earFlap);
                Matrix4f eL = MobModels.mcPart(hd, -6.51f, -5.5f, -4.5f).rotateZ(-earFlap);
                MobModels.mcBox(ren, eR, 0f, 0f, -3.5f, 1, 19, 7, 2, 0, 192, 192);
                MobModels.mcBoxM(ren, eL, -1f, 0f, -3.5f, 1, 19, 7, 2, 0, 192, 192, true);

                MobModels.mcBox(ren, MobModels.mcPart(mr, 7.5f, 14f, -14f).rotateX(legSw), -3.5f, 0f, -4f, 7, 10, 8, 32, 87, 192, 192);
                MobModels.mcBox(ren, MobModels.mcPart(mr, -7.5f, 14f, -14f).rotateX(-legSw), -3.5f, 0f, -4f, 7, 10, 8, 0, 87, 192, 192);
                MobModels.mcBox(ren, MobModels.mcPart(mr, 7.5f, 14f, 0f).rotateX(-legSw), -3.5f, 0f, -4f, 7, 10, 8, 32, 105, 192, 192);
                MobModels.mcBox(ren, MobModels.mcPart(mr, -7.5f, 14f, 0f).rotateX(legSw), -3.5f, 0f, -4f, 7, 10, 8, 0, 105, 192, 192);
                MobModels.mcBox(ren, MobModels.mcPart(mr, 7.5f, 14f, 14f).rotateX(legSw), -3.5f, 0f, -4f, 7, 10, 8, 32, 123, 192, 192);
                MobModels.mcBox(ren, MobModels.mcPart(mr, -7.5f, 14f, 14f).rotateX(-legSw), -3.5f, 0f, -4f, 7, 10, 8, 0, 123, 192, 192);
                return true;
            }
            case Entities.MOB_TURTLE -> {
                Matrix4f body = MobModels.mcPart(mr, 0f, 11f, -10f).rotateX(-PI * 0.5f);
                MobModels.mcBox(ren, body, -9.5f, 3f, -10f, 19, 20, 6, 7, 37, 128, 64);
                MobModels.mcBox(ren, body, -5.5f, 3f, -13f, 11, 18, 3, 31, 1, 128, 64);
                Matrix4f hd = headMat(mr, 0f, 19f, -10f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -3f, -5f, -6f, 6, 5, 6, 3, 0, 128, 64);
                float pad = m.inWater ? (float) Math.sin(wing * 1.4f) * 0.6f : legSw * 0.7f;
                Matrix4f fR = MobModels.mcPart(mr, 5f, 21f, -4f).rotateY(-0.35f + pad);
                Matrix4f fL = MobModels.mcPart(mr, -5f, 21f, -4f).rotateY(0.35f - pad);
                MobModels.mcBox(ren, fR, 0f, 0f, -2f, 13, 1, 5, 27, 30, 128, 64);
                MobModels.mcBox(ren, fL, -13f, 0f, -2f, 13, 1, 5, 27, 24, 128, 64);
                Matrix4f hR = MobModels.mcPart(mr, 3.5f, 22f, 11f).rotateY(-pad * 0.5f);
                Matrix4f hL = MobModels.mcPart(mr, -3.5f, 22f, 11f).rotateY(pad * 0.5f);
                MobModels.mcBox(ren, hR, -2f, 0f, 0f, 4, 1, 10, 1, 23, 128, 64);
                MobModels.mcBox(ren, hL, -2f, 0f, 0f, 4, 1, 10, 1, 12, 128, 64);
                return true;
            }
            case Entities.MOB_FROG -> {
                float hop = m.onGround ? 0f : 0.42f;
                // Brief natural croak pulse (vanilla frogs puff their throat briefly every few seconds, not constantly!)
                float croakCycle = (age * 0.045f) % (MobModels.PI * 2f);
                float croakPulse = (croakCycle < 0.9f) ? (float) Math.sin(croakCycle / 0.9f * MobModels.PI) : 0f;
                float jawOpen = Math.max(croakPulse * 0.14f, atk * 0.42f);

                Matrix4f rootFrog = MobModels.mcPart(mr, 0f, 22f, 0f).rotateX(hop);
                Matrix4f body = MobModels.mcPart(rootFrog, 0f, 0f, 4f);
                // Official 48x48 FrogModel body (lower jaw + striped beige belly at u=3, v=1, 7x3x9)
                MobModels.mcBox(ren, body, -3.5f, -2f, -8f, 7, 3, 9, 3, 1, 48, 48);
                // Dark lower mouth floor (visible when jaw opens to croak or eat)
                if (jawOpen > 0.02f) {
                    MobModels.mcCardY(ren, body, -3.5f, -1.05f, -8f, 7f, 9f, 32, 22, 39, 31, 48, 48);
                }
                // Croaking throat sac (official u=26, v=5, 7x2x3 — hidden when idle, puffs subtly during croak)
                if (croakPulse > 0.05f) {
                    MobModels.mcBoxInf(ren, body, -3.5f, -1.1f, -7.9f, 7, 2, 3, -0.1f + croakPulse * 0.45f, 26, 5, 48, 48, false);
                }
                // Red tongue shoots forward only while attacking/eating slime or magma cube
                if (atk > 0.05f) {
                    float ext = (float) Math.sin(atk * MobModels.PI);
                    Matrix4f tng = MobModels.mcPart(body, 0f, -1.2f, -1f).scale(1f, 1f, 0.4f + ext * 1.6f);
                    MobModels.mcCardY(ren, tng, -1f, 0f, -7f, 2f, 7f, 24, 13, 26, 20, 48, 48);
                }

                // Official FrogModel head (upper jaw hinged at 0,-2,-1; u=0, v=13, 7x3x9 at oz=-7 so it aligns flush with body!)
                Matrix4f hd = MobModels.mcPart(body, 0f, -2f, -1f).rotateX(jawOpen);
                MobModels.mcBox(ren, hd, -3.5f, -2f, -7f, 7, 3, 9, 0, 13, 48, 48);
                if (jawOpen > 0.02f) {
                    MobModels.mcCardY(ren, hd, -3.5f, -0.95f, -7f, 7f, 9f, 32, 13, 39, 22, 48, 48);
                }
                // Eyes (pupils on outer corners: u=0,v=0 on +X side, u=0,v=5 on -X side)
                MobModels.mcBox(ren, hd, 0.5f, -4f, -6f, 3, 2, 3, 0, 0, 48, 48);
                MobModels.mcBox(ren, hd, -3.5f, -4f, -6f, 3, 2, 3, 0, 5, 48, 48);

                // Front arms + webbed hands (just above ground y=2.92 to prevent grass z-fighting)
                Matrix4f aR = MobModels.mcPart(body, 4f, -1f, -6.5f).rotateX(-legSw);
                Matrix4f aL = MobModels.mcPart(body, -4f, -1f, -6.5f).rotateX(legSw);
                MobModels.mcBox(ren, aR, -1f, 0f, -1f, 2, 3, 3, 0, 32, 48, 48);
                MobModels.mcBox(ren, aL, -1f, 0f, -1f, 2, 3, 3, 0, 38, 48, 48);
                MobModels.mcCardY(ren, aR, -2f, 2.92f, -3.5f, 4f, 4f, 12, 35, 16, 39, 48, 48);
                MobModels.mcCardY(ren, aL, -2f, 2.92f, -3.5f, 4f, 4f, 28, 35, 32, 39, 48, 48);

                // Hind legs + webbed feet
                Matrix4f lR = MobModels.mcPart(rootFrog, 3.5f, 1f, 4f).rotateX(legSw - hop * 1.3f);
                Matrix4f lL = MobModels.mcPart(rootFrog, -3.5f, 1f, 4f).rotateX(-legSw - hop * 1.3f);
                MobModels.mcBox(ren, lR, -1f, -2f, -2f, 3, 3, 4, 14, 25, 48, 48);
                MobModels.mcBox(ren, lL, -2f, -2f, -2f, 3, 3, 4, 0, 25, 48, 48);
                MobModels.mcCardY(ren, lR, -2f, 0.92f, -4.5f, 4f, 4f, 13, 42, 17, 46, 48, 48);
                MobModels.mcCardY(ren, lL, -2f, 0.92f, -4.5f, 4f, 4f, 27, 42, 31, 46, 48, 48);
                return true;
            }
            case Entities.MOB_PARROT -> {
                Matrix4f body = MobModels.mcPart(mr, 0f, 16.5f, -1f).rotateX(-0.35f);
                MobModels.mcBox(ren, body, -1.5f, 0f, -1.5f, 3, 6, 3, 2, 8, 32, 32);
                Matrix4f hd = headMat(mr, 0f, 15.7f, -2.8f, hYaw, hPitch);
                MobModels.mcBox(ren, hd, -1f, -1.5f, -1f, 2, 3, 3, 2, 2, 32, 32);
                MobModels.mcBox(ren, hd, -1f, -2.5f, -2f, 2, 1, 4, 10, 0, 32, 32);
                MobModels.mcBox(ren, hd, -0.5f, -0.5f, -3f, 1, 2, 1, 11, 7, 32, 32);
                MobModels.mcBox(ren, hd, -0.5f, 0.5f, -2f, 1, 2, 1, 16, 7, 32, 32);
                MobModels.mcBox(ren, hd, -0.5f, -5.5f, -1f, 1, 5, 4, 2, 18, 32, 32);
                float flap = m.onGround ? 0.05f : (0.3f + 0.65f * (float) Math.abs(Math.sin(wing)));
                Matrix4f wR = MobModels.mcPart(mr, 1.5f, 16.9f, -2.7f).rotateZ(flap);
                Matrix4f wL = MobModels.mcPart(mr, -1.5f, 16.9f, -2.7f).rotateZ(-flap);
                MobModels.mcBox(ren, wR, -0.5f, 0f, -1.5f, 1, 5, 3, 19, 8, 32, 32);
                MobModels.mcBoxM(ren, wL, -0.5f, 0f, -1.5f, 1, 5, 3, 19, 8, 32, 32, true);
                Matrix4f tail = MobModels.mcPart(mr, 0f, 21.1f, 1.2f).rotateX(-0.9f);
                MobModels.mcBox(ren, tail, -1.5f, -1f, -0.7f, 2, 4, 1, 22, 1, 32, 32);
                MobModels.mcBox(ren, MobModels.mcPart(mr, 1f, 22f, -1f).rotateX(legSw), -0.5f, 0f, -0.5f, 1, 2, 1, 14, 18, 32, 32);
                MobModels.mcBox(ren, MobModels.mcPart(mr, -1f, 22f, -1f).rotateX(-legSw), -0.5f, 0f, -0.5f, 1, 2, 1, 14, 18, 32, 32);
                return true;
            }
            case Entities.MOB_AXOLOTL -> {
                float swim = (float) Math.sin(wing * 1.1f) * 0.16f;
                Matrix4f body = MobModels.mcPart(mr, 0f, 20f, -5f).rotateY(swim);
                MobModels.mcBox(ren, body, -4f, -2f, 0f, 8, 4, 10, 0, 11, 64, 64);
                MobModels.mcCardX(ren, body, 0f, -5.5f, 0f, 4f, 9f, 2, 26, 11, 31, 64, 64);
                Matrix4f tail = MobModels.mcPart(body, 0f, 0f, 10f).rotateY(swim * 1.8f);
                MobModels.mcCardX(ren, tail, 0f, -2.5f, 0f, 5f, 12f, 2, 31, 14, 36, 64, 64);
                Matrix4f hd = MobModels.mcPart(body, 0f, 0f, 0f).rotateY(-hYaw - swim * 0.5f).rotateX(hPitch);
                MobModels.mcBox(ren, hd, -4f, -3f, -5f, 8, 5, 5, 0, 1, 64, 64);
                MobModels.mcCardZ(ren, hd, -4f, -6f, -1f, 8f, 3f, 3, 37, 11, 40, 64, 64);
                MobModels.mcCardZ(ren, hd, 4f, -5f, -1f, 3f, 7f, 0, 40, 3, 47, 64, 64);
                MobModels.mcCardZ(ren, hd, -7f, -5f, -1f, 3f, 7f, 11, 40, 14, 47, 64, 64);
                for (int i = 0; i < 4; i++) {
                    boolean right = (i % 2 == 0);
                    float lx = right ? 3.8f : -3.8f;
                    float lz = (i < 2) ? 1.5f : 8.0f;
                    float sw = ((i == 0 || i == 3) ? legSw : -legSw) + swim * 1.1f;
                    Matrix4f leg = MobModels.mcPart(body, lx, 1f, lz).rotateZ(right ? 0.55f : -0.55f).rotateX(sw);
                    MobModels.mcCardZ(ren, leg, -1.5f, 0f, 0f, 3f, 3.5f, right ? 2 : 5, 13, right ? 5 : 8, 18, 64, 64);
                }
                return true;
            }
            case Entities.MOB_DOLPHIN -> {
                float und = (float) Math.sin(wing * 1.2f) * 0.14f;
                Matrix4f body = MobModels.mcPart(mr, 0f, 20f, -3f).rotateX(und * 0.4f);
                MobModels.mcBox(ren, body, -4f, -7f, 0f, 8, 7, 13, 22, 0, 64, 64);
                Matrix4f hd = MobModels.mcPart(body, 0f, 0f, -3f).rotateX(hPitch * 0.4f).rotateY(-hYaw * 0.5f);
                MobModels.mcBox(ren, hd, -4f, -7f, -3f, 8, 7, 6, 0, 0, 64, 64);
                MobModels.mcBox(ren, hd, -1f, -2f, -7f, 2, 2, 4, 0, 13, 64, 64);
                Matrix4f dorsal = MobModels.mcPart(body, 0f, -7f, 6f).rotateX(-0.55f);
                MobModels.mcBox(ren, dorsal, -0.5f, -4f, -2.5f, 1, 4, 5, 51, 0, 64, 64);
                Matrix4f finR = MobModels.mcPart(body, 3.5f, -2f, 2f).rotateX(-0.35f).rotateZ(0.45f);
                Matrix4f finL = MobModels.mcPart(body, -3.5f, -2f, 2f).rotateX(-0.35f).rotateZ(-0.45f);
                MobModels.mcBox(ren, finR, 0f, -4f, -1.5f, 1, 4, 7, 48, 20, 64, 64);
                MobModels.mcBoxM(ren, finL, -1f, -4f, -1.5f, 1, 4, 7, 48, 20, 64, 64, true);
                Matrix4f tail = MobModels.mcPart(body, 0f, -2.5f, 13f).rotateX(und * 1.3f);
                MobModels.mcBox(ren, tail, -2f, -2.5f, -1f, 4, 5, 11, 0, 19, 64, 64);
                Matrix4f tfin = MobModels.mcPart(tail, 0f, 0f, 9f).rotateX(und * 1.4f);
                MobModels.mcBox(ren, tfin, -5f, -0.5f, -1f, 10, 1, 6, 19, 20, 64, 64);
                return true;
            }
            case Entities.MOB_COD -> {
                float wag = (float) Math.sin(wing * 1.5f) * 0.24f;
                Matrix4f bd = MobModels.mcPart(mr, 0f, 21f, 0f).rotateY(wag * 0.25f);
                MobModels.mcBox(ren, bd, -1f, -2f, 0f, 2, 4, 7, 0, 0, 32, 32);
                MobModels.mcBox(ren, bd, -1f, -2f, -3f, 2, 4, 3, 11, 0, 32, 32);
                MobModels.mcBox(ren, bd, -1f, -2f, -4f, 2, 3, 1, 0, 0, 32, 32);
                MobModels.mcCardX(ren, bd, 0f, -3f, -1f, 1f, 6f, 26, 0, 32, 1, 32, 32);
                MobModels.mcCardY(ren, bd, 1f, 1f, -1f, 2f, 2f, 26, 0, 28, 3, 32, 32);
                MobModels.mcCardY(ren, bd, -3f, 1f, -1f, 2f, 2f, 26, 4, 28, 6, 32, 32);
                Matrix4f tail = MobModels.mcPart(bd, 0f, 0f, 7f).rotateY(wag * 1.6f);
                MobModels.mcCardX(ren, tail, 0f, -2f, 0f, 4f, 4f, 26, 7, 30, 11, 32, 32);
                return true;
            }
            case Entities.MOB_SALMON -> {
                float wag = (float) Math.sin(wing * 1.5f) * 0.22f;
                Matrix4f bf = MobModels.mcPart(mr, 0f, 20f, -2f).rotateY(wag * 0.2f);
                MobModels.mcBox(ren, bf, -1.5f, -2.5f, 0f, 3, 5, 8, 0, 0, 32, 32);
                MobModels.mcBox(ren, bf, -1f, -2f, -3f, 2, 4, 3, 22, 0, 32, 32);
                MobModels.mcCardX(ren, bf, 0f, -4.5f, 4f, 2f, 3f, 20, 0, 25, 3, 32, 32);
                MobModels.mcCardY(ren, bf, 1.5f, 1.5f, 0f, 2f, 2f, 0, 0, 2, 2, 32, 32);
                MobModels.mcCardY(ren, bf, -3.5f, 1.5f, 0f, 2f, 2f, 4, 0, 6, 2, 32, 32);
                Matrix4f bb = MobModels.mcPart(bf, 0f, 0f, 8f).rotateY(wag * 1.2f);
                MobModels.mcBox(ren, bb, -1.5f, -2.5f, 0f, 3, 5, 8, 0, 13, 32, 32);
                MobModels.mcCardX(ren, bb, 0f, -4.5f, 1f, 2f, 4f, 20, 0, 25, 3, 32, 32);
                MobModels.mcCardX(ren, bb, 0f, -2.5f, 8f, 5f, 6f, 26, 16, 32, 21, 32, 32);
                return true;
            }
            case Entities.MOB_TROPICAL_FISH -> {
                float wag = (float) Math.sin(wing * 1.8f) * 0.28f;
                Matrix4f bd = MobModels.mcPart(mr, 0f, 21f, 0f).rotateY(wag * 0.25f);
                if ((m.variant & 1) == 0) {
                    MobModels.mcBox(ren, bd, -1f, -1.5f, -3f, 2, 3, 6, 0, 0, 32, 32);
                    MobModels.mcCardX(ren, bd, 0f, -2.5f, -3f, 1f, 4f, 17, 3, 21, 4, 32, 32);
                    MobModels.mcCardY(ren, bd, 1f, 1f, -1f, 2f, 2f, 2, 12, 4, 14, 32, 32);
                    MobModels.mcCardY(ren, bd, -3f, 1f, -1f, 2f, 2f, 2, 16, 4, 18, 32, 32);
                    Matrix4f tail = MobModels.mcPart(bd, 0f, 0f, 3f).rotateY(wag * 1.6f);
                    MobModels.mcCardX(ren, tail, 0f, -1.5f, 0f, 3f, 3f, 28, 0, 31, 3, 32, 32);
                } else {
                    MobModels.mcBox(ren, bd, -1f, -3f, -3f, 2, 6, 6, 0, 20, 32, 32);
                    MobModels.mcCardX(ren, bd, 0f, -5f, -2f, 2f, 4f, 21, 19, 24, 21, 32, 32);
                    MobModels.mcCardX(ren, bd, 0f, 3f, -2f, 2f, 4f, 22, 27, 25, 28, 32, 32);
                    MobModels.mcCardY(ren, bd, 1f, 2f, -1f, 2f, 2f, 2, 12, 4, 14, 32, 32);
                    MobModels.mcCardY(ren, bd, -3f, 2f, -1f, 2f, 2f, 2, 16, 4, 18, 32, 32);
                    Matrix4f tail = MobModels.mcPart(bd, 0f, 0f, 3f).rotateY(wag * 1.6f);
                    MobModels.mcCardX(ren, tail, 0f, -3f, 0f, 6f, 3f, 24, 22, 26, 26, 32, 32);
                }
                return true;
            }
            case Entities.MOB_PUFFERFISH -> {
                Matrix4f bd = MobModels.mcPart(mr, 0f, 22f, 0f);
                float finFlap = (float) Math.sin(wing * 1.6f) * 0.28f;
                if (m.puffStage >= 2 || m.stateFlag || m.aggroTimer > 0) {
                    Matrix4f big = MobModels.mcPart(mr, 0f, 20f, 0f);
                    MobModels.mcBox(ren, big, -4f, -4f, -4f, 8, 8, 8, 0, 0, 32, 32);
                    MobModels.mcCardY(ren, MobModels.mcPart(big, 4f, -1f, -1f).rotateZ(finFlap), 0f, 0f, -1f, 2f, 2f, 26, 0, 28, 2, 32, 32);
                    MobModels.mcCardY(ren, MobModels.mcPart(big, -4f, -1f, -1f).rotateZ(-finFlap), -2f, 0f, -1f, 2f, 2f, 26, 3, 28, 5, 32, 32);
                    MobModels.mcCardZ(ren, big, -4f, -5f, -4.1f, 8f, 1f, 15, 17, 23, 18, 32, 32);
                    MobModels.mcCardZ(ren, big, -4f, 4f, -4.1f, 8f, 1f, 15, 20, 23, 21, 32, 32);
                    MobModels.mcCardZ(ren, big, -4f, -5f, 4.1f, 8f, 1f, 15, 17, 23, 18, 32, 32);
                    MobModels.mcCardZ(ren, big, -4f, 4f, 4.1f, 8f, 1f, 15, 20, 23, 21, 32, 32);
                } else if (m.puffStage == 1) {
                    Matrix4f med = MobModels.mcPart(mr, 0f, 21.5f, 0f);
                    MobModels.mcBox(ren, med, -2.5f, -2.5f, -2.5f, 5, 5, 5, 12, 22, 32, 32);
                    MobModels.mcCardY(ren, MobModels.mcPart(med, 2.5f, 0f, -1f).rotateZ(finFlap), 0f, 0f, -1f, 2f, 2f, 26, 0, 28, 2, 32, 32);
                    MobModels.mcCardY(ren, MobModels.mcPart(med, -2.5f, 0f, -1f).rotateZ(-finFlap), -2f, 0f, -1f, 2f, 2f, 26, 3, 28, 5, 32, 32);
                } else {
                    MobModels.mcBox(ren, bd, -1.5f, 0f, -1.5f, 3, 2, 3, 0, 27, 32, 32);
                    MobModels.mcBox(ren, bd, 0.5f, -1f, -1.5f, 1, 1, 1, 28, 6, 32, 32);
                    MobModels.mcBox(ren, bd, -1.5f, -1f, -1.5f, 1, 1, 1, 24, 6, 32, 32);
                    MobModels.mcCardY(ren, MobModels.mcPart(bd, 1.5f, 1f, 0f).rotateZ(finFlap), 0f, 0f, -1f, 2f, 2f, 26, 0, 28, 2, 32, 32);
                    MobModels.mcCardY(ren, MobModels.mcPart(bd, -1.5f, 1f, 0f).rotateZ(-finFlap), -2f, 0f, -1f, 2f, 2f, 26, 3, 28, 5, 32, 32);
                    MobModels.mcCardX(ren, MobModels.mcPart(bd, 0f, 0.5f, 1.5f).rotateY(finFlap), 0f, -1f, 0f, 2f, 3f, 0, 0, 3, 4, 32, 32);
                }
                return true;
            }
            case Entities.MOB_TADPOLE -> {
                float wag = (float) Math.sin(wing * 1.9f) * 0.35f;
                Matrix4f bd = MobModels.mcPart(mr, 0f, 22f, 0f).rotateY(wag * 0.25f);
                MobModels.mcBox(ren, bd, -1.5f, -1f, -1.5f, 3, 2, 3, 0, 0, 16, 16);
                Matrix4f tail = MobModels.mcPart(bd, 0f, 0f, 1.5f).rotateY(wag * 1.5f);
                MobModels.mcCardX(ren, tail, 0f, -1f, 0f, 2f, 7f, 0, 7, 7, 9, 16, 16);
                return true;
            }
            case Entities.MOB_SQUID, Entities.MOB_GLOW_SQUID -> {
                boolean onLand = !m.inWater;
                float pulse = onLand
                        ? (0.02f + 0.04f * (float) (0.5 + 0.5 * Math.sin(age * 0.45f)))
                        : (0.22f + 0.35f * (float) (0.5 + 0.5 * Math.sin(wing * 0.8f)));
                Matrix4f sq = onLand
                        ? MobModels.mcPart(mr, 0f, 17.5f, 0f).rotateX(-PI * 0.5f)
                        : MobModels.mcPart(mr, 0f, 12f, 0f);
                MobModels.mcBox(ren, sq, -6f, -8f, -6f, 12, 16, 12, 0, 0, 64, 32);
                for (int i = 0; i < 8; i++) {
                    float a = i * (PI * 2f / 8f);
                    float rad = onLand ? 4.2f : 5.0f;
                    float tx = (float) Math.sin(a) * rad;
                    float tz = (float) Math.cos(a) * rad;
                    float flop = onLand ? (float) Math.sin(age * 0.55f + i * 1.1f) * 0.04f : (i % 2) * 0.08f;
                    Matrix4f ten = MobModels.mcPart(sq, tx, 8f, tz).rotateY(a).rotateX(-pulse - flop);
                    MobModels.mcBox(ren, ten, -1f, 0f, -1f, 2, 14, 2, 48, 0, 64, 32);
                }
                return true;
            }
            case Entities.MOB_GUARDIAN, Entities.MOB_ELDER_GUARDIAN -> {
                float scale = (m.type == Entities.MOB_ELDER_GUARDIAN) ? 2.15f : 1.0f;
                float wag = (float) Math.sin(wing * 1.3f) * 0.25f;
                float spikeOut = 0.55f + 0.35f * (float) Math.sin(age * 0.12f);
                Matrix4f gr = new Matrix4f(root).scale(scale).translate(0f, 24f * PX, 0f);
                Matrix4f head = MobModels.mcPart(gr, 0f, 16f, 0f).rotateX(hPitch * 0.5f).rotateY(-hYaw * 0.5f);
                MobModels.mcBox(ren, head, -6f, -6f, -8f, 12, 12, 16, 0, 0, 64, 64);
                MobModels.mcBox(ren, head, -8f, -6f, -6f, 2, 12, 12, 0, 28, 64, 64);
                MobModels.mcBoxM(ren, head, 6f, -6f, -6f, 2, 12, 12, 0, 28, 64, 64, true);
                MobModels.mcBox(ren, head, -6f, -8f, -6f, 12, 2, 12, 16, 40, 64, 64);
                MobModels.mcBox(ren, head, -6f, 6f, -6f, 12, 2, 12, 16, 40, 64, 64);
                Matrix4f eye = MobModels.mcPart(head, -hYaw * 1.2f, hPitch * 1.2f, -8.25f);
                MobModels.mcBox(ren, eye, -1f, -1f, 0f, 2, 2, 1, 8, 0, 64, 64);

                float[] sx = {0f, 0f, 0f, 0f, 1f, -1f, 1f, -1f, 1f, -1f, 1f, -1f};
                float[] sy = {1f, -1f, 1f, -1f, 0f, 0f, 0f, 0f, 1f, 1f, -1f, -1f};
                float[] sz = {1f, 1f, -1f, -1f, 1f, 1f, -1f, -1f, 0f, 0f, 0f, 0f};
                for (int i = 0; i < 12; i++) {
                    float len = 1f / (float) Math.sqrt(sx[i] * sx[i] + sy[i] * sy[i] + sz[i] * sz[i]);
                    float nx = sx[i] * len, ny = sy[i] * len, nz = sz[i] * len;
                    float rDist = 7.6f + spikeOut * 2.5f;
                    Matrix4f sp = MobModels.mcPart(head, nx * rDist, ny * rDist, nz * rDist);
                    sp.rotateY((float) Math.atan2(nx, nz));
                    sp.rotateX(-(float) Math.atan2(Math.hypot(nx, nz), ny));
                    MobModels.mcBox(ren, sp, -1f, -4.5f, -1f, 2, 9, 2, 0, 0, 64, 64);
                }
                Matrix4f t1 = MobModels.mcPart(head, 0f, 0f, 8f).rotateY(wag);
                MobModels.mcBox(ren, t1, -2f, -2f, 0f, 4, 4, 8, 40, 0, 64, 64);
                Matrix4f t2 = MobModels.mcPart(t1, 0f, 0f, 8f).rotateY(wag * 1.3f);
                MobModels.mcBox(ren, t2, -1.5f, -1.5f, 0f, 3, 3, 7, 0, 54, 64, 64);
                Matrix4f t3 = MobModels.mcPart(t2, 0f, 0f, 7f).rotateY(wag * 1.5f);
                MobModels.mcBox(ren, t3, -1f, -1f, 0f, 2, 2, 6, 41, 32, 64, 64);
                MobModels.mcCardX(ren, t3, 0f, -4.5f, 5f, 9f, 9f, 25, 28, 34, 37, 64, 64);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    static Matrix4f headMat(Matrix4f root, float px, float py, float pz, float hYaw, float hPitch) {
        return MobModels.mcPart(root, px, py, pz).rotateY(-hYaw).rotateX(hPitch);
    }

    static void emitQuadLegs(Renderer ren, Matrix4f root, float xOff, float yTop, float zF, float zB,
                             float ox, float oy, float oz, int pw, int ph, int pd, int u, int v, int tw, int th, float swing) {
        Matrix4f rf = MobModels.mcPart(root, xOff, yTop, zF).rotateX(swing);
        Matrix4f lf = MobModels.mcPart(root, -xOff, yTop, zF).rotateX(-swing);
        Matrix4f rh = MobModels.mcPart(root, xOff, yTop, zB).rotateX(-swing);
        Matrix4f lh = MobModels.mcPart(root, -xOff, yTop, zB).rotateX(swing);
        MobModels.mcBox(ren, rf, ox, oy, oz, pw, ph, pd, u, v, tw, th);
        MobModels.mcBoxM(ren, lf, ox, oy, oz, pw, ph, pd, u, v, tw, th, true);
        MobModels.mcBox(ren, rh, ox, oy, oz, pw, ph, pd, u, v, tw, th);
        MobModels.mcBoxM(ren, lh, ox, oy, oz, pw, ph, pd, u, v, tw, th, true);
    }
}
