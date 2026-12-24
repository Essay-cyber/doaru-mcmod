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
public class RosicrucianDomainRenderer extends EntityRenderer<RosicrucianDomainEntity, EntityHolderRenderState<RosicrucianDomainEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");

    public RosicrucianDomainRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<RosicrucianDomainEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(RosicrucianDomainEntity entity, EntityHolderRenderState<RosicrucianDomainEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<RosicrucianDomainEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        RosicrucianDomainEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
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
            // === 安娜·金斯福德：唱歌的圆盘 · 大宇宙蔷薇铭文行星轨道 ===
            matrices.push();
            matrices.translate(0.0, 0.2, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.ROSE, 23.0f * expand * burst, t * 0.8f, alpha * 0.95f);
            if (age >= 68.0f) {
                UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.ROSE,
                        Math.min(1.0f, (age - 68.0f) / 38.0f), 50.0f, fadeOut);
            }
            matrices.pop();

            // 高空悬垂的大宇宙倾斜行星轨道圆盘 A & B
            matrices.translate(0.0, 11.0, 0.0);
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 22.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.ROSE, 16.5f * expand * burst, -t * 1.1f, alpha * 0.90f);
            matrices.pop();

            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-t * 30.0f));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(28.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 12.0f * expand * burst, t * 1.5f, alpha * 0.86f);
            matrices.pop();

            if (age >= 68.0f) {
                MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, 4.2f * burst, 21.0f * burst, t * 2.0f, fadeOut);
            }
        } else {
            // === CRC：研钵状假地狱三层蔷薇铭文阶梯阵 + 78 张塔罗黄金圆环 + 无限光 ===
            matrices.push();
            matrices.translate(0.0, 0.2, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.ROSE, 13.0f * expand * burst, t * 1.1f, alpha * 0.94f);
            if (age >= 68.0f) {
                UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.ROSE,
                        Math.min(1.0f, (age - 68.0f) / 40.0f), 56.0f, fadeOut);
            }
            matrices.translate(0.0, 5.0, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.ROSE, 19.5f * expand * burst, -t * 1.3f, alpha * 0.90f);
            matrices.translate(0.0, 6.0, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.ROSE, 26.5f * expand * burst, t * 0.9f, alpha * 0.86f);
            matrices.pop();

            // 78 张塔罗倾斜黄金铭文圆环 + 顶部 Ain Soph Aur 无限光星核
            matrices.push();
            matrices.translate(0.0, 15.5, 0.0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 45.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(40.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 15.5f * expand * burst, t * 1.8f, alpha * 0.94f);
            matrices.pop();

            if (age >= 68.0f) {
                matrices.push();
                matrices.translate(0.0, 15.5, 0.0);
                MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, 5.2f * burst, 25.0f * burst, t * 2.4f, fadeOut);
                matrices.pop();
            }
        }
        matrices.pop();

        super.render(state, matrices, vertexConsumers, light);
    }

    public Identifier getTexture(RosicrucianDomainEntity entity) {
        return WHITE_TEX;
    }
}
