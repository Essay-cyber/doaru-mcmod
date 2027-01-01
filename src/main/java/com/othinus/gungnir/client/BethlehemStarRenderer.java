package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.BethlehemStarEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * 伯利恒之星（Star of Bethlehem）电影级四阶段演出渲染器：
 * 1. [0~25t] 玩家脚下展开半径 18 格大型黄金旋转魔法阵（同时天空化作黑夜）；
 * 2. [25~65t] 天空西边（-X 方向）缓缓升起一颗极其明亮耀眼的「伯利恒之星」；
 * 3. [65~105t] 脚下魔法阵中心向西边星星射出一道粗壮炽金充能光束；
 * 4. [105~175t] 西边的伯利恒之星向视野内所有敌对生物与玩家同时射出璀璨审判光束！
 */
public class BethlehemStarRenderer extends EntityRenderer<BethlehemStarEntity, EntityHolderRenderState<BethlehemStarEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    public BethlehemStarRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<BethlehemStarEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(BethlehemStarEntity entity, EntityHolderRenderState<BethlehemStarEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<BethlehemStarEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        BethlehemStarEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float age = entity.getStarAge() + tickDelta;
        float t = age / 20.0f;
        float fadeOut = age > (BethlehemStarEntity.MAX_LIFETIME - 18)
                ? Math.max(0.0f, (BethlehemStarEntity.MAX_LIFETIME - age) / 18.0f)
                : 1.0f;

        matrices.pushPose();

        // 1. 玩家脚下大型旋转黄金十字与拉丁赞美诗十二芒星大阵（0~25t 迅速展开至半径 24 格）
        float circleExpand = Math.min(1.0f, age / 25.0f);
        float circleRadius = 24.0f * circleExpand;
        float circleAlpha = Math.min(1.0f, age / 10.0f) * fadeOut;
        matrices.pushPose();
        matrices.translate(0.0, 0.12, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.CHRISTIAN, circleRadius, t, circleAlpha);
        matrices.translate(0.0, 0.10, 0.0);
        MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, circleRadius * 0.72f, -t * 1.1f, circleAlpha * 0.85f, 0);
        matrices.popPose();

        // 充能发射（65t）与天罚齐射（105t）两次圣金光墙冲击波
        if (age >= 65.0f && age < 95.0f) {
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.CHRISTIAN, (age - 65.0f) / 30.0f, 34.0f, fadeOut * 0.85f);
        }
        if (age >= 105.0f && age < 150.0f) {
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.CHRISTIAN, (age - 105.0f) / 45.0f, 56.0f, fadeOut);
        }

        // 2. 西边高空（58 格苍穹）升起一颗极其明亮的「伯利恒之星」（22t 开始升起）
        Vec3 starPos = BethlehemStarEntity.getStarLocalPos(age);
        if (age >= 22.0f) {
            float starAlpha = Math.min(1.0f, (age - 22.0f) / 18.0f) * fadeOut;
            // 收到充能光束与释放审判光束期间，星星剧烈增亮膨胀！
            float chargeBoost = (age >= 68.0f) ? (1.0f + 0.55f * Math.min(1.0f, (age - 68.0f) / 20.0f)) : 1.0f;

            matrices.pushPose();
            matrices.translate(starPos.x, starPos.y, starPos.z);

            // 明亮星核 + 巨型立体星芒（高空放大尺寸确保极其醒目）
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                    4.4f * chargeBoost, 19.5f * chargeBoost, t, starAlpha);

            // 环绕星星的拉丁铭文十二芒星圣环 + 三轴立体星盘陀螺仪
            matrices.pushPose();
            matrices.mulPose(Axis.ZP.rotationDegrees(50.0f));
            matrices.mulPose(Axis.YP.rotationDegrees(t * 24.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.CHRISTIAN, 13.5f * chargeBoost, t * 1.2f, starAlpha * 0.92f);
            matrices.popPose();
            UltimateFx.drawAstrolabeRings(matrices, vertexConsumers, UltimateFx.CHRISTIAN, 11.5f * chargeBoost, t * 1.1f, starAlpha * 0.88f);

            // 「特效增强」模式：伯利恒之星两侧神圣双翼十字圣光弧 + 额外外层星盘环
            if (VfxConfig.isEnhanced()) {
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(t * 14.0f));
                UltimateFx.drawConcentricArcs(matrices, vertexConsumers, 0.0f, 19.5f * chargeBoost, 0.65f,
                        2, 0.62f, 0.0f, 1.0f, 0.94f, 0.62f, starAlpha * 0.82f);
                UltimateFx.drawConcentricArcs(matrices, vertexConsumers, 0.0f, 22.8f * chargeBoost, 0.36f,
                        4, 0.42f, -t * 0.8f, 1.0f, 0.86f, 0.38f, starAlpha * 0.72f);
                matrices.popPose();
            }

            matrices.popPose();
        }

        // 3. [65~155t] 玩家脚下魔法阵中心 → 西边伯利恒之星的炽金充能光束 + 螺旋上升圣金能量环！
        if (age >= 65.0f && age <= 165.0f) {
            float shootProg = Math.min(1.0f, (age - 65.0f) / 10.0f); // 0.5秒疾速贯穿至星星
            float beamAlpha = (age > 145.0f ? Math.max(0.0f, (165.0f - age) / 20.0f) : 1.0f) * fadeOut;
            float endX = (float) (starPos.x * shootProg);
            float endY = (float) (0.4 + (starPos.y - 0.4) * shootProg);
            float endZ = (float) (starPos.z * shootProg);
            MagicRenderHelper.drawPointToPointBeam(matrices, vertexConsumers,
                    0.0f, 0.4f, 0.0f,
                    endX, endY, endZ,
                    1.15f, beamAlpha, false);

            // 沿充能光束路径逐级升腾的 5 道圣金聚能环
            for (int i = 0; i < 5; i++) {
                float u = ((t * 1.35f + i / 5.0f) % 1.0f) * shootProg;
                float rx = (float) (starPos.x * u);
                float ry = (float) (0.4 + (starPos.y - 0.4) * u);
                float rz = (float) (starPos.z * u);
                float ringR = 2.6f + (float) Math.sin(u * Math.PI) * 2.4f;
                matrices.pushPose();
                matrices.translate(rx, ry, rz);
                matrices.mulPose(Axis.ZP.rotationDegrees(45.0f));
                UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, ringR, 0.34f,
                        1.0f, 0.90f, 0.45f, beamAlpha * (1.0f - u * 0.45f) * 0.85f);
                matrices.popPose();
            }
        }

        // 4. [105~172t] 伯利恒之星 → 视野内每一个敌对生物/其他玩家的致命审判光束！
        if (age >= 105.0f && age <= 172.0f) {
            float strikeProg = Math.min(1.0f, (age - 105.0f) / 8.0f);
            float strikeAlpha = (age > 152.0f ? Math.max(0.0f, (172.0f - age) / 20.0f) : 1.0f) * fadeOut;
            CompoundTag root = entity.getTargetsNbt();
            if (root != null && root.contains("Pts", Tag.TAG_LIST)) {
                ListTag list = root.getList("Pts", Tag.TAG_COMPOUND);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag pt = list.getCompound(i);
                    float tx = pt.getFloat("dx");
                    float ty = pt.getFloat("dy");
                    float tz = pt.getFloat("dz");

                    float curX = (float) (starPos.x + (tx - starPos.x) * strikeProg);
                    float curY = (float) (starPos.y + (ty - starPos.y) * strikeProg);
                    float curZ = (float) (starPos.z + (tz - starPos.z) * strikeProg);

                    MagicRenderHelper.drawPointToPointBeam(matrices, vertexConsumers,
                            (float) starPos.x, (float) starPos.y, (float) starPos.z,
                            curX, curY, curZ,
                            0.72f, strikeAlpha, true);

                    if (VfxConfig.isEnhanced() && strikeProg >= 0.88f) {
                        matrices.pushPose();
                        matrices.translate(tx, ty + 0.12f, tz);
                        float br = 1.6f + 1.8f * (float) Math.sin(t * 14.0f + i);
                        UltimateFx.drawGlowRing(matrices, vertexConsumers, 0.0f, Math.max(0.8f, br), 0.22f,
                                1.0f, 0.90f, 0.42f, strikeAlpha * 0.88f);
                        matrices.popPose();
                    }
                }
            }
        }

        matrices.popPose();
    }

    @Override
    public boolean shouldRender(BethlehemStarEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
