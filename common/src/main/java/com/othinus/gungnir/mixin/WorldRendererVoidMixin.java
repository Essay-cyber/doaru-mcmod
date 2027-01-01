package com.othinus.gungnir.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.othinus.gungnir.client.GungnirClientState;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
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
@Mixin(LevelRenderer.class)
public class WorldRendererVoidMixin {

    @Inject(method = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
            at = @At("HEAD"), cancellable = true)
    private void gungnir$replaceSkyWithPureBlackVoid(PoseStack matrices, Matrix4f projectionMatrix, float tickDelta,
                                                     Camera camera, boolean thickFog,
                                                     Runnable fogCallback, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.96f) {
            renderPureBlackSkyCube(matrices, 1.0f);
            ci.cancel();
        }
    }

    @Inject(method = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V",
            at = @At("TAIL"))
    private void gungnir$renderVoidSkyTransition(PoseStack matrices, Matrix4f projectionMatrix, float tickDelta,
                                                 Camera camera, boolean thickFog,
                                                 Runnable fogCallback, CallbackInfo ci) {
        float progress = GungnirClientState.currentVoidProgress;
        if (progress <= 0.02f || progress >= 0.96f) {
            return;
        }
        renderPureBlackSkyCube(matrices, Math.min(1.0f, progress * 1.1f));
    }

    @Inject(method = "renderClouds(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FDDD)V",
            at = @At("HEAD"), cancellable = true)
    private void gungnir$hideCloudsInVoid(PoseStack matrices, Matrix4f projectionMatrix, float tickDelta,
                                          double cameraX, double cameraY, double cameraZ, CallbackInfo ci) {
        if (GungnirClientState.currentVoidProgress >= 0.35f) {
            ci.cancel();
        }
    }

    private static void renderPureBlackSkyCube(PoseStack matrices, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        float size = 120.0f;
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
        Matrix4f mat = matrices.last().pose();

        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        addBlackFace(buffer, mat, -size,  size, -size,  size,  size, -size,  size,  size,  size, -size,  size,  size, alpha);
        addBlackFace(buffer, mat, -size, -size,  size,  size, -size,  size,  size, -size, -size, -size, -size, -size, alpha);
        addBlackFace(buffer, mat, -size, -size, -size,  size, -size, -size,  size,  size, -size, -size,  size, -size, alpha);
        addBlackFace(buffer, mat,  size, -size,  size, -size, -size,  size, -size,  size,  size,  size,  size,  size, alpha);
        addBlackFace(buffer, mat, -size, -size,  size, -size, -size, -size, -size,  size, -size, -size,  size,  size, alpha);
        addBlackFace(buffer, mat,  size, -size, -size,  size, -size,  size,  size,  size,  size,  size,  size, -size, alpha);
        BufferUploader.drawWithShader(buffer.end());

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void addBlackFace(BufferBuilder b, Matrix4f m,
                                     float x0, float y0, float z0,
                                     float x1, float y1, float z1,
                                     float x2, float y2, float z2,
                                     float x3, float y3, float z3,
                                     float alpha) {
        b.vertex(m, x0, y0, z0).color(0.0f, 0.0f, 0.0f, alpha).endVertex();
        b.vertex(m, x1, y1, z1).color(0.0f, 0.0f, 0.0f, alpha).endVertex();
        b.vertex(m, x2, y2, z2).color(0.0f, 0.0f, 0.0f, alpha).endVertex();
        b.vertex(m, x3, y3, z3).color(0.0f, 0.0f, 0.0f, alpha).endVertex();
    }
}
