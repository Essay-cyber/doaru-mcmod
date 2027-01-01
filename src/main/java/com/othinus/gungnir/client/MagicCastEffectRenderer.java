package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 分等级进化的施法魔法阵渲染器（Tier 1 ~ Tier 4 随魔法等级逐级增加层数、半径与光柱特效）。
 */
public class MagicCastEffectRenderer extends EntityRenderer<MagicCastEffectEntity, EntityHolderRenderState<MagicCastEffectEntity>> {

    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "textures/item/rune_stone.png");

    public MagicCastEffectRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<MagicCastEffectEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(MagicCastEffectEntity entity, EntityHolderRenderState<MagicCastEffectEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<MagicCastEffectEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        MagicCastEffectEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        int tier = entity.getTier();
        int theme = entity.getColorTheme();
        float progress = Mth.clamp((entity.getEffectAge() + tickDelta) / (float) entity.getMaxAge(), 0.0f, 1.0f);
        float time = (entity.level().getGameTime() + tickDelta) / 20.0f;

        // 快速展开 + 尾段优雅淡出
        float expand = Math.min(1.0f, progress * 4.5f);
        float smoothExpand = expand * expand * (3.0f - 2.0f * expand);
        float fadeOut = progress > 0.65f ? Math.max(0.0f, 1.0f - (progress - 0.65f) / 0.35f) : 1.0f;
        float alpha = fadeOut * 0.92f;
        if (alpha <= 0.01f) return;

        float castYaw = entity.getCastYaw();
        float[] themeRgb = UltimateFx.rgb(ScreenFx.themeColor(theme));
        boolean enhanced = VfxConfig.isEnhanced();

        // === Tier 1+: 玩家正前方垂直施法魔法阵（按元素/派系呈现专属几何纹样 + 外圈反向星盘断弧） ===
        matrices.pushPose();
        matrices.translate(0.0, 1.35, 0.0);
        matrices.mulPose(Axis.YP.rotationDegrees(-castYaw));
        matrices.translate(0.0, 0.0, 1.75);
        matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
        float frontR = (tier == 1 ? 2.2f : (tier == 2 ? 3.0f : 3.8f)) * smoothExpand;
        MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, frontR, time * (1.1f + tier * 0.25f), alpha, theme);
        UltimateFx.drawConcentricArcs(matrices, vertexConsumers, 0.02f, frontR * 1.14f, 0.09f + tier * 0.02f,
                tier == 1 ? 4 : 6, 0.52f, -time * (1.4f + tier * 0.2f),
                themeRgb[0], themeRgb[1], themeRgb[2], alpha * 0.78f);
        matrices.popPose();

        // 增强模式：在前方阵与玩家中心之间追加 2 道渐缩串联悬浮星环（绝无多余冲天光柱）
        if (enhanced && tier <= 3) {
            for (int k = 1; k <= 2; k++) {
                float zOff = 1.75f - k * 0.48f;
                float ringR = frontR * (0.72f - k * 0.16f);
                matrices.pushPose();
                matrices.translate(0.0, 1.35, 0.0);
                matrices.mulPose(Axis.YP.rotationDegrees(-castYaw));
                matrices.translate(0.0, 0.0, zOff);
                matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
                UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, ringR, 0.07f,
                        themeRgb[0], themeRgb[1], themeRgb[2], alpha * 0.72f);
                UltimateFx.drawConcentricArcs(matrices, vertexConsumers, 0.01f, ringR * 1.12f, 0.05f,
                        4, 0.48f, (k == 1 ? 1 : -1) * time * 1.8f, 1.0f, 0.96f, 0.88f, alpha * 0.65f);
                matrices.popPose();
            }
        }

        // === Tier 2+: 脚下展开专属水平旋转魔法阵 + 轻盈低矮上升微光能量丝（绝不堆多余光柱） ===
        if (tier >= 2) {
            matrices.pushPose();
            matrices.translate(0.0, 0.12, 0.0);
            float groundR = (tier == 2 ? 4.0f : (tier == 3 ? 6.2f : 9.2f)) * smoothExpand;
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, groundR, -time * (1.0f + tier * 0.2f), alpha, theme);
            if (tier >= 3) {
                matrices.translate(0.0, 0.38, 0.0);
                MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, groundR * 0.62f, time * 1.6f, alpha * 0.78f, theme);
            }
            if (tier == 2 || tier == 3) {
                UltimateFx.drawRisingRunicPillars(matrices, vertexConsumers, groundR * 0.94f,
                        enhanced ? (tier == 2 ? 2.6f : 4.2f) : (tier == 2 ? 2.2f : 3.4f),
                        enhanced ? (tier == 2 ? 12 : 16) : (tier == 2 ? 6 : 8),
                        time * 1.1f, themeRgb[0], themeRgb[1], themeRgb[2], alpha * (enhanced ? 0.78f : 0.62f));
            }
            matrices.popPose();
        }

        // === Tier 3+: 背后垂直神威光轮（彻底移除 Tier 3 多余冲天光柱！） ===
        if (tier >= 3) {
            matrices.pushPose();
            matrices.translate(0.0, 2.2, 0.0);
            matrices.mulPose(Axis.YP.rotationDegrees(-castYaw));
            matrices.translate(0.0, 0.0, -1.6);
            matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
            float backR = (tier == 3 ? 4.8f : 7.4f) * smoothExpand;
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, backR, time * 1.3f, alpha * 0.85f, theme);
            matrices.popPose();
        }

        // === Tier 4（终极仪式/北欧王座等大招）: 专属咒文星形大阵 + 小型星盘陀螺 + 扩散冲击波光墙 ===
        if (tier >= 4) {
            UltimateFx.Style st = switch (theme) {
                case MagicCastEffectEntity.COLOR_FIRE -> UltimateFx.ENOCHIAN;
                case MagicCastEffectEntity.COLOR_FROST -> UltimateFx.STYX;
                case MagicCastEffectEntity.COLOR_THUNDER -> UltimateFx.THELEMA;
                case MagicCastEffectEntity.COLOR_COSMIC -> UltimateFx.NORSE;
                case MagicCastEffectEntity.COLOR_GOLD -> UltimateFx.CHRISTIAN;
                default -> UltimateFx.NORSE;
            };
            matrices.pushPose();
            matrices.translate(0.0, 0.16, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, st, 16.0f * smoothExpand, time * 1.2f, alpha * 0.95f);
            UltimateFx.drawShockwave(matrices, vertexConsumers, st, progress, 34.0f, alpha * 0.85f);
            matrices.popPose();

            matrices.pushPose();
            matrices.translate(0.0, 4.2, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, st, 10.5f * smoothExpand, -time * 1.8f, alpha * 0.82f);
            UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, st, 5.4f * smoothExpand, time * 1.4f, alpha * 0.86f);
            matrices.popPose();

            matrices.pushPose();
            MagicRenderHelper.drawSkyBeam(matrices, vertexConsumers, 0.75f * fadeOut, 42.0f, time * 1.5f, alpha * 0.45f);
            matrices.popPose();

            if (enhanced) {
                matrices.pushPose();
                matrices.translate(0.0, 7.5, 0.0);
                UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, st, 7.6f * smoothExpand, -time * 1.7f, alpha * 0.84f);
                UltimateFx.drawArcaneLightningRing(matrices, vertexConsumers, 0.0f, 12.2f * smoothExpand, 8, time * 1.2f,
                        themeRgb[0], themeRgb[1], themeRgb[2], alpha * 0.86f);
                matrices.popPose();
            }
        }
    }

    @Override
    public boolean shouldRender(MagicCastEffectEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
