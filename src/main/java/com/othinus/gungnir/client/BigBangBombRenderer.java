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
public class BigBangBombRenderer extends EntityRenderer<BigBangBombEntity, EntityHolderRenderState<BigBangBombEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");

    public BigBangBombRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<BigBangBombEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(BigBangBombEntity entity, EntityHolderRenderState<BigBangBombEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<BigBangBombEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        BigBangBombEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float age = entity.getBombAge() + tickDelta;
        float t = age / 20.0f;
        float fadeOut = age > (BigBangBombEntity.MAX_LIFETIME - 20)
                ? Math.max(0.0f, (BigBangBombEntity.MAX_LIFETIME - age) / 20.0f)
                : 1.0f;
        if (fadeOut <= 0.01f) return;

        matrices.push();

        // 地面投影：泰勒玛《法之书》93 巴比伦七芒星铭文大阵
        float groundExpand = Math.min(1.0f, age / 20.0f);
        matrices.push();
        matrices.translate(0.0, 0.14, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.THELEMA, 19.0f * groundExpand, t * 1.3f, fadeOut * 0.9f);
        if (age >= 70.0f) {
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.THELEMA, (age - 70.0f) / 45.0f, 62.0f, fadeOut);
        }
        matrices.pop();

        matrices.translate(0.0, 8.0, 0.0);

        if (age < 70.0f) {
            // === 阶段 1 & 2：宇宙奇点坍缩 + 十倍增幅脉冲 ===
            float appear = Math.min(1.0f, age / 15.0f);
            float amp = (age >= 45.0f) ? (1.0f + ((age - 45.0f) / 25.0f) * 1.4f) : 1.0f;

            // 中心高密度奇点星核
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                    2.0f * appear * amp, 8.0f * appear * amp, t * 2.5f, appear);

            // 高速交错倾斜泰勒玛七芒星铭文轨道环 A
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 75.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(52.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.THELEMA, 9.2f * appear * amp, t * 2.0f, appear * 0.92f);
            matrices.pop();

            // 高速交错倾斜轨道环 B
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-t * 95.0f));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(58.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 6.6f * appear * amp, -t * 2.4f, appear * 0.85f);
            matrices.pop();

            // 45~69t：十倍增幅扩张辉光波纹（每 8 ticks 扩散一圈）
            if (age >= 45.0f) {
                float waveProg = ((age - 45.0f) % 8.0f) / 8.0f;
                float waveR = 3.0f + waveProg * 26.0f;
                UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, waveR, 0.55f, 0.72f, 0.48f, 1.0f, (1.0f - waveProg) * 0.95f);
            }
        } else {
            // === 阶段 3（70~115t）：十倍宇宙大爆炸超新星膨胀！ ===
            float exp = (age - 70.0f) / 45.0f; // 0 -> 1
            float eased = 1.0f - (1.0f - exp) * (1.0f - exp);
            float coreR = 6.5f + eased * 22.0f;
            float rayR = 16.0f + eased * 38.0f;

            // 耀眼膨胀超新星核心 + 双层宇宙膨胀等离子球
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, coreR, rayR, t * 3.0f, fadeOut);
            UltimateFx.drawSphere(matrices, vertexConsumers, 4.0f + eased * 30.0f, 0.72f, 0.48f, 1.0f, fadeOut * 0.38f);
            UltimateFx.drawSphere(matrices, vertexConsumers, 2.5f + eased * 18.0f, 0.55f, 0.96f, 1.0f, fadeOut * 0.55f);

            // 三组正交急速膨胀的泰勒玛宇宙铭文冲击波光环
            float ringR = 12.0f + eased * 44.0f;
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.THELEMA, ringR, t * 2.5f, fadeOut * 0.92f);

            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, ringR * 0.9f, 0.9f, 0.48f, 0.96f, 1.0f, fadeOut * 0.85f);
            matrices.pop();

            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90.0f));
            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, ringR * 0.9f, 0.9f, 1.0f, 0.82f, 0.42f, fadeOut * 0.85f);
            matrices.pop();
        }

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    public Identifier getTexture(BigBangBombEntity entity) {
        return WHITE_TEX;
    }
}
