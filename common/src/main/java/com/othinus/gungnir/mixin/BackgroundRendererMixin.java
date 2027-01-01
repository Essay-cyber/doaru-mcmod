package com.othinus.gungnir.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.othinus.gungnir.client.GungnirClientState;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 将虚空化后的世界雾色与清屏底色完全压黑为 (0, 0, 0)，确保所见之处皆为纯粹漆黑的虚空。
 */
@Mixin(FogRenderer.class)
public class BackgroundRendererMixin {

    @Shadow
    private static float fogRed;

    @Shadow
    private static float fogGreen;

    @Shadow
    private static float fogBlue;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void gungnir$forcePureBlackVoidFog(Camera camera, float tickDelta, ClientLevel world,
                                                      int viewDistance, float skyDarkness, CallbackInfo ci) {
        float progress = GungnirClientState.currentVoidProgress;
        if (progress > 0.01f) {
            float keep = Math.max(0.0f, 1.0f - progress);
            fogRed *= keep;
            fogGreen *= keep;
            fogBlue *= keep;
            RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0f);
        }
    }
}
