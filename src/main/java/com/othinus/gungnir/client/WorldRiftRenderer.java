package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.WorldRiftEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * 终极技「相位终焉」渲染器：
 * - 从主神之枪发出的直冲天际巨型光束
 * - 环绕玩家脚下缓慢展开的巨大旋转魔法阵
 * - 玩家背后垂直缓慢展开的巨大旋转魔法阵
 * - 玩家头顶开始撕裂并不断变大的世界虚空裂缝
 */
public class WorldRiftRenderer extends EntityRenderer<WorldRiftEntity> {

    private static final Identifier TEXTURE = new Identifier(GungnirMod.MOD_ID, "textures/item/gungnir.png");

    public WorldRiftRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(WorldRiftEntity entity, float yaw, float tickDelta,
                       MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        float timeSeconds = (entity.getWorld().getTime() + tickDelta) / 20.0f;
        float circleProgress = entity.getCircleExpandProgress(tickDelta);
        float voidProgress = entity.getVoidProgress(tickDelta);

        // 1. 从主神之枪发出的直冲天际光束
        if (circleProgress > 0.01f) {
            matrices.push();
            matrices.translate(0.0, 2.2, 0.0);
            float beamRadius = 1.4f + circleProgress * 2.2f;
            MagicRenderHelper.drawSkyBeam(matrices, vertexConsumers, beamRadius, 260.0f, timeSeconds, Math.min(1.0f, circleProgress * 1.4f));
            matrices.pop();

            // 2. 环绕玩家脚下缓慢展开的巨大旋转魔法阵（最大半径 16 格）
            matrices.push();
            matrices.translate(0.0, 0.15, 0.0);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 16.0f * circleProgress, timeSeconds * 0.9f, 0.95f, true);
            matrices.translate(0.0, 0.9, 0.0);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 11.0f * circleProgress, -timeSeconds * 1.3f, 0.72f, false);
            matrices.pop();

            // 3. 玩家背后垂直缓慢展开的巨大旋转魔法阵（最大半径 14 格）
            matrices.push();
            matrices.translate(0.0, 3.8, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entity.getOwnerYaw()));
            matrices.translate(0.0, 0.0, -2.6);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 14.0f * circleProgress, timeSeconds * 0.85f, 0.92f, false);
            matrices.translate(0.0, -0.45, 0.0);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 9.5f * circleProgress, -timeSeconds * 1.35f, 0.75f, true);
            matrices.pop();
        }

        // 4. 头顶世界裂缝：相位终焉时不断撕裂扩大，世界归还时从苍穹反向收拢闭合
        float riftOpen = entity.isRestoreMode() ? Math.max(0.0f, 1.0f - voidProgress) : voidProgress;
        if (riftOpen > 0.005f) {
            MagicRenderHelper.drawOverheadWorldRift(matrices, vertexConsumers, riftOpen, timeSeconds);
        }

        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(WorldRiftEntity entity) {
        return TEXTURE;
    }
}
