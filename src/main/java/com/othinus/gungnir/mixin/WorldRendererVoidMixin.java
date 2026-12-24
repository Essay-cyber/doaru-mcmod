package com.othinus.gungnir.mixin;

import com.othinus.gungnir.client.GungnirClientState;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FrameGraphBuilder;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.4 终极技「相位终焉」纯黑虚空天空 Mixin：
 * 当世界完全化为虚空后，直接取消 FrameGraph 天空（太阳/月亮/星星）与云层渲染，配合 BackgroundRendererMixin 纯黑底色呈现纯粹漆黑虚空。
 */
@Mixin(WorldRenderer.class)
public class WorldRendererVoidMixin {

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void gungnir$replaceSkyWithPureBlackVoid(FrameGraphBuilder frameGraphBuilder, Camera camera,
                                                     float tickDelta, Fog fog, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.90f) {
            ci.cancel();
        }
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void gungnir$hideCloudsInVoid(FrameGraphBuilder frameGraphBuilder, Matrix4f positionMatrix,
                                          Matrix4f projectionMatrix, CloudRenderMode renderMode,
                                          Vec3d cameraPos, float ticks, int color, float cloudHeight, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.35f) {
            ci.cancel();
        }
    }
}
