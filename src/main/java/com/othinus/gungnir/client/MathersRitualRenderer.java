package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.MathersRitualEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * 马瑟斯终极奥义渲染器 —— 「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」：
 * - 东/西/南/北四方同时展开 火(五芒阵) / 水(雪花阵) / 风(雷纹三角阵) / 土(黄金十字阵) 四座独立元素大阵；
 * - 四座大阵向中央卡巴拉枢纽汇聚四条元素能量弦，中央悬浮多层立体几何融合圣阵！
 */
public class MathersRitualRenderer extends EntityRenderer<MathersRitualEntity, EntityHolderRenderState<MathersRitualEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");

    public MathersRitualRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<MathersRitualEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(MathersRitualEntity entity, EntityHolderRenderState<MathersRitualEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<MathersRitualEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        MathersRitualEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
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

        matrices.push();

        // 1. 中央巨型卡巴拉神名六芒星融合大阵（地面 20 格 + 空中倾斜立体双环）
        matrices.push();
        matrices.translate(0.0, 0.15, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 20.0f * expand * burstScale, t * 0.9f, alpha * 0.95f);
        matrices.translate(0.0, 4.8, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 25.0f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(35.0f));
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 11.5f * expand * burstScale, -t * 1.3f, alpha * 0.88f);
        matrices.pop();

        // 2. 东/西/南/北四方独立四元素大阵（火=1, 水=2, 风=3, 土=0）+ 辉光外环
        float dist = 16.5f * expand;
        float[][] dirs = {{dist, 0}, {-dist, 0}, {0, dist}, {0, -dist}};
        int[] themes = {1, 2, 3, 0}; // 东火、西水、南风、北土
        float[][] elemRgb = {{1.0f, 0.35f, 0.2f}, {0.3f, 0.82f, 1.0f}, {0.55f, 1.0f, 0.8f}, {1.0f, 0.82f, 0.35f}};
        for (int i = 0; i < 4; i++) {
            float ox = dirs[i][0];
            float oz = dirs[i][1];
            matrices.push();
            matrices.translate(ox, 0.25, oz);
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 7.2f * expand, (i % 2 == 0 ? 1 : -1) * t * 1.4f, alpha * 0.92f, themes[i]);
            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.02f, 7.6f * expand, 0.22f,
                    elemRgb[i][0], elemRgb[i][1], elemRgb[i][2], alpha * 0.9f);
            matrices.pop();

            // 36t 后四元素能量弦向中央卡巴拉核心汇聚！
            if (age >= 36.0f) {
                float linkAlpha = Math.min(1.0f, (age - 36.0f) / 15.0f) * alpha;
                MagicRenderHelper.drawPointToPointBeam(matrices, vertexConsumers,
                        ox, 0.4f, oz,
                        0.0f, 4.8f, 0.0f,
                        0.38f, linkAlpha * 0.85f, i == 0);
            }
        }

        // 3. 115t 终局四元素合一星核闪耀 + 卡巴拉光墙冲击波
        if (age >= 115.0f) {
            float starAlpha = fadeOut;
            matrices.push();
            matrices.translate(0.0, 4.8, 0.0);
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                    4.2f * burstScale, 18.0f * burstScale, t * 2.0f, starAlpha);
            matrices.pop();
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.GOLDEN,
                    Math.min(1.0f, (age - 115.0f) / 20.0f), 48.0f, starAlpha);
        }

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    public Identifier getTexture(MathersRitualEntity entity) {
        return WHITE_TEX;
    }
}
