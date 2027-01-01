package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.DragonStrikeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * 龙王之颚 / 神净讨魔 3D 群龙呼啸渲染器（全程无任何魔法阵！纯黑红空间裂口 + 3D 八龙/十龙腾跃 + 破界粒子光效）：
 * - 参照原著图 2 & 图 3：从右肩黑红裂口中呼啸而出的 8~10 条多彩立体巨龙（冰晶白、骸炎赤、翠绿毒、单眼蓝、暗黑四目、流金枪吻、纯白天使、矿石蓝、神净粉/翠绿），
 *   每条巨龙均具备多节蛇形立体躯干 + 张开大颚的 3D 龙头与双角，伴随狂暴飞舞的黑红/粉绿闪电能量条带！
 */
public class DragonStrikeRenderer extends EntityRenderer<DragonStrikeEntity, EntityHolderRenderState<DragonStrikeEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

    // 10 条龙的专属配色（精准还原参考图 3 的多彩八柱之龙 + 神净粉绿双苍龙）
    private static final float[][] DRAGON_COLORS = {
            {0.93f, 0.97f, 1.00f}, // 0. 雪白冰晶龙
            {1.00f, 0.36f, 0.12f}, // 1. 烈焰橙红骸炎龙
            {0.58f, 0.90f, 0.36f}, // 2. 翠绿毒龙
            {0.52f, 0.88f, 0.96f}, // 3. 幽蓝单眼眼镜蛇龙
            {0.18f, 0.20f, 0.26f}, // 4. 暗黑四目龙
            {1.00f, 0.86f, 0.38f}, // 5. 流金枪吻龙
            {1.00f, 0.99f, 0.92f}, // 6. 纯白天使羽龙
            {0.34f, 0.68f, 0.98f}, // 7. 矿石蓝龙
            {1.00f, 0.30f, 0.62f}, // 8. 神净艳粉苍龙（仅神净讨魔阶段）
            {0.18f, 0.92f, 0.62f}  // 9. 神净翠绿苍龙（仅神净讨魔阶段）
    };

    public DragonStrikeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<DragonStrikeEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(DragonStrikeEntity entity, EntityHolderRenderState<DragonStrikeEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<DragonStrikeEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        DragonStrikeEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float age = entity.getStrikeAge() + tickDelta;
        int mode = entity.getStrikeMode();
        float t = age / 20.0f;
        float fadeIn = Math.min(1.0f, age / 5.0f);
        float fadeOut = age > DragonStrikeEntity.MAX_LIFETIME - 16.0f
                ? Math.max(0.0f, (DragonStrikeEntity.MAX_LIFETIME - age) / 16.0f)
                : 1.0f;
        float alpha = fadeIn * fadeOut;
        if (alpha <= 0.01f) return;

        boolean isKamijou = (mode != DragonStrikeEntity.MODE_DRAGON_STRIKE);
        int dragonCount = isKamijou ? 10 : 8;
        float surge = Math.min(1.0f, age / 24.0f);
        float easedSurge = 1.0f - (1.0f - surge) * (1.0f - surge);

        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-entity.getAimYaw()));
        if (!isKamijou) {
            matrices.mulPose(Axis.XP.rotationDegrees(entity.getAimPitch()));
        }

        // === 严格分 Pass 渲染：禁止同时持有多个共用 fallbackBuffer 的 VertexConsumer 交叉写入 ===

        // Pass 1：EntityTranslucent（实色/纯黑裂口本体 + 3D 巨龙实色躯干与立体龙首）
        VertexConsumer solidVc = vertexConsumers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
        drawRiftBurstCoreSolid(matrices, solidVc, t, alpha, isKamijou, easedSurge);
        for (int i = 0; i < dragonCount; i++) {
            float[] col = DRAGON_COLORS[i % DRAGON_COLORS.length];
            drawSingle3DDragonSolid(matrices, solidVc, i, dragonCount, col, t, easedSurge, alpha, isKamijou);
        }

        // Pass 2：Lightning（加法发光电弧描边 + 龙身微光轮廓 + 炽金龙角与双目，严格零魔法阵！）
        VertexConsumer glowVc = vertexConsumers.getBuffer(RenderType.lightning());
        drawRiftBurstCoreGlow(matrices, glowVc, t, alpha, isKamijou, easedSurge);
        if (VfxConfig.isEnhanced()) {
            // 「特效增强」模式：右肩裂口叠加四向破界空间尖刺脉冲光束（绝对无圆环/无魔法阵/无咒文）
            Matrix4f rm = matrices.last().pose();
            float spLen = (isKamijou ? 18.0f : 12.0f) * (0.4f + easedSurge * 0.9f);
            float[][] dirs = {{1,0.3f,0.4f},{-1,0.4f,0.3f},{0.3f,1,0.5f},{-0.3f,-0.8f,0.6f}};
            for (int k = 0; k < dirs.length; k++) {
                float[] d = dirs[k];
                float cr = isKamijou ? (k % 2 == 0 ? 1.0f : 0.18f) : 1.0f;
                float cg = isKamijou ? (k % 2 == 0 ? 0.30f : 0.96f) : 0.12f;
                float cb = isKamijou ? (k % 2 == 0 ? 0.65f : 0.68f) : 0.22f;
                putGlowBeam(glowVc, rm, 0, 0, 0, d[0] * spLen, d[1] * spLen, d[2] * spLen, 0.22f, cr, cg, cb, alpha * 0.82f);
                putGlowBeam(glowVc, rm, 0, 0, 0, d[0] * spLen * 0.8f, d[1] * spLen * 0.8f, d[2] * spLen * 0.8f, 0.08f, 1.0f, 1.0f, 1.0f, alpha * 0.92f);
            }
        }
        for (int i = 0; i < dragonCount; i++) {
            float[] col = DRAGON_COLORS[i % DRAGON_COLORS.length];
            drawSingle3DDragonGlow(matrices, glowVc, i, dragonCount, col, t, easedSurge, alpha, isKamijou);
        }

        // Pass 3：神净讨魔爆发时的纯粹光球冲击波（BeaconBeam，独立在最后渲染，绝不与前两层交叉）
        if (isKamijou && age < 32.0f) {
            float ep = age / 32.0f;
            float ea = alpha * (1.0f - ep * ep);
            float er = 2.0f + (float) Math.pow(ep, 0.55) * (mode == DragonStrikeEntity.MODE_KAMIJOU_ULTIMATE ? 38.0f : 26.0f);
            UltimateFx.drawSphere(matrices, vertexConsumers, er, 1.0f, 0.32f, 0.62f, ea * 0.32f);
            UltimateFx.drawSphere(matrices, vertexConsumers, er * 0.68f, 0.22f, 0.94f, 0.65f, ea * 0.42f);
            UltimateFx.drawSphere(matrices, vertexConsumers, er * 0.35f, 1.0f, 1.0f, 1.0f, ea * 0.65f);
        }

        matrices.popPose();
    }

    /**
     * Pass 1：右肩漆黑空间裂口核 + 14~18 条漆黑荆棘裂带本体。
     */
    private void drawRiftBurstCoreSolid(PoseStack matrices, VertexConsumer solidVc,
                                        float t, float alpha, boolean isKamijou, float surge) {
        Matrix4f mat = matrices.last().pose();
        float coreR = (1.2f + surge * 1.1f) * (isKamijou ? 1.5f : 1.0f);

        for (int k = 0; k < 3; k++) {
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(k * 60.0f + t * 40.0f));
            matrices.mulPose(Axis.ZP.rotationDegrees(k * 45.0f));
            Matrix4f m = matrices.last().pose();
            putSolidQuad(solidVc, m, -coreR, 0, 0, 0, coreR, 0, coreR, 0, 0, 0, -coreR, 0, 0.02f, 0.0f, 0.03f, alpha * 0.95f);
            matrices.popPose();
        }

        int tendrils = isKamijou ? 18 : 14;
        for (int i = 0; i < tendrils; i++) {
            float a = (float) (i * Math.PI * 2.0 / tendrils) + t * 0.45f;
            float pitch = ((i % 5) - 2) * 0.28f;
            float len = (5.5f + (i % 3) * 3.5f) * (0.4f + surge * 1.1f) * (isKamijou ? 1.6f : 1.0f);

            float dx = Mth.cos(a) * Mth.cos(pitch);
            float dy = Mth.sin(pitch);
            float dz = Mth.sin(a) * Mth.cos(pitch);

            float px = 0, py = 0, pz = 0;
            for (int seg = 1; seg <= 5; seg++) {
                float f = seg / 5.0f;
                float jag = Mth.sin(t * 14.0f + i * 2.3f + seg * 1.9f) * (0.65f + f * 0.9f);
                float nx = dx * len * f + (-dz) * jag;
                float ny = dy * len * f + Mth.cos(t * 11.0f + i + seg) * 0.55f;
                float nz = dz * len * f + dx * jag;
                float w = (1.0f - f * 0.72f) * (isKamijou ? 0.34f : 0.24f);

                putSolidBeam(solidVc, mat, px, py, pz, nx, ny, nz, w * 0.75f, 0.03f, 0.01f, 0.04f, alpha * 0.95f);
                px = nx; py = ny; pz = nz;
            }
        }
    }

    /**
     * Pass 2：14~18 条向外炸裂舞动的猩红/粉绿电弧描边。
     */
    private void drawRiftBurstCoreGlow(PoseStack matrices, VertexConsumer glowVc,
                                       float t, float alpha, boolean isKamijou, float surge) {
        Matrix4f mat = matrices.last().pose();
        int tendrils = isKamijou ? 18 : 14;
        for (int i = 0; i < tendrils; i++) {
            float a = (float) (i * Math.PI * 2.0 / tendrils) + t * 0.45f;
            float pitch = ((i % 5) - 2) * 0.28f;
            float len = (5.5f + (i % 3) * 3.5f) * (0.4f + surge * 1.1f) * (isKamijou ? 1.6f : 1.0f);

            float dx = Mth.cos(a) * Mth.cos(pitch);
            float dy = Mth.sin(pitch);
            float dz = Mth.sin(a) * Mth.cos(pitch);

            float px = 0, py = 0, pz = 0;
            for (int seg = 1; seg <= 5; seg++) {
                float f = seg / 5.0f;
                float jag = Mth.sin(t * 14.0f + i * 2.3f + seg * 1.9f) * (0.65f + f * 0.9f);
                float nx = dx * len * f + (-dz) * jag;
                float ny = dy * len * f + Mth.cos(t * 11.0f + i + seg) * 0.55f;
                float nz = dz * len * f + dx * jag;
                float w = (1.0f - f * 0.72f) * (isKamijou ? 0.34f : 0.24f);

                putGlowBeam(glowVc, mat, px, py, pz, nx, ny, nz, w * 1.45f,
                        isKamijou ? (i % 2 == 0 ? 1.0f : 0.18f) : 0.95f,
                        isKamijou ? (i % 2 == 0 ? 0.28f : 0.95f) : 0.08f,
                        isKamijou ? (i % 2 == 0 ? 0.62f : 0.65f) : 0.16f,
                        alpha * 0.85f);
                px = nx; py = ny; pz = nz;
            }
        }
    }

    /**
     * Pass 1：绘制单条 3D 巨龙的实色半透明躯干与立体张颌龙首。
     */
    private void drawSingle3DDragonSolid(PoseStack matrices, VertexConsumer solidVc,
                                         int idx, int total, float[] col, float t, float surge, float alpha, boolean isKamijou) {
        float spreadAngle = (float) (idx * Math.PI * 2.0 / total);
        float maxLen = (isKamijou ? 30.0f : 22.0f) * (0.28f + surge * 0.95f);
        float maxSpread = (isKamijou ? 14.0f : 6.8f) * (0.35f + surge * 0.85f);
        int segs = 14;

        Matrix4f mat = matrices.last().pose();
        float prevX = 0, prevY = 0, prevZ = 0;
        float headX = 0, headY = 0, headZ = 0;
        float dirX = 0, dirY = 0, dirZ = 1;

        for (int s = 1; s <= segs; s++) {
            float f = (float) s / segs;
            float wave = Mth.sin(f * 5.2f - t * 6.5f + idx * 1.3f) * (0.85f + f * 1.35f);
            float wave2 = Mth.cos(f * 4.4f - t * 5.2f + idx * 0.9f) * (0.55f + f * 0.85f);

            float nx, ny, nz;
            if (isKamijou) {
                float r = f * maxLen;
                float elev = 0.25f + (idx % 3) * 0.22f;
                nx = Mth.cos(spreadAngle) * r + (-Mth.sin(spreadAngle)) * wave;
                ny = r * elev + wave2 + Mth.sin(f * (float) Math.PI) * 3.5f;
                nz = Mth.sin(spreadAngle) * r + Mth.cos(spreadAngle) * wave;
            } else {
                float rSide = Mth.sin(f * (float) Math.PI * 0.82f) * maxSpread;
                nx = Mth.cos(spreadAngle) * rSide + wave;
                ny = Mth.sin(spreadAngle) * rSide * 0.72f + wave2 + 0.5f;
                nz = f * maxLen;
            }

            float bodyR = (0.32f + Mth.sin(f * (float) Math.PI * 0.85f) * 0.62f) * (isKamijou ? 1.28f : 1.0f);
            putSolidBeam(solidVc, mat, prevX, prevY, prevZ, nx, ny, nz, bodyR, col[0], col[1], col[2], alpha * 0.92f);

            if (s == segs) {
                dirX = nx - prevX; dirY = ny - prevY; dirZ = nz - prevZ;
                headX = nx; headY = ny; headZ = nz;
            }
            prevX = nx; prevY = ny; prevZ = nz;
        }

        float dLen = Mth.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (dLen > 0.001f) {
            dirX /= dLen; dirY /= dLen; dirZ /= dLen;
            float hYaw = (float) (Mth.atan2(dirX, dirZ) * (180.0 / Math.PI));
            float hPitch = (float) (-Math.asin(Mth.clamp(dirY, -1.0, 1.0)) * (180.0 / Math.PI));
            float hs = isKamijou ? 1.55f : 1.22f;

            matrices.pushPose();
            matrices.translate(headX, headY, headZ);
            matrices.mulPose(Axis.YP.rotationDegrees(hYaw));
            matrices.mulPose(Axis.XP.rotationDegrees(hPitch));
            Matrix4f hm = matrices.last().pose();

            putBox(solidVc, hm, -0.58f * hs, 0.02f * hs, -0.35f * hs, 0.58f * hs, 0.62f * hs, 1.55f * hs, col[0], col[1], col[2], alpha * 0.96f);
            matrices.pushPose();
            matrices.mulPose(Axis.XP.rotationDegrees(26.0f + Mth.sin(t * 10.0f + idx) * 6.0f));
            putBox(solidVc, matrices.last().pose(), -0.48f * hs, -0.45f * hs, -0.25f * hs, 0.48f * hs, -0.05f * hs, 1.35f * hs,
                    col[0] * 0.85f, col[1] * 0.85f, col[2] * 0.85f, alpha * 0.95f);
            matrices.popPose();
            matrices.popPose();
        }
    }

    /**
     * Pass 2：绘制单条 3D 巨龙的外层辉光轮廓、双根后掠龙角与炽亮龙眼。
     */
    private void drawSingle3DDragonGlow(PoseStack matrices, VertexConsumer glowVc,
                                        int idx, int total, float[] col, float t, float surge, float alpha, boolean isKamijou) {
        float spreadAngle = (float) (idx * Math.PI * 2.0 / total);
        float maxLen = (isKamijou ? 30.0f : 22.0f) * (0.28f + surge * 0.95f);
        float maxSpread = (isKamijou ? 14.0f : 6.8f) * (0.35f + surge * 0.85f);
        int segs = 14;

        Matrix4f mat = matrices.last().pose();
        float prevX = 0, prevY = 0, prevZ = 0;
        float headX = 0, headY = 0, headZ = 0;
        float dirX = 0, dirY = 0, dirZ = 1;

        for (int s = 1; s <= segs; s++) {
            float f = (float) s / segs;
            float wave = Mth.sin(f * 5.2f - t * 6.5f + idx * 1.3f) * (0.85f + f * 1.35f);
            float wave2 = Mth.cos(f * 4.4f - t * 5.2f + idx * 0.9f) * (0.55f + f * 0.85f);

            float nx, ny, nz;
            if (isKamijou) {
                float r = f * maxLen;
                float elev = 0.25f + (idx % 3) * 0.22f;
                nx = Mth.cos(spreadAngle) * r + (-Mth.sin(spreadAngle)) * wave;
                ny = r * elev + wave2 + Mth.sin(f * (float) Math.PI) * 3.5f;
                nz = Mth.sin(spreadAngle) * r + Mth.cos(spreadAngle) * wave;
            } else {
                float rSide = Mth.sin(f * (float) Math.PI * 0.82f) * maxSpread;
                nx = Mth.cos(spreadAngle) * rSide + wave;
                ny = Mth.sin(spreadAngle) * rSide * 0.72f + wave2 + 0.5f;
                nz = f * maxLen;
            }

            float bodyR = (0.32f + Mth.sin(f * (float) Math.PI * 0.85f) * 0.62f) * (isKamijou ? 1.28f : 1.0f);
            putGlowBeam(glowVc, mat, prevX, prevY, prevZ, nx, ny, nz, bodyR * 1.28f,
                    Math.min(1.0f, col[0] + 0.15f), Math.min(1.0f, col[1] + 0.15f), Math.min(1.0f, col[2] + 0.15f), alpha * 0.36f);

            // 「特效增强」模式：沿每条巨龙周身缠绕狂暴折线雷霆电弧
            if (VfxConfig.isEnhanced() && s % 2 == 0) {
                float jx = Mth.sin(t * 22.0f + idx * 3.1f + s * 2.7f) * 1.15f;
                float jy = Mth.cos(t * 19.0f + idx * 2.3f + s * 3.3f) * 0.95f;
                float jz = Mth.sin(t * 25.0f + idx * 1.9f + s * 2.1f) * 0.85f;
                float ar = isKamijou ? (idx % 2 == 0 ? 1.0f : 0.22f) : 1.0f;
                float ag = isKamijou ? (idx % 2 == 0 ? 0.30f : 0.96f) : 0.14f;
                float ab = isKamijou ? (idx % 2 == 0 ? 0.64f : 0.68f) : 0.26f;
                putGlowBeam(glowVc, mat, prevX, prevY, prevZ, nx + jx, ny + jy, nz + jz, 0.14f, ar, ag, ab, alpha * 0.85f);
                putGlowBeam(glowVc, mat, nx + jx, ny + jy, nz + jz, nx, ny, nz, 0.08f, 1.0f, 1.0f, 1.0f, alpha * 0.90f);
            }

            if (s == segs) {
                dirX = nx - prevX; dirY = ny - prevY; dirZ = nz - prevZ;
                headX = nx; headY = ny; headZ = nz;
            }
            prevX = nx; prevY = ny; prevZ = nz;
        }

        float dLen = Mth.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        if (dLen > 0.001f) {
            dirX /= dLen; dirY /= dLen; dirZ /= dLen;
            float hYaw = (float) (Mth.atan2(dirX, dirZ) * (180.0 / Math.PI));
            float hPitch = (float) (-Math.asin(Mth.clamp(dirY, -1.0, 1.0)) * (180.0 / Math.PI));
            float hs = isKamijou ? 1.55f : 1.22f;

            matrices.pushPose();
            matrices.translate(headX, headY, headZ);
            matrices.mulPose(Axis.YP.rotationDegrees(hYaw));
            matrices.mulPose(Axis.XP.rotationDegrees(hPitch));
            Matrix4f hm = matrices.last().pose();

            putGlowBeam(glowVc, hm, -0.42f * hs, 0.55f * hs, -0.1f * hs, -0.95f * hs, 1.35f * hs, -1.25f * hs, 0.16f * hs, 1.0f, 0.92f, 0.65f, alpha * 0.92f);
            putGlowBeam(glowVc, hm,  0.42f * hs, 0.55f * hs, -0.1f * hs,  0.95f * hs, 1.35f * hs, -1.25f * hs, 0.16f * hs, 1.0f, 0.92f, 0.65f, alpha * 0.92f);

            putGlowBeam(glowVc, hm, -0.56f * hs, 0.36f * hs, 0.45f * hs, -0.56f * hs, 0.42f * hs, 0.78f * hs, 0.14f * hs, 1.0f, 0.20f, 0.30f, alpha);
            putGlowBeam(glowVc, hm,  0.56f * hs, 0.36f * hs, 0.45f * hs,  0.56f * hs, 0.42f * hs, 0.78f * hs, 0.14f * hs, 1.0f, 0.20f, 0.30f, alpha);
            matrices.popPose();
        }
    }

    private void putSolidBeam(VertexConsumer vc, Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                              float r, float cr, float cg, float cb, float ca) {
        putSolidQuad(vc, mat, x0, y0 - r, z0, x0, y0 + r, z0, x1, y1 + r, z1, x1, y1 - r, z1, cr, cg, cb, ca);
        putSolidQuad(vc, mat, x0 - r, y0, z0, x0 + r, y0, z0, x1 + r, y1, z1, x1 - r, y1, z1, cr, cg, cb, ca);
        putSolidQuad(vc, mat, x0, y0, z0 - r, x0, y0, z0 + r, x1, y1, z1 + r, x1, y1, z1 - r, cr, cg, cb, ca);
    }

    private void putGlowBeam(VertexConsumer vc, Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                             float r, float cr, float cg, float cb, float ca) {
        putGlowQuad(vc, mat, x0, y0 - r, z0, x0, y0 + r, z0, x1, y1 + r, z1, x1, y1 - r, z1, cr, cg, cb, ca);
        putGlowQuad(vc, mat, x0 - r, y0, z0, x0 + r, y0, z0, x1 + r, y1, z1, x1 - r, y1, z1, cr, cg, cb, ca);
    }

    private void putBox(VertexConsumer vc, Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1,
                        float r, float g, float b, float a) {
        putSolidQuad(vc, mat, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, r, g, b, a);
        putSolidQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, r * 0.8f, g * 0.8f, b * 0.8f, a);
        putSolidQuad(vc, mat, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, r, g, b, a);
        putSolidQuad(vc, mat, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, r * 0.9f, g * 0.9f, b * 0.9f, a);
        putSolidQuad(vc, mat, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, r * 0.9f, g * 0.9f, b * 0.9f, a);
        putSolidQuad(vc, mat, x1, y0, z1, x1, y1, z1, x1, y1, z0, x1, y0, z0, r * 0.9f, g * 0.9f, b * 0.9f, a);
    }

    private void putSolidQuad(VertexConsumer vc, Matrix4f mat,
                              float x0, float y0, float z0, float x1, float y1, float z1,
                              float x2, float y2, float z2, float x3, float y3, float z3,
                              float r, float g, float b, float a) {
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);
        vc.addVertex(mat, x0, y0, z0).setColor(ri, gi, bi, ai).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(ri, gi, bi, ai).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x2, y2, z2).setColor(ri, gi, bi, ai).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x3, y3, z3).setColor(ri, gi, bi, ai).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
        vc.addVertex(mat, x3, y3, z3).setColor(ri, gi, bi, ai).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
        vc.addVertex(mat, x2, y2, z2).setColor(ri, gi, bi, ai).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(ri, gi, bi, ai).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
        vc.addVertex(mat, x0, y0, z0).setColor(ri, gi, bi, ai).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, -1, 0);
    }

    private void putGlowQuad(VertexConsumer vc, Matrix4f mat,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
    }

    @Override
    public boolean shouldRender(DragonStrikeEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
