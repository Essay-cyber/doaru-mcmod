package com.othinus.gungnir.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.othinus.gungnir.client.GungnirClientState;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 终极技「相位终焉」纯黑虚空天空 Mixin：
 * - 当世界完全化为虚空后，直接取消原版天空/太阳/月亮/星星与云层的渲染，呈现绝对漆黑的纯黑虚空。
 * - 撕裂过渡期则随进度平滑压暗覆盖整个天穹。
 */
@Mixin(WorldRenderer.class)
public class WorldRendererVoidMixin {

    @Inject(method = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V",
            at = @At("HEAD"), cancellable = true)
    private void gungnir$replaceSkyWithPureBlackVoid(MatrixStack matrices, Matrix4f projectionMatrix, float tickDelta,
                                                     Camera camera, boolean thickFog,
                                                     Runnable fogCallback, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.96f) {
            renderPureBlackSkyCube(matrices, 1.0f);
            ci.cancel();
        }
    }

    @Inject(method = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V",
            at = @At("TAIL"))
    private void gungnir$renderVoidSkyTransition(MatrixStack matrices, Matrix4f projectionMatrix, float tickDelta,
                                                 Camera camera, boolean thickFog,
                                                 Runnable fogCallback, CallbackInfo ci) {
        float progress = GungnirClientState.currentVoidProgress;
        if (progress <= 0.02f || progress >= 0.96f) {
            return;
        }
        renderPureBlackSkyCube(matrices, Math.min(1.0f, progress * 1.1f));
    }

    @Inject(method = "renderClouds(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FDDD)V",
            at = @At("HEAD"), cancellable = true)
    private void gungnir$hideCloudsInVoid(MatrixStack matrices, Matrix4f projectionMatrix, float tickDelta,
                                          double cameraX, double cameraY, double cameraZ, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.35f) {
            ci.cancel();
        }
    }

    private static void renderPureBlackSkyCube(MatrixStack matrices, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        float size = 120.0f;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        Matrix4f mat = matrices.peek().getPositionMatrix();

        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        addBlackFace(buffer, mat, -size,  size, -size,  size,  size, -size,  size,  size,  size, -size,  size,  size, alpha);
        addBlackFace(buffer, mat, -size, -size,  size,  size, -size,  size,  size, -size, -size, -size, -size, -size, alpha);
        addBlackFace(buffer, mat, -size, -size, -size,  size, -size, -size,  size,  size, -size, -size,  size, -size, alpha);
        addBlackFace(buffer, mat,  size, -size,  size, -size, -size,  size, -size,  size,  size,  size,  size,  size, alpha);
        addBlackFace(buffer, mat, -size, -size,  size, -size, -size, -size, -size,  size, -size, -size,  size,  size, alpha);
        addBlackFace(buffer, mat,  size, -size, -size,  size, -size,  size,  size,  size,  size,  size,  size, -size, alpha);
        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void addBlackFace(BufferBuilder b, Matrix4f m,
                                     float x0, float y0, float z0,
                                     float x1, float y1, float z1,
                                     float x2, float y2, float z2,
                                     float x3, float y3, float z3,
                                     float alpha) {
        b.vertex(m, x0, y0, z0).color(0.0f, 0.0f, 0.0f, alpha).next();
        b.vertex(m, x1, y1, z1).color(0.0f, 0.0f, 0.0f, alpha).next();
        b.vertex(m, x2, y2, z2).color(0.0f, 0.0f, 0.0f, alpha).next();
        b.vertex(m, x3, y3, z3).color(0.0f, 0.0f, 0.0f, alpha).next();
    }
}
