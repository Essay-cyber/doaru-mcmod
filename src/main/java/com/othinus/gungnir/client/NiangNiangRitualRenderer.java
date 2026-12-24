package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.NiangNiangRitualEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * 魔神娘娘「万宝归框 · 相位大碰撞」终极仪式渲染器（严格分 Pass 渲染，绝不混用共享缓冲区）：
 * - 先天八卦真言大阵（UltimateFx.TAOIST，翡翠青玉 + 仙金 + 八卦星 {8/3}）；
 * - 悬浮 3D 阴阳太极双鱼盘（Pass 1 EntityTranslucent 绘制玄黑阴鱼 + 炽白阳鱼 + 阴阳双鱼眼）；
 * - 12 道凌空旋转镇额黄符立牌（黄底朱砂符纹）；
 * - 24 个凌空旋转的独立小相位「框（枠）」内悬各式仙人宝貝，随蓄能向阵心坍缩碰撞迸发漫天「位相の火花」电弧；
 * - 引爆瞬间触发屏幕微震 + 翡翠仙金全屏闪白 + 八卦冲击波 + 三层相位爆裂光球！
 */
public class NiangNiangRitualRenderer extends EntityRenderer<NiangNiangRitualEntity, EntityHolderRenderState<NiangNiangRitualEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");
    private int lastShockEntityId = -1;

    public NiangNiangRitualRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<NiangNiangRitualEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(NiangNiangRitualEntity entity, EntityHolderRenderState<NiangNiangRitualEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<NiangNiangRitualEntity> state, MatrixStack matrices, VertexConsumerProvider vcp, int light) {
        NiangNiangRitualEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float age = entity.getRitualAge() + tickDelta;
        float t = age / 20.0f;
        float fadeIn = Math.min(1.0f, age / 14.0f);
        float fadeOut = age > NiangNiangRitualEntity.MAX_LIFETIME - 24.0f
                ? Math.max(0.0f, (NiangNiangRitualEntity.MAX_LIFETIME - age) / 24.0f)
                : 1.0f;
        float alpha = fadeIn * fadeOut;
        if (alpha <= 0.01f) return;

        // 第 95 tick 触发克制版镜头震动 + 翡翠仙金闪白
        if (age >= NiangNiangRitualEntity.DETONATE_TICK && lastShockEntityId != entity.getId()) {
            lastShockEntityId = entity.getId();
            ScreenFx.trigger(entity.getX(), entity.getY() + 8.0, entity.getZ(), 120.0, 1.25f, 0.45f, 0x2EE59D);
        }

        float expand = Math.min(1.0f, age / 36.0f);
        float easedExpand = 1.0f - (1.0f - expand) * (1.0f - expand);
        float clashProgress = age < NiangNiangRitualEntity.CLASH_START_TICK
                ? 0.0f
                : Math.min(1.0f, (age - NiangNiangRitualEntity.CLASH_START_TICK)
                        / (float) (NiangNiangRitualEntity.DETONATE_TICK - NiangNiangRitualEntity.CLASH_START_TICK));

        // === Pass 1：EntityTranslucent（玄黑阴鱼 + 炽白阳鱼立体太极盘 + 黄符底板） ===
        if (age < NiangNiangRitualEntity.DETONATE_TICK + 10.0f) {
            float discAlpha = age > NiangNiangRitualEntity.DETONATE_TICK
                    ? alpha * Math.max(0.0f, 1.0f - (age - NiangNiangRitualEntity.DETONATE_TICK) / 10.0f)
                    : alpha * 0.92f;
            if (discAlpha > 0.02f) {
                VertexConsumer solidVc = vcp.getBuffer(RenderLayer.getEntityTranslucent(WHITE_TEX));
                // 悬浮于 9.5 格高空的巨型旋转阴阳太极图
                matrices.push();
                matrices.translate(0.0, 9.5, 0.0);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * (28.0f + clashProgress * 120.0f)));
                float taijiR = 6.2f * easedExpand * (1.0f - clashProgress * 0.25f);
                drawTaijiSolidDisc(solidVc, matrices.peek().getPositionMatrix(), taijiR, discAlpha);
                matrices.pop();

                // 12 道凌空环绕公转的道教镇尸黄符底牌
                int talismans = 12;
                float talR = 16.5f * easedExpand;
                for (int i = 0; i < talismans; i++) {
                    float ang = (float) (i * Math.PI * 2.0 / talismans) - t * 0.35f;
                    float tx = MathHelper.cos(ang) * talR;
                    float tz = MathHelper.sin(ang) * talR;
                    float ty = 4.5f + MathHelper.sin(t * 2.4f + i * 0.9f) * 0.9f;
                    matrices.push();
                    matrices.translate(tx, ty, tz);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-ang + (float) (Math.PI * 0.5)));
                    Matrix4f tm = matrices.peek().getPositionMatrix();
                    // 明黄符纸本体
                    NiangNiangPaopeiRenderer.putQuad(solidVc, tm, -0.75f, -1.85f, 0, 0.75f, -1.85f, 0, 0.75f, 1.85f, 0, -0.75f, 1.85f, 0,
                            0.98f, 0.84f, 0.26f, discAlpha * 0.90f);
                    // 朱砂红中央敕令纹柱与横划
                    NiangNiangPaopeiRenderer.putQuad(solidVc, tm, -0.14f, -1.45f, 0.02f, 0.14f, -1.45f, 0.02f, 0.14f, 1.45f, 0.02f, -0.14f, 1.45f, 0.02f,
                            0.92f, 0.12f, 0.12f, discAlpha * 0.95f);
                    NiangNiangPaopeiRenderer.putQuad(solidVc, tm, -0.48f, 0.65f, 0.02f, 0.48f, 0.65f, 0.02f, 0.48f, 0.90f, 0.02f, -0.48f, 0.90f, 0.02f,
                            0.92f, 0.12f, 0.12f, discAlpha * 0.95f);
                    NiangNiangPaopeiRenderer.putQuad(solidVc, tm, -0.48f, -0.15f, 0.02f, 0.48f, -0.15f, 0.02f, 0.48f, 0.10f, 0.02f, -0.48f, 0.10f, 0.02f,
                            0.92f, 0.12f, 0.12f, discAlpha * 0.95f);
                    matrices.pop();
                }
            }
        }

        // === Pass 2：BeaconBeam（先天八卦大阵 + 24 个悬浮宝貝小相位「框」 + 位相冲突火花电弧） ===
        // 1. 地面先天八卦大阵 + 高空副阵
        matrices.push();
        matrices.translate(0.0, 0.15, 0.0);
        UltimateFx.drawSigilArray(matrices, vcp, UltimateFx.TAOIST, 24.0f * easedExpand, t, alpha * 0.95f);
        matrices.pop();

        matrices.push();
        matrices.translate(0.0, 9.5, 0.0);
        UltimateFx.drawGlowRing(matrices, vcp, 0.0f, 6.6f * easedExpand, 0.25f, 1.0f, 0.88f, 0.40f, alpha * 0.9f);
        UltimateFx.drawGlowRing(matrices, vcp, 0.0f, 13.0f * easedExpand, 0.18f, 0.18f, 0.90f, 0.62f, alpha * 0.75f);
        matrices.pop();

        // 2. 24 个凌空旋转的独立小相位「框（枠）」与内部宝貝，在 45~95t 向阵心急剧坍缩摩擦！
        if (age < NiangNiangRitualEntity.DETONATE_TICK + 6.0f) {
            float frameAlpha = age > NiangNiangRitualEntity.DETONATE_TICK
                    ? alpha * Math.max(0.0f, 1.0f - (age - NiangNiangRitualEntity.DETONATE_TICK) / 6.0f)
                    : alpha;
            VertexConsumer beamVc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));

            int boxCount = 24;
            float baseOrbitR = (15.5f * (1.0f - clashProgress * 0.82f) + 1.5f) * easedExpand;
            for (int i = 0; i < boxCount; i++) {
                float orbitAng = (float) (i * Math.PI * 2.0 / boxCount)
                        + t * (0.55f + clashProgress * 2.8f) * (i % 2 == 0 ? 1.0f : -1.0f);
                float ringOff = (i % 2 == 0) ? 1.0f : 0.72f;
                float fx = MathHelper.cos(orbitAng) * baseOrbitR * ringOff;
                float fz = MathHelper.sin(orbitAng) * baseOrbitR * ringOff;
                float fy = 9.5f + ((i % 3) - 1) * (4.2f * (1.0f - clashProgress * 0.78f))
                        + MathHelper.sin(t * 3.5f + i) * 0.6f;

                matrices.push();
                matrices.translate(fx, fy, fz);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 70.0f + i * 25.0f));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(t * 45.0f + i * 18.0f));
                Matrix4f fm = matrices.peek().getPositionMatrix();

                // 交替使用青玉相位框与朱砂仙金相位框（象征性质相反的两个相位！）
                boolean even = (i % 2 == 0);
                float cr = even ? 0.18f : 1.00f;
                float cg = even ? 0.95f : 0.36f;
                float cb = even ? 0.65f : 0.30f;
                NiangNiangPaopeiRenderer.drawPhaseFrame(beamVc, fm, 1.35f, 0.08f, cr, cg, cb, frameAlpha * 0.92f);
                // 框内发光仙人宝貝轮廓
                NiangNiangPaopeiRenderer.putBox(beamVc, fm, -0.08f, -1.05f, -0.08f, 0.08f, 1.05f, 0.08f, 1.0f, 0.92f, 0.55f, frameAlpha * 0.9f);
                NiangNiangPaopeiRenderer.putBox(beamVc, fm, -0.35f, -0.10f, -0.08f, 0.35f, 0.10f, 0.08f, cr, cg, cb, frameAlpha * 0.85f);
                matrices.pop();

                // 相位摩擦期间（45~95t）：相邻相反相位框之间狂暴炸出锯齿「位相の火花」电弧！
                if (clashProgress > 0.05f) {
                    Matrix4f rootMat = matrices.peek().getPositionMatrix();
                    float mx = fx * 0.5f + MathHelper.sin(t * 25.0f + i * 3.1f) * 1.4f;
                    float my = 9.5f + (fy - 9.5f) * 0.5f + MathHelper.cos(t * 22.0f + i * 2.7f) * 1.1f;
                    float mz = fz * 0.5f + MathHelper.cos(t * 26.0f + i * 1.9f) * 1.4f;
                    float sparkW = 0.08f + clashProgress * 0.14f;
                    NiangNiangPaopeiRenderer.putBar(beamVc, rootMat, fx, fy, fz, mx, my, mz, sparkW,
                            even ? 0.25f : 1.0f, even ? 1.0f : 0.35f, even ? 0.78f : 0.32f, frameAlpha * clashProgress * 0.95f);
                    NiangNiangPaopeiRenderer.putBar(beamVc, rootMat, mx, my, mz, 0, 9.5f, 0, sparkW * 1.15f,
                            1.0f, 0.95f, 0.65f, frameAlpha * clashProgress);
                }
            }
        }

        // === Pass 3：第 95 tick 相位大碰撞爆发（八卦冲击波 + 三层爆裂光球） ===
        if (age >= NiangNiangRitualEntity.DETONATE_TICK) {
            float blastAge = age - NiangNiangRitualEntity.DETONATE_TICK;
            float bp = Math.min(1.0f, blastAge / 42.0f);
            UltimateFx.drawShockwave(matrices, vcp, UltimateFx.TAOIST, bp, 48.0f, alpha);

            if (blastAge < 34.0f) {
                float ep = blastAge / 34.0f;
                float ea = alpha * (1.0f - ep * ep);
                float er = 3.0f + (float) Math.pow(ep, 0.52) * 32.0f;
                matrices.push();
                matrices.translate(0.0, 8.5, 0.0);
                UltimateFx.drawSphere(matrices, vcp, er, 0.18f, 0.92f, 0.62f, ea * 0.35f);
                UltimateFx.drawSphere(matrices, vcp, er * 0.72f, 1.0f, 0.42f, 0.32f, ea * 0.48f);
                UltimateFx.drawSphere(matrices, vcp, er * 0.40f, 1.0f, 0.96f, 0.75f, ea * 0.75f);
                matrices.pop();
            }
        }

        super.render(state, matrices, vcp, light);
    }

    /**
     * 使用实色半透明层绘制真正的黑白分明阴阳太极双鱼盘（玄黑阴鱼 + 炽白阳鱼 + 双鱼眼）。
     */
    private void drawTaijiSolidDisc(VertexConsumer vc, Matrix4f mat, float r, float a) {
        if (r <= 0.1f) return;
        int segs = 32;
        // 1. 主圆盘左半（炽白阳）与右半（玄黑阴）
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            boolean yang = (i < segs / 2);
            float cr = yang ? 0.97f : 0.05f;
            float cg = yang ? 0.99f : 0.07f;
            float cb = yang ? 0.95f : 0.08f;
            float x0 = MathHelper.cos(a0) * r, z0 = MathHelper.sin(a0) * r;
            float x1 = MathHelper.cos(a1) * r, z1 = MathHelper.sin(a1) * r;
            NiangNiangPaopeiRenderer.putQuad(vc, mat, 0, 0, 0, x0, 0, z0, x1, 0, z1, 0, 0, 0, cr, cg, cb, a);
        }
        // 2. 两个中圆构成 S 形太极双鱼头（抬高 0.04 格避免 Z 冲突）
        drawFlatCircle(vc, mat, 0, 0.04f, r * 0.5f, r * 0.5f, 20, 0.97f, 0.99f, 0.95f, a);
        drawFlatCircle(vc, mat, 0, 0.04f, -r * 0.5f, r * 0.5f, 20, 0.05f, 0.07f, 0.08f, a);
        // 3. 阴阳双鱼眼（抬高 0.08 格）
        drawFlatCircle(vc, mat, 0, 0.08f, r * 0.5f, r * 0.16f, 14, 0.05f, 0.07f, 0.08f, a);
        drawFlatCircle(vc, mat, 0, 0.08f, -r * 0.5f, r * 0.16f, 14, 0.97f, 0.99f, 0.95f, a);
    }

    private void drawFlatCircle(VertexConsumer vc, Matrix4f mat, float cx, float y, float cz, float r, int segs,
                                float cr, float cg, float cb, float a) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float x0 = cx + MathHelper.cos(a0) * r, z0 = cz + MathHelper.sin(a0) * r;
            float x1 = cx + MathHelper.cos(a1) * r, z1 = cz + MathHelper.sin(a1) * r;
            NiangNiangPaopeiRenderer.putQuad(vc, mat, cx, y, cz, x0, y, z0, x1, y, z1, cx, y, cz, cr, cg, cb, a);
        }
    }

    public Identifier getTexture(NiangNiangRitualEntity entity) {
        return WHITE_TEX;
    }
}
