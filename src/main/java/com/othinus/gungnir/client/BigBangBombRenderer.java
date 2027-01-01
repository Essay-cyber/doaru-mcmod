package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.BigBangBombEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * 亚雷斯塔顶点术式渲染器 —— 「冲击之杖 · 十倍宇宙大爆炸 (Big Bang Bomb ×10)」：
 * - [0~68t] 上空 8 格凝聚高能紫金宇宙奇点 + 高速倾斜双卡巴拉轨道环 + 45t 起连环扩张十倍增幅冲击环；
 * - [70~115t] 奇点轰然绽放为巨型膨胀超新星光球与多层立体宇宙冲击波环！
 */
public class BigBangBombRenderer extends EntityRenderer<BigBangBombEntity, EntityHolderRenderState<BigBangBombEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public BigBangBombRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<BigBangBombEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(BigBangBombEntity entity, EntityHolderRenderState<BigBangBombEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<BigBangBombEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        BigBangBombEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float age = entity.getBombAge() + tickDelta;
        float t = age / 20.0f;
        float fadeOut = age > (BigBangBombEntity.MAX_LIFETIME - 20)
                ? Math.max(0.0f, (BigBangBombEntity.MAX_LIFETIME - age) / 20.0f)
                : 1.0f;
        if (fadeOut <= 0.01f) return;

        matrices.pushPose();

        // 地面投影：泰勒玛《法之书》93 巴比伦七芒星铭文大阵
        float groundExpand = Math.min(1.0f, age / 20.0f);
        matrices.pushPose();
        matrices.translate(0.0, 0.14, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.THELEMA, 19.0f * groundExpand, t * 1.3f, fadeOut * 0.9f);
        if (age >= 70.0f) {
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.THELEMA, (age - 70.0f) / 45.0f, 62.0f, fadeOut);
        }
        matrices.popPose();

        matrices.translate(0.0, 8.0, 0.0);

        if (age < 70.0f) {
            // === 阶段 1 & 2：宇宙奇点坍缩 + 十倍增幅脉冲 ===
            float appear = Math.min(1.0f, age / 15.0f);
            float amp = (age >= 45.0f) ? (1.0f + ((age - 45.0f) / 25.0f) * 1.4f) : 1.0f;
            boolean enhanced = VfxConfig.isEnhanced();

            // 增强模式独立最前 Pass：漆黑事件视界环（EntityTranslucent，绝不与后续 Pass 混写）
            if (enhanced) {
                VertexConsumer darkVc = vertexConsumers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
                Matrix4f dm = matrices.last().pose();
                float er = 3.2f * appear * amp;
                for (int i = 0; i < 24; i++) {
                    double a0 = i * Math.PI * 2.0 / 24.0;
                    double a1 = (i + 1) * Math.PI * 2.0 / 24.0;
                    float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                    float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                    darkVc.addVertex(dm, c0 * er, 0, s0 * er).setColor(10, 4, 20, 230).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
                    darkVc.addVertex(dm, c1 * er, 0, s1 * er).setColor(10, 4, 20, 230).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
                    darkVc.addVertex(dm, c1 * er * 0.45f, 0, s1 * er * 0.45f).setColor(0, 0, 0, 245).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
                    darkVc.addVertex(dm, c0 * er * 0.45f, 0, s0 * er * 0.45f).setColor(0, 0, 0, 245).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
                    darkVc.addVertex(dm, c0 * er * 0.45f, 0, s0 * er * 0.45f).setColor(0, 0, 0, 245).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
                    darkVc.addVertex(dm, c1 * er * 0.45f, 0, s1 * er * 0.45f).setColor(0, 0, 0, 245).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
                    darkVc.addVertex(dm, c1 * er, 0, s1 * er).setColor(10, 4, 20, 230).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
                    darkVc.addVertex(dm, c0 * er, 0, s0 * er).setColor(10, 4, 20, 230).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
                }
            }

            // 中心高密度奇点星核 + 向心螺旋坍缩能量流 + 立体星盘引力透镜环
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                    2.0f * appear * amp, 8.0f * appear * amp, t * 2.5f, appear);
            UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, UltimateFx.THELEMA,
                    8.4f * appear * amp, t * 1.45f, appear * 0.88f);
            UltimateFx.drawVortexStreams(matrices, vertexConsumers, UltimateFx.THELEMA,
                    18.0f * appear, t, age / 70.0f, appear * 0.90f);
            if (enhanced) {
                UltimateFx.drawVortexStreams(matrices, vertexConsumers, UltimateFx.GOLDEN,
                        22.0f * appear, -t * 1.35f, age / 70.0f, appear * 0.82f);
            }

            // 高速交错倾斜泰勒玛七芒星铭文轨道环 A
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(t * 75.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(52.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.THELEMA, 9.2f * appear * amp, t * 2.0f, appear * 0.92f);
            matrices.popPose();

            // 高速交错倾斜轨道环 B
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(-t * 95.0f));
            matrices.mulPose(Axis.ZP.rotationDegrees(58.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.GOLDEN, 6.6f * appear * amp, -t * 2.4f, appear * 0.85f);
            matrices.popPose();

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
            if (VfxConfig.isEnhanced()) {
                UltimateFx.drawChromaticShockDome(matrices, vertexConsumers, UltimateFx.THELEMA, exp, 54.0f, fadeOut * 0.88f);
                // 六向宇宙耀斑射线
                float[][] rayDirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
                float rl = 18.0f + eased * 44.0f;
                for (float[] d : rayDirs) {
                    MagicRenderHelper.drawPointToPointBeam(matrices, vertexConsumers,
                            0, 0, 0, d[0] * rl, d[1] * rl, d[2] * rl, 0.85f * fadeOut, fadeOut * 0.82f, false);
                }
            }

            // 三组正交急速膨胀的泰勒玛宇宙铭文冲击波光环
            float ringR = 12.0f + eased * 44.0f;
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.THELEMA, ringR, t * 2.5f, fadeOut * 0.92f);

            matrices.pushPose();
            matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, ringR * 0.9f, 0.9f, 0.48f, 0.96f, 1.0f, fadeOut * 0.85f);
            matrices.popPose();

            matrices.pushPose();
            matrices.mulPose(Axis.ZP.rotationDegrees(90.0f));
            UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, ringR * 0.9f, 0.9f, 1.0f, 0.82f, 0.42f, fadeOut * 0.85f);
            matrices.popPose();
        }

        matrices.popPose();
    }

    @Override
    public boolean shouldRender(BigBangBombEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
