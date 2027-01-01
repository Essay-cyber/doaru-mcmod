package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.NephthysRitualEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * 埃及神话魔神 · 奈芙蒂斯终极仪式 3D 渲染器（「泣女终焉 · 尼罗河大潮与万千殉葬者」）：
 * - 地面与高空（+18 格）双层古埃及黄金-尼罗蓝象形魔法阵；
 * - 中心高空悬浮自转 3D 黄金倒金字塔；
 * - 4 道环绕攀升的螺旋白色圣绷带光带；
 * - 触发后 360° 席卷天地的尼罗河巨型水潮双层光环！
 */
public class NephthysRitualRenderer extends EntityRenderer<NephthysRitualEntity, EntityHolderRenderState<NephthysRitualEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public NephthysRitualRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<NephthysRitualEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(NephthysRitualEntity entity, EntityHolderRenderState<NephthysRitualEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<NephthysRitualEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        NephthysRitualEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float age = entity.getRitualAge() + tickDelta;
        float t = age / 20.0f;
        float fadeIn = Math.min(1.0f, age / 14.0f);
        float fadeOut = age > NephthysRitualEntity.MAX_LIFETIME - 22.0f
                ? Math.max(0.0f, (NephthysRitualEntity.MAX_LIFETIME - age) / 22.0f)
                : 1.0f;
        float alpha = fadeIn * fadeOut;
        if (alpha <= 0.01f) return;

        float expand = Math.min(1.0f, age / 30.0f);

        matrices.pushPose();

        // 1. 地面古埃及安卡铭文与黄金-尼罗蓝象形大阵（扩大至 22 格）
        matrices.pushPose();
        matrices.translate(0.0, 0.25, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.EGYPTIAN, 22.0f * expand, t, alpha);
        drawEgyptianMagicCircle(matrices, vertexConsumers, 15.5f * expand, -t * 0.85f, alpha * 0.88f);
        matrices.popPose();

        // 2. 高空（+18 格）天穹安卡象形法阵 + 旋转 3D 黄金倒金字塔
        float skyY = 18.0f;
        matrices.pushPose();
        matrices.translate(0.0, skyY, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.EGYPTIAN, 16.0f * expand, -t * 1.15f, alpha * 0.92f);
        drawEgyptianMagicCircle(matrices, vertexConsumers, 11.5f * expand, t * 0.9f, alpha * 0.85f);

        // 悬浮倒金字塔（尖端朝下）
        matrices.pushPose();
        matrices.translate(0.0, -3.5 + Math.sin(t * 2.2) * 0.45, 0.0);
        matrices.mulPose(Axis.YP.rotationDegrees(t * 48.0f));
        float pyrScale = 4.2f * expand;
        if (age >= NephthysRitualEntity.TRIGGER_TICK) {
            float pulse = Math.min(1.0f, (age - NephthysRitualEntity.TRIGGER_TICK) / 20.0f);
            pyrScale *= (1.0f + pulse * 0.35f);
        }
        drawInvertedPyramid(matrices, vertexConsumers, pyrScale, alpha);
        if (VfxConfig.isEnhanced()) {
            UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, UltimateFx.EGYPTIAN, pyrScale * 1.95f, t * 1.25f, alpha * 0.88f);
        }
        matrices.popPose();
        matrices.popPose();

        // 3. 圣绷带光带（标准 4 股 / 增强 8 股交错螺旋）
        drawSpiralBandages(matrices, vertexConsumers, 9.5f * expand, skyY, t, alpha * 0.82f);
        if (VfxConfig.isEnhanced()) {
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(45.0f));
            drawSpiralBandages(matrices, vertexConsumers, 12.2f * expand, skyY, -t * 1.15f, alpha * 0.65f);
            matrices.popPose();
        }

        // 4. 触发后（age >= 50t）：3D 爆炸冲击球体 + 三轴冲击波 + 360° 席卷天地的尼罗河水潮光环
        if (age >= NephthysRitualEntity.TRIGGER_TICK) {
            float since = age - NephthysRitualEntity.TRIGGER_TICK;
            float waveProg = Math.min(1.0f, since / 48.0f);
            float waveAlpha = alpha * (1.0f - waveProg * 0.65f);
            float waveR = 6.0f + waveProg * 72.0f;

            // 爆发前 36 ticks：极速膨胀的双层 3D 爆炸光球 + 倾斜交叉冲击波环
            if (since < 36.0f) {
                float expProg = since / 36.0f;
                float expAlpha = alpha * (1.0f - expProg * expProg);
                float outerR = 3.0f + (float) Math.pow(expProg, 0.55) * 34.0f;
                float innerR = 2.0f + (float) Math.pow(expProg, 0.6) * 20.0f;

                matrices.pushPose();
                matrices.translate(0.0, 4.5, 0.0);
                // 外层：尼罗碧蓝爆炸能量球
                drawExplosionSphere(matrices, vertexConsumers, outerR, 0.08f, 0.80f, 0.98f, expAlpha * 0.45f);
                // 内层：炽金白爆心球
                drawExplosionSphere(matrices, vertexConsumers, innerR, 1.00f, 0.92f, 0.62f, expAlpha * 0.68f);

                // 倾斜交叉冲击波光环
                matrices.pushPose();
                matrices.mulPose(Axis.XP.rotationDegrees(32.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(24.0f));
                drawFlatRing(matrices, vertexConsumers, 0.0f, outerR * 1.22f, 2.6f, 0.99f, 0.84f, 0.42f, expAlpha * 0.85f);
                matrices.popPose();

                matrices.pushPose();
                matrices.mulPose(Axis.XP.rotationDegrees(-35.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(-20.0f));
                drawFlatRing(matrices, vertexConsumers, 0.0f, outerR * 1.15f, 2.2f, 0.85f, 0.98f, 1.0f, expAlpha * 0.80f);
                matrices.popPose();
                matrices.popPose();
            }

            // 外圈尼罗河水刃巨浪环 + 高耸洪流冲击波光墙
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.EGYPTIAN, waveProg, 78.0f, alpha);
            drawFlatRing(matrices, vertexConsumers, 0.6f, waveR, 3.4f, 0.06f, 0.78f, 0.96f, waveAlpha * 0.85f);
            drawFlatRing(matrices, vertexConsumers, 1.8f, waveR * 0.85f, 1.8f, 0.92f, 0.98f, 1.0f, waveAlpha * 0.75f);

            // 若泪之术式生效（脸部干燥），额外绽放高空翡翠-银蓝精神共鸣波纹
            if (entity.isTearsActive()) {
                drawFlatRing(matrices, vertexConsumers, skyY - 3.5f, 4.0f + waveProg * 48.0f, 1.6f,
                        0.34f, 0.94f, 0.77f, waveAlpha * 0.80f);
            }
        }

        matrices.popPose();
    }

    /**
     * 古埃及黄金-尼罗蓝象形魔法阵：双外金环 + 碧蓝八芒圣星 + 旋转内接四角神殿框。
     */
    private void drawEgyptianMagicCircle(PoseStack matrices, MultiBufferSource vcp,
                                         float radius, float timeSec, float alpha) {
        if (radius <= 0.1f) return;
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(timeSec * 22.0f));

        // 外双金环
        drawFlatRing(matrices, vcp, 0.0f, radius, 0.42f, 0.99f, 0.80f, 0.34f, alpha * 0.92f);
        drawFlatRing(matrices, vcp, 0.0f, radius * 0.88f, 0.25f, 0.08f, 0.82f, 0.92f, alpha * 0.85f);
        drawFlatRing(matrices, vcp, 0.0f, radius * 0.48f, 0.28f, 0.99f, 0.84f, 0.42f, alpha * 0.88f);

        // 两个交错 45° 的黄金/碧蓝正方形（组成古埃及八芒星阵）
        drawPolygonOutline(matrices, vcp, radius * 0.88f, 4, 0.0f, 0.28f, 0.99f, 0.80f, 0.34f, alpha * 0.90f);
        drawPolygonOutline(matrices, vcp, radius * 0.88f, 4, (float) (Math.PI / 4.0), 0.28f, 0.10f, 0.85f, 0.95f, alpha * 0.90f);

        // 内接反向旋转三角（金字塔基底象征）
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-timeSec * 45.0f));
        drawPolygonOutline(matrices, vcp, radius * 0.48f, 3, 0.0f, 0.24f, 0.96f, 0.97f, 1.0f, alpha * 0.88f);
        drawPolygonOutline(matrices, vcp, radius * 0.48f, 3, (float) Math.PI, 0.24f, 0.99f, 0.80f, 0.34f, alpha * 0.88f);
        matrices.popPose();

        matrices.popPose();
    }

    /**
     * 3D 黄金倒金字塔（底面在上，尖端朝下，含 4 个半透明流金三角面与 8 条炽亮金棱）。
     */
    private void drawInvertedPyramid(PoseStack matrices, MultiBufferSource vcp, float size, float alpha) {
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));

        float topY = size * 0.65f;
        float botY = -size * 0.95f;
        float h = size * 0.72f;

        float[][] top = {
                {-h, topY, -h},
                { h, topY, -h},
                { h, topY,  h},
                {-h, topY,  h}
        };
        float[] tip = {0, botY, 0};

        int r = 254, g = 202, b = 87;
        int af = (int) (alpha * 155);

        // 四个侧面三角（用退化四边形绘制，双面可见）
        for (int i = 0; i < 4; i++) {
            float[] p0 = top[i];
            float[] p1 = top[(i + 1) % 4];
            putTriAsQuad(vc, mat, p0, p1, tip, r, g, b, af);
            putTriAsQuad(vc, mat, p1, p0, tip, r, g, b, af);
        }
        // 顶盖面（尼罗碧蓝核心）
        putQuad(vc, mat,
                top[0][0], top[0][1], top[0][2],
                top[1][0], top[1][1], top[1][2],
                top[2][0], top[2][1], top[2][2],
                top[3][0], top[3][1], top[3][2],
                20, 210, 225, (int) (alpha * 170));
        putQuad(vc, mat,
                top[3][0], top[3][1], top[3][2],
                top[2][0], top[2][1], top[2][2],
                top[1][0], top[1][1], top[1][2],
                top[0][0], top[0][1], top[0][2],
                20, 210, 225, (int) (alpha * 170));
    }

    /**
     * 4 道盘旋升空的白色圣绷带光带（还原奈芙蒂斯常驻包帯意象）。
     */
    private void drawSpiralBandages(PoseStack matrices, MultiBufferSource vcp,
                                    float radius, float height, float timeSec, float alpha) {
        if (radius <= 0.2f) return;
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));

        int strands = 4;
        int steps = 36;
        float bandHalfH = 0.34f;
        int ai = (int) (alpha * 220);

        for (int s = 0; s < strands; s++) {
            float baseAngle = (float) (s * (Math.PI * 2.0 / strands)) + timeSec * 1.15f;
            for (int i = 0; i < steps; i++) {
                float f0 = (float) i / steps;
                float f1 = (float) (i + 1) / steps;
                float ang0 = baseAngle + f0 * (float) (Math.PI * 3.0);
                float ang1 = baseAngle + f1 * (float) (Math.PI * 3.0);
                float r0 = radius * (1.0f - f0 * 0.28f);
                float r1 = radius * (1.0f - f1 * 0.28f);
                float y0 = f0 * height;
                float y1 = f1 * height;

                float x0 = (float) Math.cos(ang0) * r0;
                float z0 = (float) Math.sin(ang0) * r0;
                float x1 = (float) Math.cos(ang1) * r1;
                float z1 = (float) Math.sin(ang1) * r1;

                // 双面丝带
                putQuad(vc, mat, x0, y0 - bandHalfH, z0, x1, y1 - bandHalfH, z1, x1, y1 + bandHalfH, z1, x0, y0 + bandHalfH, z0, 248, 250, 255, ai);
                putQuad(vc, mat, x0, y0 + bandHalfH, z0, x1, y1 + bandHalfH, z1, x1, y1 - bandHalfH, z1, x0, y0 - bandHalfH, z0, 248, 250, 255, ai);
            }
        }
    }

    private void drawExplosionSphere(PoseStack matrices, MultiBufferSource vcp,
                                     float radius, float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int latSteps = 10;
        int lonSteps = 18;
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);

        for (int i = 0; i < latSteps; i++) {
            double phi0 = -Math.PI / 2.0 + (i / (double) latSteps) * Math.PI;
            double phi1 = -Math.PI / 2.0 + ((i + 1) / (double) latSteps) * Math.PI;
            float y0 = (float) (Math.sin(phi0) * radius);
            float y1 = (float) (Math.sin(phi1) * radius);
            float r0 = (float) (Math.cos(phi0) * radius);
            float r1 = (float) (Math.cos(phi1) * radius);

            for (int j = 0; j < lonSteps; j++) {
                double th0 = (j / (double) lonSteps) * Math.PI * 2.0;
                double th1 = ((j + 1) / (double) lonSteps) * Math.PI * 2.0;
                float x00 = (float) Math.cos(th0) * r0, z00 = (float) Math.sin(th0) * r0;
                float x01 = (float) Math.cos(th1) * r0, z01 = (float) Math.sin(th1) * r0;
                float x10 = (float) Math.cos(th0) * r1, z10 = (float) Math.sin(th0) * r1;
                float x11 = (float) Math.cos(th1) * r1, z11 = (float) Math.sin(th1) * r1;

                putQuad(vc, mat, x00, y0, z00, x01, y0, z01, x11, y1, z11, x10, y1, z10, ri, gi, bi, ai);
                putQuad(vc, mat, x10, y1, z10, x11, y1, z11, x01, y0, z01, x00, y0, z00, ri, gi, bi, ai);
            }
        }
    }

    private void drawFlatRing(PoseStack matrices, MultiBufferSource vcp,
                              float y, float radius, float width,
                              float r, float g, float b, float a) {
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int segs = 56;
        float rIn = Math.max(0.05f, radius - width);
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);

        for (int i = 0; i < segs; i++) {
            double a0 = (i / (double) segs) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) segs) * Math.PI * 2.0;
            float ox0 = (float) Math.cos(a0) * radius, oz0 = (float) Math.sin(a0) * radius;
            float ix0 = (float) Math.cos(a0) * rIn, iz0 = (float) Math.sin(a0) * rIn;
            float ox1 = (float) Math.cos(a1) * radius, oz1 = (float) Math.sin(a1) * radius;
            float ix1 = (float) Math.cos(a1) * rIn, iz1 = (float) Math.sin(a1) * rIn;

            putQuad(vc, mat, ox0, y, oz0, ox1, y, oz1, ix1, y, iz1, ix0, y, iz0, ri, gi, bi, ai);
            putQuad(vc, mat, ix0, y, iz0, ix1, y, iz1, ox1, y, oz1, ox0, y, oz0, ri, gi, bi, ai);
        }
    }

    private void drawPolygonOutline(PoseStack matrices, MultiBufferSource vcp,
                                    float radius, int sides, float angleOffset, float lineWidth,
                                    float r, float g, float b, float a) {
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);

        for (int i = 0; i < sides; i++) {
            double a0 = angleOffset + (i / (double) sides) * Math.PI * 2.0;
            double a1 = angleOffset + ((i + 1) / (double) sides) * Math.PI * 2.0;
            float x0 = (float) Math.cos(a0) * radius, z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;

            float dx = x1 - x0, dz = z1 - z0;
            float len = (float) Math.sqrt(dx * dx + dz * dz);
            if (len < 0.001f) continue;
            float nx = -dz / len * (lineWidth * 0.5f);
            float nz = dx / len * (lineWidth * 0.5f);

            putQuad(vc, mat, x0 - nx, 0.02f, z0 - nz, x1 - nx, 0.02f, z1 - nz, x1 + nx, 0.02f, z1 + nz, x0 + nx, 0.02f, z0 + nz, ri, gi, bi, ai);
            putQuad(vc, mat, x0 + nx, 0.02f, z0 + nz, x1 + nx, 0.02f, z1 + nz, x1 - nx, 0.02f, z1 - nz, x0 - nx, 0.02f, z0 - nz, ri, gi, bi, ai);
        }
    }

    private void putTriAsQuad(VertexConsumer vc, Matrix4f mat, float[] p0, float[] p1, float[] p2,
                              int r, int g, int b, int a) {
        vc.addVertex(mat, p0[0], p0[1], p0[2]).setColor(r, g, b, a).setUv(0, 0).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, p1[0], p1[1], p1[2]).setColor(r, g, b, a).setUv(1, 0).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, p2[0], p2[1], p2[2]).setColor(r, g, b, a).setUv(0.5f, 1).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, p2[0], p2[1], p2[2]).setColor(r, g, b, a).setUv(0.5f, 1).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
    }

    private void putQuad(VertexConsumer vc, Matrix4f mat,
                         float x0, float y0, float z0,
                         float x1, float y1, float z1,
                         float x2, float y2, float z2,
                         float x3, float y3, float z3,
                         int r, int g, int b, int a) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(0, 0).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(0, 1).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
    }

    @Override
    public boolean shouldRender(NephthysRitualEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
