package com.othinus.gungnir.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.othinus.gungnir.client.ScreenFx;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 终极大招屏幕震动：在受伤镜头倾斜（始终会被调用）之前对世界视图矩阵施加抖动。
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererShakeMixin {

    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void gungnir$ultimateShake(PoseStack matrices, float tickDelta, CallbackInfo ci) {
        ScreenFx.applyShake(matrices, tickDelta);
    }
}
