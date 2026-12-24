package com.othinus.gungnir.client;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * 程序化魔法阵、冲天激光与时空撕裂渲染工具（参考 arcanevortex 几何光环与光束渲染思路）。
 */
public final class MagicRenderHelper {

    private static final Identifier WHITE_TEX = new Identifier("minecraft", "textures/misc/white.png");

    private MagicRenderHelper() {}

    /**
     * 在当前坐标系 XZ 平面上绘制华丽多层旋转魔法阵。
     *
     * @param radius      当前半径（例如 10 格或 16 格）
     * @param timeSeconds 实时时间（秒），驱动多环反向旋转与呼吸脉动
     * @param alpha       整体透明度 0..1
     * @param goldMix     色调倾向：true 为主神金紫辉光，false 为终焉紫红金辉光
     */
    public static void drawMagicCircle(MatrixStack matrices, VertexConsumerProvider consumers,
                                       float radius, float timeSeconds, float alpha, boolean goldMix) {
        if (radius <= 0.05f || alpha <= 0.01f) return;

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLightning());
        float pulse = 0.85f + 0.15f * MathHelper.sin(timeSeconds * 4.5f);

        float r1 = goldMix ? 1.0f : 0.85f;
        float g1 = goldMix ? 0.84f : 0.28f;
        float b1 = goldMix ? 0.28f : 0.95f;

        float r2 = goldMix ? 0.72f : 1.0f;
        float g2 = goldMix ? 0.38f : 0.78f;
        float b2 = goldMix ? 1.0f : 0.25f;

        matrices.push();

