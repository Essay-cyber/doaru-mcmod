package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.AaaMissileEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * A.A.A. 高速战术导弹渲染器（炽亮红金弹头 + 耀眼尾焰光核）。
 */
public class AaaMissileRenderer extends EntityRenderer<AaaMissileEntity> {

    private static final ResourceLocation TEX = new ResourceLocation(GungnirMod.MOD_ID, "textures/item/aaa_armor.png");

    public AaaMissileRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(AaaMissileEntity entity, float yaw, float tickDelta,
                       PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        VertexConsumer vc = vertexConsumers.getBuffer(RenderType.lightning());
        Matrix4f m = matrices.last().pose();
        float s = 0.28f;
        // 发光能量导弹核心
        quad(vc, m, -s, -s, s, s, -s, s, s, s, s, -s, s, s, 1.0f, 0.45f, 0.15f, 0.95f);
        quad(vc, m, s, -s, -s, -s, -s, -s, -s, s, -s, s, s, -s, 1.0f, 0.45f, 0.15f, 0.95f);
        quad(vc, m, -s, s, s, s, s, s, s, s, -s, -s, s, -s, 1.0f, 0.85f, 0.35f, 0.95f);
        quad(vc, m, -s, -s, -s, s, -s, -s, s, -s, s, -s, -s, s, 1.0f, 0.85f, 0.35f, 0.95f);
        quad(vc, m, s, -s, s, s, -s, -s, s, s, -s, s, s, s, 1.0f, 0.6f, 0.2f, 0.95f);
        quad(vc, m, -s, -s, -s, -s, -s, s, -s, s, s, -s, s, -s, 1.0f, 0.6f, 0.2f, 0.95f);
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).endVertex();
    }

    @Override
    public boolean shouldRender(AaaMissileEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(AaaMissileEntity entity) {
        return TEX;
    }
}
