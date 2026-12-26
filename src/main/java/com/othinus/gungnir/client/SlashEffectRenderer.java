package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.SlashEffectEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 拔刀剑 3D 弧形刀光渲染器（严格分 Pass 渲染，杜绝共享缓冲区顶点冲突）：
 * - Pass 1 (EntityTranslucent): 锐利双面弯月弧形刀光主体 + 尾迹渐隐
 * - Pass 2 (Lightning): 锋刃外缘炽白高光辉光带与起手十字闪芒
 */
public class SlashEffectRenderer extends EntityRenderer<SlashEffectEntity> {

    private static final Identifier WHITE_TEX = new Identifier("minecraft", "textures/misc/white.png");
    private static final int FULL_BRIGHT = 0x00F000F0;

    public SlashEffectRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SlashEffectEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        int maxAge = Math.max(4, entity.getMaxAge());
        float ageF = entity.age + tickDelta;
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

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entity.getSlashYaw() + 180f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(entity.getSlashPitch()));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(entity.getSlashRoll()));

        // ============ Pass 1: EntityTranslucent 锐利弯月主刀光 ============
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityTranslucent(WHITE_TEX));
            drawCrescentArc(vc, matrices, radius, 0.0f, easeSweep, pr, pg, pb, alpha * 0.78f, false);
            if (doubleArc) {
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(18f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(14f));
                drawCrescentArc(vc, matrices, radius * 0.88f, 0.06f, easeSweep, cr, cg, cb, alpha * 0.65f, false);
                matrices.pop();
            }
        }

        // ============ Pass 2: Lightning 炽白锋刃高光 + 辉光外缘 ============
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getLightning());
            drawCrescentGlow(vc, matrices, radius * 1.03f, easeSweep, cr, cg, cb, alpha * 0.92f);
            drawCrescentGlow(vc, matrices, radius * 0.94f, easeSweep, pr, pg, pb, alpha * 0.55f);
            if (doubleArc) {
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(18f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(14f));
                drawCrescentGlow(vc, matrices, radius * 0.90f, easeSweep, 1.0f, 1.0f, 1.0f, alpha * 0.75f);
                matrices.pop();
            }
        }

        matrices.pop();
    }

    /** 绘制双面弯曲新月刀光（EntityTranslucent，带完整法线/UV/Overlay/Light）。 */
    private static void drawCrescentArc(VertexConsumer vc, MatrixStack matrices, float radius, float yOffset,
                                        float sweepFrac, float r, float g, float b, float alpha, boolean mirror) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Matrix3f norm = matrices.peek().getNormalMatrix();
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
    private static void drawCrescentGlow(VertexConsumer vc, MatrixStack matrices, float radius, float sweepFrac,
                                         float r, float g, float b, float alpha) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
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
            vc.vertex(mat, ix0, 0.01f, iz0).color(r, g, b, al0 * 0.1f).next();
            vc.vertex(mat, ox0, 0.01f, oz0).color(r, g, b, al0).next();
            vc.vertex(mat, ox1, 0.01f, oz1).color(r, g, b, al1).next();
            vc.vertex(mat, ix1, 0.01f, iz1).color(r, g, b, al1 * 0.1f).next();

            vc.vertex(mat, ix1, -0.01f, iz1).color(r, g, b, al1 * 0.1f).next();
            vc.vertex(mat, ox1, -0.01f, oz1).color(r, g, b, al1).next();
            vc.vertex(mat, ox0, -0.01f, oz0).color(r, g, b, al0).next();
            vc.vertex(mat, ix0, -0.01f, iz0).color(r, g, b, al0 * 0.1f).next();
        }
    }

    private static void emitTranslucent(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
                                        float x, float y, float z, float r, float g, float b, float a,
                                        float nx, float ny, float nz) {
        vc.vertex(mat, x, y, z)
                .color(r, g, b, Math.max(0f, Math.min(1f, a)))
                .texture(0.5f, 0.5f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(FULL_BRIGHT)
                .normal(norm, nx, ny, nz)
                .next();
    }

    @Override
    public Identifier getTexture(SlashEffectEntity entity) {
        return WHITE_TEX;
    }
}