        // 1. 外圈主光环 + 符文双环（顺时针旋转）
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 18.0f));
        Matrix4f mOuter = matrices.peek().getPositionMatrix();
        drawFlatRing(vc, mOuter, radius * 0.96f, radius, 64, r1, g1, b1, alpha * 0.9f * pulse);
        drawFlatRing(vc, mOuter, radius * 0.85f, radius * 0.88f, 64, r2, g2, b2, alpha * 0.75f);
        // 外环径向卢恩刻度（24 道）
        for (int i = 0; i < 24; i++) {
            float a = (float) (i * Math.PI * 2.0 / 24.0);
            float x0 = MathHelper.cos(a) * radius * 0.86f;
            float z0 = MathHelper.sin(a) * radius * 0.86f;
            float x1 = MathHelper.cos(a) * radius * 0.97f;
            float z1 = MathHelper.sin(a) * radius * 0.97f;
            drawFlatRibbon(vc, mOuter, x0, z0, x1, z1, radius * 0.018f, 1.0f, 0.95f, 0.7f, alpha * 0.85f);
        }
        matrices.pop();

        // 2. 中层交错八芒星（两个错位 45° 的正方形，逆时针旋转）
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-timeSeconds * 28.0f));
        Matrix4f mStar8 = matrices.peek().getPositionMatrix();
        drawPolygonStar(vc, mStar8, 4, radius * 0.84f, 0.0f, radius * 0.022f, r1, g1, b1, alpha * 0.85f);
        drawPolygonStar(vc, mStar8, 4, radius * 0.84f, (float) (Math.PI / 4.0), radius * 0.022f, r2, g2, b2, alpha * 0.85f);
        drawFlatRing(vc, mStar8, radius * 0.57f, radius * 0.60f, 48, 1.0f, 0.92f, 0.65f, alpha * 0.8f);
        matrices.pop();

        // 3. 内层六芒星（两个错位 60° 的等边三角形，高速顺时针旋转）
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 44.0f));
        Matrix4f mStar6 = matrices.peek().getPositionMatrix();
        drawPolygonStar(vc, mStar6, 3, radius * 0.56f, 0.0f, radius * 0.02f, 1.0f, 0.95f, 0.8f, alpha * 0.9f);
        drawPolygonStar(vc, mStar6, 3, radius * 0.56f, (float) (Math.PI / 3.0), radius * 0.02f, r2, g2, b2, alpha * 0.85f);
        drawFlatRing(vc, mStar6, radius * 0.24f, radius * 0.28f, 36, r1, g1, b1, alpha * 0.95f);
        // 中心光核
        drawFlatRing(vc, mStar6, 0.0f, radius * 0.14f, 24, 1.0f, 0.98f, 0.85f, alpha * 0.65f * pulse);
        matrices.pop();

        matrices.pop();
    }

    /**
     * 按魔法体系与元素主题绘制截然不同几何结构的专属魔法阵：
     * 0 (GOLD)    = 十字教/圣人：神圣双环 + 正交黄金大十字 + 圣光八芒星
     * 1 (FIRE)    = 烈焰/猎杀魔女之王：炽红五芒星炼成阵 + 烈焰尖刺刻度
     * 2 (FROST)   = 冰霜/水/欧雷尔斯：冰青六角雪花结晶阵 + 放射冰晶棱
     * 3 (THUNDER) = 雷霆/前方之风：电蓝高速双叠三角雷纹阵 + 脉冲雷芒
     * 4 (COSMIC)  = 魔神/芬里尔/自动书记：紫金九芒相位星轨阵
     */
    public static void drawThemedMagicCircle(MatrixStack matrices, VertexConsumerProvider consumers,
                                             float radius, float timeSeconds, float alpha, int theme) {
        if (radius <= 0.05f || alpha <= 0.01f) return;
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLightning());
        float pulse = 0.88f + 0.12f * MathHelper.sin(timeSeconds * 4.5f);

        matrices.push();
        switch (theme) {
            case 1 -> { // FIRE: 烈焰绯红五芒星阵
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 24.0f));
                Matrix4f m1 = matrices.peek().getPositionMatrix();
                drawFlatRing(vc, m1, radius * 0.94f, radius, 48, 1.0f, 0.30f, 0.08f, alpha * 0.92f * pulse);
                drawFlatRing(vc, m1, radius * 0.78f, radius * 0.82f, 48, 1.0f, 0.68f, 0.15f, alpha * 0.8f);
                // 尖锐五芒星（每隔2顶点相连）
                drawStarLines(vc, m1, 5, 2, radius * 0.92f, 0.0f, radius * 0.026f, 1.0f, 0.45f, 0.10f, alpha * 0.95f);
                // 外缘 10 道燃烧火焰尖刺
                for (int i = 0; i < 10; i++) {
                    float a = (float) (i * Math.PI * 2.0 / 10.0);
                    drawFlatRibbon(vc, m1,
                            MathHelper.cos(a) * radius * 0.80f, MathHelper.sin(a) * radius * 0.80f,
                            MathHelper.cos(a) * radius * 1.12f, MathHelper.sin(a) * radius * 1.12f,
                            radius * 0.024f, 1.0f, 0.78f, 0.25f, alpha * 0.85f);
                }
                matrices.pop();

                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-timeSeconds * 38.0f));
                Matrix4f m2 = matrices.peek().getPositionMatrix();
                drawPolygonStar(vc, m2, 5, radius * 0.42f, 0.0f, radius * 0.02f, 1.0f, 0.92f, 0.55f, alpha * 0.9f);
                matrices.pop();
            }
            case 2 -> { // FROST: 冰蓝六角雪花结晶阵
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 16.0f));
                Matrix4f m1 = matrices.peek().getPositionMatrix();
                drawFlatRing(vc, m1, radius * 0.95f, radius, 6, 0.45f, 0.88f, 1.0f, alpha * 0.9f * pulse);
                drawFlatRing(vc, m1, radius * 0.62f, radius * 0.65f, 48, 0.75f, 0.96f, 1.0f, alpha * 0.75f);
                // 六向雪花主晶干 + 侧枝
                for (int i = 0; i < 6; i++) {
                    float a = (float) (i * Math.PI / 3.0);
                    float ca = MathHelper.cos(a), sa = MathHelper.sin(a);
                    drawFlatRibbon(vc, m1, 0, 0, ca * radius * 0.96f, sa * radius * 0.96f,
                            radius * 0.022f, 0.78f, 0.97f, 1.0f, alpha * 0.92f);
                    // 雪花侧晶枝
                    float bx = ca * radius * 0.62f, bz = sa * radius * 0.62f;
                    float aL = a + 0.55f, aR = a - 0.55f;
                    drawFlatRibbon(vc, m1, bx, bz,
                            bx + MathHelper.cos(aL) * radius * 0.28f, bz + MathHelper.sin(aL) * radius * 0.28f,
                            radius * 0.016f, 0.55f, 0.92f, 1.0f, alpha * 0.85f);
                    drawFlatRibbon(vc, m1, bx, bz,
                            bx + MathHelper.cos(aR) * radius * 0.28f, bz + MathHelper.sin(aR) * radius * 0.28f,
                            radius * 0.016f, 0.55f, 0.92f, 1.0f, alpha * 0.85f);
                }
                matrices.pop();

                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-timeSeconds * 26.0f));
                Matrix4f m2 = matrices.peek().getPositionMatrix();
                drawPolygonStar(vc, m2, 6, radius * 0.44f, 0.0f, radius * 0.018f, 0.9f, 1.0f, 1.0f, alpha * 0.85f);
                matrices.pop();
            }
            case 3 -> { // THUNDER: 电蓝双叠三角雷纹阵
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 48.0f));
                Matrix4f m1 = matrices.peek().getPositionMatrix();
                drawFlatRing(vc, m1, radius * 0.95f, radius, 48, 0.28f, 0.78f, 1.0f, alpha * 0.92f * pulse);
                drawPolygonStar(vc, m1, 3, radius * 0.92f, 0.0f, radius * 0.028f, 0.65f, 0.95f, 1.0f, alpha * 0.95f);
                // 16 道高频脉冲雷芒
                for (int i = 0; i < 16; i++) {
                    float a = (float) (i * Math.PI * 2.0 / 16.0);
                    float inner = (i % 2 == 0) ? 0.72f : 0.84f;
                    drawFlatRibbon(vc, m1,
                            MathHelper.cos(a) * radius * inner, MathHelper.sin(a) * radius * inner,
                            MathHelper.cos(a) * radius * 1.05f, MathHelper.sin(a) * radius * 1.05f,
                            radius * 0.016f, 0.85f, 0.98f, 1.0f, alpha * 0.9f);
                }
                matrices.pop();

                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-timeSeconds * 62.0f));
                Matrix4f m2 = matrices.peek().getPositionMatrix();
                drawPolygonStar(vc, m2, 3, radius * 0.68f, (float) Math.PI, radius * 0.022f, 0.45f, 0.85f, 1.0f, alpha * 0.9f);
                drawFlatRing(vc, m2, radius * 0.22f, radius * 0.26f, 24, 1.0f, 1.0f, 1.0f, alpha * 0.9f);
                matrices.pop();
            }
            case 4 -> { // COSMIC: 深渊紫金相位九芒阵
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 20.0f));
                Matrix4f m1 = matrices.peek().getPositionMatrix();
                drawFlatRing(vc, m1, radius * 0.94f, radius, 54, 0.78f, 0.22f, 1.0f, alpha * 0.92f * pulse);
                drawFlatRing(vc, m1, radius * 0.70f, radius * 0.73f, 54, 1.0f, 0.75f, 0.30f, alpha * 0.8f);
                drawStarLines(vc, m1, 9, 4, radius * 0.92f, 0.0f, radius * 0.018f, 0.86f, 0.38f, 1.0f, alpha * 0.88f);
                matrices.pop();

                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-timeSeconds * 35.0f));
                Matrix4f m2 = matrices.peek().getPositionMatrix();
                drawPolygonStar(vc, m2, 3, radius * 0.46f, 0.0f, radius * 0.02f, 1.0f, 0.85f, 0.45f, alpha * 0.85f);
                drawFlatRing(vc, m2, radius * 0.14f, radius * 0.20f, 24, 0.95f, 0.45f, 1.0f, alpha * 0.9f);
                matrices.pop();
            }
            default -> { // GOLD (0): 十字教/圣人 黄金大十字圣徽阵
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 15.0f));
                Matrix4f m1 = matrices.peek().getPositionMatrix();
                drawFlatRing(vc, m1, radius * 0.95f, radius, 64, 1.0f, 0.86f, 0.30f, alpha * 0.95f * pulse);
                drawFlatRing(vc, m1, radius * 0.82f, radius * 0.85f, 64, 1.0f, 0.98f, 0.85f, alpha * 0.82f);
                // 醒目的正交黄金大十字圣徽
                drawFlatRibbon(vc, m1, -radius * 0.92f, 0, radius * 0.92f, 0, radius * 0.036f, 1.0f, 0.92f, 0.45f, alpha * 0.95f);
                drawFlatRibbon(vc, m1, 0, -radius * 0.92f, 0, radius * 0.92f, radius * 0.036f, 1.0f, 0.92f, 0.45f, alpha * 0.95f);
                // 12 道圣光外缘刻度
                for (int i = 0; i < 12; i++) {
                    float a = (float) (i * Math.PI * 2.0 / 12.0);
                    drawFlatRibbon(vc, m1,
                            MathHelper.cos(a) * radius * 0.83f, MathHelper.sin(a) * radius * 0.83f,
                            MathHelper.cos(a) * radius * 0.97f, MathHelper.sin(a) * radius * 0.97f,
                            radius * 0.018f, 1.0f, 0.96f, 0.72f, alpha * 0.85f);
                }
                matrices.pop();

                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-timeSeconds * 24.0f));
                Matrix4f m2 = matrices.peek().getPositionMatrix();
                drawPolygonStar(vc, m2, 4, radius * 0.64f, (float) (Math.PI / 4.0), radius * 0.022f, 1.0f, 0.95f, 0.75f, alpha * 0.88f);
                drawFlatRing(vc, m2, radius * 0.24f, radius * 0.28f, 36, 1.0f, 0.82f, 0.28f, alpha * 0.92f);
                matrices.pop();
            }
        }
        matrices.pop();
    }

    private static void drawStarLines(VertexConsumer vc, Matrix4f mat, int points, int step, float radius,
                                      float angleOffset, float thickness, float r, float g, float b, float a) {
        for (int i = 0; i < points; i++) {
            float a0 = angleOffset + (float) (i * Math.PI * 2.0 / points);
            float a1 = angleOffset + (float) (((i + step) % points) * Math.PI * 2.0 / points);
            drawFlatRibbon(vc, mat,
                    MathHelper.cos(a0) * radius, MathHelper.sin(a0) * radius,
                    MathHelper.cos(a1) * radius, MathHelper.sin(a1) * radius,
                    thickness, r, g, b, a);
        }
    }

    /**
     * 绘制直冲天际的魔法激光柱（内白金核 + 中层金辉 + 外层紫金鞘 + 双螺旋能量带 + 上升脉冲环）。
     */
    public static void drawSkyBeam(MatrixStack matrices, VertexConsumerProvider consumers,
                                   float baseRadius, float height, float timeSeconds, float alpha) {
        if (baseRadius <= 0.01f || alpha <= 0.01f) return;

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLightning());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        // 核心炽白光柱
        drawCylinder(vc, mat, baseRadius * 0.42f, height, 20, 1.0f, 1.0f, 0.96f, alpha * 0.95f);
        // 中层神圣金辉光柱
        drawCylinder(vc, mat, baseRadius * 0.85f, height, 24, 1.0f, 0.82f, 0.28f, alpha * 0.65f);
        // 外层相位紫金能量鞘
        drawCylinder(vc, mat, baseRadius * 1.35f, height, 24, 0.68f, 0.26f, 1.0f, alpha * 0.35f);

        // 上升脉冲光环（4 组不断从底端向苍穹高速冲去）
        for (int i = 0; i < 4; i++) {
            float cycle = ((timeSeconds * 1.6f + i * 0.25f) % 1.0f);
            float y = cycle * Math.min(height, 140.0f);
            float ringR = baseRadius * (1.8f + cycle * 2.2f);
            float ringAlpha = alpha * (1.0f - cycle) * 0.8f;
            matrices.push();
            matrices.translate(0.0, y, 0.0);
            drawFlatRing(vc, matrices.peek().getPositionMatrix(), ringR * 0.82f, ringR, 32, 1.0f, 0.9f, 0.45f, ringAlpha);
            matrices.pop();
        }

        // 螺旋能量带
        int steps = 48;
        float helixHeight = Math.min(height, 120.0f);
        for (int strand = 0; strand < 2; strand++) {
            float offset = strand * (float) Math.PI;
            for (int i = 0; i < steps; i++) {
                float t0 = (float) i / steps;
                float t1 = (float) (i + 1) / steps;
                float a0 = t0 * 18.0f - timeSeconds * 8.0f + offset;
                float a1 = t1 * 18.0f - timeSeconds * 8.0f + offset;
                float hr = baseRadius * 1.65f;
                float x0 = MathHelper.cos(a0) * hr, y0 = t0 * helixHeight, z0 = MathHelper.sin(a0) * hr;
                float x1 = MathHelper.cos(a1) * hr, y1 = t1 * helixHeight, z1 = MathHelper.sin(a1) * hr;
                drawThickBeamSegment(vc, mat, x0, y0, z0, x1, y1, z1, baseRadius * 0.16f, 1.0f, 0.92f, 0.55f, alpha * 0.75f);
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
    public static void drawOverheadWorldRift(MatrixStack matrices, VertexConsumerProvider consumers,
                                             float progress, float timeSeconds) {
        if (progress <= 0.005f) return;

        float length = 10.0f + progress * 175.0f;
        float maxWidth = 1.6f + progress * 92.0f;
        int segments = 28;
        float voidAlpha = Math.min(0.98f, 0.72f + progress * 0.26f);
        float glowAlpha = Math.min(0.95f, 0.45f + progress * 0.50f);
        int shardCount = 18;

        // === Pass 1：严格单独使用 EntityTranslucent 绘制所有纯黑虚空裂口与崩碎空间碎片 ===
        VertexConsumer solidVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(WHITE_TEX));

        matrices.push();
        matrices.translate(0.0, 18.0, 0.0);
        for (int layer = 0; layer < 3; layer++) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(layer * 58.0f + timeSeconds * (layer == 0 ? 3.5f : -5.0f)));
            Matrix4f lMat = matrices.peek().getPositionMatrix();
            for (int i = 0; i < segments; i++) {
                float u0 = (float) i / segments;
                float u1 = (float) (i + 1) / segments;
                float x0 = (u0 - 0.5f) * length;
                float x1 = (u1 - 0.5f) * length;
                float shape0 = MathHelper.sin(u0 * (float) Math.PI);
                float shape1 = MathHelper.sin(u1 * (float) Math.PI);
                float saw0 = ((i % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + MathHelper.sin(i * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float saw1 = (((i + 1) % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + MathHelper.sin((i + 1) * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float w0 = maxWidth * shape0 * (layer == 0 ? 1.0f : 0.62f);
                float w1 = maxWidth * shape1 * (layer == 0 ? 1.0f : 0.62f);

                quadSolidDoubleSided(solidVc, lMat,
                        x0, -0.10f - layer * 0.08f, saw0 - w0,
                        x1, -0.10f - layer * 0.08f, saw1 - w1,
                        x1, -0.10f - layer * 0.08f, saw1 + w1,
                        x0, -0.10f - layer * 0.08f, saw0 + w0,
                        0.02f, 0.0f, 0.05f, voidAlpha);
            }
            matrices.pop();
        }
        matrices.pop();

        for (int i = 0; i < shardCount; i++) {
            float appearAt = (i / (float) shardCount) * 0.45f;
            float localP = MathHelper.clamp((progress - appearAt) / 0.45f, 0.0f, 1.0f);
            if (localP <= 0.01f) continue;

            float theta = (float) (i * Math.PI * 2.0 / shardCount) + (i % 3) * 0.25f;
            float dist = 11.0f + (i % 4) * 7.5f + localP * 8.0f;
            float h = 3.5f + (i % 5) * 4.2f;
            float riftLen = (4.5f + (i % 3) * 2.5f) * (0.4f + localP * 1.35f);
            float riftHalfW = (0.45f + (i % 2) * 0.35f) * (0.3f + localP * 1.15f);

            matrices.push();
            matrices.translate(MathHelper.cos(theta) * dist, h, MathHelper.sin(theta) * dist);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-theta + (float) (Math.PI * 0.5)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((i * 47 % 140) - 70.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(((i * 31 % 60) - 30.0f)));

            Matrix4f rMat = matrices.peek().getPositionMatrix();
            int rSegs = 6;
            for (int s = 0; s < rSegs; s++) {
                float t0 = (float) s / rSegs;
                float t1 = (float) (s + 1) / rSegs;
                float y0 = (t0 - 0.5f) * riftLen;
                float y1 = (t1 - 0.5f) * riftLen;
                float w0 = riftHalfW * MathHelper.sin(t0 * (float) Math.PI);
                float w1 = riftHalfW * MathHelper.sin(t1 * (float) Math.PI);
                float j0 = ((s % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + MathHelper.sin(timeSeconds * 8.0f + i + s) * 0.12f;
                float j1 = (((s + 1) % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + MathHelper.sin(timeSeconds * 8.0f + i + s + 1) * 0.12f;

                quadSolidDoubleSided(solidVc, rMat,
                        j0 - w0, y0, 0.0f,
                        j0 + w0, y0, 0.0f,
                        j1 + w1, y1, 0.0f,
                        j1 - w1, y1, 0.0f,
                        0.02f, 0.0f, 0.06f, Math.min(0.96f, localP * 0.96f));
            }

            float fall = (timeSeconds * 1.4f + i * 0.7f) % 4.0f;
            matrices.translate(riftHalfW * 1.8f, -fall * 1.2f, 0.3f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(timeSeconds * 95.0f + i * 40.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(timeSeconds * 60.0f));
            float sz = 0.45f + (i % 3) * 0.28f;
            Matrix4f fMat = matrices.peek().getPositionMatrix();
            quadSolidDoubleSided(solidVc, fMat, -sz, -sz * 0.6f, 0, sz, -sz * 0.2f, 0, sz * 0.4f, sz, 0, -sz * 0.5f, sz * 0.7f, 0,
                    0.04f, 0.01f, 0.09f, localP * 0.9f);
            matrices.pop();
        }

        // === Pass 2：严格单独使用 Lightning 绘制所有紫金/炽白时空撕裂电弧边缘 ===
        VertexConsumer glowVc = consumers.getBuffer(RenderLayer.getLightning());

        matrices.push();
        matrices.translate(0.0, 18.0, 0.0);
        for (int layer = 0; layer < 3; layer++) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(layer * 58.0f + timeSeconds * (layer == 0 ? 3.5f : -5.0f)));
            Matrix4f lMat = matrices.peek().getPositionMatrix();
            for (int i = 0; i < segments; i++) {
                float u0 = (float) i / segments;
                float u1 = (float) (i + 1) / segments;
                float x0 = (u0 - 0.5f) * length;
                float x1 = (u1 - 0.5f) * length;
                float shape0 = MathHelper.sin(u0 * (float) Math.PI);
                float shape1 = MathHelper.sin(u1 * (float) Math.PI);
                float saw0 = ((i % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + MathHelper.sin(i * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float saw1 = (((i + 1) % 2 == 0) ? 1.0f : -1.0f) * (0.6f + progress * 3.2f)
                        + MathHelper.sin((i + 1) * 2.9f + timeSeconds * 4.5f) * (1.0f + progress * 4.5f);
                float w0 = maxWidth * shape0 * (layer == 0 ? 1.0f : 0.62f);
                float w1 = maxWidth * shape1 * (layer == 0 ? 1.0f : 0.62f);

                float edgeW = 0.65f + progress * 3.8f;
                drawFlatRibbon(glowVc, lMat, x0, saw0 - w0, x1, saw1 - w1, edgeW, 0.78f, 0.18f, 1.0f, glowAlpha);
                drawFlatRibbon(glowVc, lMat, x0, saw0 + w0, x1, saw1 + w1, edgeW, 0.78f, 0.18f, 1.0f, glowAlpha);
                drawFlatRibbon(glowVc, lMat, x0, saw0 - w0, x1, saw1 - w1, edgeW * 0.35f, 1.0f, 0.92f, 0.65f, glowAlpha);
                drawFlatRibbon(glowVc, lMat, x0, saw0 + w0, x1, saw1 + w1, edgeW * 0.35f, 1.0f, 0.92f, 0.65f, glowAlpha);
            }
            matrices.pop();
        }

        Matrix4f topMat = matrices.peek().getPositionMatrix();
        for (int i = 0; i < 20; i++) {
            float a = (float) (i * Math.PI * 2.0 / 20.0) + timeSeconds * 0.08f;
            float rIn = maxWidth * 0.30f;
            float rMid = length * (0.36f + (i % 3) * 0.06f);
            float rOut = length * (0.62f + (i % 2) * 0.12f);
            float bend = ((i % 2 == 0) ? 0.12f : -0.12f);

            float x0 = MathHelper.cos(a) * rIn, z0 = MathHelper.sin(a) * rIn;
            float xm = MathHelper.cos(a + bend) * rMid, zm = MathHelper.sin(a + bend) * rMid;
            float x1 = MathHelper.cos(a - bend * 0.5f) * rOut, z1 = MathHelper.sin(a - bend * 0.5f) * rOut;

            float crackW = 0.45f + progress * 1.8f;
            drawFlatRibbon(glowVc, topMat, x0, z0, xm, zm, crackW, 0.85f, 0.25f, 1.0f, glowAlpha * 0.85f);
            drawFlatRibbon(glowVc, topMat, xm, zm, x1, z1, crackW * 0.65f, 1.0f, 0.88f, 0.45f, glowAlpha * 0.78f);
        }
        matrices.pop();

        for (int i = 0; i < shardCount; i++) {
            float appearAt = (i / (float) shardCount) * 0.45f;
            float localP = MathHelper.clamp((progress - appearAt) / 0.45f, 0.0f, 1.0f);
            if (localP <= 0.01f) continue;

            float theta = (float) (i * Math.PI * 2.0 / shardCount) + (i % 3) * 0.25f;
            float dist = 11.0f + (i % 4) * 7.5f + localP * 8.0f;
            float h = 3.5f + (i % 5) * 4.2f;
            float riftLen = (4.5f + (i % 3) * 2.5f) * (0.4f + localP * 1.35f);
            float riftHalfW = (0.45f + (i % 2) * 0.35f) * (0.3f + localP * 1.15f);

            matrices.push();
            matrices.translate(MathHelper.cos(theta) * dist, h, MathHelper.sin(theta) * dist);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-theta + (float) (Math.PI * 0.5)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((i * 47 % 140) - 70.0f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(((i * 31 % 60) - 30.0f)));

            Matrix4f rMat = matrices.peek().getPositionMatrix();
            int rSegs = 6;
            for (int s = 0; s < rSegs; s++) {
                float t0 = (float) s / rSegs;
                float t1 = (float) (s + 1) / rSegs;
                float y0 = (t0 - 0.5f) * riftLen;
                float y1 = (t1 - 0.5f) * riftLen;
                float w0 = riftHalfW * MathHelper.sin(t0 * (float) Math.PI);
                float w1 = riftHalfW * MathHelper.sin(t1 * (float) Math.PI);
                float j0 = ((s % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + MathHelper.sin(timeSeconds * 8.0f + i + s) * 0.12f;
                float j1 = (((s + 1) % 2 == 0) ? 0.35f : -0.35f) * riftHalfW + MathHelper.sin(timeSeconds * 8.0f + i + s + 1) * 0.12f;

                float edge = 0.22f + localP * 0.38f;
                drawThickBeamSegment(glowVc, rMat, j0 - w0, y0, 0.0f, j1 - w1, y1, 0.0f, edge, 0.78f, 0.20f, 1.0f, localP * 0.90f);
                drawThickBeamSegment(glowVc, rMat, j0 + w0, y0, 0.0f, j1 + w1, y1, 0.0f, edge, 0.78f, 0.20f, 1.0f, localP * 0.90f);
                drawThickBeamSegment(glowVc, rMat, j0 - w0, y0, 0.0f, j1 - w1, y1, 0.0f, edge * 0.4f, 1.0f, 0.90f, 0.50f, localP * 0.95f);
                drawThickBeamSegment(glowVc, rMat, j0 + w0, y0, 0.0f, j1 + w1, y1, 0.0f, edge * 0.4f, 1.0f, 0.90f, 0.50f, localP * 0.95f);
            }
            matrices.pop();
        }
    }

    private static void quadSolidDoubleSided(VertexConsumer vc, Matrix4f mat,
                                             float x0, float y0, float z0,
                                             float x1, float y1, float z1,
                                             float x2, float y2, float z2,
                                             float x3, float y3, float z3,
                                             float r, float g, float b, float a) {
        int ri = (int) (r * 255), gi = (int) (g * 255), bi = (int) (b * 255), ai = (int) (a * 255);
        vc.vertex(mat, x0, y0, z0).color(ri, gi, bi, ai).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
        vc.vertex(mat, x1, y1, z1).color(ri, gi, bi, ai).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
        vc.vertex(mat, x2, y2, z2).color(ri, gi, bi, ai).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();
        vc.vertex(mat, x3, y3, z3).color(ri, gi, bi, ai).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, 1, 0).next();

        vc.vertex(mat, x3, y3, z3).color(ri, gi, bi, ai).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0).next();
        vc.vertex(mat, x2, y2, z2).color(ri, gi, bi, ai).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0).next();
        vc.vertex(mat, x1, y1, z1).color(ri, gi, bi, ai).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0).next();
        vc.vertex(mat, x0, y0, z0).color(ri, gi, bi, ai).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(0, -1, 0).next();
    }

    private static void drawFlatRing(VertexConsumer vc, Matrix4f mat, float rIn, float rOut, int segments,
                                     float r, float g, float b, float a) {
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segments);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segments);
            float c0 = MathHelper.cos(a0), s0 = MathHelper.sin(a0);
            float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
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
            float x0 = MathHelper.cos(a0) * radius;
            float z0 = MathHelper.sin(a0) * radius;
            float x1 = MathHelper.cos(a1) * radius;
            float z1 = MathHelper.sin(a1) * radius;
            drawFlatRibbon(vc, mat, x0, z0, x1, z1, thickness, r, g, b, a);
        }
    }

    private static void drawFlatRibbon(VertexConsumer vc, Matrix4f mat, float x0, float z0, float x1, float z1,
                                       float halfWidth, float r, float g, float b, float a) {
        float dx = x1 - x0;
        float dz = z1 - z0;
        float len = MathHelper.sqrt(dx * dx + dz * dz);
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
            float x0 = MathHelper.cos(a0) * radius, z0 = MathHelper.sin(a0) * radius;
            float x1 = MathHelper.cos(a1) * radius, z1 = MathHelper.sin(a1) * radius;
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
    public static void drawPointToPointBeam(MatrixStack matrices, VertexConsumerProvider consumers,
                                            float x0, float y0, float z0,
                                            float x1, float y1, float z1,
                                            float radius, float alpha, boolean crimsonEdge) {
        if (alpha <= 0.01f || radius <= 0.005f) return;
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLightning());
        Matrix4f mat = matrices.peek().getPositionMatrix();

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
    }

    /**
     * 在当前原点绘制一颗极其明亮耀眼的 3D 星星（炽白光核 + 立体巨型十字/八芒星芒 + 圣光外晕）。
     */
    public static void drawBrightStar(MatrixStack matrices, VertexConsumerProvider consumers,
                                      float coreRadius, float rayLen, float timeSeconds, float alpha) {
        if (alpha <= 0.01f) return;
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLightning());
        Matrix4f mat = matrices.peek().getPositionMatrix();

        float pulse = 1.0f + 0.14f * MathHelper.sin(timeSeconds * 8.0f);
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
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).next();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).next();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).next();
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).next();

        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).next();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).next();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).next();
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).next();
    }
}
