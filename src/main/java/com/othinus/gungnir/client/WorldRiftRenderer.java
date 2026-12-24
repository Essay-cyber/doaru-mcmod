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
public class WorldRiftRenderer extends EntityRenderer<WorldRiftEntity, EntityHolderRenderState<WorldRiftEntity>> {

    private static final Identifier TEXTURE = Identifier.of(GungnirMod.MOD_ID, "textures/item/gungnir.png");

    public WorldRiftRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<WorldRiftEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(WorldRiftEntity entity, EntityHolderRenderState<WorldRiftEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<WorldRiftEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        WorldRiftEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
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

            // 2. 环绕玩家脚下缓慢展开的巨型古弗萨克卢恩九芒星魔法阵（最大半径 22 格）
            matrices.push();
            matrices.translate(0.0, 0.15, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, 22.0f * circleProgress, timeSeconds * 0.9f, 0.96f);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 16.0f * circleProgress, timeSeconds * 0.9f, 0.88f, true);
            matrices.translate(0.0, 1.1, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, 13.5f * circleProgress, -timeSeconds * 1.3f, 0.80f);
            matrices.pop();

            // 世界撕裂瞬间（RIFT_START）爆发卢恩神威冲击波光墙
            float ageF = entity.getAgeTicks() + tickDelta;
            if (ageF >= WorldRiftEntity.RIFT_START && ageF < WorldRiftEntity.RIFT_START + 55.0f) {
                UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.NORSE,
                        (ageF - WorldRiftEntity.RIFT_START) / 55.0f, 72.0f, 0.95f);
            }

            // 3. 玩家背后垂直缓慢展开的巨大旋转卢恩九芒星魔法阵（最大半径 18 格）
            matrices.push();
            matrices.translate(0.0, 4.2, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entity.getOwnerYaw()));
            matrices.translate(0.0, 0.0, -2.6);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, 18.0f * circleProgress, timeSeconds * 0.85f, 0.94f);
            matrices.translate(0.0, -0.45, 0.0);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 11.5f * circleProgress, -timeSeconds * 1.35f, 0.78f, true);
            matrices.pop();
        }

        // 4. 头顶与四周 360° 立体时空撕裂：光束冲天起便出现空间裂纹预兆，RIFT_START 后全面崩碎扩大（世界归还则反向收拢）
        float ageF2 = entity.getAgeTicks() + tickDelta;
        float preRift = entity.isRestoreMode() ? 0.0f : Math.min(0.18f, Math.max(0.0f, (ageF2 - 20.0f) / 50.0f) * 0.18f);
        float riftOpen = entity.isRestoreMode()
                ? Math.max(0.0f, 1.0f - voidProgress)
                : Math.min(1.0f, preRift + voidProgress * 0.88f);
        if (riftOpen > 0.005f) {
            MagicRenderHelper.drawOverheadWorldRift(matrices, vertexConsumers, riftOpen, timeSeconds);
        }

        super.render(state, matrices, vertexConsumers, light);
    }

    public Identifier getTexture(WorldRiftEntity entity) {
        return TEXTURE;
    }
}
