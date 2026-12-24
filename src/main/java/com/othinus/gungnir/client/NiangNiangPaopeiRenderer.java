package com.othinus.gungnir.client;

import com.othinus.gungnir.entity.NiangNiangPaopeiEntity;
import net.minecraft.client.render.OverlayTexture;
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
 * 娘娘 · 仙人「宝貝（パオペイ）」飞兵 3D 渲染器：
 * - 外层环绕独立发光方形小相位「框（枠）」；
 * - 内置 6 种差异化 3D 东方仙人武具（青龙刀 / 仙剑 / 混天金环 / 方天画戟 / 仙家神枪 / 紫金锤）。
 */
public class NiangNiangPaopeiRenderer extends EntityRenderer<NiangNiangPaopeiEntity, EntityHolderRenderState<NiangNiangPaopeiEntity>> {

    private static final Identifier WHITE_TEX = Identifier.of("minecraft", "textures/misc/white.png");

    public NiangNiangPaopeiRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<NiangNiangPaopeiEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(NiangNiangPaopeiEntity entity, EntityHolderRenderState<NiangNiangPaopeiEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<NiangNiangPaopeiEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        NiangNiangPaopeiEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float age = entity.getPaopeiAge() + tickDelta;
        float fade = age > NiangNiangPaopeiEntity.MAX_LIFETIME - 6
                ? Math.max(0.0f, (NiangNiangPaopeiEntity.MAX_LIFETIME - age) / 6.0f)
                : Math.min(1.0f, age / 2.5f);
        if (fade <= 0.02f) return;

        int kind = entity.getWeaponKind();
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-entity.getShotYaw()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(entity.getShotPitch()));

