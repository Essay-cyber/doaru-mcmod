package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.ThrownGungnirEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.Iterator;

/**
 * 投掷主神之枪渲染器：
 * - 渲染主神之枪本体
 * - 渲染留存 10 秒的飞行时空撕裂轨迹
 * - 落地后渲染缓慢展开至半径 10 格的华丽魔法阵
 * - 展开 3 秒后渲染直冲天际的魔法激光
 */
public class ThrownGungnirRenderer extends EntityRenderer<ThrownGungnirEntity, EntityHolderRenderState<ThrownGungnirEntity>> {

    private static final Identifier TEXTURE = Identifier.of(GungnirMod.MOD_ID, "textures/item/gungnir.png");
    private final ItemRenderer itemRenderer;
    private final ItemStack renderStack = new ItemStack(GungnirMod.GUNGNIR_ITEM);

    public ThrownGungnirRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.itemRenderer = net.minecraft.client.MinecraftClient.getInstance().getItemRenderer();
    }

    @Override
    public EntityHolderRenderState<ThrownGungnirEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(ThrownGungnirEntity entity, EntityHolderRenderState<ThrownGungnirEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<ThrownGungnirEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        ThrownGungnirEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float timeSeconds = (entity.getWorld().getTime() + tickDelta) / 20.0f;

        // 1. 渲染飞行路径上留存 10 秒的时空撕裂特效
        renderRiftTrail(entity, tickDelta, matrices, vertexConsumers);

        // 2. 渲染主神之枪 3D 本体（模型沿 +Y 轴朝上，将其精准旋转至沿飞行方向笔直前刺）
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(entity.getYaw() - 90.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(entity.getPitch() - 90.0f));
        matrices.scale(1.25f, 1.25f, 1.25f);
        this.itemRenderer.renderItem(
                renderStack,
                ModelTransformationMode.FIXED,
                0xF000F0,
                OverlayTexture.DEFAULT_UV,
                matrices,
                vertexConsumers,
                entity.getWorld(),
                entity.getId()
        );
        matrices.pop();

        // 3. 落地后渲染缓慢展开的北欧卢恩九芒星大阵（放大至 1.35 倍更显震撼）
        int phase = entity.getPhase();
        if (phase >= ThrownGungnirEntity.PHASE_EXPANDING) {
            float circleRadius = entity.getCircleRadius(tickDelta) * 1.35f;
            matrices.push();
            matrices.translate(0.0, 0.12, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, circleRadius, timeSeconds, 0.95f);
            MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, circleRadius * 0.75f, -timeSeconds, 0.85f, true);
            // 第二层微微浮空的辅助旋转卢恩光环
            matrices.translate(0.0, 0.65, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.NORSE, circleRadius * 0.62f, -timeSeconds * 1.4f, 0.75f);
            matrices.pop();
        }

        // 4. 展开完毕 3 秒后，从法阵中心朝天空射出持续 3 秒的魔法激光 + 爆发卢恩光墙冲击波
        if (phase == ThrownGungnirEntity.PHASE_BEAM) {
            float beamT = MathHelper.clamp((entity.getPhaseTicks() + tickDelta) / (float) ThrownGungnirEntity.BEAM_DURATION, 0.0f, 1.0f);
            float radiusBoost = 1.8f + 1.5f * MathHelper.sin(beamT * (float) Math.PI);
            matrices.push();
            MagicRenderHelper.drawSkyBeam(matrices, vertexConsumers, radiusBoost, 240.0f, timeSeconds, 0.96f);
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.NORSE, beamT, 36.0f, 0.9f);
            matrices.pop();
        }

        super.render(state, matrices, vertexConsumers, light);
    }

    private void renderRiftTrail(ThrownGungnirEntity entity, float tickDelta,
                                 MatrixStack matrices, VertexConsumerProvider vertexConsumers) {
        if (entity.riftTrail.size() < 2) return;

        double ex = MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
        double ey = MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
        double ez = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());
        long now = entity.getWorld().getTime();

        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getLightning());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        Iterator<ThrownGungnirEntity.RiftNode> it = entity.riftTrail.iterator();
        ThrownGungnirEntity.RiftNode prev = it.next();
        while (it.hasNext()) {
            ThrownGungnirEntity.RiftNode curr = it.next();
            long age = now - curr.createdWorldTime();
            float lifeAlpha = MathHelper.clamp(1.0f - (age / (float) ThrownGungnirEntity.TRAIL_LIFETIME), 0.0f, 1.0f);
            if (lifeAlpha > 0.01f) {
                Vec3d p0 = prev.pos();
                Vec3d p1 = curr.pos();
                float jitter0 = MathHelper.sin(prev.seed() + age * 0.25f) * 0.16f;
                float jitter1 = MathHelper.sin(curr.seed() + age * 0.25f) * 0.16f;
                MagicRenderHelper.drawSpaceRiftSegment(
                        vc, mat,
                        (float) (p0.x - ex), (float) (p0.y - ey + jitter0), (float) (p0.z - ez),
                        (float) (p1.x - ex), (float) (p1.y - ey + jitter1), (float) (p1.z - ez),
                        0.32f * lifeAlpha + 0.08f,
                        lifeAlpha
                );
            }
            prev = curr;
        }
    }

    public Identifier getTexture(ThrownGungnirEntity entity) {
        return TEXTURE;
    }
}
