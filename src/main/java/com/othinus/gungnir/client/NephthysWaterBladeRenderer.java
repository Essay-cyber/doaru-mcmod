package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.NephthysWaterBladeEntity;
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
 * 奈芙蒂斯「水の刃」3D 渲染器：
 * 渲染宽达 9 格的尼罗河新月弧形巨型水刃（外层尼罗碧蓝光刃 + 内层雪白浪沫锋刃）。
 */
public class NephthysWaterBladeRenderer extends EntityRenderer<NephthysWaterBladeEntity, EntityHolderRenderState<NephthysWaterBladeEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");

    public NephthysWaterBladeRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<NephthysWaterBladeEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(NephthysWaterBladeEntity entity, EntityHolderRenderState<NephthysWaterBladeEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<NephthysWaterBladeEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        NephthysWaterBladeEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float age = entity.getBladeAge() + tickDelta;
        float alpha = age > NephthysWaterBladeEntity.MAX_LIFETIME - 5
                ? Math.max(0.0f, (NephthysWaterBladeEntity.MAX_LIFETIME - age) / 5.0f)
                : Math.min(1.0f, age / 2.5f);
        if (alpha <= 0.01f) return;

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entity.getBladeYaw()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(entity.getBladePitch()));
        // 微微斜劈 18 度，更具斩击张力
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(18.0f));

        // 外层：尼罗河深青蓝巨型新月水刃
        drawCrescentBlade(matrices, vertexConsumers, 5.2f, 2.2f, 0.28f,
                0.08f, 0.78f, 0.96f, alpha * 0.78f);
        // 内层：炽白浪沫锋刃核心
        drawCrescentBlade(matrices, vertexConsumers, 4.7f, 1.15f, 0.14f,
                0.90f, 0.99f, 1.00f, alpha * 0.92f);

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    private void drawCrescentBlade(MatrixStack matrices, VertexConsumerProvider vcp,
                                   float outerRadius, float thickness, float halfHeight,
                                   float r, float g, float b, float a) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));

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
        vc.vertex(mat, x0, y0, z0).color(r, g, b, aEdge1).texture(0, 0).overlay(0).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, aEdge1).texture(1, 0).overlay(0).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, aEdge2).texture(1, 1).overlay(0).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, aEdge2).texture(0, 1).overlay(0).light(0xF000F0).normal(0, 1, 0);
    }

    public Identifier getTexture(NephthysWaterBladeEntity entity) {
        return WHITE_TEX;
    }
}
