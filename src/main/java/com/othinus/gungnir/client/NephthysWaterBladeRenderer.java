package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.NephthysWaterBladeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * 奈芙蒂斯「水の刃」3D 渲染器：
 * 渲染宽达 9 格的尼罗河新月弧形巨型水刃（外层尼罗碧蓝光刃 + 内层雪白浪沫锋刃）。
 */
public class NephthysWaterBladeRenderer extends EntityRenderer<NephthysWaterBladeEntity, EntityHolderRenderState<NephthysWaterBladeEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public NephthysWaterBladeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<NephthysWaterBladeEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(NephthysWaterBladeEntity entity, EntityHolderRenderState<NephthysWaterBladeEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<NephthysWaterBladeEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        NephthysWaterBladeEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float age = entity.getBladeAge() + tickDelta;
        float alpha = age > NephthysWaterBladeEntity.MAX_LIFETIME - 5
                ? Math.max(0.0f, (NephthysWaterBladeEntity.MAX_LIFETIME - age) / 5.0f)
                : Math.min(1.0f, age / 2.5f);
        if (alpha <= 0.01f) return;

        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-entity.getBladeYaw()));
        matrices.mulPose(Axis.XP.rotationDegrees(entity.getBladePitch()));
        // 微微斜劈 18 度，更具斩击张力
        matrices.mulPose(Axis.ZP.rotationDegrees(18.0f));

        // 外层：尼罗河深青蓝巨型新月水刃
        drawCrescentBlade(matrices, vertexConsumers, 5.2f, 2.2f, 0.28f,
                0.08f, 0.78f, 0.96f, alpha * 0.78f);
        // 内层：炽白浪沫锋刃核心
        drawCrescentBlade(matrices, vertexConsumers, 4.7f, 1.15f, 0.14f,
                0.90f, 0.99f, 1.00f, alpha * 0.92f);

        // 「特效增强」模式：独立 Lightning Pass 浪沫高光外弧
        if (VfxConfig.isEnhanced()) {
            VertexConsumer lvc = vertexConsumers.getBuffer(RenderType.lightning());
            Matrix4f lm = matrices.last().pose();
            int segs = 28;
            float startAngle = (float) (-Math.PI * 0.44);
            float endAngle = (float) (Math.PI * 0.44);
            float rOut = 5.45f;
            for (int i = 0; i < segs; i++) {
                float f0 = (float) i / segs;
                float f1 = (float) (i + 1) / segs;
                float a0 = startAngle + (endAngle - startAngle) * f0;
                float a1 = startAngle + (endAngle - startAngle) * f1;
                float w0 = (float) Math.sin(f0 * Math.PI) * 0.65f;
                float w1 = (float) Math.sin(f1 * Math.PI) * 0.65f;
                float ox0 = (float) Math.sin(a0) * rOut;
                float oz0 = (float) Math.cos(a0) * rOut - rOut * 0.55f;
                float ix0 = (float) Math.sin(a0) * (rOut - w0);
                float iz0 = (float) Math.cos(a0) * (rOut - w0) - rOut * 0.55f;
                float ox1 = (float) Math.sin(a1) * rOut;
                float oz1 = (float) Math.cos(a1) * rOut - rOut * 0.55f;
                float ix1 = (float) Math.sin(a1) * (rOut - w1);
                float iz1 = (float) Math.cos(a1) * (rOut - w1) - rOut * 0.55f;
                float al0 = alpha * (float) Math.sin(f0 * Math.PI) * 0.90f;
                float al1 = alpha * (float) Math.sin(f1 * Math.PI) * 0.90f;
                lvc.addVertex(lm, ix0, 0.02f, iz0).setColor(0.20f, 0.92f, 1.0f, al0 * 0.25f);
                lvc.addVertex(lm, ox0, 0.02f, oz0).setColor(0.95f, 1.0f, 1.0f, al0);
                lvc.addVertex(lm, ox1, 0.02f, oz1).setColor(0.95f, 1.0f, 1.0f, al1);
                lvc.addVertex(lm, ix1, 0.02f, iz1).setColor(0.20f, 0.92f, 1.0f, al1 * 0.25f);
                lvc.addVertex(lm, ix1, -0.02f, iz1).setColor(0.20f, 0.92f, 1.0f, al1 * 0.25f);
                lvc.addVertex(lm, ox1, -0.02f, oz1).setColor(0.95f, 1.0f, 1.0f, al1);
                lvc.addVertex(lm, ox0, -0.02f, oz0).setColor(0.95f, 1.0f, 1.0f, al0);
                lvc.addVertex(lm, ix0, -0.02f, iz0).setColor(0.20f, 0.92f, 1.0f, al0 * 0.25f);
            }
        }

        matrices.popPose();
    }

    private void drawCrescentBlade(PoseStack matrices, MultiBufferSource vcp,
                                   float outerRadius, float thickness, float halfHeight,
                                   float r, float g, float b, float a) {
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));

        int segs = 28;
        float startAngle = (float) (-Math.PI * 0.42);
        float endAngle = (float) (Math.PI * 0.42);
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255);
        int aiOuter = (int) (a * 255);
        int aiInner = (int) (a * 110);

        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs;
            float f1 = (float) (i + 1) / segs;
            float a0 = startAngle + (endAngle - startAngle) * f0;
            float a1 = startAngle + (endAngle - startAngle) * f1;

            // 中间厚、两端尖的新月轮廓
            float w0 = (float) Math.sin(f0 * Math.PI) * thickness;
            float w1 = (float) Math.sin(f1 * Math.PI) * thickness;

            float ox0 = (float) Math.sin(a0) * outerRadius;
            float oz0 = (float) Math.cos(a0) * outerRadius - outerRadius * 0.55f;
            float ix0 = (float) Math.sin(a0) * (outerRadius - w0);
            float iz0 = (float) Math.cos(a0) * (outerRadius - w0) - outerRadius * 0.55f;

            float ox1 = (float) Math.sin(a1) * outerRadius;
            float oz1 = (float) Math.cos(a1) * outerRadius - outerRadius * 0.55f;
            float ix1 = (float) Math.sin(a1) * (outerRadius - w1);
            float iz1 = (float) Math.cos(a1) * (outerRadius - w1) - outerRadius * 0.55f;

            // 上表面
            putQuad(vc, mat, ox0, halfHeight, oz0, ox1, halfHeight, oz1, ix1, 0, iz1, ix0, 0, iz0, ri, gi, bi, aiOuter, aiInner);
            // 下表面
            putQuad(vc, mat, ix0, 0, iz0, ix1, 0, iz1, ox1, -halfHeight, oz1, ox0, -halfHeight, oz0, ri, gi, bi, aiInner, aiOuter);
            // 反向双面可见
            putQuad(vc, mat, ix0, 0, iz0, ix1, 0, iz1, ox1, halfHeight, oz1, ox0, halfHeight, oz0, ri, gi, bi, aiInner, aiOuter);
            putQuad(vc, mat, ox0, -halfHeight, oz0, ox1, -halfHeight, oz1, ix1, 0, iz1, ix0, 0, iz0, ri, gi, bi, aiOuter, aiInner);
        }
    }

    private void putQuad(VertexConsumer vc, Matrix4f mat,
                         float x0, float y0, float z0,
                         float x1, float y1, float z1,
                         float x2, float y2, float z2,
                         float x3, float y3, float z3,
                         int r, int g, int b, int aEdge1, int aEdge2) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, aEdge1).setUv(0, 0).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, aEdge1).setUv(1, 0).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, aEdge2).setUv(1, 1).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, aEdge2).setUv(0, 1).setOverlay(0).setLight(0xF000F0).setNormal(0, 1, 0);
    }

    @Override
    public boolean shouldRender(NephthysWaterBladeEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
