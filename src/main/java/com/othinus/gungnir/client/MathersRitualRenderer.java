package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.MathersRitualEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 马瑟斯终极奥义渲染器 —— 「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」：
 * - 东/西/南/北四方同时展开 火(五芒阵) / 水(雪花阵) / 风(雷纹三角阵) / 土(黄金十字阵) 四座独立元素大阵；
 * - 四座大阵向中央卡巴拉枢纽汇聚四条元素能量弦，中央悬浮多层立体几何融合圣阵！
 */
public class MathersRitualRenderer extends EntityRenderer<MathersRitualEntity, EntityHolderRenderState<MathersRitualEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public MathersRitualRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<MathersRitualEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(MathersRitualEntity entity, EntityHolderRenderState<MathersRitualEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<MathersRitualEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        MathersRitualEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float age = entity.getRitualAge() + tickDelta;
        float t = age / 20.0f;
        float fadeIn = Math.min(1.0f, age / 18.0f);
        float fadeOut = age > (MathersRitualEntity.MAX_LIFETIME - 15)
                ? Math.max(0.0f, (MathersRitualEntity.MAX_LIFETIME - age) / 15.0f)
                : 1.0f;
        float alpha = fadeIn * fadeOut;
        if (alpha <= 0.01f) return;

        float expand = Math.min(1.0f, age / 30.0f);
        float burstScale = (age >= 116.0f) ? (1.0f + (age - 116.0f) * 0.14f) : 1.0f;

        matrices.pushPose();

        // 1. 中央巨型卡巴拉神名六芒星融合大阵（地面 20 格 + 空中倾斜立体双环）
        matrices.pushPose();
        matrices.translate(0.0, 0.15, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 20.0f * expand * burstScale, t * 0.9f, alpha * 0.95f);
        matrices.translate(0.0, 4.8, 0.0);
        matrices.mulPose(Axis.YP.rotationDegrees(t * 25.0f));
        matrices.mulPose(Axis.XP.rotationDegrees(35.0f));
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 11.5f * expand * burstScale, -t * 1.3f, alpha * 0.88f);
        matrices.popPose();

        // 2. 东/西/南/北四方独立四元素大阵（火=1, 水=2, 风=3, 土=0）+ 辉光外环
        float dist = 16.5f * expand;
        float[][] dirs = {{dist, 0}, {-dist, 0}, {0, dist}, {0, -dist}};
        int[] themes = {1, 2, 3, 0}; // 东火、西水、南风、北土
        float[][] elemRgb = {{1.0f, 0.35f, 0.2f}, {0.3f, 0.82f, 1.0f}, {0.55f, 1.0f, 0.8f}, {1.0f, 0.82f, 0.35f}};
        for (int i = 0; i < 4; i++) {
            float ox = dirs[i][0];
            float oz = dirs[i][1];
            matrices.pushPose();
            matrices.translate(ox, 0.25, oz);
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 7.2f * expand, (i % 2 == 0 ? 1 : -1) * t * 1.4f, alpha * 0.92f, themes[i]);
            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.02f, 7.6f * expand, 0.22f,
                    elemRgb[i][0], elemRgb[i][1], elemRgb[i][2], alpha * 0.9f);
            matrices.popPose();

            // 36t 后四元素能量弦向中央卡巴拉核心汇聚！
            if (age >= 36.0f) {
                float linkAlpha = Math.min(1.0f, (age - 36.0f) / 15.0f) * alpha;
                MagicRenderHelper.drawPointToPointBeam(matrices, vertexConsumers,
                        ox, 0.4f, oz,
                        0.0f, 4.8f, 0.0f,
                        0.38f, linkAlpha * 0.85f, i == 0);
            }
        }

        // 「特效增强」模式：四方元素阵上方各悬小型星盘陀螺仪 + 连接四方构成卡巴拉结界菱形
        if (VfxConfig.isEnhanced()) {
            UltimateFx.Style[] elemStyles = {UltimateFx.ENOCHIAN, UltimateFx.STYX, UltimateFx.TAOIST, UltimateFx.GOLDEN};
            for (int i = 0; i < 4; i++) {
                float ox = dirs[i][0];
                float oz = dirs[i][1];
                matrices.pushPose();
                matrices.translate(ox, 2.8, oz);
                UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, elemStyles[i], 3.4f * expand, (i % 2 == 0 ? 1 : -1) * t * 1.4f, alpha * 0.86f);
                matrices.popPose();

                // 菱形互连光束（东→南→西→北→东）
                int next = (i + 1) % 4;
                int[] ringOrder = {0, 2, 1, 3};
                float[] p0 = dirs[ringOrder[i]];
                float[] p1 = dirs[ringOrder[next]];
                MagicRenderHelper.drawPointToPointBeam(matrices, vertexConsumers,
                        p0[0], 0.55f, p0[1], p1[0], 0.55f, p1[1], 0.24f, alpha * 0.72f, i == 0);
            }
        }

        // 3. 115t 终局四元素合一星核闪耀 + 卡巴拉光墙冲击波
        if (age >= 115.0f) {
            float starAlpha = fadeOut;
            matrices.pushPose();
            matrices.translate(0.0, 4.8, 0.0);
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                    4.2f * burstScale, 18.0f * burstScale, t * 2.0f, starAlpha);
            matrices.popPose();
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.GOLDEN,
                    Math.min(1.0f, (age - 115.0f) / 20.0f), 48.0f, starAlpha);
        }

        matrices.popPose();
    }

    @Override
    public boolean shouldRender(MathersRitualEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
