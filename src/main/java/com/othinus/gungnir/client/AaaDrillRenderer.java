package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.AaaDrillEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * 战术彻甲切削锥（钨钢电磁加速钻头）渲染器：
 * - 巨型高速旋转多段钨钢锥形钻头（长约 6 格）
 * - 环绕旋转的电磁加速青蓝光环与后置亚雷斯塔磁场魔法阵
 */
public class AaaDrillRenderer extends EntityRenderer<AaaDrillEntity, EntityHolderRenderState<AaaDrillEntity>> {

    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "textures/item/aaa_armor.png");

    public AaaDrillRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

        @Override
    public EntityHolderRenderState<AaaDrillEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void extractRenderState(AaaDrillEntity entity, EntityHolderRenderState<AaaDrillEntity> state, float tickDelta) {
        super.extractRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.partialTick = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<AaaDrillEntity> state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        AaaDrillEntity entity = state.entity;
        if (entity == null) return;
        float tickDelta = state.partialTick;
        float yaw = entity.getYRot();
        float time = (entity.level().getGameTime() + tickDelta) / 20.0f;

        matrices.pushPose();
        // 对准飞行方向（让 +Z 沿飞行方向前指）
        matrices.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
        matrices.mulPose(Axis.XP.rotationDegrees(-entity.getXRot()));

        // 后置随行的亚雷斯塔磁场魔法阵
        matrices.pushPose();
        matrices.translate(0.0, 0.0, -2.2);
        matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
        MagicRenderHelper.drawMagicCircle(matrices, vertexConsumers, 3.6f, time * 2.5f, 0.85f, true);
        matrices.popPose();

        // 钻头本体高速自转
        matrices.mulPose(Axis.ZP.rotationDegrees(time * 960.0f));

        VertexConsumer solid = vertexConsumers.getBuffer(RenderType.debugFilledBox());
        VertexConsumer glow = vertexConsumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();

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
                float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
                float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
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

        matrices.popPose();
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
    public boolean shouldRender(AaaDrillEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
