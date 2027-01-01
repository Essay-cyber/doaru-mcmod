package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 蔷薇十字顶级超绝者双模式 3D 渲染器：
 * - MODE_KINGSFORD (0)：苍白金色大宇宙行星轨道圆盘（三层同心旋转行星星轨 + 十二宫封缄阵）；
 * - MODE_CRC (1)：绯红黑金研钵状假地狱三层阶梯阵 + 78 张塔罗倾斜高速旋转光环 + 顶部 Ain Soph Aur 无限光星核！
 */
public class RosicrucianDomainRenderer extends EntityRenderer<RosicrucianDomainEntity, EntityHolderRenderState<RosicrucianDomainEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public RosicrucianDomainRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<RosicrucianDomainEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(RosicrucianDomainEntity entity, EntityHolderRenderState<RosicrucianDomainEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<RosicrucianDomainEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        RosicrucianDomainEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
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

        matrices.pushPose();
        if (mode == RosicrucianDomainEntity.MODE_KINGSFORD) {
            // === 安娜·金斯福德：唱歌的圆盘 · 大宇宙蔷薇铭文行星轨道 ===
            matrices.pushPose();
            matrices.translate(0.0, 0.2, 0.0);
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.ROSE, 23.0f * expand * burst, t * 0.8f, alpha * 0.95f);
            if (age >= 68.0f) {
                UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.ROSE,
                        Math.min(1.0f, (age - 68.0f) / 38.0f), 50.0f, fadeOut);
            }
            matrices.popPose();

            // 高空悬垂的大宇宙倾斜行星轨道圆盘 A & B
            matrices.translate(0.0, 11.0, 0.0);
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(t * 22.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(25.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.ROSE, 16.5f * expand * burst, -t * 1.1f, alpha * 0.90f);
            matrices.popPose();

            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(-t * 30.0f));
            matrices.mulPose(Axis.ZP.rotationDegrees(28.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 12.0f * expand * burst, t * 1.5f, alpha * 0.86f);
            matrices.popPose();

            // 「特效增强」模式：7 颗沿行星轨道公转的发光行星球体与轨迹光环
            if (VfxConfig.isEnhanced()) {
                for (int i = 0; i < 7; i++) {
                    float orbitR = (6.5f + i * 2.2f) * expand * burst;
                    float ang = t * (1.25f - i * 0.12f) + i * 1.05f;
                    float px = (float) Math.cos(ang) * orbitR;
                    float pz = (float) Math.sin(ang) * orbitR;
                    float py = (float) Math.sin(ang + i) * 2.4f;
                    UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, orbitR, 0.10f,
                            1.0f, 0.72f + (i % 2) * 0.18f, 0.65f, alpha * 0.42f);
                    matrices.pushPose();
                    matrices.translate(px, py, pz);
                    UltimateFx.drawSphere(matrices, vertexConsumers, 0.62f + (i % 3) * 0.22f,
                            1.0f, 0.55f + (i % 3) * 0.16f, 0.78f - (i % 2) * 0.28f, alpha * 0.90f);
                    matrices.popPose();
                }
            }

            if (age >= 68.0f) {
                MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, 4.2f * burst, 21.0f * burst, t * 2.0f, fadeOut);
            }
        } else {
            // === CRC：研钵状假地狱三层蔷薇铭文阶梯阵 + 78 张塔罗黄金圆环 + 无限光 ===
            matrices.pushPose();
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
            matrices.popPose();

            // 78 张塔罗倾斜黄金铭文圆环 + 顶部 Ain Soph Aur 无限光星核
            matrices.pushPose();
            matrices.translate(0.0, 15.5, 0.0);
            matrices.mulPose(Axis.YP.rotationDegrees(t * 45.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(40.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 15.5f * expand * burst, t * 1.8f, alpha * 0.94f);
            matrices.popPose();

            // 「特效增强」模式：假地狱三层阶梯间的垂直蔷薇光丝幕 + 顶部无限光星盘陀螺仪
            if (VfxConfig.isEnhanced()) {
                UltimateFx.drawRisingRunicPillars(matrices, vertexConsumers, 16.2f * expand * burst, 12.0f, 16, t * 1.2f,
                        1.0f, 0.36f, 0.54f, alpha * 0.72f);
                matrices.pushPose();
                matrices.translate(0.0, 15.5, 0.0);
                UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, UltimateFx.GOLDEN, 9.8f * expand * burst, t * 1.6f, alpha * 0.90f);
                matrices.popPose();
            }

            if (age >= 68.0f) {
                matrices.pushPose();
                matrices.translate(0.0, 15.5, 0.0);
                MagicRenderHelper.drawBrightStar(matrices, vertexConsumers, 5.2f * burst, 25.0f * burst, t * 2.4f, fadeOut);
                matrices.popPose();
            }
        }
        matrices.popPose();
    }

    @Override
    public boolean shouldRender(RosicrucianDomainEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
