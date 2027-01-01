package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.entity.PhantomSwordEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 拔刀剑「幻影剑」3D 结晶发光飞刃渲染器（严格分 Pass 渲染）：
 * - Pass 1 (EntityTranslucent): 3D 半透明剑身 + 菱形刀锷 + 剑柄
 * - Pass 2 (Lightning): 内部高光剑芯与穿刺流光尾焰
 */
public class PhantomSwordRenderer extends EntityRenderer<PhantomSwordEntity, EntityHolderRenderState<PhantomSwordEntity>> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    private static final int FULL_BRIGHT = 0x00F000F0;

    public PhantomSwordRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<PhantomSwordEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(PhantomSwordEntity entity, EntityHolderRenderState<PhantomSwordEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<PhantomSwordEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        PhantomSwordEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        int pri = entity.getPrimaryColor();
        int core = entity.getCoreColor();
        float pr = ((pri >> 16) & 0xFF) / 255f;
        float pg = ((pri >> 8) & 0xFF) / 255f;
        float pb = (pri & 0xFF) / 255f;
        float cr = ((core >> 16) & 0xFF) / 255f;
        float cg = ((core >> 8) & 0xFF) / 255f;
        float cb = (core & 0xFF) / 255f;

        float scale = Math.min(1.0f, (entity.tickCount + tickDelta) / 3.0f);
        boolean launched = entity.isLaunched();

        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-entity.getAimYaw()));
        matrices.mulPose(Axis.XP.rotationDegrees(entity.getAimPitch()));
        matrices.scale(scale, scale, scale);

        // Pass 1: EntityTranslucent 3D 剑体
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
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
            VertexConsumer vc = vertexConsumers.getBuffer(RenderType.lightning());
            Matrix4f mat = matrices.last().pose();
            boolean enhanced = VfxConfig.isEnhanced();
            float tailZ = (launched ? -2.2f : -0.75f) * (enhanced ? 1.6f : 1.0f);
            float w = (launched ? 0.09f : 0.055f) * (enhanced ? 1.25f : 1.0f);
            // 水平光带
            vc.addVertex(mat, -w, 0f, tailZ).setColor(pr, pg, pb, 0.0f);
            vc.addVertex(mat, w, 0f, tailZ).setColor(pr, pg, pb, 0.0f);
            vc.addVertex(mat, w * 0.4f, 0f, 1.45f).setColor(cr, cg, cb, 0.95f);
            vc.addVertex(mat, -w * 0.4f, 0f, 1.45f).setColor(cr, cg, cb, 0.95f);
            // 竖直光带
            vc.addVertex(mat, 0f, -w, tailZ).setColor(pr, pg, pb, 0.0f);
            vc.addVertex(mat, 0f, w, tailZ).setColor(pr, pg, pb, 0.0f);
            vc.addVertex(mat, 0f, w * 0.4f, 1.45f).setColor(cr, cg, cb, 0.95f);
            vc.addVertex(mat, 0f, -w * 0.4f, 1.45f).setColor(cr, cg, cb, 0.95f);
            if (enhanced) {
                // 刀锷旋转发光棱环
                float rot = (entity.tickCount + tickDelta) * 0.35f;
                float ringR = 0.28f;
                float rIn = 0.21f;
                int segs = 12;
                for (int i = 0; i < segs; i++) {
                    float a0 = rot + (float) (i * Math.PI * 2.0 / segs);
                    float a1 = rot + (float) ((i + 1) * Math.PI * 2.0 / segs);
                    float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                    float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                    vc.addVertex(mat, c0 * rIn, s0 * rIn, -0.22f).setColor(cr, cg, cb, 0.9f);
                    vc.addVertex(mat, c0 * ringR, s0 * ringR, -0.22f).setColor(pr, pg, pb, 0.7f);
                    vc.addVertex(mat, c1 * ringR, s1 * ringR, -0.22f).setColor(pr, pg, pb, 0.7f);
                    vc.addVertex(mat, c1 * rIn, s1 * rIn, -0.22f).setColor(cr, cg, cb, 0.9f);
                    vc.addVertex(mat, c1 * rIn, s1 * rIn, -0.22f).setColor(cr, cg, cb, 0.9f);
                    vc.addVertex(mat, c1 * ringR, s1 * ringR, -0.22f).setColor(pr, pg, pb, 0.7f);
                    vc.addVertex(mat, c0 * ringR, s0 * ringR, -0.22f).setColor(pr, pg, pb, 0.7f);
                    vc.addVertex(mat, c0 * rIn, s0 * rIn, -0.22f).setColor(cr, cg, cb, 0.9f);
                }
            }
        }

        matrices.popPose();
    }

    private static void drawPrism(VertexConsumer vc, PoseStack matrices,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  float r, float g, float b, float a) {
        PoseStack.Pose pose = matrices.last();
        Matrix4f m = pose.pose();
        // Top
        quad(vc, m, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0);
        // Bottom
        quad(vc, m, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, 0, -1, 0);
        // Left
        quad(vc, m, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0);
        // Right
        quad(vc, m, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0);
        // Front
        quad(vc, m, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1);
        // Back
        quad(vc, m, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a, float nx, float ny, float nz) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }

    @Override
    public boolean shouldRender(PhantomSwordEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
