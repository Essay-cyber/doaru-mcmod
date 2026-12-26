package com.othinus.gungnir.mixin;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.blade.SlashBladeItemHelper;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import com.othinus.gungnir.client.GungnirClientState;
import com.othinus.gungnir.client.SlashBladeHudRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 第一人称手持武器动作 Mixin：
 * 1) 主神之枪触发 10 秒终极技时缓缓举起；
 * 2) 拔刀剑全套第一人称姿态：纳刀居合待机、5 段连斩斜/横/挑/劈刀路与右键格挡居合蓄力动画！
 */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void gungnir$animateWeapons(AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                        Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                        MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                        int light, CallbackInfo ci) {
        if (item.isOf(GungnirMod.GUNGNIR_ITEM) && GungnirClientState.localPlayerCastingUltimate) {
            float p = GungnirClientState.localPlayerRaiseProgress;
            float smooth = p * p * (3.0f - 2.0f * p);
            float tremor = MathHelper.sin((player.age + tickDelta) * 1.8f) * 0.015f * smooth;
            matrices.translate(-0.18f * smooth + tremor, 0.36f * smooth, -0.15f * smooth);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(42.0f * smooth));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-12.0f * smooth));
            return;
        }

        if (hand != Hand.MAIN_HAND || !SlashBladeWeapon.isSlashBlade(item)) return;

        SlashBladeWeapon.SlashBladeProfile prof = SlashBladeWeapon.asBlade(item).getBladeProfile();

        // 1) 右键格挡 / 居合蓄力架势
        if (player.isUsingItem() && player.getActiveItem() == item) {
            int used = SlashBladeItemHelper.MAX_USE_TIME - player.getItemUseTimeLeft();
            float charge = Math.min(1.0f, used / (float) Math.max(1, prof.saChargeTicks()));
            float tremor = charge >= 1.0f ? MathHelper.sin((player.age + tickDelta) * 2.6f) * 0.012f : 0f;
            // 横刀护胸并向左侧腰际收势蓄力
            matrices.translate(-0.24f - 0.10f * charge + tremor, -0.06f - 0.08f * charge, -0.12f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(38f + 16f * charge));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-22f - 10f * charge));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(54f + 14f * charge));
            return;
        }

        // 2) 多段连招挥斩刀路（根据 comboStep 展现截然不同的五连刀轨）
        if (swingProgress > 0.001f) {
            int step = SlashBladeHudRenderer.getClientComboStep();
            float s = MathHelper.sin(swingProgress * (float) Math.PI);
            switch (step) {
                case 1 -> { // 右袈裟斜斩
                    matrices.translate(-0.32f * s, 0.08f * s, -0.18f * s);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(46f * s));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(48f * s));
                }
                case 2 -> { // 左逆袈裟反斩
                    matrices.translate(0.18f * s, 0.14f * s, -0.22f * s);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-52f * s));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-42f * s));
                }
                case 3 -> { // 水平横拔一文字
                    matrices.translate(-0.42f * s, -0.04f * s, -0.16f * s);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(78f * s));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(62f * s));
                }
                case 4 -> { // 双弧十字上挑斩
                    matrices.translate(-0.20f * s, 0.24f * s, -0.24f * s);
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(36f * s));
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-34f * s));
                }
                default -> { // 五连终结居合满月大回旋
                    matrices.translate(-0.48f * s, 0.06f * s, -0.28f * s);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(86f * s));
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(85f * s));
                }
            }
            return;
        }

        // 3) 纳刀待机 vs 拔刀临战姿态
        boolean drawn = SlashBladeHudRenderer.isClientDrawn()
                || SlashBladeWeapon.isDrawn(item, player.getWorld().getTime());
        if (!drawn) {
            // 纳刀态：刀身低垂横斜，呈居合按柄待发姿
            matrices.translate(-0.08f, -0.16f, 0.05f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-28f));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(22f));
        } else {
            // 拔刀临战态：刀锋微微前指，随时衔接下一段连斩
            matrices.translate(0.02f, 0.02f, -0.06f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(10f));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-8f));
        }
    }
}

