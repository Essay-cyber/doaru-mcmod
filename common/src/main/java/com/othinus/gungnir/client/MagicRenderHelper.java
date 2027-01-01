package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * 程序化魔法阵、冲天激光与时空撕裂渲染工具（参考 arcanevortex 几何光环与光束渲染思路）。
 */
public final class MagicRenderHelper {

    private static final ResourceLocation WHITE_TEX = new ResourceLocation("minecraft", "textures/misc/white.png");

    private MagicRenderHelper() {}

    /**
     * 在当前坐标系 XZ 平面上绘制华丽多层旋转魔法阵。
     *
     * @param radius      当前半径（例如 10 格或 16 格）
     * @param timeSeconds 实时时间（秒），驱动多环反向旋转与呼吸脉动
     * @param alpha       整体透明度 0..1
     * @param goldMix     色调倾向：true 为主神金紫辉光，false 为终焉紫红金辉光
     */
    public static void drawMagicCircle(PoseStack matrices, MultiBufferSource consumers,
                                       float radius, float timeSeconds, float alpha, boolean goldMix) {
        if (radius <= 0.05f || alpha <= 0.01f) return;

        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        float pulse = 0.85f + 0.15f * Mth.sin(timeSeconds * 4.5f);

        float r1 = goldMix ? 1.0f : 0.85f;
        float g1 = goldMix ? 0.84f : 0.28f;
        float b1 = goldMix ? 0.28f : 0.95f;

        float r2 = goldMix ? 0.72f : 1.0f;
        float g2 = goldMix ? 0.38f : 0.78f;
        float b2 = goldMix ? 1.0f : 0.25f;

        matrices.pushPose();

        // 1. 外圈主光环 + 符文双环（顺时针旋转）
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 18.0f));
        Matrix4f mOuter = matrices.last().pose();
        drawFlatRing(vc, mOuter, radius * 0.96f, radius, 64, r1, g1, b1, alpha * 0.9f * pulse);
        drawFlatRing(vc, mOuter, radius * 0.85f, radius * 0.88f, 64, r2, g2, b2, alpha * 0.75f);
        // 外环径向卢恩刻度（24 道）
        for (int i = 0; i < 24; i++) {
            float a = (float) (i * Math.PI * 2.0 / 24.0);
            float x0 = Mth.cos(a) * radius * 0.86f;
            float z0 = Mth.sin(a) * radius * 0.86f;
            float x1 = Mth.cos(a) * radius * 0.97f;
            float z1 = Mth.sin(a) * radius * 0.97f;
            drawFlatRibbon(vc, mOuter, x0, z0, x1, z1, radius * 0.018f, 1.0f, 0.95f, 0.7f, alpha * 0.85f);
        }
        matrices.popPose();

        // 2. 中层交错八芒星（两个错位 45° 的正方形，逆时针旋转）
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-timeSeconds * 28.0f));
        Matrix4f mStar8 = matrices.last().pose();
        drawPolygonStar(vc, mStar8, 4, radius * 0.84f, 0.0f, radius * 0.022f, r1, g1, b1, alpha * 0.85f);
        drawPolygonStar(vc, mStar8, 4, radius * 0.84f, (float) (Math.PI / 4.0), radius * 0.022f, r2, g2, b2, alpha * 0.85f);
        drawFlatRing(vc, mStar8, radius * 0.57f, radius * 0.60f, 48, 1.0f, 0.92f, 0.65f, alpha * 0.8f);
        matrices.popPose();

        // 3. 内层六芒星（两个错位 60° 的等边三角形，高速顺时针旋转）
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 44.0f));
        Matrix4f mStar6 = matrices.last().pose();
        drawPolygonStar(vc, mStar6, 3, radius * 0.56f, 0.0f, radius * 0.02f, 1.0f, 0.95f, 0.8f, alpha * 0.9f);
        drawPolygonStar(vc, mStar6, 3, radius * 0.56f, (float) (Math.PI / 3.0), radius * 0.02f, r2, g2, b2, alpha * 0.85f);
        drawFlatRing(vc, mStar6, radius * 0.24f, radius * 0.28f, 36, r1, g1, b1, alpha * 0.95f);
        // 中心光核
        drawFlatRing(vc, mStar6, 0.0f, radius * 0.14f, 24, 1.0f, 0.98f, 0.85f, alpha * 0.65f * pulse);
        matrices.popPose();

        matrices.popPose();
    }

    /**
     * 按魔法体系与元素主题绘制截然不同几何结构的专属魔法阵：
     * 0 (GOLD)    = 十字教/圣人：神圣双环 + 正交黄金大十字 + 圣光八芒星
     * 1 (FIRE)    = 烈焰/猎杀魔女之王：炽红五芒星炼成阵 + 烈焰尖刺刻度
     * 2 (FROST)   = 冰霜/水/欧雷尔斯：冰青六角雪花结晶阵 + 放射冰晶棱
     * 3 (THUNDER) = 雷霆/前方之风：电蓝高速双叠三角雷纹阵 + 脉冲雷芒
     * 4 (COSMIC)  = 魔神/芬里尔/自动书记：紫金九芒相位星轨阵
     */
    public static void drawThemedMagicCircle(PoseStack matrices, MultiBufferSource consumers,
                                             float radius, float timeSeconds, float alpha, int theme) {
        if (radius <= 0.05f || alpha <= 0.01f) return;
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        float pulse = 0.88f + 0.12f * Mth.sin(timeSeconds * 4.5f);

        matrices.pushPose();
        switch (theme) {
            case 1 -> { // FIRE: 烈焰绯红五芒星阵
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 24.0f));
                Matrix4f m1 = matrices.last().pose();
                drawFlatRing(vc, m1, radius * 0.94f, radius, 48, 1.0f, 0.30f, 0.08f, alpha * 0.92f * pulse);
                drawFlatRing(vc, m1, radius * 0.97f, radius * 0.99f, 48, 1.0f, 0.96f, 0.85f, alpha * 0.72f * pulse);
                drawFlatRing(vc, m1, radius * 0.78f, radius * 0.82f, 48, 1.0f, 0.68f, 0.15f, alpha * 0.8f);
                drawFlatRing(vc, m1, radius * 1.06f, radius * 1.14f, 48, 1.0f, 0.25f, 0.05f, alpha * 0.26f * pulse);
                // 尖锐五芒星（每隔2顶点相连）
                drawStarLines(vc, m1, 5, 2, radius * 0.92f, 0.0f, radius * 0.026f, 1.0f, 0.45f, 0.10f, alpha * 0.95f);
                drawDiamondPoints(vc, m1, 5, radius * 0.92f, 0.0f, radius * 0.06f, 1.0f, 0.94f, 0.65f, alpha * 0.95f);
                // 外缘 10 道燃烧火焰尖刺
                for (int i = 0; i < 10; i++) {
                    float a = (float) (i * Math.PI * 2.0 / 10.0);
                    drawFlatRibbon(vc, m1,
                            Mth.cos(a) * radius * 0.80f, Mth.sin(a) * radius * 0.80f,
                            Mth.cos(a) * radius * 1.12f, Mth.sin(a) * radius * 1.12f,
                            radius * 0.024f, 1.0f, 0.78f, 0.25f, alpha * 0.85f);
                }
                matrices.popPose();

                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(-timeSeconds * 38.0f));
                Matrix4f m2 = matrices.last().pose();
                drawArcBand(vc, m2, radius * 1.02f, radius * 1.055f, 5, 0.56f, 0.0f, 1.0f, 0.52f, 0.14f, alpha * 0.86f);
                drawPolygonStar(vc, m2, 5, radius * 0.42f, 0.0f, radius * 0.02f, 1.0f, 0.92f, 0.55f, alpha * 0.9f);
                matrices.popPose();
            }
            case 2 -> { // FROST: 冰蓝六角雪花结晶阵
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 16.0f));
                Matrix4f m1 = matrices.last().pose();
                drawFlatRing(vc, m1, radius * 0.95f, radius, 6, 0.45f, 0.88f, 1.0f, alpha * 0.9f * pulse);
                drawFlatRing(vc, m1, radius * 0.97f, radius * 0.99f, 48, 0.94f, 1.0f, 1.0f, alpha * 0.72f * pulse);
                drawFlatRing(vc, m1, radius * 0.62f, radius * 0.65f, 48, 0.75f, 0.96f, 1.0f, alpha * 0.75f);
                drawFlatRing(vc, m1, radius * 1.05f, radius * 1.13f, 48, 0.40f, 0.85f, 1.0f, alpha * 0.25f * pulse);
                // 六向雪花主晶干 + 侧枝
                for (int i = 0; i < 6; i++) {
                    float a = (float) (i * Math.PI / 3.0);
                    float ca = Mth.cos(a), sa = Mth.sin(a);
                    drawFlatRibbon(vc, m1, 0, 0, ca * radius * 0.96f, sa * radius * 0.96f,
                            radius * 0.022f, 0.78f, 0.97f, 1.0f, alpha * 0.92f);
                    // 雪花侧晶枝
                    float bx = ca * radius * 0.62f, bz = sa * radius * 0.62f;
                    float aL = a + 0.55f, aR = a - 0.55f;
                    drawFlatRibbon(vc, m1, bx, bz,
                            bx + Mth.cos(aL) * radius * 0.28f, bz + Mth.sin(aL) * radius * 0.28f,
                            radius * 0.016f, 0.55f, 0.92f, 1.0f, alpha * 0.85f);
                    drawFlatRibbon(vc, m1, bx, bz,
                            bx + Mth.cos(aR) * radius * 0.28f, bz + Mth.sin(aR) * radius * 0.28f,
                            radius * 0.016f, 0.55f, 0.92f, 1.0f, alpha * 0.85f);
                }
                drawDiamondPoints(vc, m1, 6, radius * 0.96f, 0.0f, radius * 0.055f, 0.94f, 1.0f, 1.0f, alpha * 0.95f);
                matrices.popPose();

                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(-timeSeconds * 26.0f));
                Matrix4f m2 = matrices.last().pose();
                drawArcBand(vc, m2, radius * 1.02f, radius * 1.05f, 6, 0.52f, 0.0f, 0.68f, 0.94f, 1.0f, alpha * 0.84f);
                drawPolygonStar(vc, m2, 6, radius * 0.44f, 0.0f, radius * 0.018f, 0.9f, 1.0f, 1.0f, alpha * 0.85f);
                matrices.popPose();
            }
            case 3 -> { // THUNDER: 电蓝双叠三角雷纹阵
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 48.0f));
                Matrix4f m1 = matrices.last().pose();
                drawFlatRing(vc, m1, radius * 0.95f, radius, 48, 0.28f, 0.78f, 1.0f, alpha * 0.92f * pulse);
                drawFlatRing(vc, m1, radius * 0.97f, radius * 0.99f, 48, 0.96f, 1.0f, 1.0f, alpha * 0.78f * pulse);
                drawFlatRing(vc, m1, radius * 1.06f, radius * 1.14f, 48, 0.22f, 0.72f, 1.0f, alpha * 0.28f * pulse);
                drawPolygonStar(vc, m1, 3, radius * 0.92f, 0.0f, radius * 0.028f, 0.65f, 0.95f, 1.0f, alpha * 0.95f);
                drawDiamondPoints(vc, m1, 3, radius * 0.92f, 0.0f, radius * 0.068f, 0.94f, 0.99f, 1.0f, alpha * 0.96f);
                // 16 道高频脉冲雷芒
                for (int i = 0; i < 16; i++) {
                    float a = (float) (i * Math.PI * 2.0 / 16.0);
                    float inner = (i % 2 == 0) ? 0.72f : 0.84f;
                    drawFlatRibbon(vc, m1,
                            Mth.cos(a) * radius * inner, Mth.sin(a) * radius * inner,
                            Mth.cos(a) * radius * 1.05f, Mth.sin(a) * radius * 1.05f,
                            radius * 0.016f, 0.85f, 0.98f, 1.0f, alpha * 0.9f);
                }
                matrices.popPose();

                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(-timeSeconds * 62.0f));
                Matrix4f m2 = matrices.last().pose();
                drawArcBand(vc, m2, radius * 1.01f, radius * 1.045f, 3, 0.58f, 0.0f, 0.65f, 0.95f, 1.0f, alpha * 0.86f);
                drawPolygonStar(vc, m2, 3, radius * 0.68f, (float) Math.PI, radius * 0.022f, 0.45f, 0.85f, 1.0f, alpha * 0.9f);
                drawDiamondPoints(vc, m2, 3, radius * 0.68f, (float) Math.PI, radius * 0.048f, 0.82f, 0.98f, 1.0f, alpha * 0.9f);
                drawFlatRing(vc, m2, radius * 0.22f, radius * 0.26f, 24, 1.0f, 1.0f, 1.0f, alpha * 0.9f);
                matrices.popPose();
            }
            case 4 -> { // COSMIC: 深渊紫金相位九芒阵
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 20.0f));
                Matrix4f m1 = matrices.last().pose();
                drawFlatRing(vc, m1, radius * 0.94f, radius, 54, 0.78f, 0.22f, 1.0f, alpha * 0.92f * pulse);
                drawFlatRing(vc, m1, radius * 0.965f, radius * 0.985f, 54, 1.0f, 0.94f, 0.82f, alpha * 0.74f * pulse);
                drawFlatRing(vc, m1, radius * 0.70f, radius * 0.73f, 54, 1.0f, 0.75f, 0.30f, alpha * 0.8f);
                drawFlatRing(vc, m1, radius * 1.05f, radius * 1.14f, 54, 0.72f, 0.22f, 1.0f, alpha * 0.26f * pulse);
                drawStarLines(vc, m1, 9, 4, radius * 0.92f, 0.0f, radius * 0.018f, 0.86f, 0.38f, 1.0f, alpha * 0.88f);
                drawDiamondPoints(vc, m1, 9, radius * 0.92f, 0.0f, radius * 0.048f, 1.0f, 0.90f, 0.55f, alpha * 0.95f);
                matrices.popPose();

                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(-timeSeconds * 35.0f));
                Matrix4f m2 = matrices.last().pose();
                drawArcBand(vc, m2, radius * 1.02f, radius * 1.055f, 9, 0.45f, 0.0f, 1.0f, 0.78f, 0.36f, alpha * 0.84f);
                drawPolygonStar(vc, m2, 3, radius * 0.46f, 0.0f, radius * 0.02f, 1.0f, 0.85f, 0.45f, alpha * 0.85f);
                drawFlatRing(vc, m2, radius * 0.14f, radius * 0.20f, 24, 0.95f, 0.45f, 1.0f, alpha * 0.9f);
                matrices.popPose();
            }
            default -> { // GOLD (0): 十字教/圣人 黄金大十字圣徽阵
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 15.0f));
                Matrix4f m1 = matrices.last().pose();
                drawFlatRing(vc, m1, radius * 0.95f, radius, 64, 1.0f, 0.86f, 0.30f, alpha * 0.95f * pulse);
                drawFlatRing(vc, m1, radius * 0.97f, radius * 0.99f, 64, 1.0f, 0.99f, 0.92f, alpha * 0.78f * pulse);
                drawFlatRing(vc, m1, radius * 0.82f, radius * 0.85f, 64, 1.0f, 0.98f, 0.85f, alpha * 0.82f);
                drawFlatRing(vc, m1, radius * 1.06f, radius * 1.14f, 64, 1.0f, 0.82f, 0.28f, alpha * 0.25f * pulse);
                // 醒目的正交黄金大十字圣徽
                drawFlatRibbon(vc, m1, -radius * 0.92f, 0, radius * 0.92f, 0, radius * 0.036f, 1.0f, 0.92f, 0.45f, alpha * 0.95f);
                drawFlatRibbon(vc, m1, 0, -radius * 0.92f, 0, radius * 0.92f, radius * 0.036f, 1.0f, 0.92f, 0.45f, alpha * 0.95f);
                drawDiamondPoints(vc, m1, 4, radius * 0.92f, 0.0f, radius * 0.068f, 1.0f, 0.98f, 0.82f, alpha * 0.96f);
                // 12 道圣光外缘刻度
                for (int i = 0; i < 12; i++) {
                    float a = (float) (i * Math.PI * 2.0 / 12.0);
                    drawFlatRibbon(vc, m1,
                            Mth.cos(a) * radius * 0.83f, Mth.sin(a) * radius * 0.83f,
                            Mth.cos(a) * radius * 0.97f, Mth.sin(a) * radius * 0.97f,
                            radius * 0.018f, 1.0f, 0.96f, 0.72f, alpha * 0.85f);
                }
                matrices.popPose();

                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotationDegrees(-timeSeconds * 24.0f));
                Matrix4f m2 = matrices.last().pose();
                drawArcBand(vc, m2, radius * 1.02f, radius * 1.052f, 4, 0.56f, (float) (Math.PI / 4.0), 1.0f, 0.94f, 0.62f, alpha * 0.86f);
                drawPolygonStar(vc, m2, 4, radius * 0.64f, (float) (Math.PI / 4.0), radius * 0.022f, 1.0f, 0.95f, 0.75f, alpha * 0.88f);
                drawFlatRing(vc, m2, radius * 0.24f, radius * 0.28f, 36, 1.0f, 0.82f, 0.28f, alpha * 0.92f);
                matrices.popPose();
            }
        }

        // 「特效增强」模式：在阵面 +0.22 格处叠加全息逆转副投影、动态元素魔术电弧段与顶角锐利十字星芒（零多余光柱）
        if (VfxConfig.isEnhanced()) {
            float[] themeColor = switch (theme) {
                case 1 -> new float[]{1.0f, 0.42f, 0.12f};
                case 2 -> new float[]{0.52f, 0.92f, 1.0f};
                case 3 -> new float[]{0.38f, 0.86f, 1.0f};
                case 4 -> new float[]{0.86f, 0.36f, 1.0f};
                default -> new float[]{1.0f, 0.88f, 0.36f};
            };
            int pts = switch (theme) {
                case 1 -> 5;
                case 2 -> 6;
                case 3 -> 3;
                case 4 -> 9;
                default -> 4;
            };
            matrices.pushPose();
            matrices.translate(0.0, 0.22, 0.0);
            matrices.mulPose(Axis.YP.rotationDegrees(-timeSeconds * 34.0f));
            Matrix4f hm = matrices.last().pose();
            drawFlatRing(vc, hm, radius * 0.88f, radius * 0.905f, 48, themeColor[0], themeColor[1], themeColor[2], alpha * 0.68f);
            drawArcBand(vc, hm, radius * 1.12f, radius * 1.16f, pts, 0.46f, timeSeconds * 0.9f, themeColor[0], themeColor[1], themeColor[2], alpha * 0.72f);
            drawPolygonStar(vc, hm, pts, radius * 0.60f, (float) (Math.PI / pts), radius * 0.015f, 1.0f, 0.98f, 0.92f, alpha * 0.62f);
            matrices.popPose();

            // 动态抖动元素魔术电弧段（沿外缘跃动）
            Matrix4f rootMat = matrices.last().pose();
            int arcSegs = Math.min(10, pts + 3);
            float span = (float) (Math.PI * 2.0 / arcSegs);
            int seed = (int) (timeSeconds * 11.0f);
            for (int i = 0; i < arcSegs; i++) {
                float a0 = i * span + timeSeconds * 0.5f;
                float px = Mth.cos(a0) * radius * 1.01f;
                float pz = Mth.sin(a0) * radius * 1.01f;
                for (int k = 1; k <= 3; k++) {
                    float a1 = a0 + span * 0.75f * (k / 3.0f);
                    float jr = (k == 3) ? 0f : Mth.sin(seed * 3.3f + i * 5.7f + k * 4.1f) * radius * 0.09f;
                    float nx = Mth.cos(a1) * (radius * 1.01f + jr);
                    float nz = Mth.sin(a1) * (radius * 1.01f + jr);
                    drawFlatRibbon(vc, rootMat, px, pz, nx, nz, radius * 0.016f, themeColor[0], themeColor[1], themeColor[2], alpha * 0.78f);
                    drawFlatRibbon(vc, rootMat, px, pz, nx, nz, radius * 0.007f, 1.0f, 1.0f, 1.0f, alpha * 0.90f);
                    px = nx; pz = nz;
                }
            }

            // 主题顶角锐利十字星芒交叉带
            for (int i = 0; i < pts; i++) {
                float ang = timeSeconds * 0.35f + (float) (i * Math.PI * 2.0 / pts);
                float cx = Mth.cos(ang) * radius * 0.95f;
                float cz = Mth.sin(ang) * radius * 0.95f;
                float fl = radius * 0.14f * pulse;
                drawFlatRibbon(vc, rootMat, cx - fl, cz, cx + fl, cz, radius * 0.012f, 1.0f, 0.98f, 0.9f, alpha * 0.85f);
                drawFlatRibbon(vc, rootMat, cx, cz - fl, cx, cz + fl, radius * 0.012f, 1.0f, 0.98f, 0.9f, alpha * 0.85f);
            }
        }
        matrices.popPose();
    }

    private static void drawStarLines(VertexConsumer vc, Matrix4f mat, int points, int step, float radius,
                                      float angleOffset, float thickness, float r, float g, float b, float a) {
        for (int i = 0; i < points; i++) {
            float a0 = angleOffset + (float) (i * Math.PI * 2.0 / points);
            float a1 = angleOffset + (float) (((i + step) % points) * Math.PI * 2.0 / points);
            drawFlatRibbon(vc, mat,
                    Mth.cos(a0) * radius, Mth.sin(a0) * radius,
                    Mth.cos(a1) * radius, Mth.sin(a1) * radius,
                    thickness, r, g, b, a);
        }
    }

    /**
     * 绘制直冲天际的魔法激光柱（内白金核 + 中层金辉 + 外层紫金鞘 + 双螺旋能量带 + 上升脉冲环）。
     */
    public static void drawSkyBeam(PoseStack matrices, MultiBufferSource consumers,
                                   float baseRadius, float height, float timeSeconds, float alpha) {
        if (baseRadius <= 0.01f || alpha <= 0.01f) return;

        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();

        // 核心炽白光柱
        drawCylinder(vc, mat, baseRadius * 0.42f, height, 20, 1.0f, 1.0f, 0.96f, alpha * 0.95f);
        // 中层神圣金辉光柱
        drawCylinder(vc, mat, baseRadius * 0.85f, height, 24, 1.0f, 0.82f, 0.28f, alpha * 0.65f);
        // 外层相位紫金能量鞘
        drawCylinder(vc, mat, baseRadius * 1.35f, height, 24, 0.68f, 0.26f, 1.0f, alpha * 0.35f);

        boolean enhanced = VfxConfig.isEnhanced();
        // 底部接地扩散光晕盘
        drawFlatRing(vc, mat, baseRadius * 0.4f, baseRadius * 3.6f, 40, 1.0f, 0.90f, 0.48f, alpha * 0.45f);
        drawFlatRing(vc, mat, baseRadius * 1.4f, baseRadius * 2.1f, 36, 0.72f, 0.34f, 1.0f, alpha * 0.62f);
        if (enhanced) {
            float rip = (timeSeconds * 0.85f) % 1.0f;
            drawFlatRing(vc, mat, baseRadius * (1.8f + rip * 4.5f), baseRadius * (2.2f + rip * 4.5f), 40, 1.0f, 0.94f, 0.70f, alpha * (1.0f - rip) * 0.72f);
            float rip2 = (timeSeconds * 0.85f + 0.5f) % 1.0f;
            drawFlatRing(vc, mat, baseRadius * (1.8f + rip2 * 4.5f), baseRadius * (2.2f + rip2 * 4.5f), 40, 0.76f, 0.38f, 1.0f, alpha * (1.0f - rip2) * 0.62f);
        }

        // 上升脉冲光环（标准 6 组 / 增强 10 组不断从底端向苍穹高速冲去）
        int ringCount = enhanced ? 10 : 6;
        for (int i = 0; i < ringCount; i++) {
            float cycle = ((timeSeconds * 1.6f + i / (float) ringCount) % 1.0f);
            float y = cycle * Math.min(height, 160.0f);
            float ringR = baseRadius * (1.8f + cycle * (enhanced ? 3.2f : 2.5f));
            float ringAlpha = alpha * (1.0f - cycle) * 0.85f;
            matrices.pushPose();
            matrices.translate(0.0, y, 0.0);
            drawFlatRing(vc, matrices.last().pose(), ringR * 0.82f, ringR, 32, 1.0f, 0.9f, 0.45f, ringAlpha);
            matrices.popPose();
        }

        // 螺旋能量带（标准 2 股 / 增强 4 股交错）
        int steps = 48;
        float helixHeight = Math.min(height, 120.0f);
        int strands = enhanced ? 4 : 2;
        for (int strand = 0; strand < strands; strand++) {
            float offset = strand * (float) (Math.PI * 2.0 / strands);
            float sr = (strand % 2 == 0) ? 1.0f : 0.72f;
            float sg = (strand % 2 == 0) ? 0.92f : 0.46f;
            float sb = (strand % 2 == 0) ? 0.55f : 1.0f;
            for (int i = 0; i < steps; i++) {
                float t0 = (float) i / steps;
                float t1 = (float) (i + 1) / steps;
                float a0 = t0 * 18.0f - timeSeconds * (strand % 2 == 0 ? 8.0f : -6.8f) + offset;
                float a1 = t1 * 18.0f - timeSeconds * (strand % 2 == 0 ? 8.0f : -6.8f) + offset;
                float hr = baseRadius * (strand % 2 == 0 ? 1.65f : 2.05f);
                float x0 = Mth.cos(a0) * hr, y0 = t0 * helixHeight, z0 = Mth.sin(a0) * hr;
                float x1 = Mth.cos(a1) * hr, y1 = t1 * helixHeight, z1 = Mth.sin(a1) * hr;
                drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, baseRadius * 0.16f, sr, sg, sb, alpha * 0.75f);
            }
        }
    }

    /**
     * 绘制时空撕裂的一段裂缝（用于投掷飞行路径，留存 10 秒）。
     */
    public static void drawSpaceRiftSegment(VertexConsumer vc, Matrix4f mat,
                                            float x0, float y0, float z0,
                                            float x1, float y1, float z1,
                                            float width, float lifeAlpha) {
        // 外层亮紫/金色空间裂痕边缘
        drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, width * 1.45f, 0.72f, 0.22f, 1.0f, lifeAlpha * 0.55f);
        drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, width * 0.95f, 1.0f, 0.85f, 0.35f, lifeAlpha * 0.75f);
        // 内层极暗深渊裂口
        drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, width * 0.45f, 0.05f, 0.01f, 0.12f, lifeAlpha * 0.95f);
    }

    /**
     * 在玩家头顶与周围空间绘制极具冲击力的「相位终焉 · 立体时空撕裂」特效：
     * 1. 头顶苍穹巨型锯齿主撕裂口：使用标准 Alpha 混合绘制真正漆黑深邃的虚空裂口本体（彻底解决加法混合黑色透明问题），
     *    外缘叠加电光紫、炽金与雪白高压空间电弧锯齿边；
     * 2. 环绕玩家 360° 空间的 18 道 3D 悬浮时空裂痕（如空间玻璃寸寸崩裂，紫金电弧撕开一道道纯黑虚空缝隙）；
     * 3. 随裂隙扩张四散剥落的空间虚空黑曜碎片！
     */
    public static void drawOverheadWorldRift(PoseStack matrices, MultiBufferSource consumers,
                                             float progress, float timeSeconds) {
        if (progress <= 0.005f) return;

        float length = 10.0f + progress * 175.0f;
        float maxWidth = 1.6f + progress * 92.0f;
        int segments = 28;
        float voidAlpha = Math.min(0.98f, 0.72f + progress * 0.26f);
        float glowAlpha = Math.min(0.95f, 0.45f + progress * 0.50f);
        int shardCount = 18;

        // === Pass 1：严格单独使用 EntityTranslucent 绘制所有纯黑虚空裂口与崩碎空间碎片 ===
        VertexConsumer solidVc = consumers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));

        matrices.pushPose();
        matrices.translate(0.0, 18.0, 0.0);
        for (int layer = 0; layer < 3; layer++) {
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(layer * 58.0f + timeSeconds * (layer == 0 ? 3.5f : -5.0f)));
            Matrix4f lMat = matrices.last().pose();
            for (int i = 0; i < segments; i++) {
                float u0 = (float) i / segments;
                float u1 = (float) (i + 1) / segments;
                float x0 = (u0 - 0.5f) * length;
                float x1 = (u1 - 0.5f) * length;
                float shape0 = Mth.sin(u0 * (float) Math.PI);
                float shape1 = Mth.sin(u1 * (float) Math.PI);
                float saw0 = ((i % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + Mth.sin(i * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float saw1 = (((i + 1) % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + Mth.sin((i + 1) * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float w0 = maxWidth * shape0 * (layer == 0 ? 1.0f : 0.62f);
                float w1 = maxWidth * shape1 * (layer == 0 ? 1.0f : 0.62f);

                quadSolidDoubleSided(solidVc, lMat,
                        x0, -0.10f - layer * 0.08f, saw0 - w0,
                        x1, -0.10f - layer * 0.08f, saw1 - w1,
                        x1, -0.10f - layer * 0.08f, saw1 + w1,
                        x0, -0.10f - layer * 0.08f, saw0 + w0,
                        0.02f, 0.0f, 0.05f, voidAlpha);
            }
            matrices.popPose();
        }
        matrices.popPose();

        for (int i = 0; i < shardCount; i++) {
            float appearAt = (i / (float) shardCount) * 0.45f;
            float localP = Mth.clamp((progress - appearAt) / 0.45f, 0.0f, 1.0f);
            if (localP <= 0.01f) continue;

            float theta = (float) (i * Math.PI * 2.0 / shardCount) + (i % 3) * 0.25f;
            float dist = 11.0f + (i % 4) * 7.5f + localP * 8.0f;
            float h = 3.5f + (i % 5) * 4.2f;
            float riftLen = (4.5f + (i % 3) * 2.5f) * (0.4f + localP * 1.35f);
            float riftHalfW = (0.45f + (i % 2) * 0.35f) * (0.3f + localP * 1.15f);

            matrices.pushPose();
            matrices.translate(Mth.cos(theta) * dist, h, Mth.sin(theta) * dist);
            matrices.mulPose(Axis.YP.rotation(-theta + (float) (Math.PI * 0.5)));
            matrices.mulPose(Axis.ZP.rotationDegrees((i * 47 % 140) - 70.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(((i * 31 % 60) - 30.0f)));

            Matrix4f rMat = matrices.last().pose();
            int rSegs = 6;
            for (int s = 0; s < rSegs; s++) {
                float t0 = (float) s / rSegs;
                float t1 = (float) (s + 1) / rSegs;
                float y0 = (t0 - 0.5f) * riftLen;
                float y1 = (t1 - 0.5f) * riftLen;
                float w0 = riftHalfW * Mth.sin(t0 * (float) Math.PI);
                float w1 = riftHalfW * Mth.sin(t1 * (float) Math.PI);
                float j0 = ((s % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + Mth.sin(timeSeconds * 8.0f + i + s) * 0.12f;
                float j1 = (((s + 1) % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + Mth.sin(timeSeconds * 8.0f + i + s + 1) * 0.12f;

                quadSolidDoubleSided(solidVc, rMat,
                        j0 - w0, y0, 0.0f,
                        j0 + w0, y0, 0.0f,
                        j1 + w1, y1, 0.0f,
                        j1 - w1, y1, 0.0f,
                        0.02f, 0.0f, 0.06f, Math.min(0.96f, localP * 0.96f));
            }

            float fall = (timeSeconds * 1.4f + i * 0.7f) % 4.0f;
            matrices.translate(riftHalfW * 1.8f, -fall * 1.2f, 0.3f);
            matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 95.0f + i * 40.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(timeSeconds * 60.0f));
            float sz = 0.45f + (i % 3) * 0.28f;
            Matrix4f fMat = matrices.last().pose();
            quadSolidDoubleSided(solidVc, fMat, -sz, -sz * 0.6f, 0, sz, -sz * 0.2f, 0, sz * 0.4f, sz, 0, -sz * 0.5f, sz * 0.7f, 0,
                    0.04f, 0.01f, 0.09f, localP * 0.9f);
            matrices.popPose();
        }

        // === Pass 2：严格单独使用 Lightning 绘制所有紫金/炽白时空撕裂电弧边缘 ===
        VertexConsumer glowVc = consumers.getBuffer(RenderType.lightning());

        matrices.pushPose();
        matrices.translate(0.0, 18.0, 0.0);
        for (int layer = 0; layer < 3; layer++) {
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(layer * 58.0f + timeSeconds * (layer == 0 ? 3.5f : -5.0f)));
            Matrix4f lMat = matrices.last().pose();
            for (int i = 0; i < segments; i++) {
                float u0 = (float) i / segments;
                float u1 = (float) (i + 1) / segments;
                float x0 = (u0 - 0.5f) * length;
                float x1 = (u1 - 0.5f) * length;
                float shape0 = Mth.sin(u0 * (float) Math.PI);
                float shape1 = Mth.sin(u1 * (float) Math.PI);
                float saw0 = ((i % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + Mth.sin(i * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float saw1 = (((i + 1) % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + Mth.sin((i + 1) * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float w0 = maxWidth * shape0 * (layer == 0 ? 1.0f : 0.62f);
                float w1 = maxWidth * shape1 * (layer == 0 ? 1.0f : 0.62f);

                float edgeW = 0.65f + progress * 3.8f;
                drawFlatRibbon(glowVc, lMat, x0, saw0 - w0, x1, saw1 - w1, edgeW, 0.78f, 0.18f, 1.0f, glowAlpha);
                drawFlatRibbon(glowVc, lMat, x0, saw0 + w0, x1, saw1 + w1, edgeW, 0.78f, 0.18f, 1.0f, glowAlpha);
                drawFlatRibbon(glowVc, lMat, x0, saw0 - w0, x1, saw1 - w1, edgeW * 0.35f, 1.0f, 0.92f, 0.65f, glowAlpha);
                drawFlatRibbon(glowVc, lMat, x0, saw0 + w0, x1, saw1 + w1, edgeW * 0.35f, 1.0f, 0.92f, 0.65f, glowAlpha);
            }
            matrices.popPose();
        }

        Matrix4f topMat = matrices.last().pose();
        for (int i = 0; i < 20; i++) {
            float a = (float) (i * Math.PI * 2.0 / 20.0) + timeSeconds * 0.08f;
            float rIn = maxWidth * 0.30f;
            float rMid = length * (0.36f + (i % 3) * 0.06f);
            float rOut = length * (0.62f + (i % 2) * 0.12f);
            float bend = ((i % 2 == 0) ? 0.12f : -0.12f);

            float x0 = Mth.cos(a) * rIn, z0 = Mth.sin(a) * rIn;
            float xm = Mth.cos(a + bend) * rMid, zm = Mth.sin(a + bend) * rMid;
            float x1 = Mth.cos(a - bend * 0.5f) * rOut, z1 = Mth.sin(a - bend * 0.5f) * rOut;

            float crackW = 0.45f + progress * 1.8f;
            drawFlatRibbon(glowVc, topMat, x0, z0, xm, zm, crackW, 0.85f, 0.25f, 1.0f, glowAlpha * 0.85f);
            drawFlatRibbon(glowVc, topMat, xm, zm, x1, z1, crackW * 0.65f, 1.0f, 0.88f, 0.45f, glowAlpha * 0.78f);
        }
        matrices.popPose();

        for (int i = 0; i < shardCount; i++) {
            float appearAt = (i / (float) shardCount) * 0.45f;
            float localP = Mth.clamp((progress - appearAt) / 0.45f, 0.0f, 1.0f);
            if (localP <= 0.01f) continue;

            float theta = (float) (i * Math.PI * 2.0 / shardCount) + (i % 3) * 0.25f;
            float dist = 11.0f + (i % 4) * 7.5f + localP * 8.0f;
            float h = 3.5f + (i % 5) * 4.2f;
            float riftLen = (4.5f + (i % 3) * 2.5f) * (0.4f + localP * 1.35f);
            float riftHalfW = (0.45f + (i % 2) * 0.35f) * (0.3f + localP * 1.15f);

            matrices.pushPose();
            matrices.translate(Mth.cos(theta) * dist, h, Mth.sin(theta) * dist);
            matrices.mulPose(Axis.YP.rotation(-theta + (float) (Math.PI * 0.5)));
            matrices.mulPose(Axis.ZP.rotationDegrees((i * 47 % 140) - 70.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(((i * 31 % 60) - 30.0f)));

            Matrix4f rMat = matrices.last().pose();
            int rSegs = 6;
            for (int s = 0; s < rSegs; s++) {
                float t0 = (float) s / rSegs;
                float t1 = (float) (s + 1) / rSegs;
                float y0 = (t0 - 0.5f) * riftLen;
                float y1 = (t1 - 0.5f) * riftLen;
                float w0 = riftHalfW * Mth.sin(t0 * (float) Math.PI);
                float w1 = riftHalfW * Mth.sin(t1 * (float) Math.PI);
                float j0 = ((s % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + Mth.sin(timeSeconds * 8.0f + i + s) * 0.12f;
                float j1 = (((s + 1) % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + Mth.sin(timeSeconds * 8.0f + i + s + 1) * 0.12f;

                float edge = 0.22f + localP * 0.38f;
                drawThickBeamSegment(glowVc, rMat, j0 - w0, y0, 0.0f, j1 - w1, y1, 0.0f, edge, 0.78f, 0.20f, 1.0f, localP * 0.90f);
                drawThickBeamSegment(glowVc, rMat, j0 + w0, y0, 0.0f, j1 + w1, y1, 0.0f, edge, 0.78f, 0.20f, 1.0f, localP * 0.90f);
                drawThickBeamSegment(glowVc, rMat, j0 - w0, y0, 0.0f, j1 - w1, y1, 0.0f, edge * 0.4f, 1.0f, 0.90f, 0.50f, localP * 0.95f);
                drawThickBeamSegment(glowVc, rMat, j0 + w0, y0, 0.0f, j1 + w1, y1, 0.0f, edge * 0.4f, 1.0f, 0.90f, 0.50f, localP * 0.95f);
            }
            matrices.popPose();
        }

        // 「特效增强」模式：在头顶裂缝周围追加 36 道高频空间玻璃碎裂紫金电弧丝
        if (VfxConfig.isEnhanced()) {
            matrices.pushPose();
            matrices.translate(0.0, 18.0, 0.0);
            Matrix4f glassMat = matrices.last().pose();
            int crackCount = 36;
            int seed = (int) (timeSeconds * 10.0f);
            for (int i = 0; i < crackCount; i++) {
                float ang = (float) (i * Math.PI * 2.0 / crackCount) + Mth.sin(i * 1.7f) * 0.12f;
                float r0 = maxWidth * (0.18f + (i % 4) * 0.08f);
                float r1 = length * (0.35f + (i % 5) * 0.09f);
                float px = Mth.cos(ang) * r0;
                float pz = Mth.sin(ang) * r0;
                for (int k = 1; k <= 3; k++) {
                    float u = k / 3.0f;
                    float bend = Mth.sin(seed * 2.3f + i * 3.9f + k * 5.1f) * 0.18f;
                    float nx = Mth.cos(ang + bend) * (r0 + (r1 - r0) * u);
                    float nz = Mth.sin(ang + bend) * (r0 + (r1 - r0) * u);
                    float w = (0.16f + progress * 0.45f) * (1.1f - u * 0.5f);
                    drawFlatRibbon(glowVc, glassMat, px, pz, nx, nz, w,
                            i % 2 == 0 ? 0.84f : 1.0f, i % 2 == 0 ? 0.24f : 0.90f, i % 2 == 0 ? 1.0f : 0.52f, glowAlpha * 0.78f);
                    px = nx; pz = nz;
                }
            }
            matrices.popPose();
        }
    }

    private static void quadSolidDoubleSided(VertexConsumer vc, Matrix4f mat,
                                             float x0, float y0, float z0,
                                             float x1, float y1, float z1,
                                             float x2, float y2, float z2,
                                             float x3, float y3, float z3,
                                             float r, float g, float b, float a) {
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);
        vc.vertex(mat, x0, y0, z0).color(ri, gi, bi, ai).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(ri, gi, bi, ai).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(ri, gi, bi, ai).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(mat, x3, y3, z3).color(ri, gi, bi, ai).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, 1, 0).endVertex();

        vc.vertex(mat, x3, y3, z3).color(ri, gi, bi, ai).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
        vc.vertex(mat, x2, y2, z2).color(ri, gi, bi, ai).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
        vc.vertex(mat, x1, y1, z1).color(ri, gi, bi, ai).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
        vc.vertex(mat, x0, y0, z0).color(ri, gi, bi, ai).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(0, -1, 0).endVertex();
    }

    private static void drawFlatRing(VertexConsumer vc, Matrix4f mat, float rIn, float rOut, int segments,
                                     float r, float g, float b, float a) {
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quadDoubleSided(vc, mat,
                    c0 * rIn, 0.0f, s0 * rIn,
                    c0 * rOut, 0.0f, s0 * rOut,
                    c1 * rOut, 0.0f, s1 * rOut,
                    c1 * rIn, 0.0f, s1 * rIn,
                    r, g, b, a);
        }
    }

    private static void drawPolygonStar(VertexConsumer vc, Matrix4f mat, int sides, float radius, float angleOffset,
                                        float thickness, float r, float g, float b, float a) {
        for (int i = 0; i < sides; i++) {
            float a0 = angleOffset + (float) (i * Math.PI * 2.0 / sides);
            float a1 = angleOffset + (float) ((i + 1) * Math.PI * 2.0 / sides);
            float x0 = Mth.cos(a0) * radius;
            float z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius;
            float z1 = Mth.sin(a1) * radius;
            drawFlatRibbon(vc, mat, x0, z0, x1, z1, thickness, r, g, b, a);
        }
    }

    private static void drawFlatRibbon(VertexConsumer vc, Matrix4f mat, float x0, float z0, float x1, float z1,
                                       float halfWidth, float r, float g, float b, float a) {
        float dx = x1 - x0;
        float dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1e-5f) return;
        float nx = -dz / len * halfWidth;
        float nz = dx / len * halfWidth;
        quadDoubleSided(vc, mat,
                x0 - nx, 0.0f, z0 - nz,
                x0 + nx, 0.0f, z0 + nz,
                x1 + nx, 0.0f, z1 + nz,
                x1 - nx, 0.0f, z1 - nz,
                r, g, b, a);
    }

    private static void drawCylinder(VertexConsumer vc, Matrix4f mat, float radius, float height, int segments,
                                     float r, float g, float b, float a) {
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            float x0 = Mth.cos(a0) * radius, z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius, z1 = Mth.sin(a1) * radius;
            quadDoubleSided(vc, mat,
                    x0, 0.0f, z0,
                    x1, 0.0f, z1,
                    x1, height, z1,
                    x0, height, z0,
                    r, g, b, a);
        }
    }

    /**
     * 绘制从任意点 (x0,y0,z0) 射向 (x1,y1,z1) 的三层立体发光光束（白核 + 亮金中层 + 圣光外鞘）。
     */
    public static void drawPointToPointBeam(PoseStack matrices, MultiBufferSource consumers,
                                            float x0, float y0, float z0,
                                            float x1, float y1, float z1,
                                            float radius, float alpha, boolean crimsonEdge) {
        if (alpha <= 0.01f || radius <= 0.005f) return;
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();

        // 外层圣光鞘
        if (crimsonEdge) {
            drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, radius * 1.45f, 1.0f, 0.42f, 0.18f, 0.32f * alpha);
        } else {
            drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, radius * 1.45f, 1.0f, 0.85f, 0.35f, 0.32f * alpha);
        }
        // 中层炽金
        drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, radius * 0.85f, 1.0f, 0.90f, 0.45f, 0.68f * alpha);
        // 内层纯白炽核
        drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, radius * 0.42f, 1.0f, 1.0f, 0.96f, 0.95f * alpha);

        // 「特效增强」模式：沿起终点轴线叠加高速螺旋缠绕流光带 + 3~5 道律动光环
        if (VfxConfig.isEnhanced()) {
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            if (len > 0.5f) {
                float fx = dx / len, fy = dy / len, fz = dz / len;
                // 构造正交基 (ux,uy,uz) 与 (vx,vy,vz)
                float ax = Math.abs(fy) > 0.9f ? 1f : 0f;
                float ay = Math.abs(fy) > 0.9f ? 0f : 1f;
                float az = 0f;
                float ux = fy * az - fz * ay;
                float uy = fz * ax - fx * az;
                float uz = fx * ay - fy * ax;
                float uLen = Mth.sqrt(ux * ux + uy * uy + uz * uz);
                if (uLen > 1e-4f) { ux /= uLen; uy /= uLen; uz /= uLen; }
                float vx = fy * uz - fz * uy;
                float vy = fz * ux - fx * uz;
                float vz = fx * uy - fy * ux;

                float phase = (System.nanoTime() * 1e-9f) * 8.0f;
                int segs = Math.min(28, Math.max(12, (int) (len * 0.9f)));
                float hr = radius * 1.9f;
                float cr = crimsonEdge ? 1.0f : 1.0f;
                float cg = crimsonEdge ? 0.36f : 0.92f;
                float cb = crimsonEdge ? 0.16f : 0.52f;
                float px = x0, py = y0, pz = z0;
                for (int i = 1; i <= segs; i++) {
                    float u = i / (float) segs;
                    float ang = u * (float) (Math.PI * 6.0) - phase;
                    float ca = Mth.cos(ang), sa = Mth.sin(ang);
                    float env = Mth.sin(u * (float) Math.PI);
                    float nx = x0 + dx * u + (ux * ca + vx * sa) * hr * env;
                    float ny = y0 + dy * u + (uy * ca + vy * sa) * hr * env;
                    float nz = z0 + dz * u + (uz * ca + vz * sa) * hr * env;
                    if (i > 1) {
                        drawThickBeamSegment(vc, mat, px, py, pz, nx, ny, nz, radius * 0.22f, cr, cg, cb, alpha * 0.78f);
                    }
                    px = nx; py = ny; pz = nz;
                }

                // 3~5 道沿途律动光环
                int rings = Math.min(5, Math.max(3, (int) (len / 14.0f)));
                for (int k = 1; k <= rings; k++) {
                    float u = (k / (float) (rings + 1) + (phase * 0.03f)) % 1.0f;
                    float cx = x0 + dx * u, cy = y0 + dy * u, cz = z0 + dz * u;
                    float rr = radius * 2.6f;
                    int rSeg = 14;
                    for (int s = 0; s < rSeg; s++) {
                        float a0 = (float) (s * Math.PI * 2.0 / rSeg);
                        float a1 = (float) ((s + 1) * Math.PI * 2.0 / rSeg);
                        float rx0 = cx + (ux * Mth.cos(a0) + vx * Mth.sin(a0)) * rr;
                        float ry0 = cy + (uy * Mth.cos(a0) + vy * Mth.sin(a0)) * rr;
                        float rz0 = cz + (uz * Mth.cos(a0) + vz * Mth.sin(a0)) * rr;
                        float rx1 = cx + (ux * Mth.cos(a1) + vx * Mth.sin(a1)) * rr;
                        float ry1 = cy + (uy * Mth.cos(a1) + vy * Mth.sin(a1)) * rr;
                        float rz1 = cz + (uz * Mth.cos(a1) + vz * Mth.sin(a1)) * rr;
                        drawThickBeamSegment(vc, mat, rx0, ry0, rz0, rx1, ry1, rz1, radius * 0.14f, 1.0f, 0.96f, 0.75f, alpha * 0.72f);
                    }
                }
            }
        }
    }

    /**
     * 在当前原点绘制一颗极其明亮耀眼的 3D 星星（炽白光核 + 立体巨型十字/八芒星芒 + 圣光外晕）。
     */
    public static void drawBrightStar(PoseStack matrices, MultiBufferSource consumers,
                                      float coreRadius, float rayLen, float timeSeconds, float alpha) {
        if (alpha <= 0.01f) return;
        VertexConsumer vc = consumers.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();

        float pulse = 1.0f + 0.14f * Mth.sin(timeSeconds * 8.0f);
        float c = coreRadius * pulse;
        float r = rayLen * pulse;

        // 1. 中心炽白星核（三组正交高亮棱面）
        drawThickBeamSegment(vc, mat, -c, 0, 0, c, 0, 0, c * 0.85f, 1.0f, 1.0f, 0.98f, 0.98f * alpha);
        drawThickBeamSegment(vc, mat, 0, -c, 0, 0, c, 0, c * 0.85f, 1.0f, 0.96f, 0.78f, 0.92f * alpha);
        drawThickBeamSegment(vc, mat, 0, 0, -c, 0, 0, c, c * 0.85f, 1.0f, 0.96f, 0.78f, 0.92f * alpha);

        // 2. 主六向巨型十字星芒（拉长耀眼星辉）
        drawThickBeamSegment(vc, mat, -r, 0, 0, r, 0, 0, c * 0.28f, 1.0f, 0.95f, 0.65f, 0.85f * alpha);
        drawThickBeamSegment(vc, mat, 0, -r * 1.25f, 0, 0, r * 1.25f, 0, c * 0.28f, 1.0f, 0.98f, 0.82f, 0.90f * alpha);
        drawThickBeamSegment(vc, mat, 0, 0, -r, 0, 0, r, c * 0.28f, 1.0f, 0.95f, 0.65f, 0.85f * alpha);

        // 3. 四条对角次级星芒（构成璀璨八芒星）
        float d = r * 0.65f;
        drawThickBeamSegment(vc, mat, -d, -d, 0, d, d, 0, c * 0.16f, 1.0f, 0.85f, 0.40f, 0.65f * alpha);
        drawThickBeamSegment(vc, mat, -d, d, 0, d, -d, 0, c * 0.16f, 1.0f, 0.85f, 0.40f, 0.65f * alpha);
        drawThickBeamSegment(vc, mat, 0, -d, -d, 0, d, d, c * 0.16f, 1.0f, 0.85f, 0.40f, 0.65f * alpha);
        drawThickBeamSegment(vc, mat, 0, -d, d, 0, d, -d, c * 0.16f, 1.0f, 0.85f, 0.40f, 0.65f * alpha);

        // 4. 外层柔和放射光晕与旋转星芒副十字
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(timeSeconds * 42.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(22.5f));
        Matrix4f sm = matrices.last().pose();
        float sr = r * 0.78f;
        drawThickBeamSegment(vc, sm, -sr, 0, 0, sr, 0, 0, c * 0.14f, 1.0f, 0.98f, 0.85f, 0.55f * alpha);
        drawThickBeamSegment(vc, sm, 0, -sr, 0, 0, sr, 0, c * 0.14f, 1.0f, 0.98f, 0.85f, 0.55f * alpha);
        drawThickBeamSegment(vc, sm, 0, 0, -sr, 0, 0, sr, c * 0.14f, 1.0f, 0.98f, 0.85f, 0.55f * alpha);
        drawFlatRing(vc, sm, c * 1.15f, c * 2.4f, 28, 1.0f, 0.92f, 0.62f, 0.24f * alpha);
        matrices.popPose();

        // 「特效增强」模式：叠加广角八向耀斑长星芒 + 旋转脉冲光冕外环
        if (VfxConfig.isEnhanced()) {
            matrices.pushPose();
            matrices.mulPose(Axis.ZP.rotationDegrees(-timeSeconds * 28.0f));
            matrices.mulPose(Axis.XP.rotationDegrees(18.0f));
            Matrix4f em = matrices.last().pose();
            float lr = r * 1.38f;
            for (int i = 0; i < 4; i++) {
                float a = (float) (i * Math.PI / 4.0);
                float ca = Mth.cos(a) * lr, sa = Mth.sin(a) * lr;
                drawThickBeamSegment(vc, em, -ca, -sa, 0, ca, sa, 0, c * 0.08f, 1.0f, 0.96f, 0.80f, 0.46f * alpha);
            }
            drawArcBand(vc, em, c * 2.5f, c * 2.85f, 6, 0.50f, timeSeconds * 1.5f, 1.0f, 0.94f, 0.68f, 0.52f * alpha);
            matrices.popPose();
        }
    }

    /** 断续星盘弧带（RenderType.lightning 专用）。 */
    private static void drawArcBand(VertexConsumer vc, Matrix4f mat, float rIn, float rOut,
                                    int arcCount, float arcFraction, float angleOffset,
                                    float r, float g, float b, float a) {
        float step = (float) (Math.PI * 2.0 / arcCount);
        float span = step * arcFraction;
        int subSegs = 10;
        for (int i = 0; i < arcCount; i++) {
            float sA = angleOffset + i * step;
            for (int j = 0; j < subSegs; j++) {
                float a0 = sA + span * (j / (float) subSegs);
                float a1 = sA + span * ((j + 1) / (float) subSegs);
                float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
                float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
                quadDoubleSided(vc, mat,
                        c0 * rIn, 0.0f, s0 * rIn,
                        c0 * rOut, 0.0f, s0 * rOut,
                        c1 * rOut, 0.0f, s1 * rOut,
                        c1 * rIn, 0.0f, s1 * rIn,
                        r, g, b, a);
            }
        }
    }

    /** 阵面顶角发光菱点（RenderType.lightning 专用）。 */
    private static void drawDiamondPoints(VertexConsumer vc, Matrix4f mat, int count, float radius,
                                          float angleOffset, float size,
                                          float r, float g, float b, float a) {
        for (int i = 0; i < count; i++) {
            float ang = angleOffset + (float) (i * Math.PI * 2.0 / count);
            float cx = Mth.cos(ang) * radius;
            float cz = Mth.sin(ang) * radius;
            quadDoubleSided(vc, mat,
                    cx, 0.02f, cz - size,
                    cx + size, 0.02f, cz,
                    cx, 0.02f, cz + size,
                    cx - size, 0.02f, cz,
                    r, g, b, a);
        }
    }

    private static void drawThickBeamSegment(VertexConsumer vc, Matrix4f mat,
                                             float x0, float y0, float z0,
                                             float x1, float y1, float z1,
                                             float halfW, float r, float g, float b, float a) {
        // 用两个正交交叉平面构造三维立体光束段，从任何视角看都饱满
        quadDoubleSided(vc, mat,
                x0, y0 - halfW, z0,
                x0, y0 + halfW, z0,
                x1, y1 + halfW, z1,
                x1, y1 - halfW, z1,
                r, g, b, a);
        quadDoubleSided(vc, mat,
                x0 - halfW, y0, z0,
                x0 + halfW, y0, z0,
                x1 + halfW, y1, z1,
                x1 - halfW, y1, z1,
                r, g, b, a);
        quadDoubleSided(vc, mat,
                x0, y0, z0 - halfW,
                x0, y0, z0 + halfW,
                x1, y1, z1 + halfW,
                x1, y1, z1 - halfW,
                r, g, b, a);
    }

    private static void quadDoubleSided(VertexConsumer vc, Matrix4f mat,
                                        float x0, float y0, float z0,
                                        float x1, float y1, float z1,
                                        float x2, float y2, float z2,
                                        float x3, float y3, float z3,
                                        float r, float g, float b, float a) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();

        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).endVertex();
    }
}
