package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.PhantomSwordEntity;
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
 * 拔刀剑「幻影剑」3D 结晶发光飞刃渲染器（严格分 Pass 渲染）：
 * - Pass 1 (EntityTranslucent): 3D 半透明剑身 + 菱形刀锷 + 剑柄
 * - Pass 2 (Lightning): 内部高光剑芯与穿刺流光尾焰
 */
public class PhantomSwordRenderer extends EntityRenderer<PhantomSwordEntity> {

    private static final Identifier WHITE_TEX = new Identifier("minecraft", "textures/misc/white.png");
    private static final int FULL_BRIGHT = 0x00F000F0;

    public PhantomSwordRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(PhantomSwordEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        int pri = entity.getPrimaryColor();
        int core = entity.getCoreColor();
        float pr = ((pri >> 16) & 0xFF) / 255f;
        float pg = ((pri >> 8) & 0xFF) / 255f;
        float pb = (pri & 0xFF) / 255f;
        float cr = ((core >> 16) & 0xFF) / 255f;
        float cg = ((core >> 8) & 0xFF) / 255f;
        float cb = (core & 0xFF) / 255f;

        float scale = Math.min(1.0f, (entity.age + tickDelta) / 3.0f);
        boolean launched = entity.isLaunched();

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entity.getAimYaw()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(entity.getAimPitch()));
        matrices.scale(scale, scale, scale);

        // Pass 1: EntityTranslucent 3D 剑体
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityTranslucent(WHITE_TEX));
            // 剑身（沿 +Z 指向目标）
            drawPrism(vc, matrices, -0.055f, -0.025f, -0.20f, 0.055f, 0.025f, 1.05f, pr, pg, pb, 0.85f);
            // 锐利剑尖
            drawPrism(vc, matrices, -0.03f, -0.015f, 1.05f, 0.03f, 0.015f, 1.40f, cr, cg, cb, 0.92f);
            // 菱形刀锷
            drawPrism(vc, matrices, -0.14f, -0.045f, -0.26f, 0.14f, 0.045f, -0.18f, cr, cg, cb, 0.9f);
            // 剑柄
            drawPrism(vc, matrices, -0.032f, -0.028f, -0.62f, 0.032f, 0.028f, -0.26f, pr * 0.7f, pg * 0.7f, pb * 0.7f, 0.8f);
        }

        // Pass 2: Lightning 剑芯高光 + 高速拖尾光带
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getLightning());
            Matrix4f mat = matrices.peek().getPositionMatrix();
            float tailZ = launched ? -2.2f : -0.75f;
            float w = launched ? 0.09f : 0.055f;
            // 水平光带
            vc.vertex(mat, -w, 0f, tailZ).color(pr, pg, pb, 0.0f).next();
            vc.vertex(mat, w, 0f, tailZ).color(pr, pg, pb, 0.0f).next();
            vc.vertex(mat, w * 0.4f, 0f, 1.45f).color(cr, cg, cb, 0.95f).next();
            vc.vertex(mat, -w * 0.4f, 0f, 1.45f).color(cr, cg, cb, 0.95f).next();
            // 竖直光带
            vc.vertex(mat, 0f, -w, tailZ).color(pr, pg, pb, 0.0f).next();
            vc.vertex(mat, 0f, w, tailZ).color(pr, pg, pb, 0.0f).next();
            vc.vertex(mat, 0f, w * 0.4f, 1.45f).color(cr, cg, cb, 0.95f).next();
            vc.vertex(mat, 0f, -w * 0.4f, 1.45f).color(cr, cg, cb, 0.95f).next();
        }

        matrices.pop();
    }

    private static void drawPrism(VertexConsumer vc, MatrixStack matrices,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  float r, float g, float b, float a) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        Matrix3f n = matrices.peek().getNormalMatrix();
        // Top
        quad(vc, m, n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0);
        // Bottom
        quad(vc, m, n, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, 0, -1, 0);
        // Left
        quad(vc, m, n, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0);
        // Right
        quad(vc, m, n, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0);
        // Front
        quad(vc, m, n, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1);
        // Back
        quad(vc, m, n, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a, float nx, float ny, float nz) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(FULL_BRIGHT).normal(n, nx, ny, nz).next();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(FULL_BRIGHT).normal(n, nx, ny, nz).next();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(FULL_BRIGHT).normal(n, nx, ny, nz).next();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(FULL_BRIGHT).normal(n, nx, ny, nz).next();
    }

    @Override
    public Identifier getTexture(PhantomSwordEntity entity) {
        return WHITE_TEX;
    }
}
