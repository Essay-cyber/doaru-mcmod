package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.item.AaaArmorItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * A.A.A. 对魔术式驱动铠 3D 穿戴背部机械翼架渲染器（1.21.4 PlayerRenderState + 严格分 Pass 渲染）。
 */
public class AaaArmorFeatureRenderer extends RenderLayer<PlayerRenderState, PlayerModel> {

    public AaaArmorFeatureRenderer(RenderLayerParent<PlayerRenderState, PlayerModel> context) {
        super(context);
    }

    @Override
    public void render(PoseStack matrices, MultiBufferSource vertexConsumers, int light,
                       PlayerRenderState state, float limbAngle, float limbDistance) {
        if (state.isInvisible || !(state.chestEquipment.getItem() instanceof AaaArmorItem)) {
            return;
        }

        boolean flying = state.isFallFlying;
        float time = state.ageInTicks / 20.0f;
        float sweep = flying ? 28.0f : 0.0f;

        matrices.pushPose();
        this.getParentModel().body.translateAndRotate(matrices);
        matrices.translate(0.0, 0.28, 0.24);

        // Pass 1：实色黑曜装甲结构（debugFilledBox）
        VertexConsumer solidVc = vertexConsumers.getBuffer(RenderType.debugFilledBox());
        drawBox(solidVc, matrices, -0.26f, -0.28f, 0.0f, 0.26f, 0.26f, 0.22f, 0.11f, 0.13f, 0.17f, 1.0f);
        for (int side : new int[]{-1, 1}) {
            matrices.pushPose();
            matrices.translate(side * 0.22f, -0.18f, 0.12f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (26.0f - sweep * 0.45f)));
            matrices.mulPose(Axis.XP.rotationDegrees(-22.0f - sweep));
            drawBox(solidVc, matrices, -0.075f, -1.75f, -0.075f, 0.075f, 0.35f, 0.075f, 0.09f, 0.10f, 0.14f, 1.0f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(side * 0.24f, -0.12f, 0.14f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (52.0f - sweep * 0.5f)));
            matrices.mulPose(Axis.XP.rotationDegrees(-14.0f - sweep * 0.8f));
            drawBox(solidVc, matrices, -0.06f, -1.55f, -0.04f, 0.06f, 0.15f, 0.04f, 0.13f, 0.15f, 0.20f, 1.0f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(side * 0.32f, -0.02f, 0.16f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (72.0f - sweep * 0.55f)));
            matrices.mulPose(Axis.XP.rotationDegrees(-8.0f - sweep * 0.6f));
            drawBox(solidVc, matrices, -0.11f, -0.95f, -0.11f, 0.11f, 0.12f, 0.11f, 0.16f, 0.18f, 0.23f, 1.0f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(side * 0.26f, 0.12f, 0.14f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (108.0f - sweep * 0.4f)));
            matrices.mulPose(Axis.XP.rotationDegrees(-12.0f - sweep * 0.7f));
            drawBox(solidVc, matrices, -0.055f, -1.30f, -0.04f, 0.055f, 0.10f, 0.04f, 0.10f, 0.12f, 0.16f, 1.0f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(side * 0.18f, 0.22f, 0.16f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * 155.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(flying ? -18.0f : -6.0f));
            drawBox(solidVc, matrices, -0.08f, -0.58f, -0.08f, 0.08f, 0.08f, 0.08f, 0.14f, 0.16f, 0.21f, 1.0f);
            matrices.popPose();
        }

        // Pass 2：发光电磁导轨、导弹提示灯与离子尾焰（lightning）
        VertexConsumer glowVc = vertexConsumers.getBuffer(RenderType.lightning());
        drawBox(glowVc, matrices, -0.10f, -0.10f, 0.20f, 0.10f, 0.10f, 0.25f, 0.15f, 0.90f, 1.0f, 0.92f);
        for (int side : new int[]{-1, 1}) {
            matrices.pushPose();
            matrices.translate(side * 0.22f, -0.18f, 0.12f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (26.0f - sweep * 0.45f)));
            matrices.mulPose(Axis.XP.rotationDegrees(-22.0f - sweep));
            drawBox(glowVc, matrices, -0.025f, -1.72f, 0.07f, 0.025f, 0.15f, 0.09f, 0.18f, 0.92f, 1.0f, 0.85f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(side * 0.24f, -0.12f, 0.14f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (52.0f - sweep * 0.5f)));
            matrices.mulPose(Axis.XP.rotationDegrees(-14.0f - sweep * 0.8f));
            drawBox(glowVc, matrices, -0.018f, -1.45f, -0.048f, 0.018f, 0.0f, 0.048f, 0.55f, 0.28f, 1.0f, 0.72f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(side * 0.32f, -0.02f, 0.16f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * (72.0f - sweep * 0.55f)));
            matrices.mulPose(Axis.XP.rotationDegrees(-8.0f - sweep * 0.6f));
            drawBox(glowVc, matrices, -0.06f, -0.97f, -0.06f, 0.06f, -0.93f, 0.06f, 1.0f, 0.35f, 0.25f, 0.9f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(side * 0.18f, 0.22f, 0.16f);
            matrices.mulPose(Axis.ZP.rotationDegrees(side * 155.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(flying ? -18.0f : -6.0f));
            float flameLen = flying ? (0.95f + 0.35f * Mth.sin(time * 28.0f)) : 0.22f;
            drawBox(glowVc, matrices, -0.055f, -0.58f - flameLen, -0.055f, 0.055f, -0.56f, 0.055f,
                    0.15f, 0.85f, 1.0f, flying ? 0.92f : 0.45f);
            matrices.popPose();
        }

        // Pass 3：背后常驻磁场魔法阵天线
        matrices.pushPose();
        matrices.translate(0.0, 0.0, 0.32);
        matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
        float circleScale = flying ? 1.55f : 1.15f;
        MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, circleScale, time * 1.1f, flying ? 0.62f : 0.36f, true);
        matrices.popPose();

        matrices.popPose();
    }

    private static void drawBox(VertexConsumer vc, PoseStack matrices,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float r, float g, float b, float a) {
        Matrix4f m = matrices.last().pose();
        quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a);
        quad(vc, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r * 0.85f, g * 0.85f, b * 0.85f, a);
        quad(vc, m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r * 1.1f, g * 1.1f, b * 1.1f, a);
        quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.7f, g * 0.7f, b * 0.7f, a);
        quad(vc, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.9f, g * 0.9f, b * 0.9f, a);
        quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.9f, g * 0.9f, b * 0.9f, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a);
    }
}
