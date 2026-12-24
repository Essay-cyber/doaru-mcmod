package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.CoronzonRitualEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * 大恶魔科隆尊 3D 终极演出渲染器：
 * - MODE_FLAMING_SWORD (0)：
 *   · 前方竖直展开完整的「卡巴拉生命之树（10 质点 Sephiroth）」黄金-深红星图；
 *   · 炽烈闪电沿「火焰剑之路（1→2→3→4→5→6→7→8→9→10）」逐级曲折下降；
 *   · 35t 轰出 64 格贯通天地的火焰圣剑巨型光柱与流金绯红爆炸光球！
 * - MODE_ADIKALIKA (1)：
 *   · 直径 60 格血红-漆黑四臂女神灭绝法阵 + 高空猩红天环 + 55t 血海崩塌冲击波！
 */
public class CoronzonRitualRenderer extends EntityRenderer<CoronzonRitualEntity, EntityHolderRenderState<CoronzonRitualEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");

    // 卡巴拉生命之树 10 质点相对坐标 (x, y) —— 从王冠(Kether)到王国(Malkuth)
    private static final float[][] SEPHIROTH = {
            { 0.0f, 24.0f}, // 1. Kether 王冠
            { 4.5f, 20.5f}, // 2. Chokhmah 智慧
            {-4.5f, 20.5f}, // 3. Binah 理解
            { 4.5f, 15.0f}, // 4. Chesed 慈悲
            {-4.5f, 15.0f}, // 5. Geburah 严厉
            { 0.0f, 12.0f}, // 6. Tiphereth 美
            { 4.5f,  8.5f}, // 7. Netzach 胜利
            {-4.5f,  8.5f}, // 8. Hod 荣光
            { 0.0f,  5.0f}, // 9. Yesod 基础
            { 0.0f,  1.2f}  // 10. Malkuth 王国
    };

    public CoronzonRitualRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<CoronzonRitualEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(CoronzonRitualEntity entity, EntityHolderRenderState<CoronzonRitualEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<CoronzonRitualEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        CoronzonRitualEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float age = entity.getRitualAge() + tickDelta;
        int mode = entity.getRitualMode();
        float t = age / 20.0f;
        float fadeIn = Math.min(1.0f, age / 10.0f);
        float fadeOut = age > CoronzonRitualEntity.MAX_LIFETIME - 22.0f
                ? Math.max(0.0f, (CoronzonRitualEntity.MAX_LIFETIME - age) / 22.0f)
                : 1.0f;
        float alpha = fadeIn * fadeOut;
        if (alpha <= 0.01f) return;

        matrices.push();
        if (mode == CoronzonRitualEntity.MODE_FLAMING_SWORD) {
            renderFlamingSword(entity, age, t, alpha, matrices, vertexConsumers);
        } else {
            renderAdikalika(age, t, alpha, matrices, vertexConsumers);
        }
        matrices.pop();

        super.render(state, matrices, vertexConsumers, light);
    }

    private void renderFlamingSword(CoronzonRitualEntity entity, float age, float t, float alpha,
                                    MatrixStack matrices, VertexConsumerProvider vcp) {
        float groundExpand = Math.min(1.0f, age / 20.0f);
        // 施法者脚下：全三十重天以诺天使语（LIL..ZAX..TEX）七芒星深渊大阵
        matrices.push();
        matrices.translate(0.0, 0.15, 0.0);
        UltimateFx.drawSigilArray(matrices, vcp, UltimateFx.ENOCHIAN, 18.5f * groundExpand, t * 1.25f, alpha * 0.95f);
        if (age >= CoronzonRitualEntity.SWORD_FIRE_TICK) {
            float sp = Math.min(1.0f, (age - CoronzonRitualEntity.SWORD_FIRE_TICK) / 42.0f);
            UltimateFx.drawShockwave(matrices, vcp, UltimateFx.ENOCHIAN, sp, 46.0f, alpha);
        }
        matrices.pop();

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entity.getAimYaw()));

        // 1. 前方 6 格处竖直展开的「卡巴拉生命之树（十质点 + 火焰剑曲折路径）」+ 竖直以诺铭文大环
        matrices.push();
        matrices.translate(0.0, 0.0, 6.0);

        matrices.push();
        matrices.translate(0.0, 12.8, -0.15);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
        UltimateFx.drawSigilArray(matrices, vcp, UltimateFx.ENOCHIAN, 14.5f * groundExpand, -t * 0.9f, alpha * 0.85f);
        matrices.pop();

        float treeProg = Math.min(1.0f, age / (float) CoronzonRitualEntity.SWORD_FIRE_TICK);
        int litSegments = Math.min(9, (int) (treeProg * 10.5f));

        // 绘制 10 个质点发光圆环
        for (int i = 0; i < SEPHIROTH.length; i++) {
            boolean lit = (i <= litSegments);
            float sx = SEPHIROTH[i][0];
            float sy = SEPHIROTH[i][1];
            float r = lit ? 1.55f : 1.05f;
            float cr = lit ? 1.0f : 0.95f;
            float cg = lit ? 0.35f : 0.78f;
            float cb = lit ? 0.15f : 0.25f;
            drawVerticalRing(matrices, vcp, sx, sy, 0.0f, r, 0.28f, cr, cg, cb, alpha * (lit ? 0.95f : 0.55f));
        }

        // 绘制「火焰剑之路」曲折闪电路径（1→2→3→4→5→6→7→8→9→10）
        for (int i = 0; i < 9; i++) {
            boolean lit = (i < litSegments);
            float x0 = SEPHIROTH[i][0], y0 = SEPHIROTH[i][1];
            float x1 = SEPHIROTH[i + 1][0], y1 = SEPHIROTH[i + 1][1];
            float width = lit ? 0.52f : 0.16f;
            if (lit) {
                // 外层深红火焰 + 内层炽金白闪电
                drawThickLineXY(matrices, vcp, x0, y0, x1, y1, width * 1.45f, 1.0f, 0.22f, 0.12f, alpha * 0.85f);
                drawThickLineXY(matrices, vcp, x0, y0, x1, y1, width * 0.65f, 1.0f, 0.95f, 0.65f, alpha * 0.95f);
            } else {
                drawThickLineXY(matrices, vcp, x0, y0, x1, y1, width, 0.95f, 0.78f, 0.28f, alpha * 0.42f);
            }
        }
        matrices.pop();

        // 2. 第 35 tick 轰出贯通前方 64 格的「Magick: FLAMING_SWORD」巨型光柱与终点扩散爆球
        if (age >= CoronzonRitualEntity.SWORD_FIRE_TICK) {
            float since = age - CoronzonRitualEntity.SWORD_FIRE_TICK;
            float beamLen = Math.min(64.0f, since * 6.5f);
            float beamAlpha = alpha * Math.max(0.0f, 1.0f - Math.max(0.0f, (since - 45.0f) / 55.0f));

            matrices.push();
            matrices.translate(0.0, 2.0, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(entity.getAimPitch()));

            // 外层炽红火焰圣剑光柱 + 内层炽金白核心光柱
            drawBeamAlongZ(matrices, vcp, 4.0f, 4.0f + beamLen, 3.4f, 1.0f, 0.18f, 0.10f, beamAlpha * 0.72f);
            drawBeamAlongZ(matrices, vcp, 4.0f, 4.0f + beamLen, 1.65f, 1.0f, 0.94f, 0.62f, beamAlpha * 0.95f);

            // 沿途旋转护剑黄金圆环
            for (int r = 10; r <= (int) beamLen; r += 12) {
                matrices.push();
                matrices.translate(0.0, 0.0, r);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t * 90.0f + r * 15.0f));
                drawVerticalRing(matrices, vcp, 0, 0, 0, 4.8f, 0.35f, 1.0f, 0.80f, 0.28f, beamAlpha * 0.85f);
                matrices.pop();
            }

            // 终点数值 333「扩散」双层爆炸光球
            if (since < 42.0f) {
                float ep = since / 42.0f;
                float ea = alpha * (1.0f - ep * ep);
                float er = 4.0f + (float) Math.pow(ep, 0.55) * 32.0f;
                matrices.push();
                matrices.translate(0.0, 0.0, 44.0);
                drawSphere(matrices, vcp, er, 1.0f, 0.20f, 0.14f, ea * 0.45f);
                drawSphere(matrices, vcp, er * 0.62f, 1.0f, 0.90f, 0.45f, ea * 0.72f);
                matrices.pop();
            }
            matrices.pop();
        }

        matrices.pop();
    }

    private void renderAdikalika(float age, float t, float alpha,
                                 MatrixStack matrices, VertexConsumerProvider vcp) {
        float expand = Math.min(1.0f, age / 35.0f);
        float radius = 34.0f * expand;

        // 地面直径 68 格猩红-漆黑十一芒星（象征第十一字母 K）四臂女神灭绝法阵
        matrices.push();
        matrices.translate(0.0, 0.25, 0.0);
        UltimateFx.drawSigilArray(matrices, vcp, UltimateFx.CRIMSON, radius, t * 0.9f, alpha * 0.96f);
        drawFlatRing(matrices, vcp, 0.02f, radius * 0.84f, 0.55f, 0.15f, 0.02f, 0.05f, alpha * 0.88f);
        matrices.pop();

        // 高空猩红十一芒星天环
        matrices.push();
        matrices.translate(0.0, 22.0, 0.0);
        UltimateFx.drawSigilArray(matrices, vcp, UltimateFx.CRIMSON, radius * 0.72f, -t * 1.15f, alpha * 0.88f);
        matrices.pop();

        // 第 55t 领域崩塌血海光墙冲击波
        if (age >= CoronzonRitualEntity.ADIKALIKA_TRIGGER_TICK) {
            float since = age - CoronzonRitualEntity.ADIKALIKA_TRIGGER_TICK;
            float wp = Math.min(1.0f, since / 48.0f);
            UltimateFx.drawShockwave(matrices, vcp, UltimateFx.CRIMSON, wp, 68.0f, alpha);
            if (since < 34.0f) {
                float ep = since / 34.0f;
                float ea = alpha * (1.0f - ep * ep);
                drawSphere(matrices, vcp, 5.0f + (float) Math.pow(ep, 0.55) * 40.0f, 0.85f, 0.06f, 0.15f, ea * 0.48f);
            }
        }
    }

    private void drawVerticalRing(MatrixStack matrices, VertexConsumerProvider vcp,
                                  float cx, float cy, float cz, float radius, float width,
                                  float r, float g, float b, float a) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
        int segs = 28;
        float rIn = Math.max(0.05f, radius - width);
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);

        for (int i = 0; i < segs; i++) {
            double a0 = (i / (double) segs) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) segs) * Math.PI * 2.0;
            float ox0 = cx + (float) Math.cos(a0) * radius, oy0 = cy + (float) Math.sin(a0) * radius;
            float ix0 = cx + (float) Math.cos(a0) * rIn, iy0 = cy + (float) Math.sin(a0) * rIn;
            float ox1 = cx + (float) Math.cos(a1) * radius, oy1 = cy + (float) Math.sin(a1) * radius;
            float ix1 = cx + (float) Math.cos(a1) * rIn, iy1 = cy + (float) Math.sin(a1) * rIn;

            putQuad(vc, mat, ox0, oy0, cz, ox1, oy1, cz, ix1, iy1, cz, ix0, iy0, cz, ri, gi, bi, ai);
            putQuad(vc, mat, ix0, iy0, cz, ix1, iy1, cz, ox1, oy1, cz, ox0, oy0, cz, ri, gi, bi, ai);
        }
    }

    private void drawThickLineXY(MatrixStack matrices, VertexConsumerProvider vcp,
                                 float x0, float y0, float x1, float y1, float width,
                                 float r, float g, float b, float a) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
        float dx = x1 - x0, dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001f) return;
        float nx = -dy / len * (width * 0.5f);
        float ny = dx / len * (width * 0.5f);
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);

        putQuad(vc, mat, x0 - nx, y0 - ny, 0, x1 - nx, y1 - ny, 0, x1 + nx, y1 + ny, 0, x0 + nx, y0 + ny, 0, ri, gi, bi, ai);
        putQuad(vc, mat, x0 + nx, y0 + ny, 0, x1 + nx, y1 + ny, 0, x1 - nx, y1 - ny, 0, x0 - nx, y0 - ny, 0, ri, gi, bi, ai);
    }

    private void drawBeamAlongZ(MatrixStack matrices, VertexConsumerProvider vcp,
                                float z0, float z1, float radius,
                                float r, float g, float b, float a) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
        int sides = 10;
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);
        for (int i = 0; i < sides; i++) {
            double a0 = (i / (double) sides) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) sides) * Math.PI * 2.0;
            float x0 = (float) Math.cos(a0) * radius, y0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, y1 = (float) Math.sin(a1) * radius;
            putQuad(vc, mat, x0, y0, z0, x1, y1, z0, x1, y1, z1, x0, y0, z1, ri, gi, bi, ai);
            putQuad(vc, mat, x0, y0, z1, x1, y1, z1, x1, y1, z0, x0, y0, z0, ri, gi, bi, ai);
        }
    }

    private void drawFlatRing(MatrixStack matrices, VertexConsumerProvider vcp,
                              float y, float radius, float width,
                              float r, float g, float b, float a) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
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

    private void drawSphere(MatrixStack matrices, VertexConsumerProvider vcp,
                            float radius, float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
        int lat = 10, lon = 18;
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);
        for (int i = 0; i < lat; i++) {
            double p0 = -Math.PI / 2.0 + (i / (double) lat) * Math.PI;
            double p1 = -Math.PI / 2.0 + ((i + 1) / (double) lat) * Math.PI;
            float y0 = (float) Math.sin(p0) * radius, y1 = (float) Math.sin(p1) * radius;
            float r0 = (float) Math.cos(p0) * radius, r1 = (float) Math.cos(p1) * radius;
            for (int j = 0; j < lon; j++) {
                double t0 = (j / (double) lon) * Math.PI * 2.0;
                double t1 = ((j + 1) / (double) lon) * Math.PI * 2.0;
                float x00 = (float) Math.cos(t0) * r0, z00 = (float) Math.sin(t0) * r0;
                float x01 = (float) Math.cos(t1) * r0, z01 = (float) Math.sin(t1) * r0;
                float x10 = (float) Math.cos(t0) * r1, z10 = (float) Math.sin(t0) * r1;
                float x11 = (float) Math.cos(t1) * r1, z11 = (float) Math.sin(t1) * r1;
                putQuad(vc, mat, x00, y0, z00, x01, y0, z01, x11, y1, z11, x10, y1, z10, ri, gi, bi, ai);
                putQuad(vc, mat, x10, y1, z10, x11, y1, z11, x01, y0, z01, x00, y0, z00, ri, gi, bi, ai);
            }
        }
    }

    private void putQuad(VertexConsumer vc, Matrix4f mat,
                         float x0, float y0, float z0,
                         float x1, float y1, float z1,
                         float x2, float y2, float z2,
                         float x3, float y3, float z3,
                         int r, int g, int b, int a) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(0, 0).overlay(0).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(1, 0).overlay(0).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(1, 1).overlay(0).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(0, 1).overlay(0).light(0xF000F0).normal(0, 1, 0);
    }

    public Identifier getTexture(CoronzonRitualEntity entity) {
        return WHITE_TEX;
    }
}
