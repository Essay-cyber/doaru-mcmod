package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.ProserpinaRitualEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * 魔神普洛塞庇娜双形态终极仪式渲染器：
 * - MODE_SPRING (0)【春之女神】：以施法点为中心缓缓升起的红绿色魔法阵，3 秒后向地面释放翠绿绯红光束；
 * - MODE_STYX (1)【冥河女神 · 神罚·春逝】：
 *   · 0~60t：头顶 13 格高空展开蓝白色魔法阵 + 阵心旋转 3D 精确正二十面体；
 *   · 65~135t：16 柱冰刺顶端同时发射冰蓝炽白光束汇聚到正二十面体上，正二十面体高速狂转膨胀；
 *   · 135~205t：正二十面体剧烈爆炸！20 块冰晶三角面四散崩飞 + 超巨型冰白冲击波光环席卷天地！
 */
public class ProserpinaRitualRenderer extends EntityRenderer<ProserpinaRitualEntity, EntityHolderRenderState<ProserpinaRitualEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    private static final float PHI = (float) ((1.0 + Math.sqrt(5.0)) / 2.0);
    private static final float INV_LEN = (float) (1.0 / Math.sqrt(1.0 + PHI * PHI));
    private static final float A = 1.0f * INV_LEN;
    private static final float B = PHI * INV_LEN;

    private static final float[][] ICO_VERTS = {
            {-A,  B, 0}, { A,  B, 0}, {-A, -B, 0}, { A, -B, 0},
            { 0, -A,  B}, { 0,  A,  B}, { 0, -A, -B}, { 0,  A, -B},
            { B,  0, -A}, { B,  0,  A}, {-B,  0, -A}, {-B,  0,  A}
    };

    private static final int[][] ICO_FACES = {
            {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
            {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
            {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
            {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
    };

    public ProserpinaRitualRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<ProserpinaRitualEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(ProserpinaRitualEntity entity, EntityHolderRenderState<ProserpinaRitualEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<ProserpinaRitualEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        ProserpinaRitualEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float age = entity.getRitualAge() + tickDelta;
        int mode = entity.getRitualMode();
        float t = age / 20.0f;
        float maxLife = (mode == ProserpinaRitualEntity.MODE_SPRING) ? 145.0f : ProserpinaRitualEntity.MAX_LIFETIME;
        float fadeIn = Math.min(1.0f, age / 15.0f);
        float fadeOut = age > (maxLife - 20.0f) ? Math.max(0.0f, (maxLife - age) / 20.0f) : 1.0f;
        float alpha = fadeIn * fadeOut;
        if (alpha <= 0.01f) return;

        float expand = Math.min(1.0f, age / 35.0f);

        matrices.pushPose();
        if (mode == ProserpinaRitualEntity.MODE_SPRING) {
            float liftY = 0.25f + Math.min(8.5f, (age / 60.0f) * 8.5f);
            float radius = 15.5f * expand;

            matrices.pushPose();
            matrices.translate(0.0, liftY, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.SPRING, radius, t, alpha);
            drawRedGreenSpringCircle(matrices, vertexConsumers, radius * 0.78f, -t * 0.9f, alpha * 0.85f);
            matrices.popPose();

            if (age >= ProserpinaRitualEntity.TRIGGER_TICK) {
                float beamProg = Math.min(1.0f, (age - ProserpinaRitualEntity.TRIGGER_TICK) / 10.0f);
                float groundY = Math.min(0.0f, entity.getGroundOffsetY());
                float bottomY = liftY + (groundY - liftY) * beamProg;
                drawColoredBeam(matrices, vertexConsumers, 0, liftY, 0, 0, bottomY, 0,
                        2.8f, 0.22f, 0.95f, 0.45f, 1.0f, 0.35f, 0.45f, alpha * 0.85f);
                // 光柱击中地面后，在地面绽放希腊铭文春之苏生大阵与翠绿光墙冲击波
                if (beamProg >= 0.95f) {
                    float impactProg = Math.min(1.0f, (age - ProserpinaRitualEntity.TRIGGER_TICK - 9.0f) / 38.0f);
                    matrices.pushPose();
                    matrices.translate(0.0, groundY + 0.15, 0.0);
                    UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.SPRING,
                            8.0f + impactProg * 22.0f, -t * 1.3f, alpha * (1.0f - impactProg * 0.45f));
                    UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.SPRING, impactProg, 42.0f, alpha);
                    if (VfxConfig.isEnhanced()) {
                        UltimateFx.drawConcentricArcs(matrices, vertexConsumers, 0.25f, 10.0f + impactProg * 20.0f, 0.55f,
                                6, 0.52f, t * 1.2f, 1.0f, 0.42f, 0.58f, alpha * (1.0f - impactProg * 0.35f));
                        UltimateFx.drawRisingRunicPillars(matrices, vertexConsumers, 12.0f + impactProg * 14.0f,
                                9.5f, 14, t * 1.1f, 0.36f, 0.96f, 0.56f, alpha * 0.78f);
                    }
                    matrices.popPose();
                }
            }
        } else {
            // === 【冥河女神 · 神罚·春逝】：地面冥河希腊铭文冰阵 + 头顶 60 格苍穹十芒冰阵 ===
            float skyY = 60.0f;
            float radius = 34.0f * expand;

            // 地面呼应苍穹的冥河希腊铭文冰阵（半径 24 格）+ 冰封与爆裂两次冲击波光墙
            matrices.pushPose();
            matrices.translate(0.0, 0.16, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.STYX, 24.0f * expand, -t * 0.85f, alpha * 0.92f);
            if (age >= ProserpinaRitualEntity.TRIGGER_TICK && age < ProserpinaRitualEntity.TRIGGER_TICK + 40) {
                UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.STYX,
                        (age - ProserpinaRitualEntity.TRIGGER_TICK) / 40.0f, 64.0f, alpha * 0.9f);
            }
            if (age >= ProserpinaRitualEntity.EXPLODE_TICK) {
                UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.STYX,
                        Math.min(1.0f, (age - ProserpinaRitualEntity.EXPLODE_TICK) / 55.0f), 85.0f, fadeOut);
            }
            matrices.popPose();

            // 1. 16 柱冰刺顶端 → 正二十面体中心的汇聚冰蓝白光束（65~138t）
            if (age >= ProserpinaRitualEntity.BEAM_START_TICK && age <= ProserpinaRitualEntity.EXPLODE_TICK + 6) {
                float beamProg = Math.min(1.0f, (age - ProserpinaRitualEntity.BEAM_START_TICK) / 14.0f);
                float beamFade = (age > ProserpinaRitualEntity.EXPLODE_TICK)
                        ? Math.max(0.0f, (ProserpinaRitualEntity.EXPLODE_TICK + 6 - age) / 6.0f)
                        : 1.0f;
                CompoundTag root = entity.getSpikeTipsNbt();
                if (root != null && root.contains("Tips", Tag.TAG_LIST)) {
                    ListTag list = root.getList("Tips", Tag.TAG_COMPOUND);
                    for (int i = 0; i < list.size(); i++) {
                        CompoundTag pt = list.getCompound(i);
                        float sx = pt.getFloat("dx");
                        float sy = pt.getFloat("dy");
                        float sz = pt.getFloat("dz");
                        float ex = sx + (0.0f - sx) * beamProg;
                        float ey = sy + (skyY - sy) * beamProg;
                        float ez = sz + (0.0f - sz) * beamProg;
                        drawIceConvergeBeam(matrices, vertexConsumers, sx, sy, sz, ex, ey, ez, 0.75f, beamFade * alpha);
                        if (VfxConfig.isEnhanced()) {
                            float mx = sx + (ex - sx) * 0.5f;
                            float my = sy + (ey - sy) * 0.5f;
                            float mz = sz + (ez - sz) * 0.5f;
                            matrices.pushPose();
                            matrices.translate(mx, my, mz);
                            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, 2.2f + (float) Math.sin(t * 8.0f + i) * 0.6f, 0.22f,
                                    0.62f, 0.92f, 1.0f, beamFade * alpha * 0.85f);
                            matrices.popPose();
                        }
                    }
                }
            }

            // 2. 头顶 13 格高空：蓝白色魔法阵 + 正二十面体（爆炸前完整聚能，爆炸后碎裂扩张！）
            matrices.pushPose();
            matrices.translate(0.0, skyY, 0.0);

            if (age < ProserpinaRitualEntity.EXPLODE_TICK) {
                // 60 格苍穹：希腊铭文十芒冰晶大阵 + 蓝白色雪花冰霜内阵
                UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.STYX, radius, t * 0.95f, alpha * 0.96f);
                MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, radius * 0.72f, -t * 1.1f, alpha * 0.9f, 2);
                drawBlueWhiteOuterRing(matrices, vertexConsumers, radius * 1.08f, -t * 0.7f, alpha * 0.9f);

                // 聚能阶段（65~135t）正二十面体加速自转并急剧膨胀充能，外围环绕三轴冰晶星盘陀螺仪
                float chargeRatio = Math.max(0.0f, (age - ProserpinaRitualEntity.BEAM_START_TICK) / 70.0f);
                float speedBoost = 1.0f + chargeRatio * 4.5f;
                float icoScale = (6.2f * expand) * (1.0f + chargeRatio * 1.15f);

                UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, UltimateFx.STYX,
                        icoScale * 2.15f, t * speedBoost, alpha * 0.88f);

                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(t * 36.0f * speedBoost));
                matrices.mulPose(Axis.XP.rotationDegrees(t * 24.0f * speedBoost));
                matrices.mulPose(Axis.ZP.rotationDegrees(t * 16.0f * speedBoost));
                drawIcosahedron(matrices, vertexConsumers, icoScale, 0.0f, alpha);
                matrices.popPose();
            } else {
                // === 135t 起：正二十面体剧烈爆炸！20 块三角晶面四散崩飞 + 超巨型冰晶冲击波扩散 ===
                float expProg = Math.min(1.0f, (age - ProserpinaRitualEntity.EXPLODE_TICK) / 55.0f);
                float eased = 1.0f - (1.0f - expProg) * (1.0f - expProg);
                float expAlpha = (1.0f - expProg) * fadeOut;

                // 20 块冰晶面沿法线方向炸裂飞散
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(t * 120.0f));
                drawIcosahedron(matrices, vertexConsumers, 7.5f, eased * 38.0f, expAlpha);
                matrices.popPose();

                // 中心炽白冰星耀爆 + 三组正交冰蓝白冲击波环急剧扩张
                MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                        6.0f + eased * 14.0f, 18.0f + eased * 36.0f, t * 3.0f, expAlpha);
                float waveR = 12.0f + eased * 68.0f;
                drawBlueWhiteOuterRing(matrices, vertexConsumers, waveR, t * 2.0f, expAlpha);

                matrices.pushPose();
                matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
                drawBlueWhiteOuterRing(matrices, vertexConsumers, waveR * 0.85f, -t * 2.2f, expAlpha * 0.85f);
                matrices.popPose();

                matrices.pushPose();
                matrices.mulPose(Axis.ZP.rotationDegrees(90.0f));
                drawBlueWhiteOuterRing(matrices, vertexConsumers, waveR * 0.85f, t * 2.2f, expAlpha * 0.85f);
                matrices.popPose();

                if (VfxConfig.isEnhanced()) {
                    UltimateFx.drawChromaticShockDome(matrices, vertexConsumers, UltimateFx.STYX, expProg, 62.0f, expAlpha * 0.85f);
                }
            }

            matrices.popPose();
        }
        matrices.popPose();
    }

    private static void drawIceConvergeBeam(PoseStack matrices, MultiBufferSource consumers,
                                            float x0, float y0, float z0, float x1, float y1, float z1,
                                            float radius, float alpha) {
        if (alpha <= 0.01f) return;
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();
        // 外层冰蓝 + 内层纯白炽核
        drawBeamPlanes3D(vc, mat, x0, y0, z0, x1, y1, z1, radius * 1.4f, 0.35f, 0.82f, 1.0f, 0.45f * alpha);
        drawBeamPlanes3D(vc, mat, x0, y0, z0, x1, y1, z1, radius * 0.55f, 0.94f, 0.99f, 1.0f, 0.95f * alpha);
    }

    private static void drawBeamPlanes3D(VertexConsumer vc, Matrix4f mat,
                                         float x0, float y0, float z0, float x1, float y1, float z1,
                                         float hw, float r, float g, float b, float a) {
        quad(vc, mat, x0, y0 - hw, z0, x0, y0 + hw, z0, x1, y1 + hw, z1, x1, y1 - hw, z1, r, g, b, a);
        quad(vc, mat, x0 - hw, y0, z0, x0 + hw, y0, z0, x1 + hw, y1, z1, x1 - hw, y1, z1, r, g, b, a);
        quad(vc, mat, x0, y0, z0 - hw, x0, y0, z0 + hw, x1, y1, z1 + hw, x1, y1, z1 - hw, r, g, b, a);
    }

    private static void drawRedGreenSpringCircle(PoseStack matrices, MultiBufferSource consumers,
                                                 float radius, float t, float alpha) {
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(t * 20.0f));
        Matrix4f m1 = matrices.last().pose();
        drawRing(vc, m1, radius * 0.94f, radius, 64, 0.18f, 0.95f, 0.42f, alpha * 0.95f);
        drawRing(vc, m1, radius * 0.78f, radius * 0.82f, 64, 0.98f, 0.25f, 0.38f, alpha * 0.85f);
        for (int i = 0; i < 12; i++) {
            float a = (float) (i * Math.PI * 2.0 / 12.0);
            boolean red = (i % 2 == 0);
            drawRibbon(vc, m1,
                    Mth.cos(a) * radius * 0.78f, Mth.sin(a) * radius * 0.78f,
                    Mth.cos(a) * radius * 1.06f, Mth.sin(a) * radius * 1.06f,
                    radius * 0.025f, red ? 1.0f : 0.25f, red ? 0.30f : 0.98f, red ? 0.42f : 0.50f, alpha * 0.9f);
        }
        matrices.popPose();

        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-t * 32.0f));
        Matrix4f m2 = matrices.last().pose();
        drawTriangle(vc, m2, radius * 0.74f, 0.0f, radius * 0.024f, 1.0f, 0.28f, 0.40f, alpha * 0.92f);
        drawTriangle(vc, m2, radius * 0.74f, (float) (Math.PI / 3.0), radius * 0.024f, 0.22f, 0.98f, 0.48f, alpha * 0.92f);
        drawRing(vc, m2, radius * 0.28f, radius * 0.33f, 36, 0.95f, 0.98f, 0.85f, alpha * 0.85f);
        matrices.popPose();
    }

    private static void drawBlueWhiteOuterRing(PoseStack matrices, MultiBufferSource consumers,
                                               float radius, float t, float alpha) {
        if (alpha <= 0.01f) return;
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(t * 18.0f));
        Matrix4f m = matrices.last().pose();
        drawRing(vc, m, radius * 0.96f, radius, 64, 0.92f, 0.98f, 1.0f, alpha * 0.95f);
        drawRing(vc, m, radius * 0.88f, radius * 0.91f, 64, 0.38f, 0.82f, 1.0f, alpha * 0.85f);
        matrices.popPose();
    }

    /**
     * 绘制精确 3D 正二十面体（explodeOffset > 0 时，20 块三角晶面沿中心法线方向炸裂四散飞出！）。
     */
    private static void drawIcosahedron(PoseStack matrices, MultiBufferSource consumers,
                                        float scale, float explodeOffset, float alpha) {
        if (alpha <= 0.01f) return;
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();

        for (int i = 0; i < ICO_FACES.length; i++) {
            float[] v0 = ICO_VERTS[ICO_FACES[i][0]];
            float[] v1 = ICO_VERTS[ICO_FACES[i][1]];
            float[] v2 = ICO_VERTS[ICO_FACES[i][2]];

            // 计算该三角面的朝外中心向量用于炸裂飞散
            float nx = (v0[0] + v1[0] + v2[0]) / 3.0f;
            float ny = (v0[1] + v1[1] + v2[1]) / 3.0f;
            float nz = (v0[2] + v1[2] + v2[2]) / 3.0f;
            float ox = nx * explodeOffset;
            float oy = ny * explodeOffset;
            float oz = nz * explodeOffset;

            float shade = (i % 2 == 0) ? 0.95f : 0.75f;
            float r = 0.55f * shade, g = 0.88f * shade, b = 1.0f, a = 0.42f * alpha;
            triDoubleSided(vc, mat,
                    v0[0] * scale + ox, v0[1] * scale + oy, v0[2] * scale + oz,
                    v1[0] * scale + ox, v1[1] * scale + oy, v1[2] * scale + oz,
                    v2[0] * scale + ox, v2[1] * scale + oy, v2[2] * scale + oz,
                    r, g, b, a);

            float edgeW = scale * 0.032f;
            drawEdge(vc, mat, v0, v1, scale, ox, oy, oz, edgeW, 0.95f, 0.99f, 1.0f, 0.92f * alpha);
            drawEdge(vc, mat, v1, v2, scale, ox, oy, oz, edgeW, 0.95f, 0.99f, 1.0f, 0.92f * alpha);
            drawEdge(vc, mat, v2, v0, scale, ox, oy, oz, edgeW, 0.95f, 0.99f, 1.0f, 0.92f * alpha);
        }
    }

    private static void drawEdge(VertexConsumer vc, Matrix4f mat, float[] p0, float[] p1, float s,
                                 float ox, float oy, float oz, float hw,
                                 float r, float g, float b, float a) {
        float x0 = p0[0] * s + ox, y0 = p0[1] * s + oy, z0 = p0[2] * s + oz;
        float x1 = p1[0] * s + ox, y1 = p1[1] * s + oy, z1 = p1[2] * s + oz;
        quad(vc, mat, x0, y0 - hw, z0, x0, y0 + hw, z0, x1, y1 + hw, z1, x1, y1 - hw, z1, r, g, b, a);
        quad(vc, mat, x0 - hw, y0, z0, x0 + hw, y0, z0, x1 + hw, y1, z1, x1 - hw, y1, z1, r, g, b, a);
    }

    private static void drawColoredBeam(PoseStack matrices, MultiBufferSource consumers,
                                        float x0, float y0, float z0, float x1, float y1, float z1,
                                        float radius, float r1, float g1, float b1,
                                        float r2, float g2, float b2, float alpha) {
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();
        drawBeamPlanes(vc, mat, x0, y0, z0, x1, y1, z1, radius, r1, g1, b1, alpha * 0.45f);
        drawBeamPlanes(vc, mat, x0, y0, z0, x1, y1, z1, radius * 0.55f, r2, g2, b2, alpha * 0.65f);
        drawBeamPlanes(vc, mat, x0, y0, z0, x1, y1, z1, radius * 0.25f, 1.0f, 1.0f, 0.95f, alpha * 0.9f);
    }

    private static void drawBeamPlanes(VertexConsumer vc, Matrix4f mat,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       float hw, float r, float g, float b, float a) {
        quad(vc, mat, x0 - hw, y0, z0, x0 + hw, y0, z0, x1 + hw, y1, z1, x1 - hw, y1, z1, r, g, b, a);
        quad(vc, mat, x0, y0, z0 - hw, x0, y0, z0 + hw, x1, y1, z1 + hw, x1, y1, z1 - hw, r, g, b, a);
    }

    private static void drawRing(VertexConsumer vc, Matrix4f mat, float rIn, float rOut, int seg,
                                 float r, float g, float b, float a) {
        for (int i = 0; i < seg; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / seg);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / seg);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quad(vc, mat, c0 * rIn, 0, s0 * rIn, c0 * rOut, 0, s0 * rOut,
                    c1 * rOut, 0, s1 * rOut, c1 * rIn, 0, s1 * rIn, r, g, b, a);
        }
    }

    private static void drawTriangle(VertexConsumer vc, Matrix4f mat, float radius, float off, float thick,
                                     float r, float g, float b, float a) {
        for (int i = 0; i < 3; i++) {
            float a0 = off + (float) (i * Math.PI * 2.0 / 3.0);
            float a1 = off + (float) (((i + 1) % 3) * Math.PI * 2.0 / 3.0);
            drawRibbon(vc, mat, Mth.cos(a0) * radius, Mth.sin(a0) * radius,
                    Mth.cos(a1) * radius, Mth.sin(a1) * radius, thick, r, g, b, a);
        }
    }

    private static void drawRibbon(VertexConsumer vc, Matrix4f mat, float x0, float z0, float x1, float z1,
                                   float hw, float r, float g, float b, float a) {
        float dx = x1 - x0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1e-5f) return;
        float nx = -dz / len * hw, nz = dx / len * hw;
        quad(vc, mat, x0 - nx, 0, z0 - nz, x0 + nx, 0, z0 + nz, x1 + nx, 0, z1 + nz, x1 - nx, 0, z1 - nz, r, g, b, a);
    }

    private static void triDoubleSided(VertexConsumer vc, Matrix4f mat,
                                       float x0, float y0, float z0,
                                       float x1, float y1, float z1,
                                       float x2, float y2, float z2,
                                       float r, float g, float b, float a) {
        quad(vc, mat, x0, y0, z0, x1, y1, z1, x2, y2, z2, x2, y2, z2, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);

        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
    }

    @Override
    public boolean shouldRender(ProserpinaRitualEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
