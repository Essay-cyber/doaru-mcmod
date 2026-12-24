package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.AaaDrillEntity;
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
 * 战术彻甲切削锥（钨钢电磁加速钻头）渲染器：
 * - 巨型高速旋转多段钨钢锥形钻头（长约 6 格）
 * - 环绕旋转的电磁加速青蓝光环与后置亚雷斯塔磁场魔法阵
 */
public class AaaDrillRenderer extends EntityRenderer<AaaDrillEntity, EntityHolderRenderState<AaaDrillEntity>> {

    private static final Identifier TEX = Identifier.of(GungnirMod.MOD_ID, "textures/item/aaa_armor.png");

    public AaaDrillRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<AaaDrillEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(AaaDrillEntity entity, EntityHolderRenderState<AaaDrillEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<AaaDrillEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        AaaDrillEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        float time = (entity.getWorld().getTime() + tickDelta) / 20.0f;

        matrices.push();
        // 对准飞行方向（让 +Z 沿飞行方向前指）
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(entity.getYaw()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-entity.getPitch()));

        // 后置随行的亚雷斯塔磁场魔法阵
        matrices.push();
        matrices.translate(0.0, 0.0, -2.2);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
        MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 3.6f, time * 2.5f, 0.85f, true);
        matrices.pop();

        // 钻头本体高速自转
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 960.0f));

        VertexConsumer solid = vertexConsumers.getBuffer(RenderLayer.getDebugFilledBox());
        VertexConsumer glow = vertexConsumers.getBuffer(RenderLayer.getLightning());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        // 5 段递减钨钢多面锥体（构成巨大尖锐钻头）
        int segments = 12;
        float[] zSteps = {-2.2f, -0.8f, 0.6f, 2.0f, 3.4f, 4.6f};
        float[] rSteps = {1.35f, 1.15f, 0.90f, 0.62f, 0.30f, 0.02f};

        for (int s = 0; s < zSteps.length - 1; s++) {
            float z0 = zSteps[s], z1 = zSteps[s + 1];
            float r0 = rSteps[s], r1 = rSteps[s + 1];
            for (int i = 0; i < segments; i++) {
                float a0 = (float) (i * Math.PI * 2.0 / segments);
                float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
                float c0 = MathHelper.cos(a0), s0 = MathHelper.sin(a0);
                float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
                float shade = (i % 2 == 0) ? 0.22f : 0.14f;
                // 钨钢暗灰金属面
                doubleQuad(solid, mat,
                        c0 * r0, s0 * r0, z0,
                        c1 * r0, s1 * r0, z0,
                        c1 * r1, s1 * r1, z1,
                        c0 * r1, s0 * r1, z1,
                        shade, shade + 0.03f, shade + 0.08f, 1.0f);
                // 螺旋电磁切削刃亮线
                if (i % 3 == 0) {
                    doubleQuad(glow, mat,
                            c0 * (r0 + 0.08f), s0 * (r0 + 0.08f), z0,
                            c1 * (r0 + 0.08f), s1 * (r0 + 0.08f), z0,
                            c1 * (r1 + 0.08f), s1 * (r1 + 0.08f), z1,
                            c0 * (r1 + 0.08f), s0 * (r1 + 0.08f), z1,
                            0.18f, 0.90f, 1.0f, 0.88f);
                }
            }
        }

        matrices.pop();
        super.render(state, matrices, vertexConsumers, light);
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

    public Identifier getTexture(AaaDrillEntity entity) {
        return TEX;
    }
}
