package com.othinus.gungnir.mixin;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.othinus.gungnir.client.GungnirClientState;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.4 终极技「相位终焉」纯黑虚空天空 Mixin（签名已通过 javap -p 与 NeoForge 21.4.161 精确核对）。
 */
@Mixin(LevelRenderer.class)
public class WorldRendererVoidMixin {

    @Inject(method = "addSkyPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/FogParameters;)V",
            at = @At("HEAD"), cancellable = true)
    private void gungnir$replaceSkyWithPureBlackVoid(FrameGraphBuilder frameGraphBuilder, Camera camera,
                                                     float tickDelta, FogParameters fog, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.90f) {
            ci.cancel();
        }
    }

    @Inject(method = "addSkyPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/FogParameters;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At("HEAD"), cancellable = true)
    private void gungnir$replaceSkyWithPureBlackVoidNeo(FrameGraphBuilder frameGraphBuilder, Camera camera,
                                                        float tickDelta, FogParameters fog,
                                                        Matrix4f viewMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.90f) {
            ci.cancel();
        }
    }

    @Inject(method = "addCloudsPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/CloudStatus;Lnet/minecraft/world/phys/Vec3;FIF)V",
            at = @At("HEAD"), cancellable = true)
    private void gungnir$hideCloudsInVoid(FrameGraphBuilder frameGraphBuilder, Matrix4f frustumMatrix,
                                          Matrix4f projectionMatrix, CloudStatus cloudStatus,
                                          Vec3 cameraPos, float ticks, int color, float cloudHeight, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.35f) {
            ci.cancel();
        }
    }
}