        // 1. 绘制围绕宝貝的独立小型相位「框（枠）」（双层青玉与仙金方框）
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(age * 16.0f));
        drawPhaseFrame(vc, matrices.peek().getPositionMatrix(), 1.15f, 0.08f, 0.18f, 0.92f, 0.62f, fade * 0.85f);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
        drawPhaseFrame(vc, matrices.peek().getPositionMatrix(), 0.92f, 0.05f, 1.0f, 0.86f, 0.36f, fade * 0.72f);
        matrices.pop();

        // 2. 绘制 6 种不同 3D 仙人宝貝武具本体（沿 +Z 方向突刺）
        Matrix4f mat = matrices.peek().getPositionMatrix();
        switch (kind) {
            case 0 -> drawQinglongDao(vc, mat, fade);     // 青龙偃月刀
            case 1 -> drawImmortalSword(vc, mat, fade);   // 仙剑
            case 2 -> {                                   // 混天金环（自旋）
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(age * 35.0f));
                drawGoldenRing(vc, matrices.peek().getPositionMatrix(), 0.85f, 0.14f, fade);
                matrices.pop();
            }
            case 3 -> drawHalberd(vc, mat, fade);         // 方天画戟
            case 4 -> drawImmortalSpear(vc, mat, fade);   // 仙家神枪
            default -> drawJadeHammer(vc, mat, fade);     // 紫金玉锤
        }

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
    }

    /** 绘制独立小相位「框（枠）」：4 条边框构成发光立面方框 */
    public static void drawPhaseFrame(VertexConsumer vc, Matrix4f mat, float half, float thick,
                                      float r, float g, float b, float a) {
        putBar(vc, mat, -half, half, 0, half, half, 0, thick, r, g, b, a);
        putBar(vc, mat, half, half, 0, half, -half, 0, thick, r, g, b, a);
        putBar(vc, mat, half, -half, 0, -half, -half, 0, thick, r, g, b, a);
        putBar(vc, mat, -half, -half, 0, -half, half, 0, thick, r, g, b, a);
    }

    private void drawQinglongDao(VertexConsumer vc, Matrix4f mat, float a) {
        // 长柄（仙金）
        putBox(vc, mat, -0.07f, -0.07f, -2.0f, 0.07f, 0.07f, 0.65f, 1.0f, 0.84f, 0.32f, a);
        // 宽大青玉偃月刀刃
        putBox(vc, mat, -0.05f, -0.18f, 0.55f, 0.05f, 0.42f, 2.15f, 0.22f, 0.96f, 0.70f, a);
        // 炽白锋刃边
        putBox(vc, mat, -0.03f, 0.34f, 0.70f, 0.03f, 0.48f, 2.28f, 0.96f, 1.0f, 0.96f, a);
        // 朱红刀穗
        putBox(vc, mat, -0.09f, -0.30f, 0.35f, 0.09f, -0.06f, 0.65f, 1.0f, 0.28f, 0.28f, a);
    }

    private void drawImmortalSword(VertexConsumer vc, Matrix4f mat, float a) {
        putBox(vc, mat, -0.06f, -0.06f, -1.5f, 0.06f, 0.06f, -0.55f, 0.95f, 0.78f, 0.28f, a);
        putBox(vc, mat, -0.34f, -0.09f, -0.58f, 0.34f, 0.09f, -0.40f, 1.0f, 0.88f, 0.36f, a);
        putBox(vc, mat, -0.11f, -0.04f, -0.40f, 0.11f, 0.04f, 2.15f, 0.85f, 1.0f, 0.96f, a);
        putBox(vc, mat, -0.05f, -0.05f, 2.10f, 0.05f, 0.05f, 2.45f, 1.0f, 1.0f, 1.0f, a);
    }

    private void drawGoldenRing(VertexConsumer vc, Matrix4f mat, float radius, float thick, float a) {
        int segs = 20;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float x0 = MathHelper.cos(a0) * radius, z0 = MathHelper.sin(a0) * radius;
            float x1 = MathHelper.cos(a1) * radius, z1 = MathHelper.sin(a1) * radius;
            putBar(vc, mat, x0, 0, z0, x1, 0, z1, thick, 1.0f, 0.84f, 0.25f, a);
            putBar(vc, mat, x0 * 0.78f, 0, z0 * 0.78f, x1 * 0.78f, 0, z1 * 0.78f, thick * 0.6f, 1.0f, 0.32f, 0.26f, a * 0.9f);
        }
    }

    private void drawHalberd(VertexConsumer vc, Matrix4f mat, float a) {
        putBox(vc, mat, -0.06f, -0.06f, -2.1f, 0.06f, 0.06f, 1.6f, 0.96f, 0.80f, 0.30f, a);
        // 戟尖
        putBox(vc, mat, -0.09f, -0.05f, 1.5f, 0.09f, 0.05f, 2.45f, 0.95f, 1.0f, 0.95f, a);
        // 双侧月牙刃
        putBox(vc, mat, -0.58f, -0.04f, 0.85f, 0.58f, 0.04f, 1.45f, 0.25f, 0.95f, 0.68f, a);
    }

    private void drawImmortalSpear(VertexConsumer vc, Matrix4f mat, float a) {
        putBox(vc, mat, -0.06f, -0.06f, -2.2f, 0.06f, 0.06f, 1.3f, 0.95f, 0.76f, 0.28f, a);
        // 朱红枪缨
        putBox(vc, mat, -0.22f, -0.22f, 0.95f, 0.22f, 0.22f, 1.35f, 1.0f, 0.24f, 0.24f, a);
        // 长枪刃
        putBox(vc, mat, -0.10f, -0.06f, 1.30f, 0.10f, 0.06f, 2.50f, 0.92f, 1.0f, 1.0f, a);
    }

    private void drawJadeHammer(VertexConsumer vc, Matrix4f mat, float a) {
        putBox(vc, mat, -0.07f, -0.07f, -1.7f, 0.07f, 0.07f, 0.95f, 0.95f, 0.80f, 0.30f, a);
        putBox(vc, mat, -0.42f, -0.42f, 0.90f, 0.42f, 0.42f, 1.75f, 0.22f, 0.90f, 0.65f, a);
        putBox(vc, mat, -0.46f, -0.14f, 1.15f, 0.46f, 0.14f, 1.50f, 1.0f, 0.86f, 0.35f, a);
    }

    public static void putBar(VertexConsumer vc, Matrix4f mat,
                              float x0, float y0, float z0, float x1, float y1, float z1,
                              float r, float cr, float cg, float cb, float ca) {
        putQuad(vc, mat, x0, y0 - r, z0, x0, y0 + r, z0, x1, y1 + r, z1, x1, y1 - r, z1, cr, cg, cb, ca);
        putQuad(vc, mat, x0 - r, y0, z0, x0 + r, y0, z0, x1 + r, y1, z1, x1 - r, y1, z1, cr, cg, cb, ca);
    }

    public static void putBox(VertexConsumer vc, Matrix4f mat,
                              float x0, float y0, float z0, float x1, float y1, float z1,
                              float r, float g, float b, float a) {
        putQuad(vc, mat, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, r, g, b, a);
        putQuad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, r * 0.82f, g * 0.82f, b * 0.82f, a);
        putQuad(vc, mat, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, r, g, b, a);
        putQuad(vc, mat, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, r * 0.9f, g * 0.9f, b * 0.9f, a);
        putQuad(vc, mat, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, r * 0.9f, g * 0.9f, b * 0.9f, a);
        putQuad(vc, mat, x1, y0, z1, x1, y1, z1, x1, y1, z0, x1, y0, z0, r * 0.9f, g * 0.9f, b * 0.9f, a);
    }

    public static void putQuad(VertexConsumer vc, Matrix4f mat,
                               float x0, float y0, float z0, float x1, float y1, float z1,
                               float x2, float y2, float z2, float x3, float y3, float z3,
                               float r, float g, float b, float a) {
        int ri = (int) (MathHelper.clamp(r, 0, 1) * 255);
        int gi = (int) (MathHelper.clamp(g, 0, 1) * 255);
        int bi = (int) (MathHelper.clamp(b, 0, 1) * 255);
        int ai = (int) (MathHelper.clamp(a, 0, 1) * 255);
        vc.vertex(mat, x0, y0, z0).color(ri, gi, bi, ai).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x1, y1, z1).color(ri, gi, bi, ai).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x2, y2, z2).color(ri, gi, bi, ai).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x3, y3, z3).color(ri, gi, bi, ai).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0);
        vc.vertex(mat, x3, y3, z3).color(ri, gi, bi, ai).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
        vc.vertex(mat, x2, y2, z2).color(ri, gi, bi, ai).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
        vc.vertex(mat, x1, y1, z1).color(ri, gi, bi, ai).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
        vc.vertex(mat, x0, y0, z0).color(ri, gi, bi, ai).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0);
    }

    public Identifier getTexture(NiangNiangPaopeiEntity entity) {
        return WHITE_TEX;
    }
}
