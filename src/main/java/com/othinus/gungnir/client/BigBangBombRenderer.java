package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.BigBangBombEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * 亚雷斯塔顶点术式渲染器 —— 「冲击之杖 · 十倍宇宙大爆炸 (Big Bang Bomb ×10)」：
 * - [0~68t] 上空 8 格凝聚高能紫金宇宙奇点 + 高速倾斜双卡巴拉轨道环 + 45t 起连环扩张十倍增幅冲击环；
 * - [70~115t] 奇点轰然绽放为巨型膨胀超新星光球与多层立体宇宙冲击波环！
 */
public class BigBangBombRenderer extends EntityRenderer<BigBangBombEntity> {

    private static final Identifier WHITE_TEX = new Identifier("minecraft", "textures/misc/white.png");

    public BigBangBombRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(BigBangBombEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        float age = entity.getBombAge() + tickDelta;
        float t = age / 20.0f;
        float fadeOut = age > (BigBangBombEntity.MAX_LIFETIME - 20)
                ? Math.max(0.0f, (BigBangBombEntity.MAX_LIFETIME - age) / 20.0f)
                : 1.0f;
        if (fadeOut <= 0.01f) return;

        matrices.push();
        matrices.translate(0.0, 8.0, 0.0);

        if (age < 70.0f) {
            // === 阶段 1 & 2：宇宙奇点坍缩 + 十倍增幅脉冲 ===
            float appear = Math.min(1.0f, age / 15.0f);
            float amp = (age >= 45.0f) ? (1.0f + ((age - 45.0f) / 25.0f) * 1.4f) : 1.0f;

            // 中心高密度奇点星核
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                    1.6f * appear * amp, 6.5f * appear * amp, t * 2.5f, appear);

            // 高速交错倾斜紫金宇宙轨道环 A
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 75.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(52.0f));
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 7.5f * appear * amp, t * 2.0f, appear * 0.9f, 4);
            matrices.pop();

            // 高速交错倾斜轨道环 B
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-t * 95.0f));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(58.0f));
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, 5.2f * appear * amp, -t * 2.4f, appear * 0.85f, 1);
            matrices.pop();

            // 45~69t：十倍增幅扩张波纹（每 6 ticks 扩散一圈）
            if (age >= 45.0f) {
                float waveProg = ((age - 45.0f) % 8.0f) / 8.0f;
                float waveR = 3.0f + waveProg * 22.0f;
                MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, waveR, t * 3.0f, (1.0f - waveProg) * 0.9f, 0);
            }
        } else {
            // === 阶段 3（70~115t）：十倍宇宙大爆炸超新星膨胀！ ===
            float exp = (age - 70.0f) / 45.0f; // 0 -> 1
            float eased = 1.0f - (1.0f - exp) * (1.0f - exp);
            float coreR = 5.0f + eased * 18.0f;
            float rayR = 14.0f + eased * 32.0f;

            // 耀眼膨胀超新星核心
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, coreR, rayR, t * 3.0f, fadeOut);

            // 三组正交急速膨胀的宇宙冲击波光环
            float ringR = 10.0f + eased * 34.0f;
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, ringR, t * 2.5f, fadeOut * 0.92f, 4);

            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, ringR * 0.85f, -t * 2.8f, fadeOut * 0.8f, 1);
            matrices.pop();

            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90.0f));
            MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, ringR * 0.85f, t * 2.8f, fadeOut * 0.8f, 0);
            matrices.pop();
        }

        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(BigBangBombEntity entity) {
        return WHITE_TEX;
    }
}
