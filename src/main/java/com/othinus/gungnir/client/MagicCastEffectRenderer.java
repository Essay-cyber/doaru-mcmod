package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * 分等级进化的施法魔法阵渲染器（Tier 1 ~ Tier 4 随魔法等级逐级增加层数、半径与光柱特效）。
 */
public class MagicCastEffectRenderer extends EntityRenderer<MagicCastEffectEntity, EntityHolderRenderState<MagicCastEffectEntity>> {

    private static final Identifier TEX = Identifier.of(GungnirMod.MOD_ID, "textures/item/rune_stone.png");

    public MagicCastEffectRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<MagicCastEffectEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(MagicCastEffectEntity entity, EntityHolderRenderState<MagicCastEffectEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<MagicCastEffectEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        MagicCastEffectEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        int tier = entity.getTier();
        int theme = entity.getColorTheme();
        float progress = MathHelper.clamp((entity.getEffectAge() + tickDelta) / (float) entity.getMaxAge(), 0.0f, 1.0f);
        float time = (entity.getWorld().getTime() + tickDelta) / 20.0f;

        // 快速展开 + 尾段优雅淡出
        float expand = Math.min(1.0f, progress * 4.5f);
        float smoothExpand = expand * expand * (3.0f - 2.0f * expand);
        float fadeOut = progress > 0.65f ? Math.max(0.0f, 1.0f - (progress - 0.65f) / 0.35f) : 1.0f;
        float alpha = fadeOut * 0.92f;
        if (alpha <= 0.01f) return;

        float castYaw = entity.getCastYaw();

        // === Tier 1+: 玩家正前方垂直施法魔法阵（按元素/派系呈现专属几何纹样） ===
        matrices.push();
        matrices.translate(0.0, 1.35, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-castYaw));
        matrices.translate(0.0, 0.0, 1.75);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
        float frontR = (tier == 1 ? 2.2f : (tier == 2 ? 3.0f : 3.8f)) * smoothExpand;
        MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, frontR, time * (1.1f + tier * 0.25f), alpha, theme);
        matrices.pop();

        // === Tier 2+: 脚下展开专属水平旋转魔法阵（不加多余光柱，保持干净利落） ===
        if (tier >= 2) {
            matrices.push();
            matrices.translate(0.0, 0.12, 0.0);
            float groundR = (tier == 2 ? 4.0f : (tier == 3 ? 6.2f : 9.2f)) * smoothExpand;
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, groundR, -time * (1.0f + tier * 0.2f), alpha, theme);
            if (tier >= 3) {
                matrices.translate(0.0, 0.38, 0.0);
                MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, groundR * 0.62f, time * 1.6f, alpha * 0.78f, theme);
            }
            matrices.pop();
        }

        // === Tier 3+: 背后垂直神威光轮（彻底移除 Tier 3 多余冲天光柱！） ===
        if (tier >= 3) {
            matrices.push();
            matrices.translate(0.0, 2.2, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-castYaw));
            matrices.translate(0.0, 0.0, -1.6);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
            float backR = (tier == 3 ? 4.8f : 7.4f) * smoothExpand;
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, backR, time * 1.3f, alpha * 0.85f, theme);
            matrices.pop();
        }

        // === Tier 4（终极仪式/北欧王座等大招）: 专属古弗萨克卢恩文字九芒星大阵 + 扩散冲击波光墙 ===
        if (tier >= 4) {
            UltimateFx.Style st = switch (theme) {
                case MagicCastEffectEntity.COLOR_FIRE -> UltimateFx.ENOCHIAN;
                case MagicCastEffectEntity.COLOR_COSMIC -> UltimateFx.NORSE;
                case MagicCastEffectEntity.COLOR_GOLD -> UltimateFx.CHRISTIAN;
                default -> UltimateFx.NORSE;
            };
            matrices.push();
            matrices.translate(0.0, 0.16, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, st, 16.0f * smoothExpand, time * 1.2f, alpha * 0.95f);
            UltimateFx.drawShockwave(matrices, vertexConsumers, st, progress, 34.0f, alpha * 0.85f);
            matrices.pop();

            matrices.push();
            matrices.translate(0.0, 4.2, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, st, 10.5f * smoothExpand, -time * 1.8f, alpha * 0.82f);
            matrices.pop();

            matrices.push();
            MagicRenderHelper.drawSkyBeam(matrices, vertexConsumers, 0.75f * fadeOut, 42.0f, time * 1.5f, alpha * 0.45f);
            matrices.pop();
        }

        super.render(state, matrices, vertexConsumers, light);
    }

    public Identifier getTexture(MagicCastEffectEntity entity) {
        return TEX;
    }
}
