package com.othinus.gungnir.client;

import com.othinus.gungnir.item.AaaArmorItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * A.A.A. 对魔术式驱动铠 3D 穿戴背部机械翼架渲染器（还原《新约》插画黑曜重装放射炮塔剪影）：
 * - 核心黑钢背甲与发光电磁核
 * - 左右对称 10 根放射状重装机械长翼、要塞大口径电磁炮管、多联装导弹巢与矢量喷口
 * - 飞行时自动后掠收拢进入超音速巡航姿态，并喷射青蓝离子尾焰
 * - 背后常驻旋转的科技感磁场魔法阵天线
 */
public class AaaArmorFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {

    public AaaArmorFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       AbstractClientPlayerEntity player, float limbAngle, float limbDistance,
                       float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (!AaaArmorItem.isWearingAaa(player) || player.isInvisible()) {
            return;
        }

        boolean flying = player.isFallFlying();
        float time = (player.getWorld().getTime() + tickDelta) / 20.0f;
        float sweep = flying ? 28.0f : 0.0f; // 飞行时机械翼向后掠角收拢

        matrices.push();
        // 锚定到玩家躯干（随潜行、飞行俯冲同步旋转）
        this.getContextModel().body.rotate(matrices);
        // 移至玩家背部中央
        matrices.translate(0.0, 0.28, 0.24);

        VertexConsumer solidVc = vertexConsumers.getBuffer(RenderLayer.getDebugFilledBox());
        VertexConsumer glowVc = vertexConsumers.getBuffer(RenderLayer.getLightning());

        // 1. 中心黑曜重装主背包与电磁核心
        drawBox(solidVc, matrices, -0.26f, -0.28f, 0.0f, 0.26f, 0.26f, 0.22f, 0.11f, 0.13f, 0.17f, 1.0f);
        drawBox(glowVc, matrices, -0.10f, -0.10f, 0.20f, 0.10f, 0.10f, 0.25f, 0.15f, 0.90f, 1.0f, 0.92f);

        // 2. 左右对称放射状重装武装翼架（还原参考图宏伟剪影）
        for (int side : new int[]{-1, 1}) {
            // (a) 上方超长要塞大口径电磁炮管（Railway Gun）
            matrices.push();
            matrices.translate(side * 0.22f, -0.18f, 0.12f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (26.0f - sweep * 0.45f)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-22.0f - sweep));
            drawBox(solidVc, matrices, -0.075f, -1.75f, -0.075f, 0.075f, 0.35f, 0.075f, 0.09f, 0.10f, 0.14f, 1.0f);
            // 电磁导轨青蓝发光条
            drawBox(glowVc, matrices, -0.025f, -1.72f, 0.07f, 0.025f, 0.15f, 0.09f, 0.18f, 0.92f, 1.0f, 0.85f);
            matrices.pop();

            // (b) 中上层超长黑曜机械主翼刃
            matrices.push();
            matrices.translate(side * 0.24f, -0.12f, 0.14f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (52.0f - sweep * 0.5f)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-14.0f - sweep * 0.8f));
            drawBox(solidVc, matrices, -0.06f, -1.55f, -0.04f, 0.06f, 0.15f, 0.04f, 0.13f, 0.15f, 0.20f, 1.0f);
            drawBox(glowVc, matrices, -0.018f, -1.45f, -0.048f, 0.018f, 0.0f, 0.048f, 0.55f, 0.28f, 1.0f, 0.72f);
            matrices.pop();

            // (c) 中层多联装战术导弹发射巢（粗壮矩形发射箱）
            matrices.push();
            matrices.translate(side * 0.32f, -0.02f, 0.16f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (72.0f - sweep * 0.55f)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-8.0f - sweep * 0.6f));
            drawBox(solidVc, matrices, -0.11f, -0.95f, -0.11f, 0.11f, 0.12f, 0.11f, 0.16f, 0.18f, 0.23f, 1.0f);
            // 导弹弹头红金提示点
            drawBox(glowVc, matrices, -0.06f, -0.97f, -0.06f, 0.06f, -0.93f, 0.06f, 1.0f, 0.35f, 0.25f, 0.9f);
            matrices.pop();

            // (d) 下外侧长距离副翼炮/稳定刃
            matrices.push();
            matrices.translate(side * 0.26f, 0.12f, 0.14f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (108.0f - sweep * 0.4f)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-12.0f - sweep * 0.7f));
            drawBox(solidVc, matrices, -0.055f, -1.30f, -0.04f, 0.055f, 0.10f, 0.04f, 0.10f, 0.12f, 0.16f, 1.0f);
            matrices.pop();

            // (e) 下方双联重装离子矢量喷射器
            matrices.push();
            matrices.translate(side * 0.18f, 0.22f, 0.16f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 155.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(flying ? -18.0f : -6.0f));
            drawBox(solidVc, matrices, -0.08f, -0.58f, -0.08f, 0.08f, 0.08f, 0.08f, 0.14f, 0.16f, 0.21f, 1.0f);
            // 离子推进火焰（飞行时大幅拉长并高速脉动）
            float flameLen = flying ? (0.95f + 0.35f * MathHelper.sin(time * 28.0f)) : 0.22f;
            drawBox(glowVc, matrices, -0.055f, -0.58f - flameLen, -0.055f, 0.055f, -0.56f, 0.055f,
                    0.15f, 0.85f, 1.0f, flying ? 0.92f : 0.45f);
            matrices.pop();
        }

        // 3. 背后常驻旋转的科技感“磁场魔法阵天线”（科学外壳、魔法黑箱）
        matrices.push();
        matrices.translate(0.0, 0.0, 0.32);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
        float circleScale = flying ? 1.55f : 1.15f;
        MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, circleScale, time * 1.1f, flying ? 0.62f : 0.36f, true);
        matrices.pop();

        matrices.pop();
    }

    private static void drawBox(VertexConsumer vc, MatrixStack matrices,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float r, float g, float b, float a) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        // 6 面实体盒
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
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).next();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).next();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).next();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).next();
    }
}
