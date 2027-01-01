package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.ThrownGungnirEntity;
import org.joml.Matrix4f;

import java.util.Iterator;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 投掷主神之枪渲染器：
 * - 渲染主神之枪本体
 * - 渲染留存 10 秒的飞行时空撕裂轨迹
 * - 落地后渲染缓慢展开至半径 10 格的华丽魔法阵
 * - 展开 3 秒后渲染直冲天际的魔法激光
 */
public class ThrownGungnirRenderer extends EntityRenderer<ThrownGungnirEntity, EntityHolderRenderState<ThrownGungnirEntity>> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "textures/item/gungnir.png");
    private final ItemStack renderStack = new ItemStack(GungnirMod.GUNGNIR_ITEM);

    public ThrownGungnirRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<ThrownGungnirEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(ThrownGungnirEntity entity, EntityHolderRenderState<ThrownGungnirEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<ThrownGungnirEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        ThrownGungnirEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float timeSeconds = (entity.level().getGameTime() + tickDelta) / 20.0f;

        // 1. 渲染飞行路径上留存 10 秒的时空撕裂特效
        renderRiftTrail(entity, tickDelta, matrices, vertexConsumers);

        // 2. 渲染主神之枪 3D 本体（模型沿 +Y 轴朝上，将其精准旋转至沿飞行方向笔直前刺）
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(entity.getYRot() - 90.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(entity.getXRot() - 90.0f));
        matrices.scale(1.25f, 1.25f, 1.25f);
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(
                renderStack,
                ItemDisplayContext.FIXED,
                0xF000F0,
                OverlayTexture.NO_OVERLAY,
                matrices,
                vertexConsumers,
                entity.level(),
                entity.getId()
        );
        // 「特效增强」模式：飞行枪身周围高速旋转紫金穿刺气旋环
        if (VfxConfig.isEnhanced() && entity.getPhase() < ThrownGungnirEntity.PHASE_BEAM) {
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 260.0f));
            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.4f, 1.35f, 0.14f, 0.78f, 0.34f, 1.0f, 0.85f);
            UltimateFx.drawConcentricArcs(matrices, vertexConsumers, -0.3f, 1.65f, 0.12f, 3, 0.55f, -timeSeconds * 5.0f, 1.0f, 0.86f, 0.38f, 0.88f);
            matrices.popPose();
        }
        matrices.popPose();

        // 3. 落地后渲染缓慢展开的北欧卢恩九芒星大阵（放大至 1.35 倍更显震撼）
        int phase = entity.getPhase();
        if (phase >= ThrownGungnirEntity.PHASE_EXPANDING) {
            float circleRadius = entity.getCircleRadius(tickDelta) * 1.35f;
            matrices.pushPose();
            matrices.translate(0.0, 0.12, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, circleRadius, timeSeconds, 0.95f);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, circleRadius * 0.75f, -timeSeconds, 0.85f, true);
            // 第二层微微浮空的辅助旋转卢恩光环
            matrices.translate(0.0, 0.65, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, circleRadius * 0.62f, -timeSeconds * 1.4f, 0.75f);
            matrices.popPose();
        }

        // 4. 展开完毕 3 秒后，从法阵中心朝天空射出持续 3 秒的魔法激光 + 爆发卢恩光墙冲击波
        if (phase == ThrownGungnirEntity.PHASE_BEAM) {
            float beamT = Mth.clamp((entity.getPhaseTicks() + tickDelta) / (float) ThrownGungnirEntity.BEAM_DURATION, 0.0f, 1.0f);
            float radiusBoost = 1.8f + 1.5f * Mth.sin(beamT * (float) Math.PI);
            matrices.pushPose();
            MagicRenderHelper.drawSkyBeam(matrices, vertexConsumers, radiusBoost, 240.0f, timeSeconds, 0.96f);
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.NORSE, beamT, 36.0f, 0.9f);
            matrices.popPose();
        }
    }

    private void renderRiftTrail(ThrownGungnirEntity entity, float tickDelta,
                                 PoseStack matrices, MultiBufferSource vertexConsumers) {
        if (entity.riftTrail.size() < 2) return;

        double ex = Mth.lerp(tickDelta, entity.xo, entity.getX());
        double ey = Mth.lerp(tickDelta, entity.yo, entity.getY());
        double ez = Mth.lerp(tickDelta, entity.zo, entity.getZ());
        long now = entity.level().getGameTime();

        VertexConsumer vc = vertexConsumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();

        Iterator<ThrownGungnirEntity.RiftNode> it = entity.riftTrail.iterator();
        ThrownGungnirEntity.RiftNode prev = it.next();
        while (it.hasNext()) {
            ThrownGungnirEntity.RiftNode curr = it.next();
            long age = now - curr.createdWorldTime();
            float lifeAlpha = Mth.clamp(1.0f - (age / (float) ThrownGungnirEntity.TRAIL_LIFETIME), 0.0f, 1.0f);
            if (lifeAlpha > 0.01f) {
                Vec3 p0 = prev.pos();
                Vec3 p1 = curr.pos();
                float jitter0 = Mth.sin(prev.seed() + age * 0.25f) * 0.16f;
                float jitter1 = Mth.sin(curr.seed() + age * 0.25f) * 0.16f;
                MagicRenderHelper.drawSpaceRiftSegment(
                        vc, mat,
                        (float) (p0.x - ex), (float) (p0.y - ey + jitter0), (float) (p0.z - ez),
                        (float) (p1.x - ex), (float) (p1.y - ey + jitter1), (float) (p1.z - ez),
                        (VfxConfig.isEnhanced() ? 0.50f : 0.32f) * lifeAlpha + 0.08f,
                        lifeAlpha
                );
            }
            prev = curr;
        }
    }

    @Override
    public boolean shouldRender(ThrownGungnirEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
