package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.AaaBeamEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 要塞大口径电磁炮光束渲染器：炽白青蓝超粗电磁光柱 + 沿途扩张音爆环。
 */
public class AaaBeamRenderer extends EntityRenderer<AaaBeamEntity, EntityHolderRenderState<AaaBeamEntity>> {

    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "textures/item/aaa_armor.png");

    public AaaBeamRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<AaaBeamEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(AaaBeamEntity entity, EntityHolderRenderState<AaaBeamEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<AaaBeamEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        AaaBeamEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float life = 1.0f - Mth.clamp((entity.getBeamAge() + tickDelta) / (float) AaaBeamEntity.MAX_LIFETIME, 0.0f, 1.0f);
        if (life <= 0.01f) return;

        Vec3 start = entity.position();
        Vec3 end = entity.getEndPos();
        Vec3 delta = end.subtract(start);
        float len = (float) delta.length();
        if (len < 0.1f) return;

        Vec3 dir = delta.normalize();
        Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = dir.cross(up).normalize();
        Vec3 ortho = right.cross(dir).normalize();

        VertexConsumer vc = vertexConsumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();

        // 炽白核心 + 青蓝外鞘（十字正交厚光带）
        drawBeamStrip(vc, mat, delta, right, ortho, 0.42f * life, 1.0f, 1.0f, 1.0f, life * 0.95f);
        drawBeamStrip(vc, mat, delta, right, ortho, 1.05f * life, 0.12f, 0.86f, 1.0f, life * 0.65f);
        drawBeamStrip(vc, mat, delta, right, ortho, 1.75f * life, 0.35f, 0.25f, 1.0f, life * 0.32f);

        // 沿光束均匀分布的电磁音爆环（标准 8 道 / 增强 14 道）
        boolean enhanced = VfxConfig.isEnhanced();
        int ringCount = enhanced ? 14 : 8;
        for (int i = 1; i <= ringCount; i++) {
            double dist = (len / (ringCount + 1.0)) * i;
            Vec3 c = dir.scale(dist);
            float ringR = (1.4f + (1.0f - life) * (enhanced ? 4.8f : 3.8f));
            drawOrthoRing(vc, mat, c, right, ortho, ringR * 0.85f, ringR, 24, 0.3f, 0.92f, 1.0f, life * 0.78f);
        }

        // 「特效增强」模式：沿电磁炮光束高速螺旋缠绕的双股电磁线圈电弧
        if (enhanced) {
            int segs = 36;
            float phase = (entity.getBeamAge() + tickDelta) * 0.9f;
            float hw = 0.16f * life;
            for (int strand = 0; strand < 2; strand++) {
                float off = strand * (float) Math.PI;
                Vec3 prev = null;
                for (int i = 0; i <= segs; i++) {
                    float u = i / (float) segs;
                    float ang = u * (float) (Math.PI * 10.0) - phase + off;
                    float rad = 1.65f * life + 0.35f;
                    Vec3 cur = dir.scale(u * len)
                            .add(right.scale(Mth.cos(ang) * rad))
                            .add(ortho.scale(Mth.sin(ang) * rad));
                    if (prev != null) {
                        doubleQuad(vc, mat,
                                (float) prev.x, (float) (prev.y - hw), (float) prev.z,
                                (float) prev.x, (float) (prev.y + hw), (float) prev.z,
                                (float) cur.x, (float) (cur.y + hw), (float) cur.z,
                                (float) cur.x, (float) (cur.y - hw), (float) cur.z,
                                strand == 0 ? 0.25f : 0.95f, strand == 0 ? 0.95f : 0.98f, 1.0f, life * 0.86f);
                    }
                    prev = cur;
                }
            }
        }
    }

    private static void drawBeamStrip(VertexConsumer vc, Matrix4f mat, Vec3 end, Vec3 rVec, Vec3 uVec,
                                      float halfW, float r, float g, float b, float a) {
        Vec3 rOff = rVec.scale(halfW);
        Vec3 uOff = uVec.scale(halfW);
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

    private static void drawOrthoRing(VertexConsumer vc, Matrix4f mat, Vec3 center, Vec3 rVec, Vec3 uVec,
                                      float rIn, float rOut, int segs, float r, float g, float b, float a) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            Vec3 d0 = rVec.scale(Mth.cos(a0)).add(uVec.scale(Mth.sin(a0)));
            Vec3 d1 = rVec.scale(Mth.cos(a1)).add(uVec.scale(Mth.sin(a1)));
            Vec3 p0 = center.add(d0.scale(rIn));
            Vec3 p1 = center.add(d0.scale(rOut));
            Vec3 p2 = center.add(d1.scale(rOut));
            Vec3 p3 = center.add(d1.scale(rIn));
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
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a);

        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a);
    }

    @Override
    public boolean shouldRender(AaaBeamEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
