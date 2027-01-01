package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.WorldRiftEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 终极技「相位终焉」渲染器：
 * - 从主神之枪发出的直冲天际巨型光束
 * - 环绕玩家脚下缓慢展开的巨大旋转魔法阵
 * - 玩家背后垂直缓慢展开的巨大旋转魔法阵
 * - 玩家头顶开始撕裂并不断变大的世界虚空裂缝
 */
public class WorldRiftRenderer extends EntityRenderer<WorldRiftEntity, EntityHolderRenderState<WorldRiftEntity>> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "textures/item/gungnir.png");

    public WorldRiftRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<WorldRiftEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(WorldRiftEntity entity, EntityHolderRenderState<WorldRiftEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<WorldRiftEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        WorldRiftEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float timeSeconds = (entity.level().getGameTime() + tickDelta) / 20.0f;
        float circleProgress = entity.getCircleExpandProgress(tickDelta);
        float voidProgress = entity.getVoidProgress(tickDelta);

        // 1. 从主神之枪发出的直冲天际光束
        if (circleProgress > 0.01f) {
            matrices.pushPose();
            matrices.translate(0.0, 2.2, 0.0);
            float beamRadius = 1.4f + circleProgress * 2.2f;
            MagicRenderHelper.drawSkyBeam(matrices, vertexConsumers, beamRadius, 260.0f, timeSeconds, Math.min(1.0f, circleProgress * 1.4f));
            matrices.popPose();

            // 高空（y = 14）与时空撕裂共振的三轴北欧卢恩星盘陀螺仪
            matrices.pushPose();
            matrices.translate(0.0, 14.0, 0.0);
            UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, UltimateFx.NORSE,
                    14.0f * circleProgress, timeSeconds, 0.82f);
            matrices.popPose();

            if (VfxConfig.isEnhanced()) {
                matrices.pushPose();
                matrices.translate(0.0, 24.0, 0.0);
                UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, UltimateFx.NORSE,
                        21.5f * circleProgress, -timeSeconds * 0.9f, 0.76f);
                matrices.popPose();
            }

            // 2. 环绕玩家脚下缓慢展开的巨型古弗萨克卢恩九芒星魔法阵（最大半径 22 格）
            matrices.pushPose();
            matrices.translate(0.0, 0.15, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, 22.0f * circleProgress, timeSeconds * 0.9f, 0.96f);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 16.0f * circleProgress, timeSeconds * 0.9f, 0.88f, true);
            matrices.translate(0.0, 1.1, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, 13.5f * circleProgress, -timeSeconds * 1.3f, 0.80f);
            matrices.popPose();

            // 世界撕裂瞬间（RIFT_START）爆发卢恩神威冲击波光墙
            float ageF = entity.getAgeTicks() + tickDelta;
            if (ageF >= WorldRiftEntity.RIFT_START && ageF < WorldRiftEntity.RIFT_START + 55.0f) {
                UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.NORSE,
                        (ageF - WorldRiftEntity.RIFT_START) / 55.0f, 72.0f, 0.95f);
            }

            // 3. 玩家背后垂直缓慢展开的巨大旋转卢恩九芒星魔法阵（最大半径 18 格）
            matrices.pushPose();
            matrices.translate(0.0, 4.2, 0.0);
            matrices.mulPose(Axis.YP.rotationDegrees(-entity.getOwnerYaw()));
            matrices.translate(0.0, 0.0, -2.6);
            matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, 18.0f * circleProgress, timeSeconds * 0.85f, 0.94f);
            matrices.translate(0.0, -0.45, 0.0);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 11.5f * circleProgress, -timeSeconds * 1.35f, 0.78f, true);
            matrices.popPose();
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
    }

    @Override
    public boolean shouldRender(WorldRiftEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
