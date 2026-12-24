package com.othinus.gungnir.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.othinus.gungnir.client.GungnirClientState;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.21.4 虚空化雾色与清屏底色压黑 Mixin：确保相位终焉后世界所见皆为纯粹漆黑虚空。
 */
@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {

    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void gungnir$forcePureBlackVoidFog(Camera camera, float tickDelta, ClientWorld world,
                                                      int clampedViewDistance, float skyDarkness,
                                                      CallbackInfoReturnable<Vector4f> cir) {
        float progress = GungnirClientState.currentVoidProgress;
        if (progress > 0.01f) {
            Vector4f col = cir.getReturnValue();
            float keep = Math.max(0.0f, 1.0f - progress);
            float r = col.x * keep;
            float g = col.y * keep;
            float b = col.z * keep;
            RenderSystem.clearColor(r, g, b, 0.0f);
            cir.setReturnValue(new Vector4f(r, g, b, col.w));
        }
    }
}
