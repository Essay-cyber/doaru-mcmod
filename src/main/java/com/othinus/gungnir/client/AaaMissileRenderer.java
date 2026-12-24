package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.AaaMissileEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/**
 * A.A.A. 高速战术导弹渲染器（炽亮红金弹头 + 耀眼尾焰光核）。
 */
public class AaaMissileRenderer extends EntityRenderer<AaaMissileEntity, EntityHolderRenderState<AaaMissileEntity>> {

    private static final Identifier TEX = Identifier.of(GungnirMod.MOD_ID, "textures/item/aaa_armor.png");

    public AaaMissileRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public EntityHolderRenderState<AaaMissileEntity> createRenderState() {
        return new EntityHolderRenderState<>();
    }

    @Override
    public void updateRenderState(AaaMissileEntity entity, EntityHolderRenderState<AaaMissileEntity> state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entity = entity;
        state.tickDelta = tickDelta;
    }

    @Override
    public void render(EntityHolderRenderState<AaaMissileEntity> state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        AaaMissileEntity entity = state.entity;
        if (entity == null) return;
        float yaw = entity.getYaw();
        float tickDelta = state.tickDelta;
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getLightning());
        Matrix4f m = matrices.peek().getPositionMatrix();
        float s = 0.28f;
        // 发光能量导弹核心
        quad(vc, m, -s, -s, s, s, -s, s, s, s, s, -s, s, s, 1.0f, 0.45f, 0.15f, 0.95f);
        quad(vc, m, s, -s, -s, -s, -s, -s, -s, s, -s, s, s, -s, 1.0f, 0.45f, 0.15f, 0.95f);
        quad(vc, m, -s, s, s, s, s, s, s, s, -s, -s, s, -s, 1.0f, 0.85f, 0.35f, 0.95f);
        quad(vc, m, -s, -s, -s, s, -s, -s, s, -s, s, -s, -s, s, 1.0f, 0.85f, 0.35f, 0.95f);
        quad(vc, m, s, -s, s, s, -s, -s, s, s, -s, s, s, s, 1.0f, 0.6f, 0.2f, 0.95f);
        quad(vc, m, -s, -s, -s, -s, -s, s, -s, s, s, -s, s, -s, 1.0f, 0.6f, 0.2f, 0.95f);
        super.render(state, matrices, vertexConsumers, light);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a);
        vc.vertex(m, x1, y1, z1).color(r, g, b, a);
        vc.vertex(m, x2, y2, z2).color(r, g, b, a);
        vc.vertex(m, x3, y3, z3).color(r, g, b, a);
    }

    public Identifier getTexture(AaaMissileEntity entity) {
        return TEX;
    }
}
