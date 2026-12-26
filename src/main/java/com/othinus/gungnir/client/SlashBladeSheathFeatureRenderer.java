package com.othinus.gungnir.client;

import com.othinus.gungnir.blade.SlashBladeItemHelper;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 拔刀剑「腰间佩鞘 + 拔刀/纳刀态切换 + SA 居合闪光」3D 穿戴渲染层：
 * - 只要主手或快捷栏携带有拔刀剑，自动在玩家左腰侧斜挂对应风格的 3D 刀鞘；
 * - 纳刀时：腰间完整渲染「漆面刀鞘 + 鲤口金环 + 刀锷护手 + 缠丝刀柄」；
 * - 拔刀时：刀已出鞘握于右手，腰间仅留「空鞘」；
 * - 蓄力 SA 就绪时：护手处绽放四芒星居合闪光（严格分 Pass 渲染）。
 */
public class SlashBladeSheathFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {

    private static final Identifier WHITE_TEX = new Identifier("minecraft", "textures/misc/white.png");
    private static final int FULL_BRIGHT = 0x00F000F0;

    public SlashBladeSheathFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       AbstractClientPlayerEntity player, float limbAngle, float limbDistance,
                       float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (player.isInvisible()) return;

        ItemStack main = player.getMainHandStack();
        ItemStack bladeStack = ItemStack.EMPTY;
        boolean heldInMain = false;

        if (SlashBladeWeapon.isSlashBlade(main)) {
            bladeStack = main;
            heldInMain = true;
        } else {
            // 快捷栏有携带拔刀剑时，自动佩挂在左腰间（纳刀态）
            for (int i = 0; i < 9; i++) {
                ItemStack s = player.getInventory().getStack(i);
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
                || player.handSwingTicks > 0
                || SlashBladeWeapon.isDrawn(bladeStack, player.getWorld().getTime())
        );

        boolean saReady = false;
        if (heldInMain && player.isUsingItem() && player.getActiveItem() == main) {
            int used = SlashBladeItemHelper.MAX_USE_TIME - player.getItemUseTimeLeft();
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

        float len = p.sheathLength() * 0.62f; // 转换到玩家模型坐标系比例（1.05 ~ 1.35 格）
        float w = 0.036f * p.sheathWidth();
        float h = 0.056f * p.sheathWidth();

        matrices.push();
        // 跟随玩家躯干（含潜行倾斜）
        this.getContextModel().body.rotate(matrices);
        // 定位到左腰侧，前低后翘经典太刀佩挂角度
        matrices.translate(0.285f, 0.66f, -0.02f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(10f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-24f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-8f));

        // ============ Pass 1: EntityTranslucent 3D 刀鞘 + 金属配件（纳刀时含刀锷与刀柄） ============
        {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityTranslucent(WHITE_TEX));

            // 1. 漆面刀鞘主体（从 z = -0.18 向后延伸至 +len）
            drawBox(vc, matrices, -w, -h, -0.16f, w, h, len, sr, sg, sb, 1.0f, light);
            // 2. 鞘口鲤口金环（koiguchi）
            drawBox(vc, matrices, -w * 1.18f, -h * 1.15f, -0.19f, w * 1.18f, h * 1.15f, -0.12f, ar, ag, ab, 1.0f, FULL_BRIGHT);
            // 3. 鞘中段栗形 & 下绪绳结装饰
            drawBox(vc, matrices, -w * 1.24f, -h * 1.12f, 0.14f, w * 1.24f, h * 1.12f, 0.28f, ar * 0.9f, ag * 0.9f, ab * 0.9f, 1.0f, light);
            // 4. 鞘尾金属铛（kojiri）
            drawBox(vc, matrices, -w * 1.1f, -h * 1.1f, len - 0.10f, w * 1.1f, h * 1.1f, len + 0.03f, ar, ag, ab, 1.0f, FULL_BRIGHT);
            // 5. 鞘身沿线灵装发光铭文细条
            drawBox(vc, matrices, -w * 1.05f, -h * 0.22f, -0.08f, w * 1.05f, h * 0.22f, len - 0.12f, pr, pg, pb, 0.85f, FULL_BRIGHT);

            // 6. 纳刀态：额外渲染护手（刀锷）+ 缠丝刀柄 + 柄头！
            if (!drawn) {
                // 刀锷（tsuba）
                drawBox(vc, matrices, -w * 2.15f, -h * 1.85f, -0.23f, w * 2.15f, h * 1.85f, -0.19f, ar, ag, ab, 1.0f, FULL_BRIGHT);
                // 刀柄主体（tsuka）
                drawBox(vc, matrices, -w * 0.85f, -h * 0.88f, -0.56f, w * 0.85f, h * 0.88f, -0.23f,
                        sr * 0.65f + 0.15f, sg * 0.65f + 0.15f, sb * 0.65f + 0.15f, 1.0f, light);
                // 刀柄缠丝交错点缀（3 节）
                for (int k = 0; k < 3; k++) {
                    float z0 = -0.52f + k * 0.10f;
                    drawBox(vc, matrices, -w * 0.96f, -h * 0.96f, z0, w * 0.96f, h * 0.96f, z0 + 0.04f, ar, ag, ab, 1.0f, light);
                }
                // 柄头（kashira）
                drawBox(vc, matrices, -w * 1.05f, -h * 1.05f, -0.60f, w * 1.05f, h * 1.05f, -0.55f, ar, ag, ab, 1.0f, FULL_BRIGHT);
            }
        }

        // ============ Pass 2: Lightning SA 蓄满居合十字闪光 ============
        if (saReady) {
            VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getLightning());
            float t = (player.age + tickDelta) * 0.45f;
            float pulse = 0.26f + 0.09f * MathHelper.sin(t * 2.0f);
            matrices.push();
            matrices.translate(0f, 0f, -0.20f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotation(t));
            Matrix4f m = matrices.peek().getPositionMatrix();
            // 十字四芒星闪光
            float thin = 0.025f;
            vc.vertex(m, -pulse, -thin, 0f).color(pr, pg, pb, 0.95f).next();
            vc.vertex(m, pulse, -thin, 0f).color(pr, pg, pb, 0.95f).next();
            vc.vertex(m, pulse, thin, 0f).color(1f, 1f, 1f, 0.95f).next();
            vc.vertex(m, -pulse, thin, 0f).color(1f, 1f, 1f, 0.95f).next();

            vc.vertex(m, -thin, -pulse, 0f).color(pr, pg, pb, 0.95f).next();
            vc.vertex(m, thin, -pulse, 0f).color(pr, pg, pb, 0.95f).next();
            vc.vertex(m, thin, pulse, 0f).color(1f, 1f, 1f, 0.95f).next();
            vc.vertex(m, -thin, pulse, 0f).color(1f, 1f, 1f, 0.95f).next();
            matrices.pop();
        }

        matrices.pop();
    }

    private static void drawBox(VertexConsumer vc, MatrixStack matrices,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float r, float g, float b, float a, int light) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        Matrix3f n = matrices.peek().getNormalMatrix();
        quad(vc, m, n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, 0, 1, 0, light);
        quad(vc, m, n, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r, g, b, a, 0, -1, 0, light);
        quad(vc, m, n, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0, light);
        quad(vc, m, n, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0, light);
        quad(vc, m, n, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1, light);
        quad(vc, m, n, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1, light);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float r, float g, float b, float a, float nx, float ny, float nz, int light) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n, nx, ny, nz).next();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n, nx, ny, nz).next();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n, nx, ny, nz).next();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n, nx, ny, nz).next();
    }
}
