package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.AaaBeamEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * 要塞大口径电磁炮光束渲染器：炽白青蓝超粗电磁光柱 + 沿途扩张音爆环。
 */
public class AaaBeamRenderer extends EntityRenderer<AaaBeamEntity, EntityHolderRenderState<AaaBeamEntity>> {

    private static final Identifier TEX = Identifier.of(GungnirMod.MOD_ID, "textures/item/aaa_armor.png");

    public AaaBeamRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<AaaBeamEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(AaaBeamEntity entity, EntityHolderRenderState<AaaBeamEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<AaaBeamEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        AaaBeamEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float life = 1.0f - MathHelper.clamp((entity.getBeamAge() + tickDelta) / (float) AaaBeamEntity.MAX_LIFETIME, 0.0f, 1.0f);
        if (life <= 0.01f) return;

        Vec3d start = entity.getPos();
        Vec3d end = entity.getEndPos();
        Vec3d delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.1f) return;

        Vec3d dir = delta.normalize();
        Vec3d up = Math.abs(dir.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d right = dir.crossProduct(up).normalize();
        Vec3d ortho = right.crossProduct(dir).normalize();

        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getLightning());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        // 炽白核心 + 青蓝外鞘（十字正交厚光带）
        drawBeamStrip(vc, mat, delta, right, ortho, 0.42f * life, 1.0f, 1.0f, 1.0f, life * 0.95f);
        drawBeamStrip(vc, mat, delta, right, ortho, 1.05f * life, 0.12f, 0.86f, 1.0f, life * 0.65f);
        drawBeamStrip(vc, mat, delta, right, ortho, 1.75f * life, 0.35f, 0.25f, 1.0f, life * 0.32f);

        // 沿光束均匀分布的 8 道扩张电磁音爆环
        for (int i = 1; i <= 8; i++) {
            double dist = (len / 9.0) * i;
            Vec3d c = dir.multiply(dist);
            float ringR = (1.4f + (1.0f - life) * 3.8f);
            drawOrthoRing(vc, mat, c, right, ortho, ringR * 0.85f, ringR, 24, 0.3f, 0.92f, 1.0f, life * 0.78f);
        }

        super.render(state, matrices, vertexConsumers, light);
    }

    private static void drawBeamStrip(VertexConsumer vc, Matrix4f mat, Vec3d end, Vec3d rVec, Vec3d uVec,
                                      float halfW, float r, float g, float b, float a) {
        Vec3d rOff = rVec.multiply(halfW);
        Vec3d uOff = uVec.multiply(halfW);
        doubleQuad(vc, mat,
                (float) -rOff.x, (float) -rOff.y, (float) -rOff.z,
                (float) rOff.x, (float) rOff.y, (float) rOff.z,
                (float) (end.x + rOff.x), (float) (end.y + rOff.y), (float) (end.z + rOff.z),
                (float) (end.x - rOff.x), (float) (end.y - rOff.y), (float) (end.z - rOff.z),
                r, g, b, a);
        doubleQuad(vc, mat,
                (float) -uOff.x, (float) -uOff.y, (float) -uOff.z,
                (float) uOff.x, (float) uOff.y, (float) uOff.z,
                (float) (end.x + uOff.x), (float) (end.y + uOff.y), (float) (end.z + uOff.z),
                (float) (end.x - uOff.x), (float) (end.y - uOff.y), (float) (end.z - uOff.z),
                r, g, b, a);
    }

    private static void drawOrthoRing(VertexConsumer vc, Matrix4f mat, Vec3d center, Vec3d rVec, Vec3d uVec,
                                      float rIn, float rOut, int segs, float r, float g, float b, float a) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            Vec3d d0 = rVec.multiply(MathHelper.cos(a0)).add(uVec.multiply(MathHelper.sin(a0)));
            Vec3d d1 = rVec.multiply(MathHelper.cos(a1)).add(uVec.multiply(MathHelper.sin(a1)));
            Vec3d p0 = center.add(d0.multiply(rIn));
            Vec3d p1 = center.add(d0.multiply(rOut));
            Vec3d p2 = center.add(d1.multiply(rOut));
            Vec3d p3 = center.add(d1.multiply(rIn));
            doubleQuad(vc, mat,
                    (float) p0.x, (float) p0.y, (float) p0.z,
                    (float) p1.x, (float) p1.y, (float) p1.z,
                    (float) p2.x, (float) p2.y, (float) p2.z,
                    (float) p3.x, (float) p3.y, (float) p3.z,
                    r, g, b, a);
        }
    }

    private static void doubleQuad(VertexConsumer vc, Matrix4f m,
                                   float x0, float y0, float z0, float x1, float y1, float z1,
                                   float x2, float y2, float z2, float x3, float y3, float z3,
                                   float r, float g, float b, float a) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a);
        vc.vertex(m, x1, y1, z1).color(r, g, b, a);
        vc.vertex(m, x2, y2, z2).color(r, g, b, a);
        vc.vertex(m, x3, y3, z3).color(r, g, b, a);

        vc.vertex(m, x3, y3, z3).color(r, g, b, a);
        vc.vertex(m, x2, y2, z2).color(r, g, b, a);
        vc.vertex(m, x1, y1, z1).color(r, g, b, a);
        vc.vertex(m, x0, y0, z0).color(r, g, b, a);
    }

    public Identifier getTexture(AaaBeamEntity entity) {
        return TEX;
    }
}
