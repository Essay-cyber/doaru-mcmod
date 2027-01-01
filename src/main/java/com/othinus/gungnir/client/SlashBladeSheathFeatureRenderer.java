package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.othinus.gungnir.blade.SlashBladeItemHelper;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * 拔刀剑「腰间佩鞘 + 拔刀/纳刀态切换 + SA 居合闪光」3D 穿戴渲染层（1.21.4 PlayerRenderState 适配）。
 */
public class SlashBladeSheathFeatureRenderer extends RenderLayer<PlayerRenderState, PlayerModel> {

    private static final ResourceLocation WHITE_TEX = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");
    private static final int FULL_BRIGHT = 0x00F000F0;

    public SlashBladeSheathFeatureRenderer(RenderLayerParent<PlayerRenderState, PlayerModel> context) {
        super(context);
    }

    @Override
    public void render(PoseStack matrices, MultiBufferSource vertexConsumers, int light,
                       PlayerRenderState state, float limbAngle, float limbDistance) {
        if (state.isInvisible) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(state.id) instanceof AbstractClientPlayer player)) {
            return;
        }

        ItemStack main = player.getMainHandItem();
        ItemStack bladeStack = ItemStack.EMPTY;
        boolean heldInMain = false;

        if (SlashBladeWeapon.isSlashBlade(main)) {
            bladeStack = main;
            heldInMain = true;
        } else {
            for (int i = 0; i < 9; i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (SlashBladeWeapon.isSlashBlade(s)) {
                    bladeStack = s;
                    break;
                }
            }
        }
        if (bladeStack.isEmpty()) return;

        SlashBladeWeapon blade = SlashBladeWeapon.asBlade(bladeStack);
        SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();

        boolean drawn = heldInMain && (
                player.isUsingItem()
                || player.swingTime > 0
                || SlashBladeWeapon.isDrawn(bladeStack, player.level().getGameTime())
        );

        boolean saReady = false;
        if (heldInMain && player.isUsingItem() && player.getUseItem() == main) {
            int used = SlashBladeItemHelper.MAX_USE_TIME - player.getUseItemRemainingTicks();
            saReady = used >= p.saChargeTicks();
        }

        float sr = ((p.sheathColor() >> 16) & 0xFF) / 255f;
        float sg = ((p.sheathColor() >> 8) & 0xFF) / 255f;
        float sb = (p.sheathColor() & 0xFF) / 255f;

        float ar = ((p.accentColor() >> 16) & 0xFF) / 255f;
        float ag = ((p.accentColor() >> 8) & 0xFF) / 255f;
        float ab = (p.accentColor() & 0xFF) / 255f;

        float pr = ((p.primaryColor() >> 16) & 0xFF) / 255f;
        float pg = ((p.primaryColor() >> 8) & 0xFF) / 255f;
        float pb = (p.primaryColor() & 0xFF) / 255f;

        float len = p.sheathLength() * 0.62f;
        float w = 0.036f * p.sheathWidth();
        float h = 0.056f * p.sheathWidth();

        matrices.pushPose();
        this.getParentModel().body.translateAndRotate(matrices);
        matrices.translate(0.285f, 0.66f, -0.02f);
        matrices.mulPose(Axis.YP.rotationDegrees(10f));
        matrices.mulPose(Axis.XP.rotationDegrees(-24f));
        matrices.mulPose(Axis.ZP.rotationDegrees(-8f));

        // Pass 1: EntityTranslucent 3D 刀鞘 + 金属配件
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
            drawBox(vc, matrices, -w, -h, -0.16f, w, h, len, sr, sg, sb, 1.0f, light);
            drawBox(vc, matrices, -w * 1.18f, -h * 1.15f, -0.19f, w * 1.18f, h * 1.15f, -0.12f, ar, ag, ab, 1.0f, FULL_BRIGHT);
            drawBox(vc, matrices, -w * 1.24f, -h * 1.12f, 0.14f, w * 1.24f, h * 1.12f, 0.28f, ar * 0.9f, ag * 0.9f, ab * 0.9f, 1.0f, light);
            drawBox(vc, matrices, -w * 1.1f, -h * 1.1f, len - 0.10f, w * 1.1f, h * 1.1f, len + 0.03f, ar, ag, ab, 1.0f, FULL_BRIGHT);
            drawBox(vc, matrices, -w * 1.05f, -h * 0.22f, -0.08f, w * 1.05f, h * 0.22f, len - 0.12f, pr, pg, pb, 0.85f, FULL_BRIGHT);

            if (!drawn) {
                drawBox(vc, matrices, -w * 2.15f, -h * 1.85f, -0.23f, w * 2.15f, h * 1.85f, -0.19f, ar, ag, ab, 1.0f, FULL_BRIGHT);
                drawBox(vc, matrices, -w * 0.85f, -h * 0.88f, -0.56f, w * 0.85f, h * 0.88f, -0.23f,
                        sr * 0.65f + 0.15f, sg * 0.65f + 0.15f, sb * 0.65f + 0.15f, 1.0f, light);
                for (int k = 0; k < 3; k++) {
                    float z0 = -0.52f + k * 0.10f;
                    drawBox(vc, matrices, -w * 0.96f, -h * 0.96f, z0, w * 0.96f, h * 0.96f, z0 + 0.04f, ar, ag, ab, 1.0f, light);
                }
                drawBox(vc, matrices, -w * 1.05f, -h * 1.05f, -0.60f, w * 1.05f, h * 1.05f, -0.55f, ar, ag, ab, 1.0f, FULL_BRIGHT);
            }
        }

        // Pass 2: Lightning SA 蓄满居合十字闪光
        if (saReady) {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderType.lightning());
            float t = state.ageInTicks * 0.45f;
            float pulse = 0.26f + 0.09f * Mth.sin(t * 2.0f);
            matrices.pushPose();
            matrices.translate(0f, 0f, -0.20f);
            matrices.mulPose(Axis.ZP.rotation(t));
            Matrix4f m = matrices.last().pose();
            float thin = 0.025f;
            vc.addVertex(m, -pulse, -thin, 0f).setColor(pr, pg, pb, 0.95f);
            vc.addVertex(m, pulse, -thin, 0f).setColor(pr, pg, pb, 0.95f);
            vc.addVertex(m, pulse, thin, 0f).setColor(1f, 1f, 1f, 0.95f);
            vc.addVertex(m, -pulse, thin, 0f).setColor(1f, 1f, 1f, 0.95f);

            vc.addVertex(m, -thin, -pulse, 0f).setColor(pr, pg, pb, 0.95f);
            vc.addVertex(m, thin, -pulse, 0f).setColor(pr, pg, pb, 0.95f);
            vc.addVertex(m, thin, pulse, 0f).setColor(1f, 1f, 1f, 0.95f);
            vc.addVertex(m, -thin, pulse, 0f).setColor(1f, 1f, 1f, 0.95f);
            matrices.popPose();
        }

        matrices.popPose();
    }

    private static void drawBox(VertexConsumer vc, PoseStack matrices,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float r, float g, float b, float a, int light) {
        PoseStack.Pose pose = matrices.last();
        Matrix4f m = pose.pose();
        quad(vc, m, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0, light);
        quad(vc, m, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, 0, -1, 0, light);
        quad(vc, m, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0, light);
        quad(vc, m, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0, light);
        quad(vc, m, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1, light);
        quad(vc, m, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1, light);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a, float nx, float ny, float nz, int light) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
