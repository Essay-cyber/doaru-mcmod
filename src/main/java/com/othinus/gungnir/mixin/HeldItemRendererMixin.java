package com.othinus.gungnir.mixin;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.client.GungnirClientState;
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
 * 第一人称手持主神之枪渲染 Mixin：
 * 触发 10 秒终极技时，实现“缓缓举起主神之枪”的仪式动作。
 */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void gungnir$animateRaiseSpear(AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                           Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                           MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                           int light, CallbackInfo ci) {
        if (item.isOf(GungnirMod.GUNGNIR_ITEM) && GungnirClientState.localPlayerCastingUltimate) {
            float p = GungnirClientState.localPlayerRaiseProgress;
            float smooth = p * p * (3.0f - 2.0f * p);
            float tremor = MathHelper.sin((player.age + tickDelta) * 1.8f) * 0.015f * smooth;
            // 缓缓将主神之枪向正前方上方举起
            matrices.translate(-0.18f * smooth + tremor, 0.36f * smooth, -0.15f * smooth);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(42.0f * smooth));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-12.0f * smooth));
        }
    }
}
