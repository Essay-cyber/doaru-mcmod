package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * 蔷薇十字顶级超绝者双模式 3D 渲染器：
 * - MODE_KINGSFORD (0)：苍白金色大宇宙行星轨道圆盘（三层同心旋转行星星轨 + 十二宫封缄阵）；
 * - MODE_CRC (1)：绯红黑金研钵状假地狱三层阶梯阵 + 78 张塔罗倾斜高速旋转光环 + 顶部 Ain Soph Aur 无限光星核！
 */
public class RosicrucianDomainRenderer extends EntityRenderer<RosicrucianDomainEntity> {

    private static final Identifier WHITE_TEX = new Identifier("minecraft", "textures/misc/white.png");

    public RosicrucianDomainRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(RosicrucianDomainEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        float age = entity.getDomainAge() + tickDelta;
        int mode = entity.getDomainMode();
        float t = age / 20.0f;
        float fadeIn = Math.min(1.0f, age / 15.0f);
        float fadeOut = age > (RosicrucianDomainEntity.MAX_LIFETIME - 16)
                ? Math.max(0.0f, (RosicrucianDomainEntity.MAX_LIFETIME - age) / 16.0f)
                : 1.0f;
        float alpha = fadeIn * fadeOut;
        if (alpha <= 0.01f) return;

        float expand = Math.min(1.0f, age / 25.0f);
        float burst = (age >= 70.0f) ? (1.0f + (age - 70.0f) * 0.04f) : 1.0f;

        matrices.push();
        if (mode == RosicrucianDomainEntity.MODE_KINGSFORD) {
            // === 安娜·金斯福德：唱歌的圆盘 · 大宇宙行星轨道 ===
            matrices.translate(0.0, 0.2, 0.0);
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 18.0f * expand * burst, t * 0.8f, alpha * 0.95f, 0);

            // 高空悬垂的大宇宙倾斜行星轨道圆盘 A & B
            matrices.translate(0.0, 10.0, 0.0);
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 22.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25.0f));
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 14.0f * expand * burst, -t * 1.1f, alpha * 0.88f, 2);
            matrices.pop();

            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-t * 30.0f));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(28.0f));
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 10.0f * expand * burst, t * 1.5f, alpha * 0.85f, 0);
            matrices.pop();

            if (age >= 68.0f) {
                MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, 3.6f * burst, 18.0f * burst, t * 2.0f, fadeOut);
            }
        } else {
            // === CRC：研钵状假地狱三层阶梯阵 + 78 张塔罗黄金圆环 + 无限光 ===
            // 三层由窄到宽的研钵状假地狱阶梯法阵
            matrices.push();
            matrices.translate(0.0, 0.2, 0.0);
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 11.0f * expand * burst, t * 1.1f, alpha * 0.92f, 1);
            matrices.translate(0.0, 4.5, 0.0);
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 16.5f * expand * burst, -t * 1.3f, alpha * 0.88f, 4);
            matrices.translate(0.0, 5.5, 0.0);
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 22.0f * expand * burst, t * 0.9f, alpha * 0.85f, 1);
            matrices.pop();

            // 78 张塔罗倾斜黄金圆环 + 顶部 Ain Soph Aur 无限光星核
            matrices.push();
            matrices.translate(0.0, 14.0, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 45.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(40.0f));
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 13.0f * expand * burst, t * 1.8f, alpha * 0.92f, 0);
            matrices.pop();

            if (age >= 68.0f) {
                matrices.push();
                matrices.translate(0.0, 14.0, 0.0);
                MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, 4.5f * burst, 22.0f * burst, t * 2.4f, fadeOut);
                matrices.pop();
            }
        }
        matrices.pop();

        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(RosicrucianDomainEntity entity) {
        return WHITE_TEX;
    }
}
