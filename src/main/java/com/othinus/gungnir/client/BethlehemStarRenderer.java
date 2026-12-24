package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.BethlehemStarEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/**
 * 伯利恒之星（Star of Bethlehem）电影级四阶段演出渲染器：
 * 1. [0~25t] 玩家脚下展开半径 18 格大型黄金旋转魔法阵（同时天空化作黑夜）；
 * 2. [25~65t] 天空西边（-X 方向）缓缓升起一颗极其明亮耀眼的「伯利恒之星」；
 * 3. [65~105t] 脚下魔法阵中心向西边星星射出一道粗壮炽金充能光束；
 * 4. [105~175t] 西边的伯利恒之星向视野内所有敌对生物与玩家同时射出璀璨审判光束！
 */
public class BethlehemStarRenderer extends EntityRenderer<BethlehemStarEntity, EntityHolderRenderState<BethlehemStarEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");

    public BethlehemStarRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<BethlehemStarEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(BethlehemStarEntity entity, EntityHolderRenderState<BethlehemStarEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<BethlehemStarEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        BethlehemStarEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float age = entity.getStarAge() + tickDelta;
        float t = age / 20.0f;
        float fadeOut = age > (BethlehemStarEntity.MAX_LIFETIME - 18)
                ? Math.max(0.0f, (BethlehemStarEntity.MAX_LIFETIME - age) / 18.0f)
                : 1.0f;

        matrices.push();

        // 1. 玩家脚下大型旋转黄金十字与拉丁赞美诗十二芒星大阵（0~25t 迅速展开至半径 24 格）
        float circleExpand = Math.min(1.0f, age / 25.0f);
        float circleRadius = 24.0f * circleExpand;
        float circleAlpha = Math.min(1.0f, age / 10.0f) * fadeOut;
        matrices.push();
        matrices.translate(0.0, 0.12, 0.0);
        UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.CHRISTIAN, circleRadius, t, circleAlpha);
        matrices.translate(0.0, 0.10, 0.0);
        MagicRenderHelper.drawThemedMagicCircle(matrices, vertexConsumers, circleRadius * 0.72f, -t * 1.1f, circleAlpha * 0.85f, 0);
        matrices.pop();

        // 充能发射（65t）与天罚齐射（105t）两次圣金光墙冲击波
        if (age >= 65.0f && age < 95.0f) {
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.CHRISTIAN, (age - 65.0f) / 30.0f, 34.0f, fadeOut * 0.85f);
        }
        if (age >= 105.0f && age < 150.0f) {
            UltimateFx.drawShockwave(matrices, vertexConsumers, UltimateFx.CHRISTIAN, (age - 105.0f) / 45.0f, 56.0f, fadeOut);
        }

        // 2. 西边高空（58 格苍穹）升起一颗极其明亮的「伯利恒之星」（22t 开始升起）
        Vec3d starPos = BethlehemStarEntity.getStarLocalPos(age);
        if (age >= 22.0f) {
            float starAlpha = Math.min(1.0f, (age - 22.0f) / 18.0f) * fadeOut;
            // 收到充能光束与释放审判光束期间，星星剧烈增亮膨胀！
            float chargeBoost = (age >= 68.0f) ? (1.0f + 0.55f * Math.min(1.0f, (age - 68.0f) / 20.0f)) : 1.0f;

            matrices.push();
            matrices.translate(starPos.x, starPos.y, starPos.z);

            // 明亮星核 + 巨型立体星芒（高空放大尺寸确保极其醒目）
            MagicRenderHelper.drawBrightStar(matrices, vertexConsumers,
                    4.4f * chargeBoost, 19.5f * chargeBoost, t, starAlpha);

            // 环绕星星的拉丁铭文十二芒星圣环（面向施法者倾斜展示）
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(50.0f));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 24.0f));
            UltimateFx.drawSigilArray(matrices, vertexConsumers, UltimateFx.CHRISTIAN, 13.5f * chargeBoost, t * 1.2f, starAlpha * 0.92f);
            matrices.pop();

            matrices.pop();
        }

        // 3. [65~155t] 玩家脚下魔法阵中心 → 西边伯利恒之星的炽金充能光束！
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
        }

        // 4. [105~172t] 伯利恒之星 → 视野内每一个敌对生物/其他玩家的致命审判光束！
        if (age >= 105.0f && age <= 172.0f) {
            float strikeProg = Math.min(1.0f, (age - 105.0f) / 8.0f);
            float strikeAlpha = (age > 152.0f ? Math.max(0.0f, (172.0f - age) / 20.0f) : 1.0f) * fadeOut;
            NbtCompound root = entity.getTargetsNbt();
            if (root != null && root.contains("Pts", NbtElement.LIST_TYPE)) {
                NbtList list = root.getList("Pts", NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    NbtCompound pt = list.getCompound(i);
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
                }
            }
        }

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    public Identifier getTexture(BethlehemStarEntity entity) {
        return WHITE_TEX;
    }
}
