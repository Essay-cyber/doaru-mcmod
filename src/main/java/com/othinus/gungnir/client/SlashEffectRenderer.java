package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.SlashEffectEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 拔刀剑 3D 弧形刀光渲染器（严格分 Pass 渲染，杜绝共享缓冲区顶点冲突）：
 * - Pass 1 (EntityTranslucent): 锐利双面弯月弧形刀光主体 + 尾迹渐隐
 * - Pass 2 (Lightning): 锋刃外缘炽白高光辉光带与起手十字闪芒
 */
public class SlashEffectRenderer extends EntityRenderer<SlashEffectEntity, EntityHolderRenderState<SlashEffectEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    private static final int FULL_BRIGHT = 0x00F000F0;

    public SlashEffectRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<SlashEffectEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(SlashEffectEntity entity, EntityHolderRenderState<SlashEffectEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<SlashEffectEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        SlashEffectEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        int maxAge = Math.max(4, entity.getMaxAge());
        float ageF = entity.tickCount + tickDelta;
        float progress = Math.min(1.0f, ageF / maxAge);
        if (progress >= 1.0f) return;

        // 极速挥展（前 30% 快速划满整道弯月，后 70% 优雅扩张并消散）
        float sweep = Math.min(1.0f, progress / 0.30f);
        float easeSweep = 1.0f - (1.0f - sweep) * (1.0f - sweep);
        float alpha = progress < 0.22f ? (progress / 0.22f) : (float) Math.pow(1.0f - (progress - 0.22f) / 0.78f, 1.35f);
        alpha = Math.max(0f, Math.min(1f, alpha));

        float radius = entity.getRadius() * (0.86f + progress * 0.26f);
        int pri = entity.getPrimaryColor();
        int core = entity.getCoreColor();
        float pr = ((pri >> 16) & 0xFF) / 255f;
        float pg = ((pri >> 8) & 0xFF) / 255f;
        float pb = (pri & 0xFF) / 255f;
        float cr = ((core >> 16) & 0xFF) / 255f;
        float cg = ((core >> 8) & 0xFF) / 255f;
        float cb = (core & 0xFF) / 255f;

        boolean doubleArc = entity.isDoubleArc();

        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-entity.getSlashYaw() + 180f));
        matrices.mulPose(Axis.XP.rotationDegrees(entity.getSlashPitch()));
        matrices.mulPose(Axis.ZP.rotationDegrees(entity.getSlashRoll()));

        // ============ Pass 1: EntityTranslucent 锐利弯月主刀光 ============
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
            drawCrescentArc(vc, matrices, radius, 0.0f, easeSweep, pr, pg, pb, alpha * 0.78f, false);
            if (doubleArc) {
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(18f));
                matrices.mulPose(Axis.ZP.rotationDegrees(14f));
                drawCrescentArc(vc, matrices, radius * 0.88f, 0.06f, easeSweep, cr, cg, cb, alpha * 0.65f, false);
                matrices.popPose();
            }
        }

        // ============ Pass 2: Lightning 炽白锋刃高光 + 辉光外缘 ============
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderType.lightning());
            drawCrescentGlow(vc, matrices, radius * 1.03f, easeSweep, cr, cg, cb, alpha * 0.92f);
            drawCrescentGlow(vc, matrices, radius * 0.94f, easeSweep, pr, pg, pb, alpha * 0.55f);
            if (doubleArc) {
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(18f));
                matrices.mulPose(Axis.ZP.rotationDegrees(14f));
                drawCrescentGlow(vc, matrices, radius * 0.90f, easeSweep, 1.0f, 1.0f, 1.0f, alpha * 0.75f);
                matrices.popPose();
            }
            if (VfxConfig.isEnhanced()) {
                // 破风残影偏斜辉光弧
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(-12f));
                matrices.mulPose(Axis.XP.rotationDegrees(9f));
                drawCrescentGlow(vc, matrices, radius * 1.12f, easeSweep, pr, pg, pb, alpha * 0.65f);
                matrices.popPose();
                // 弧中心起手十字闪芒
                if (progress < 0.45f) {
                    float fl = (1.0f - progress / 0.45f) * alpha;
                    float s = radius * 0.42f * (0.6f + progress);
                    float w = radius * 0.032f;
                    Matrix4f fm = matrices.last().pose();
                    vc.addVertex(fm, -s, 0.02f, -w).setColor(1f, 1f, 1f, fl);
                    vc.addVertex(fm, s, 0.02f, -w).setColor(1f, 1f, 1f, fl);
                    vc.addVertex(fm, s, 0.02f, w).setColor(1f, 1f, 1f, fl);
                    vc.addVertex(fm, -s, 0.02f, w).setColor(1f, 1f, 1f, fl);
                    vc.addVertex(fm, -w, 0.02f, -s).setColor(cr, cg, cb, fl);
                    vc.addVertex(fm, w, 0.02f, -s).setColor(cr, cg, cb, fl);
                    vc.addVertex(fm, w, 0.02f, s).setColor(cr, cg, cb, fl);
                    vc.addVertex(fm, -w, 0.02f, s).setColor(cr, cg, cb, fl);
                }
            }
        }

        matrices.popPose();
    }

    /** 绘制双面弯曲新月刀光（EntityTranslucent，带完整法线/UV/Overlay/Light）。 */
    private static void drawCrescentArc(VertexConsumer vc, PoseStack matrices, float radius, float yOffset,
                                        float sweepFrac, float r, float g, float b, float alpha, boolean mirror) {
        Matrix4f mat = matrices.last().pose();
        Matrix3f norm = matrices.last().normal();
        int segs = 26;
        float startDeg = -112f;
        float totalSpan = 224f * Math.max(0.15f, sweepFrac);

        for (int i = 0; i < segs; i++) {
            float t0 = i / (float) segs;
            float t1 = (i + 1) / (float) segs;
            float a0 = (float) Math.toRadians(startDeg + totalSpan * t0);
            float a1 = (float) Math.toRadians(startDeg + totalSpan * t1);

            // 弯月宽度分布：两头锐利收尖，中前段宽阔如真刀弧
            float w0 = (float) Math.sin(t0 * Math.PI) * (0.55f + 0.45f * t0);
            float w1 = (float) Math.sin(t1 * Math.PI) * (0.55f + 0.45f * t1);
            float inner0 = radius * (1.0f - 0.44f * w0);
            float inner1 = radius * (1.0f - 0.44f * w1);

            float al0 = alpha * (float) Math.pow(Math.sin(t0 * Math.PI), 0.7f);
            float al1 = alpha * (float) Math.pow(Math.sin(t1 * Math.PI), 0.7f);

            float dir = mirror ? -1f : 1f;
            float ox0 = (float) Math.sin(a0) * radius * dir;
            float oz0 = (float) Math.cos(a0) * radius;
            float ix0 = (float) Math.sin(a0) * inner0 * dir;
            float iz0 = (float) Math.cos(a0) * inner0;

            float ox1 = (float) Math.sin(a1) * radius * dir;
            float oz1 = (float) Math.cos(a1) * radius;
            float ix1 = (float) Math.sin(a1) * inner1 * dir;
            float iz1 = (float) Math.cos(a1) * inner1;

            // 上表面
            emitTranslucent(vc, mat, norm, ix0, yOffset, iz0, r, g, b, al0 * 0.12f, 0f, 1f, 0f);
            emitTranslucent(vc, mat, norm, ox0, yOffset, oz0, r, g, b, al0, 0f, 1f, 0f);
            emitTranslucent(vc, mat, norm, ox1, yOffset, oz1, r, g, b, al1, 0f, 1f, 0f);
            emitTranslucent(vc, mat, norm, ix1, yOffset, iz1, r, g, b, al1 * 0.12f, 0f, 1f, 0f);

            // 下表面（双面防剔除）
            emitTranslucent(vc, mat, norm, ix1, yOffset, iz1, r, g, b, al1 * 0.12f, 0f, -1f, 0f);
            emitTranslucent(vc, mat, norm, ox1, yOffset, oz1, r, g, b, al1, 0f, -1f, 0f);
            emitTranslucent(vc, mat, norm, ox0, yOffset, oz0, r, g, b, al0, 0f, -1f, 0f);
            emitTranslucent(vc, mat, norm, ix0, yOffset, iz0, r, g, b, al0 * 0.12f, 0f, -1f, 0f);
        }
    }

    /** 绘制 Lightning 加法高亮锋刃弧（极细极亮，塑造凌厉刀气感）。 */
    private static void drawCrescentGlow(VertexConsumer vc, PoseStack matrices, float radius, float sweepFrac,
                                         float r, float g, float b, float alpha) {
        Matrix4f mat = matrices.last().pose();
        int segs = 26;
        float startDeg = -112f;
        float totalSpan = 224f * Math.max(0.15f, sweepFrac);

        for (int i = 0; i < segs; i++) {
            float t0 = i / (float) segs;
            float t1 = (i + 1) / (float) segs;
            float a0 = (float) Math.toRadians(startDeg + totalSpan * t0);
            float a1 = (float) Math.toRadians(startDeg + totalSpan * t1);

            float w0 = (float) Math.sin(t0 * Math.PI);
            float w1 = (float) Math.sin(t1 * Math.PI);
            float inner0 = radius * (1.0f - 0.16f * w0);
            float inner1 = radius * (1.0f - 0.16f * w1);

            float al0 = alpha * w0;
            float al1 = alpha * w1;

            float ox0 = (float) Math.sin(a0) * radius;
            float oz0 = (float) Math.cos(a0) * radius;
            float ix0 = (float) Math.sin(a0) * inner0;
            float iz0 = (float) Math.cos(a0) * inner0;
            float ox1 = (float) Math.sin(a1) * radius;
            float oz1 = (float) Math.cos(a1) * radius;
            float ix1 = (float) Math.sin(a1) * inner1;
            float iz1 = (float) Math.cos(a1) * inner1;

            // 上下面
            vc.addVertex(mat, ix0, 0.01f, iz0).setColor(r, g, b, al0 * 0.1f);
            vc.addVertex(mat, ox0, 0.01f, oz0).setColor(r, g, b, al0);
            vc.addVertex(mat, ox1, 0.01f, oz1).setColor(r, g, b, al1);
            vc.addVertex(mat, ix1, 0.01f, iz1).setColor(r, g, b, al1 * 0.1f);

            vc.addVertex(mat, ix1, -0.01f, iz1).setColor(r, g, b, al1 * 0.1f);
            vc.addVertex(mat, ox1, -0.01f, oz1).setColor(r, g, b, al1);
            vc.addVertex(mat, ox0, -0.01f, oz0).setColor(r, g, b, al0);
            vc.addVertex(mat, ix0, -0.01f, iz0).setColor(r, g, b, al0 * 0.1f);
        }
    }

    private static void emitTranslucent(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                        float x, float y, float z, float r, float g, float b, float a,
                                        float nx, float ny, float nz) {
        org.joml.Vector3f v = norm.transform(new org.joml.Vector3f(nx, ny, nz));
        vc.addVertex(mat, x, y, z)
                .setColor(r, g, b, Math.max(0f, Math.min(1f, a)))
                .setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(v.x, v.y, v.z);
    }

    @Override
    public boolean shouldRender(SlashEffectEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
