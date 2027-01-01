package com.othinus.gungnir.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * 终极大招通用高级特效库：
 * - 发光描边的「咒文/符文文字环」（每个体系使用各自的真实咒文）；
 * - 带外晕辉光的多层圆环、刻度表盘、{n/k} 星形多边形；
 * - 扩散冲击波（地面光环 + 渐隐光墙）与爆发光球。
 * 每个体系通过 {@link Style} 定义专属配色、咒文与几何图形，确保视觉差异化。
 */
public final class UltimateFx {

    private static final ResourceLocation WHITE_TEX = new ResourceLocation("minecraft", "textures/misc/white.png");

    private UltimateFx() {}

    /**
     * 体系风格：主色/副色（RGB）、外圈咒文、内圈咒文、星形角数 n 与跳跃 k。
     */
    public record Style(int primary, int secondary, String outerText, String innerText, int starPoints, int starSkip) {}

    /** 北欧：冰蓝银白 + 古弗萨克卢恩字母 + 九界 {9/4} */
    public static final Style NORSE = new Style(0x8FE3FF, 0xF2FBFF,
            "ᚠᚢᚦᚨᚱᚲᚷᚹ ᚺᚾᛁᛃᛇᛈᛉᛊ ᛏᛒᛖᛗᛚᛜᛞᛟ ",
            "YGGDRASIL ✦ GUNGNIR ✦ VALHALLA ✦ ", 9, 4);
    /** 十字教：圣金白 + 拉丁语赞美诗 + 十二使徒 {12/5} */
    public static final Style CHRISTIAN = new Style(0xFFD86B, 0xFFFBEA,
            "GLORIA IN EXCELSIS DEO ✠ ET IN TERRA PAX ✠ ",
            "STELLA BETHLEHEM ✠ HOLY RIGHT ✠ ", 12, 5);
    /** 黄金黎明：流金紫 + 卡巴拉神名 + 六芒星 {6/2} */
    public static final Style GOLDEN = new Style(0xFFC94A, 0xC79BFF,
            "ARARITA ✦ YHVH ✦ ADONAI ✦ EHEIEH ✦ AGLA ✦ ",
            "BLYTHE ROAD ✦ 10=1 ✦ ", 6, 2);
    /** 泰勒玛（亚雷斯塔）：紫青 + 《法之书》 + 巴比伦七芒星 {7/3} */
    public static final Style THELEMA = new Style(0xB77CFF, 0x7CF5FF,
            "DO WHAT THOU WILT SHALL BE THE WHOLE OF THE LAW ✦ 93 ✦ ",
            "LOVE IS THE LAW ✦ LOVE UNDER WILL ✦ ", 7, 3);
    /** 蔷薇十字：蔷薇红金 + CRC 壓墓铭文 + 五瓣蔷薇 {5/2} */
    public static final Style ROSE = new Style(0xFF5C8A, 0xFFD27A,
            "POST CXX ANNOS PATEBO ✦ IGNE NATURA RENOVATUR INTEGRA ✦ ",
            "I.N.R.I. ✦ ROSAE CRUCIS ✦ ", 5, 2);
    /** 冥河女神：冰蓝白 + 希腊文 + {10/3} */
    public static final Style STYX = new Style(0x8CD8FF, 0xF0FAFF,
            "ΠΕΡΣΕΦΟΝΗ ✦ ΚΟΡΗ ✦ ΣΤΥΞ ✦ ΑΙΔΗΣ ✦ ",
            "PROSERPINA ✦ ", 10, 3);
    /** 春之女神：翠绿绯红 + 希腊文 + {10/3} */
    public static final Style SPRING = new Style(0x5CF08F, 0xFF7A9A,
            "ΠΕΡΣΕΦΟΝΗ ✦ ΔΗΜΗΤΗΡ ✦ ΚΟΡΗ ✦ ",
            "PROSERPINA ✦ ", 10, 3);
    /** 埃及：金 + 尼罗青 + 安卡十字 + 金字塔三角 {4/1} */
    public static final Style EGYPTIAN = new Style(0xFFCF5A, 0x3FE0F0,
            "☥ NEBET-HUT ☥ NEPHTHYS ☥ TEARS OF THE NILE ☥ ",
            "☥ KA ☥ BA ☥ AKH ☥ ", 4, 1);
    /** 以诺（科隆尊）：绯红金 + 全三十重天 Aethyr + 七芒星 {7/2} */
    public static final Style ENOCHIAN = new Style(0xFF4A3A, 0xFFD45E,
            "LIL ARN ZOM PAZ LIT MAZ DEO ZID ZIP ZAX ICH LOE ZIM UTA OXO LEA TAN ZEN POP KHR ASP LIN TOR NIA VTI DES ZAA BAG RII TEX ",
            "CORONZON ✦ 333 ✦ ", 7, 2);
    /** 阿蒂迦梨迦：血红漆黑 + 第十一字母 K → 十一芒星 {11/4} */
    public static final Style CRIMSON = new Style(0xE01434, 0x5A0A14,
            "ADIKALIKA ✦ KALI ✦ MAHAKALI ✦ CRIMSON SNOW ✦ ",
            "K ✦ XI ✦ ", 11, 4);
    /** 中国道教（娘娘）：翡翠青玉 + 仙金 + 先天八卦真言 + 八卦星 {8/3} */
    public static final Style TAOIST = new Style(0x2EE59D, 0xFFE066,
            "☰乾 ☱兑 ☲离 ☳震 ☴巽 ☵坎 ☶艮 ☷坤 ✦ 道生一 一生二 二生三 三生万物 ✦ ",
            "☯ 尸解仙 ✦ 宝貝 ✦ 位相 ☯ ", 8, 3);

    // ===================== 组合图案 =====================

    /**
     * 完整的分层咒文大阵（水平，位于当前矩阵原点的 XZ 平面）：
     * 外辉光环 → 断续星盘弧段 → 外圈咒文（顺转）→ 刻度表盘 → 中环（逆转）→ 星形 {n/k}
     * → 3D 菱晶节点 → 轻盈上升结界光丝 → 内圈咒文（逆转）→ 内辉光环 → 独立加法霓虹辉光 Pass。
     */
    public static void drawSigilArray(PoseStack matrices, MultiBufferSource vcp, Style s,
                                      float radius, float timeSec, float alpha) {
        if (radius < 0.6f || alpha <= 0.02f) return;
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());

        matrices.pushPose();
        // 外辉光环（静止）
        drawGlowRing(matrices, vcp, 0.0f, radius, radius * 0.022f + 0.12f, p[0], p[1], p[2], alpha);
        drawGlowRing(matrices, vcp, 0.0f, radius * 0.83f, radius * 0.012f + 0.08f, q[0], q[1], q[2], alpha * 0.85f);

        // 外缘双层交错旋转断续星盘弧段（如精密魔导星象仪）
        drawConcentricArcs(matrices, vcp, 0.015f, radius * 1.07f, radius * 0.016f + 0.07f,
                Math.max(4, s.starPoints()), 0.56f, timeSec * 0.30f, p[0], p[1], p[2], alpha * 0.82f);
        drawConcentricArcs(matrices, vcp, 0.022f, radius * 1.03f, radius * 0.009f + 0.045f,
                Math.max(3, s.starPoints() / 2 + 2), 0.38f, -timeSec * 0.48f, q[0], q[1], q[2], alpha * 0.72f);

        // 刻度表盘（与中环同步逆转）
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotation(-timeSec * 0.35f));
        drawTickDial(matrices, vcp, radius * 0.80f, radius * 0.74f, 72, radius * 0.006f + 0.04f, q[0], q[1], q[2], alpha * 0.75f);
        drawGlowRing(matrices, vcp, 0.01f, radius * 0.70f, radius * 0.010f + 0.07f, p[0], p[1], p[2], alpha * 0.9f);
        matrices.popPose();

        // 星形多边形（主体系几何）
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotation(timeSec * 0.5f));
        drawStarPolygon(matrices, vcp, radius * 0.70f, s.starPoints(), s.starSkip(), radius * 0.010f + 0.07f,
                p[0], p[1], p[2], alpha * 0.95f);
        drawStarPolygon(matrices, vcp, radius * 0.70f, s.starPoints(), 1, radius * 0.006f + 0.05f,
                q[0], q[1], q[2], alpha * 0.6f);
        // 星形顶点处的 3D 悬浮八面体菱晶节点
        drawOrbitNodes(matrices, vcp, 0.25f + radius * 0.03f, radius * 0.70f, s.starPoints(),
                Math.max(0.14f, radius * 0.022f), timeSec, q[0], q[1], q[2], alpha * 0.92f);
        matrices.popPose();

        // 内辉光环
        drawGlowRing(matrices, vcp, 0.02f, radius * 0.30f, radius * 0.010f + 0.06f, p[0], p[1], p[2], alpha);
        drawGlowRing(matrices, vcp, 0.02f, radius * 0.42f, radius * 0.006f + 0.04f, q[0], q[1], q[2], alpha * 0.7f);

        // 轻盈上升结界光丝（半径 >= 6 时启用，增强空间纵深且通透不遮挡视野）
        if (radius >= 6.0f) {
            float pillarH = Math.min(11.0f, radius * 0.38f + 1.8f);
            drawRisingRunicPillars(matrices, vcp, radius * 0.96f, pillarH,
                    Math.max(6, Math.min(16, s.starPoints() + 2)), timeSec, p[0], p[1], p[2], alpha * 0.58f);
        }

        // === 「特效增强」专属超规格多层立体投影 ===
        boolean enhanced = VfxConfig.isEnhanced();
        if (enhanced) {
            // 抬升 +0.42 格的全息半透明逆转星形投影
            matrices.pushPose();
            matrices.translate(0.0, 0.42, 0.0);
            matrices.mulPose(Axis.YP.rotation(-timeSec * 0.32f));
            drawStarPolygon(matrices, vcp, radius * 0.84f, s.starPoints(), s.starSkip(), radius * 0.008f + 0.055f,
                    q[0], q[1], q[2], alpha * 0.62f);
            drawConcentricArcs(matrices, vcp, 0.01f, radius * 0.90f, radius * 0.010f + 0.045f,
                    Math.max(4, s.starPoints()), 0.44f, timeSec * 0.55f, p[0], p[1], p[2], alpha * 0.68f);
            matrices.popPose();

            // 半径 >= 8 时构筑立体符文结界穹顶笼
            if (radius >= 8.0f) {
                drawFloatingRuneCage(matrices, vcp, s, radius * 0.98f,
                        Math.min(14.0f, radius * 0.45f + 2.5f), timeSec, alpha * 0.68f);
            }
        }

        // 外圈与内圈咒文（Font Pass 集中绘制，避免与几何 Buffer 交错）
        drawTextRing(matrices, vcp, s.outerText(), radius * 0.915f, 0.03f, timeSec * 0.18f,
                s.secondary(), s.primary(), radius * 0.0105f + 0.025f, alpha, true);
        drawTextRing(matrices, vcp, s.innerText(), radius * 0.36f, 0.04f, -timeSec * 0.42f,
                s.secondary(), s.primary(), radius * 0.0045f + 0.016f, alpha, true);

        // 独立末尾 Pass：真·加法霓虹辉光环（RenderType.lightning），赋予通透的动漫魔术发光质感
        if (enhanced) {
            drawArcaneLightningRing(matrices, vcp, 0.06f, radius * 0.99f,
                    Math.max(6, Math.min(12, s.starPoints() + 2)), timeSec, p[0], p[1], p[2], alpha * 0.88f);
            drawStarFlareNodes(matrices, vcp, 0.25f + radius * 0.03f, radius * 0.70f,
                    s.starPoints(), Math.max(0.45f, radius * 0.075f), timeSec, q[0], q[1], q[2], alpha * 0.92f);
        }

        VertexConsumer addVc = vcp.getBuffer(RenderType.lightning());
        float addPulse = 0.78f + 0.22f * (float) Math.sin(timeSec * 3.8f);
        Matrix4f rootMat = matrices.last().pose();
        addGlowRing(addVc, rootMat, 0.03f, radius * 1.02f, radius * 0.036f + 0.16f, p[0], p[1], p[2], alpha * 0.42f * addPulse);
        addGlowRing(addVc, rootMat, 0.035f, radius * 0.70f, radius * 0.026f + 0.11f, q[0], q[1], q[2], alpha * 0.36f * addPulse);
        addGlowRing(addVc, rootMat, 0.04f, radius * 0.30f, radius * 0.024f + 0.09f, p[0], p[1], p[2], alpha * 0.46f * addPulse);
        addGlowRing(addVc, rootMat, 0.045f, radius * 0.14f, radius * 0.020f + 0.07f, 1.0f, 1.0f, 1.0f, alpha * 0.40f * addPulse);
        if (enhanced) {
            // 增强宽柔霓虹外晕 + 白热脉冲核环
            addGlowRing(addVc, rootMat, 0.05f, radius * 1.12f, radius * 0.068f + 0.26f, p[0], p[1], p[2], alpha * 0.36f * addPulse);
            addGlowRing(addVc, rootMat, 0.055f, radius * 1.00f, radius * 0.018f + 0.08f, 1.0f, 1.0f, 1.0f, alpha * 0.56f * addPulse);
            addGlowRing(addVc, rootMat, 0.055f, radius * 0.52f, radius * 0.042f + 0.14f, q[0], q[1], q[2], alpha * 0.34f * addPulse);
        }

        matrices.popPose();
    }

    /**
     * 在给定进度 progress (0~1) 绘制一次扩散冲击波：
     * 双层延迟地面辉光环 + 向上渐隐光墙 + 爆发光球 + 倾斜交叉加法冲击星环 + 放射流光射线。
     */
    public static void drawShockwave(PoseStack matrices, MultiBufferSource vcp, Style s,
                                     float progress, float maxRadius, float alpha) {
        if (progress < 0.0f || progress > 1.0f || alpha <= 0.02f) return;
        float eased = 1.0f - (1.0f - progress) * (1.0f - progress) * (1.0f - progress);
        float r = 1.5f + eased * maxRadius;
        float fade = alpha * (1.0f - progress);
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());

        // Pass 1：BeaconBeam 地面冲击环、延迟副波前、渐隐光墙与爆心光球
        drawGlowRing(matrices, vcp, 0.15f, r, 0.6f + maxRadius * 0.04f * (1.0f - progress), p[0], p[1], p[2], fade);
        drawGlowRing(matrices, vcp, 0.25f, r * 0.82f, 0.3f + maxRadius * 0.02f, q[0], q[1], q[2], fade * 0.8f);
        drawWall(matrices, vcp, r, 2.0f + maxRadius * 0.18f * (1.0f - progress), p[0], p[1], p[2], fade * 0.55f);

        // 延迟副波前
        if (progress > 0.16f) {
            float p2 = (progress - 0.16f) / 0.84f;
            float e2 = 1.0f - (1.0f - p2) * (1.0f - p2);
            float r2 = 1.2f + e2 * maxRadius * 0.90f;
            float fade2 = alpha * (1.0f - p2) * 0.78f;
            drawGlowRing(matrices, vcp, 0.30f, r2, 0.35f + maxRadius * 0.025f * (1.0f - p2), q[0], q[1], q[2], fade2);
            drawWall(matrices, vcp, r2, 1.4f + maxRadius * 0.12f * (1.0f - p2), q[0], q[1], q[2], fade2 * 0.42f);
        }

        if (progress < 0.45f) {
            float bp = progress / 0.45f;
            float ba = alpha * (1.0f - bp) * (1.0f - bp);
            drawSphere(matrices, vcp, 1.0f + bp * maxRadius * 0.35f, q[0], q[1], q[2], ba * 0.6f);
            drawSphere(matrices, vcp, 0.6f + bp * maxRadius * 0.20f, 1.0f, 1.0f, 1.0f, ba * 0.75f);
        }

        boolean enhanced = VfxConfig.isEnhanced();
        if (enhanced) {
            drawChromaticShockDome(matrices, vcp, s, progress, maxRadius * 0.85f, alpha * 0.72f);
        }

        // Pass 2：独立 Lightning 加法混合 —— 倾斜交叉高速扩张冲击星环 + 放射流光射线
        VertexConsumer addVc = vcp.getBuffer(RenderType.lightning());
        float ringW = 0.35f + maxRadius * 0.028f * (1.0f - progress);
        matrices.pushPose();
        matrices.translate(0.0, 0.8 + eased * maxRadius * 0.10f, 0.0);

        matrices.pushPose();
        matrices.mulPose(Axis.XP.rotationDegrees(22.0f + progress * 14.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(18.0f));
        addGlowRing(addVc, matrices.last().pose(), 0.0f, r * 0.92f, ringW, p[0], p[1], p[2], fade * 0.72f);
        matrices.popPose();

        matrices.pushPose();
        matrices.mulPose(Axis.XP.rotationDegrees(-24.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(-20.0f - progress * 16.0f));
        addGlowRing(addVc, matrices.last().pose(), 0.0f, r * 0.86f, ringW * 0.85f, q[0], q[1], q[2], fade * 0.65f);
        matrices.popPose();

        if (enhanced) {
            // 第三道高速竖直纵轴冲击星环
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(progress * 90.0f));
            matrices.mulPose(Axis.ZP.rotationDegrees(90.0f));
            addGlowRing(addVc, matrices.last().pose(), 0.0f, r * 0.76f, ringW * 0.78f, 1.0f, 1.0f, 1.0f, fade * 0.58f);
            matrices.popPose();
        }

        // 前 50% 进度迸发放射状流光射线（增强模式翻倍为 24 道并带高低仰角交错）
        if (progress < 0.50f) {
            float rp = progress / 0.50f;
            float rayFade = alpha * (1.0f - rp) * 0.88f;
            Matrix4f rm = matrices.last().pose();
            int rays = enhanced ? 24 : 12;
            float innerR = r * 0.28f;
            float outerR = r * (1.05f + (1.0f - rp) * (enhanced ? 0.34f : 0.22f));
            float hw = 0.16f + maxRadius * 0.012f * (1.0f - rp);
            for (int i = 0; i < rays; i++) {
                double ang = i * Math.PI * 2.0 / rays + 0.18;
                float cx = (float) Math.cos(ang), cz = (float) Math.sin(ang);
                float nx = -cz * hw, nz = cx * hw;
                float x0 = cx * innerR, z0 = cz * innerR;
                float x1 = cx * outerR, z1 = cz * outerR;
                float yTip = enhanced ? (0.6f + (i % 3) * (maxRadius * 0.08f) * (1.0f - rp * 0.5f)) : 0.6f;
                float rr = (i % 2 == 0) ? p[0] : q[0];
                float gg = (i % 2 == 0) ? p[1] : q[1];
                float bb = (i % 2 == 0) ? p[2] : q[2];
                addQuad(addVc, rm, x0 - nx, 0.2f, z0 - nz, x0 + nx, 0.2f, z0 + nz,
                        x1 + nx * 0.25f, yTip, z1 + nz * 0.25f, x1 - nx * 0.25f, yTip, z1 - nz * 0.25f,
                        rr, gg, bb, rayFade, 0.0f);
            }
        }
        matrices.popPose();
    }

    // ===================== 新增高级 3D 神秘学图元 =====================

    /** 断续星盘弧段（严格双面绕序，beaconBeam 实辉层）。 */
    public static void drawConcentricArcs(PoseStack matrices, MultiBufferSource vcp, float y, float radius,
                                          float width, int arcCount, float arcFraction, float rotRad,
                                          float r, float g, float b, float a) {
        if (radius <= 0.1f || arcCount <= 0 || a <= 0.01f) return;
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int ri = c(r), gi = c(g), bi = c(b), ai = c(a);
        float inR = Math.max(0.02f, radius - width);
        float step = (float) (Math.PI * 2.0 / arcCount);
        float span = step * Math.max(0.08f, Math.min(0.95f, arcFraction));
        int subSegs = Math.max(5, Math.min(18, (int) (radius * span * 2.2f)));

        for (int i = 0; i < arcCount; i++) {
            float startA = rotRad + i * step;
            for (int j = 0; j < subSegs; j++) {
                float a0 = startA + span * (j / (float) subSegs);
                float a1 = startA + span * ((j + 1) / (float) subSegs);
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                quad2(vc, mat, c0 * radius, y, s0 * radius, c1 * radius, y, s1 * radius,
                        c1 * inR, y, s1 * inR, c0 * inR, y, s0 * inR, ri, gi, bi, ai, ai);
                quad2(vc, mat, c1 * radius, y, s1 * radius, c0 * radius, y, s0 * radius,
                        c0 * inR, y, s0 * inR, c1 * inR, y, s1 * inR, ri, gi, bi, ai, ai);
            }
        }
    }

    /** 沿圆周分布的 3D 悬浮八面体菱晶节点 + 迷你脉冲环。 */
    public static void drawOrbitNodes(PoseStack matrices, MultiBufferSource vcp, float y, float radius,
                                      int count, float nodeSize, float timeSec,
                                      float r, float g, float b, float a) {
        if (radius <= 0.1f || count <= 0 || nodeSize <= 0.01f || a <= 0.01f) return;
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int ri = c(r), gi = c(g), bi = c(b), ai = c(a), aw = c(Math.min(1.0f, a * 0.95f));
        for (int i = 0; i < count; i++) {
            double ang = -Math.PI / 2.0 + i * Math.PI * 2.0 / count;
            float nx = (float) Math.cos(ang) * radius;
            float nz = (float) Math.sin(ang) * radius;
            float bob = (float) Math.sin(timeSec * 3.4f + i * 1.15f) * nodeSize * 0.85f;
            float pulse = 0.88f + 0.18f * (float) Math.sin(timeSec * 5.0f + i * 0.9f);
            float hs = nodeSize * pulse;
            float hh = hs * 1.55f;

            matrices.pushPose();
            matrices.translate(nx, y + bob, nz);
            matrices.mulPose(Axis.YP.rotation(timeSec * 2.1f + i * 0.8f));
            Matrix4f nm = matrices.last().pose();

            // 八面体 8 个三角面（用退化四边形双面绘制）
            float[][] ringV = {{hs, 0, 0}, {0, 0, hs}, {-hs, 0, 0}, {0, 0, -hs}};
            for (int k = 0; k < 4; k++) {
                float[] v0 = ringV[k];
                float[] v1 = ringV[(k + 1) % 4];
                quad2(vc, nm, v0[0], 0, v0[2], v1[0], 0, v1[2], 0, hh, 0, 0, hh, 0, ri, gi, bi, ai, aw);
                quad2(vc, nm, v1[0], 0, v1[2], v0[0], 0, v0[2], 0, hh, 0, 0, hh, 0, ri, gi, bi, ai, aw);
                quad2(vc, nm, v1[0], 0, v1[2], v0[0], 0, v0[2], 0, -hh, 0, 0, -hh, 0, ri, gi, bi, ai, ai);
                quad2(vc, nm, v0[0], 0, v0[2], v1[0], 0, v1[2], 0, -hh, 0, 0, -hh, 0, ri, gi, bi, ai, ai);
            }
            // 迷你水平脉冲环
            float miniR = hs * (1.7f + 0.45f * ((timeSec * 1.6f + i * 0.37f) % 1.0f));
            float miniA = a * (1.0f - ((timeSec * 1.6f + i * 0.37f) % 1.0f)) * 0.8f;
            int ma = c(miniA);
            if (ma > 6) {
                int mSeg = 12;
                float mIn = Math.max(0.02f, miniR - hs * 0.22f);
                for (int s = 0; s < mSeg; s++) {
                    double a0 = s * Math.PI * 2.0 / mSeg, a1 = (s + 1) * Math.PI * 2.0 / mSeg;
                    float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                    float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                    quad2(vc, nm, c0 * miniR, 0, s0 * miniR, c1 * miniR, 0, s1 * miniR,
                            c1 * mIn, 0, s1 * mIn, c0 * mIn, 0, s0 * mIn, ri, gi, bi, ma, ma);
                    quad2(vc, nm, c1 * miniR, 0, s1 * miniR, c0 * miniR, 0, s0 * miniR,
                            c0 * mIn, 0, s0 * mIn, c1 * mIn, 0, s1 * mIn, ri, gi, bi, ma, ma);
                }
            }
            matrices.popPose();
        }
    }

    /** 沿大阵边缘缓慢上升循环的轻盈发光能量丝带与微光菱点（赋予空间结界纵深但不遮挡视野）。 */
    public static void drawRisingRunicPillars(PoseStack matrices, MultiBufferSource vcp, float radius,
                                              float height, int count, float timeSec,
                                              float r, float g, float b, float a) {
        if (radius <= 0.2f || height <= 0.2f || count <= 0 || a <= 0.01f) return;
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        Matrix4f mat = matrices.last().pose();
        int ri = c(r), gi = c(g), bi = c(b);
        float ribbonHalfW = Math.max(0.04f, Math.min(0.14f, radius * 0.008f));

        for (int i = 0; i < count; i++) {
            float cycle = (timeSec * 0.42f + i * 0.618f) % 1.0f;
            double ang = i * Math.PI * 2.0 / count + timeSec * 0.14f;
            float cx = (float) Math.cos(ang) * radius;
            float cz = (float) Math.sin(ang) * radius;
            float tx = -(float) Math.sin(ang) * ribbonHalfW;
            float tz = (float) Math.cos(ang) * ribbonHalfW;
            float y0 = cycle * height * 0.68f;
            float y1 = y0 + height * 0.34f;
            float fade = (float) Math.sin(cycle * Math.PI) * a;
            int aTop = 0;
            int aBot = c(fade * 0.85f);
            if (aBot <= 4) continue;

            // 交叉双面细长光丝
            quad2(vc, mat, cx - tx, y0, cz - tz, cx + tx, y0, cz + tz,
                    cx + tx, y1, cz + tz, cx - tx, y1, cz - tz, ri, gi, bi, aBot, aTop);
            quad2(vc, mat, cx + tx, y0, cz + tz, cx - tx, y0, cz - tz,
                    cx - tx, y1, cz - tz, cx + tx, y1, cz + tz, ri, gi, bi, aBot, aTop);
            // 丝带底端微光菱点
            float ds = ribbonHalfW * 1.9f;
            int aDot = c(Math.min(1.0f, fade * 1.1f));
            quad2(vc, mat, cx - ds, y0, cz, cx, y0 + ds * 1.6f, cz,
                    cx + ds, y0, cz, cx, y0 - ds * 1.6f, cz, 255, 255, 255, aDot, aDot);
            quad2(vc, mat, cx, y0 - ds * 1.6f, cz, cx + ds, y0, cz,
                    cx, y0 + ds * 1.6f, cz, cx - ds, y0, cz, 255, 255, 255, aDot, aDot);
        }
    }

    /** 三轴错位旋转的立体星盘陀螺仪（高空星体 / 奇点 / 正二十面体聚能专用）。 */
    public static void drawAstrolabeRings(PoseStack matrices, MultiBufferSource vcp, Style s,
                                          float radius, float timeSec, float alpha) {
        if (radius <= 0.3f || alpha <= 0.02f) return;
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());
        float w = Math.max(0.08f, radius * 0.028f);

        // 轴 1：主星盘环 + 断弧 + 4 颗菱晶节点
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(timeSec * 36.0f));
        matrices.mulPose(Axis.XP.rotationDegrees(28.0f + timeSec * 14.0f));
        drawGlowRing(matrices, vcp, 0.0f, radius, w, p[0], p[1], p[2], alpha * 0.92f);
        drawConcentricArcs(matrices, vcp, 0.02f, radius * 1.10f, w * 0.72f, 6, 0.48f, timeSec * 0.9f, q[0], q[1], q[2], alpha * 0.85f);
        drawOrbitNodes(matrices, vcp, 0.0f, radius, 4, Math.max(0.14f, radius * 0.045f), timeSec, q[0], q[1], q[2], alpha * 0.90f);
        matrices.popPose();

        // 轴 2：副正交倾斜星盘环
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(-timeSec * 48.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(54.0f - timeSec * 18.0f));
        drawGlowRing(matrices, vcp, 0.0f, radius * 0.82f, w * 0.82f, q[0], q[1], q[2], alpha * 0.86f);
        drawConcentricArcs(matrices, vcp, 0.02f, radius * 0.90f, w * 0.55f, 4, 0.55f, -timeSec * 1.2f, p[0], p[1], p[2], alpha * 0.78f);
        matrices.popPose();

        // 轴 3：内芯高速陀螺环
        matrices.pushPose();
        matrices.mulPose(Axis.XP.rotationDegrees(72.0f + timeSec * 65.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(timeSec * 42.0f));
        drawGlowRing(matrices, vcp, 0.0f, radius * 0.62f, w * 0.65f, p[0], p[1], p[2], alpha * 0.90f);
        matrices.popPose();

        // 独立加法霓虹高光 Pass
        VertexConsumer addVc = vcp.getBuffer(RenderType.lightning());
        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(timeSec * 36.0f));
        matrices.mulPose(Axis.XP.rotationDegrees(28.0f + timeSec * 14.0f));
        addGlowRing(addVc, matrices.last().pose(), 0.0f, radius, w * 2.4f, p[0], p[1], p[2], alpha * 0.35f);
        matrices.popPose();
    }

    /** 向心螺旋坍缩能量流（用于大爆炸奇点等聚能坍缩演出）。 */
    public static void drawVortexStreams(PoseStack matrices, MultiBufferSource vcp, Style s,
                                         float radius, float timeSec, float progress, float alpha) {
        if (radius <= 0.4f || alpha <= 0.02f) return;
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());
        VertexConsumer vc = vcp.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();
        int strands = 8;
        int steps = 16;
        float pull = 0.75f + progress * 0.85f;
        float hwBase = Math.max(0.08f, radius * 0.022f);

        for (int i = 0; i < strands; i++) {
            double baseAng = i * Math.PI * 2.0 / strands + timeSec * (1.8f + progress * 2.6f);
            float elevSign = (i % 2 == 0) ? 1.0f : -1.0f;
            float cr = (i % 2 == 0) ? p[0] : q[0];
            float cg = (i % 2 == 0) ? p[1] : q[1];
            float cb = (i % 2 == 0) ? p[2] : q[2];

            float px = 0, py = 0, pz = 0;
            for (int k = 0; k <= steps; k++) {
                float u = k / (float) steps; // 0 = 外缘 -> 1 = 中心奇点
                float rad = radius * (1.0f - u * 0.94f);
                double ang = baseAng + u * Math.PI * 2.2 * pull;
                float x = (float) Math.cos(ang) * rad;
                float z = (float) Math.sin(ang) * rad;
                float y = elevSign * (1.0f - u) * radius * 0.28f * (float) Math.sin(u * Math.PI + i * 0.5);
                if (k > 0) {
                    float aSeg = alpha * (float) Math.sin(u * Math.PI) * 0.85f;
                    float hw = hwBase * (0.45f + u * 0.95f);
                    addQuad(vc, mat, px, py - hw, pz, px, py + hw, pz, x, y + hw, z, x, y - hw, z, cr, cg, cb, aSeg, aSeg);
                    addQuad(vc, mat, px - hw, py, pz, px + hw, py, pz, x + hw, y, z, x - hw, y, z, cr, cg, cb, aSeg, aSeg);
                }
                px = x; py = y; pz = z;
            }
        }
    }

    // ===================== 基础图元 =====================

    /**
     * 沿圆周排列的霓虹辉光文字环（水平平铺，双面可见，高性能双层发光渲染）。
     */
    public static void drawTextRing(PoseStack matrices, MultiBufferSource vcp, String text,
                                    float radius, float y, float rotation,
                                    int color, int glowColor, float scale, float alpha, boolean repeatToFill) {
        if (alpha < 0.05f || radius < 0.5f || text.isEmpty()) return;
        Font tr = Minecraft.getInstance().font;
        int a = Math.max(8, Math.min(255, (int) (alpha * 255)));
        int aGlow = Math.max(6, Math.min(255, (int) (alpha * 135)));
        int fg = (a << 24) | (color & 0xFFFFFF);
        int gl = (aGlow << 24) | (glowColor & 0xFFFFFF);

        // 控制单环字符上限（<=64），既保证每个符文/字母清晰锐利，又确保多阵同屏满帧流畅
        float charAdvance = 8.2f * scale;
        int capacity = Math.max(12, Math.min(64, (int) ((Math.PI * 2.0 * radius) / charAdvance)));
        StringBuilder sb = new StringBuilder();
        if (repeatToFill) {
            int[] cps = text.codePoints().toArray();
            for (int i = 0; i < capacity; i++) sb.appendCodePoint(cps[i % cps.length]);
        } else {
            sb.append(text);
        }
        int[] cps = sb.toString().codePoints().toArray();
        int n = cps.length;

        for (int i = 0; i < n; i++) {
            String ch = new String(Character.toChars(cps[i]));
            if (ch.equals(" ")) continue;
            float ang = rotation + (float) (i * Math.PI * 2.0 / n);
            float w = tr.width(ch);
            for (int face = 0; face < 2; face++) {
                matrices.pushPose();
                matrices.mulPose(Axis.YP.rotation(-ang));
                if (face == 0) {
                    matrices.translate(0.0, y, -radius);
                    matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
                } else {
                    // 仰视底面：使用正缩放 + Z 轴 180° 旋转，彻底修复负缩放导致的背面剔除消失 Bug
                    matrices.translate(0.0, y - 0.008, -radius);
                    matrices.mulPose(Axis.XP.rotationDegrees(-90.0f));
                    matrices.mulPose(Axis.ZP.rotationDegrees(180.0f));
                }

                // 底层微放大外晕字形
                matrices.pushPose();
                matrices.scale(scale * 1.22f, scale * 1.22f, scale * 1.22f);
                tr.drawInBatch(ch, -w / 2.0f, -4.0f, gl, false,
                        matrices.last().pose(), vcp, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                matrices.popPose();

                // 顶层高亮锐利符文核心
                matrices.scale(scale, scale, scale);
                tr.drawInBatch(ch, -w / 2.0f, -4.0f, fg, false,
                        matrices.last().pose(), vcp, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                matrices.popPose();
            }
        }
    }

    /** 带两层外晕的辉光圆环（核心亮环 + 宽散光晕）。 */
    public static void drawGlowRing(PoseStack matrices, MultiBufferSource vcp, float y, float radius,
                                    float width, float r, float g, float b, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        ring(matrices, vcp, y, radius + width * 0.5f, width, r, g, b, a * 0.95f, a * 0.95f);
        ring(matrices, vcp, y, radius + width * 2.2f, width * 1.7f, r, g, b, 0.0f, a * 0.35f);
        ring(matrices, vcp, y, radius - width * 0.5f, width * 1.7f, r, g, b, a * 0.35f, 0.0f);
        // 白热细芯
        ring(matrices, vcp, y + 0.005f, radius + width * 0.15f, width * 0.3f, 1.0f, 1.0f, 1.0f, a * 0.8f, a * 0.8f);
    }

    /** 径向刻度（每 6 个刻度加长一次）。 */
    public static void drawTickDial(PoseStack matrices, MultiBufferSource vcp, float outerR, float innerR,
                                    int count, float width, float r, float g, float b, float a) {
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int ri = c(r), gi = c(g), bi = c(b), ai = c(a);
        for (int i = 0; i < count; i++) {
            double ang = i * Math.PI * 2.0 / count;
            float in = (i % 6 == 0) ? innerR - (outerR - innerR) * 0.8f : innerR;
            float cx = (float) Math.cos(ang), cz = (float) Math.sin(ang);
            float px = -cz * width * 0.5f, pz = cx * width * 0.5f;
            float x0 = cx * in, z0 = cz * in, x1 = cx * outerR, z1 = cz * outerR;
            quad2(vc, mat, x0 - px, 0.02f, z0 - pz, x1 - px, 0.02f, z1 - pz, x1 + px, 0.02f, z1 + pz, x0 + px, 0.02f, z0 + pz,
                    ri, gi, bi, ai, ai);
            quad2(vc, mat, x0 + px, 0.02f, z0 + pz, x1 + px, 0.02f, z1 + pz, x1 - px, 0.02f, z1 - pz, x0 - px, 0.02f, z0 - pz,
                    ri, gi, bi, ai, ai);
        }
    }

    /** {n/k} 星形多边形（k=1 时为正多边形）。 */
    public static void drawStarPolygon(PoseStack matrices, MultiBufferSource vcp, float radius,
                                       int n, int k, float width, float r, float g, float b, float a) {
        if (n < 3 || a <= 0.01f) return;
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int ri = c(r), gi = c(g), bi = c(b), ai = c(a), aHalo = c(a * 0.3f);
        for (int i = 0; i < n; i++) {
            double a0 = -Math.PI / 2.0 + i * Math.PI * 2.0 / n;
            double a1 = -Math.PI / 2.0 + ((i + k) % n) * Math.PI * 2.0 / n;
            float x0 = (float) Math.cos(a0) * radius, z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;
            line(vc, mat, x0, z0, x1, z1, width, ri, gi, bi, ai, ai);
            line(vc, mat, x0, z0, x1, z1, width * 3.2f, ri, gi, bi, aHalo, aHalo);
        }
    }

    /** 从地面向上渐隐的圆柱光墙。 */
    public static void drawWall(PoseStack matrices, MultiBufferSource vcp, float radius, float height,
                                float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int segs = 64;
        int ri = c(r), gi = c(g), bi = c(b), ab = c(a);
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2.0 / segs, a1 = (i + 1) * Math.PI * 2.0 / segs;
            float x0 = (float) Math.cos(a0) * radius, z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;
            quad2(vc, mat, x0, 0, z0, x1, 0, z1, x1, height, z1, x0, height, z0, ri, gi, bi, ab, 0);
            quad2(vc, mat, x1, 0, z1, x0, 0, z0, x0, height, z0, x1, height, z1, ri, gi, bi, ab, 0);
        }
    }

    public static void drawSphere(PoseStack matrices, MultiBufferSource vcp, float radius,
                                  float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int lat = 10, lon = 20;
        int ri = c(r), gi = c(g), bi = c(b), ai = c(a);
        for (int i = 0; i < lat; i++) {
            double p0 = -Math.PI / 2 + i * Math.PI / lat, p1 = -Math.PI / 2 + (i + 1) * Math.PI / lat;
            float y0 = (float) Math.sin(p0) * radius, y1 = (float) Math.sin(p1) * radius;
            float r0 = (float) Math.cos(p0) * radius, r1 = (float) Math.cos(p1) * radius;
            for (int j = 0; j < lon; j++) {
                double t0 = j * Math.PI * 2 / lon, t1 = (j + 1) * Math.PI * 2 / lon;
                float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
                quad2(vc, mat, c0 * r0, y0, s0 * r0, c1 * r0, y0, s1 * r0, c1 * r1, y1, s1 * r1, c0 * r1, y1, s0 * r1, ri, gi, bi, ai, ai);
                quad2(vc, mat, c0 * r1, y1, s0 * r1, c1 * r1, y1, s1 * r1, c1 * r0, y0, s1 * r0, c0 * r0, y0, s0 * r0, ri, gi, bi, ai, ai);
            }
        }
    }

    // ===================== 内部工具 =====================

    /** 环形带：aOuter/aInner 分别为外边缘与内边缘透明度（用于柔和光晕渐变）。 */
    private static void ring(PoseStack matrices, MultiBufferSource vcp, float y, float outerR, float width,
                             float r, float g, float b, float aOuter, float aInner) {
        Matrix4f mat = matrices.last().pose();
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        int segs = Math.max(32, Math.min(128, (int) (outerR * 4)));
        float inR = Math.max(0.02f, outerR - width);
        int ri = c(r), gi = c(g), bi = c(b), ao = c(aOuter), ain = c(aInner);
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2.0 / segs, a1 = (i + 1) * Math.PI * 2.0 / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            quad2(vc, mat, c0 * outerR, y, s0 * outerR, c1 * outerR, y, s1 * outerR, c1 * inR, y, s1 * inR, c0 * inR, y, s0 * inR,
                    ri, gi, bi, ao, ain);
            quad2(vc, mat, c1 * outerR, y, s1 * outerR, c0 * outerR, y, s0 * outerR, c0 * inR, y, s0 * inR, c1 * inR, y, s1 * inR,
                    ri, gi, bi, ao, ain);
        }
    }

    private static void line(VertexConsumer vc, Matrix4f mat, float x0, float z0, float x1, float z1, float width,
                             int r, int g, int b, int a0, int a1) {
        float dx = x1 - x0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-3f) return;
        float nx = -dz / len * width * 0.5f, nz = dx / len * width * 0.5f;
        quad2(vc, mat, x0 - nx, 0.03f, z0 - nz, x1 - nx, 0.03f, z1 - nz, x1 + nx, 0.03f, z1 + nz, x0 + nx, 0.03f, z0 + nz, r, g, b, a0, a1);
        quad2(vc, mat, x0 + nx, 0.03f, z0 + nz, x1 + nx, 0.03f, z1 + nz, x1 - nx, 0.03f, z1 - nz, x0 - nx, 0.03f, z0 - nz, r, g, b, a1, a0);
    }

    /** 四边形：前两个顶点用 aA，后两个顶点用 aB。 */
    private static void quad2(VertexConsumer vc, Matrix4f m,
                              float x0, float y0, float z0, float x1, float y1, float z1,
                              float x2, float y2, float z2, float x3, float y3, float z3,
                              int r, int g, int b, int aA, int aB) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, aA).uv(0, 0).overlayCoords(0).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, aA).uv(1, 0).overlayCoords(0).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, aB).uv(1, 1).overlayCoords(0).uv2(0xF000F0).normal(0, 1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, aB).uv(0, 1).overlayCoords(0).uv2(0xF000F0).normal(0, 1, 0).endVertex();
    }

    /** 加法混合双面光环（专用于独立 lightning Pass）。 */
    private static void addGlowRing(VertexConsumer vc, Matrix4f mat, float y, float radius, float width,
                                    float r, float g, float b, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        int segs = Math.max(28, Math.min(96, (int) (radius * 3.2f)));
        float inR = Math.max(0.02f, radius - width);
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2.0 / segs, a1 = (i + 1) * Math.PI * 2.0 / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            addQuad(vc, mat, c0 * radius, y, s0 * radius, c1 * radius, y, s1 * radius,
                    c1 * inR, y, s1 * inR, c0 * inR, y, s0 * inR, r, g, b, a, a * 0.25f);
        }
    }

    /** 加法混合双面四边形（RenderType.lightning 专用）。 */
    private static void addQuad(VertexConsumer vc, Matrix4f m,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float x2, float y2, float z2, float x3, float y3, float z3,
                                float r, float g, float b, float aA, float aB) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, aA).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, aA).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, aB).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, aB).endVertex();

        vc.vertex(m, x3, y3, z3).color(r, g, b, aB).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, aB).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, aA).endVertex();
        vc.vertex(m, x0, y0, z0).color(r, g, b, aA).endVertex();
    }

    /** 立体符文结界穹顶笼：多条从外环拱起汇向高空冠冕环的发光弧拱 + 悬空光冠 + 加法外晕。 */
    public static void drawFloatingRuneCage(PoseStack matrices, MultiBufferSource vcp, Style s,
                                            float radius, float height, float timeSec, float alpha) {
        if (radius <= 0.5f || height <= 0.5f || alpha <= 0.02f) return;
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());
        int ribs = Math.max(6, Math.min(10, s.starPoints()));
        int segs = 12;
        float crownR = radius * 0.34f;
        float halfW = Math.max(0.08f, radius * 0.011f);
        int ri = c(p[0]), gi = c(p[1]), bi = c(p[2]);

        // Pass 1：BeaconBeam 绘制立体弧拱与顶部光冠
        drawGlowRing(matrices, vcp, height, crownR, halfW * 3.2f, q[0], q[1], q[2], alpha * 0.88f);
        drawConcentricArcs(matrices, vcp, height * 0.52f, radius * 0.78f, halfW * 2.2f,
                ribs, 0.42f, -timeSec * 0.45f, q[0], q[1], q[2], alpha * 0.65f);

        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        Matrix4f mat = matrices.last().pose();
        for (int i = 0; i < ribs; i++) {
            double ang = i * Math.PI * 2.0 / ribs + timeSec * 0.16f;
            float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
            float tx = -sa * halfW, tz = ca * halfW;

            float px = ca * radius, py = 0.08f, pz = sa * radius;
            for (int k = 1; k <= segs; k++) {
                float u = k / (float) segs;
                float rCur = radius + (crownR - radius) * (u * u);
                float yCur = height * (float) Math.sin(u * Math.PI * 0.5);
                float nx = ca * rCur, nz = sa * rCur;
                int a0 = c(alpha * (0.85f - (k - 1) / (float) segs * 0.25f));
                int a1 = c(alpha * (0.85f - u * 0.25f));
                quad2(vc, mat, px - tx, py, pz - tz, px + tx, py, pz + tz,
                        nx + tx, yCur, nz + tz, nx - tx, yCur, nz - tz, ri, gi, bi, a0, a1);
                quad2(vc, mat, px + tx, py, pz + tz, px - tx, py, pz - tz,
                        nx - tx, yCur, nz - tz, nx + tx, yCur, nz + tz, ri, gi, bi, a0, a1);
                px = nx; py = yCur; pz = nz;
            }
        }

        // Pass 2：独立 Lightning 加法外晕弧光
        VertexConsumer addVc = vcp.getBuffer(RenderType.lightning());
        Matrix4f addMat = matrices.last().pose();
        addGlowRing(addVc, addMat, height, crownR * 1.08f, halfW * 6.5f, q[0], q[1], q[2], alpha * 0.48f);
        float glowW = halfW * 2.4f;
        for (int i = 0; i < ribs; i++) {
            double ang = i * Math.PI * 2.0 / ribs + timeSec * 0.16f;
            float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
            float tx = -sa * glowW, tz = ca * glowW;
            float px = ca * radius, py = 0.08f, pz = sa * radius;
            for (int k = 1; k <= 8; k++) {
                float u = k / 8.0f;
                float rCur = radius + (crownR - radius) * (u * u);
                float yCur = height * (float) Math.sin(u * Math.PI * 0.5);
                float nx = ca * rCur, nz = sa * rCur;
                float aSeg = alpha * 0.34f * (1.0f - u * 0.2f);
                addQuad(addVc, addMat, px - tx, py, pz - tz, px + tx, py, pz + tz,
                        nx + tx, yCur, nz + tz, nx - tx, yCur, nz - tz, p[0], p[1], p[2], aSeg, aSeg);
                px = nx; py = yCur; pz = nz;
            }
        }
    }

    /** 沿圆周跃动的锯齿高压魔术闪电环（RenderType.lightning 专用）。 */
    public static void drawArcaneLightningRing(PoseStack matrices, MultiBufferSource vcp, float y,
                                               float radius, int bolts, float timeSec,
                                               float r, float g, float b, float a) {
        if (radius <= 0.2f || bolts <= 0 || a <= 0.02f) return;
        VertexConsumer vc = vcp.getBuffer(RenderType.lightning());
        Matrix4f mat = matrices.last().pose();
        float span = (float) (Math.PI * 2.0 / bolts);
        int steps = 5;
        float wOuter = Math.max(0.10f, radius * 0.018f);
        float wCore = wOuter * 0.38f;
        int tickSeed = (int) (timeSec * 12.0f);

        for (int i = 0; i < bolts; i++) {
            float flicker = 0.55f + 0.45f * (float) Math.sin(timeSec * 18.0f + i * 2.7f);
            if (flicker < 0.35f) continue;
            float aStart = i * span + timeSec * 0.32f;
            float px = (float) Math.cos(aStart) * radius;
            float pz = (float) Math.sin(aStart) * radius;
            float py = y;
            for (int k = 1; k <= steps; k++) {
                float u = k / (float) steps;
                float ang = aStart + span * 0.86f * u;
                float jitterR = (k == steps) ? 0f : (float) Math.sin(tickSeed * 3.1f + i * 7.3f + k * 5.7f) * radius * 0.065f;
                float jitterY = (k == steps) ? 0f : (float) Math.cos(tickSeed * 2.7f + i * 4.9f + k * 6.3f) * Math.min(0.65f, radius * 0.045f);
                float nx = (float) Math.cos(ang) * (radius + jitterR);
                float nz = (float) Math.sin(ang) * (radius + jitterR);
                float ny = y + jitterY;

                float dx = nx - px, dz = nz - pz;
                float len = (float) Math.sqrt(dx * dx + dz * dz);
                if (len > 1e-4f) {
                    float ox = -dz / len * wOuter, oz = dx / len * wOuter;
                    float cx = -dz / len * wCore, cz = dx / len * wCore;
                    addQuad(vc, mat, px - ox, py, pz - oz, px + ox, py, pz + oz,
                            nx + ox, ny, nz + oz, nx - ox, ny, nz - oz, r, g, b, a * 0.58f * flicker, a * 0.58f * flicker);
                    addQuad(vc, mat, px - cx, py + 0.01f, pz - cz, px + cx, py + 0.01f, pz + cz,
                            nx + cx, ny + 0.01f, nz + cz, nx - cx, ny + 0.01f, nz - cz, 1.0f, 1.0f, 1.0f, a * 0.90f * flicker, a * 0.90f * flicker);
                }
                px = nx; py = ny; pz = nz;
            }
        }
    }

    /** 圆周顶点绽放的 3D 正交锐利十字星芒 + 细长垂直光针（RenderType.lightning 专用）。 */
    public static void drawStarFlareNodes(PoseStack matrices, MultiBufferSource vcp, float y,
                                          float radius, int count, float flareSize, float timeSec,
                                          float r, float g, float b, float a) {
        if (radius <= 0.1f || count <= 0 || flareSize <= 0.05f || a <= 0.02f) return;
        VertexConsumer vc = vcp.getBuffer(RenderType.lightning());
        for (int i = 0; i < count; i++) {
            double ang = -Math.PI / 2.0 + i * Math.PI * 2.0 / count + timeSec * 0.5f;
            float nx = (float) Math.cos(ang) * radius;
            float nz = (float) Math.sin(ang) * radius;
            float pulse = 0.72f + 0.35f * (float) Math.sin(timeSec * 5.2f + i * 1.4f);
            float s = flareSize * pulse;
            float w = s * 0.13f;

            matrices.pushPose();
            matrices.translate(nx, y, nz);
            matrices.mulPose(Axis.YP.rotation(timeSec * 1.6f + i * 0.9f));
            Matrix4f nm = matrices.last().pose();

            // 水平十字 + 垂直细长光针
            addQuad(vc, nm, -s, 0, -w, s, 0, -w, s, 0, w, -s, 0, w, r, g, b, a * 0.85f, a * 0.85f);
            addQuad(vc, nm, -w, 0, -s, w, 0, -s, w, 0, s, -w, 0, s, r, g, b, a * 0.85f, a * 0.85f);
            addQuad(vc, nm, -w * 0.8f, -s * 0.8f, 0, w * 0.8f, -s * 0.8f, 0,
                    w * 0.8f, s * 1.9f, 0, -w * 0.8f, s * 1.9f, 0, 1.0f, 1.0f, 1.0f, a * 0.90f, 0.0f);
            addQuad(vc, nm, 0, -s * 0.8f, -w * 0.8f, 0, -s * 0.8f, w * 0.8f,
                    0, s * 1.9f, w * 0.8f, 0, s * 1.9f, -w * 0.8f, 1.0f, 1.0f, 1.0f, a * 0.90f, 0.0f);
            matrices.popPose();
        }
    }

    /** 扩张能量冲击半球穹顶 + 双色色散冲击赤道/纵轴星环（增强冲击波专用）。 */
    public static void drawChromaticShockDome(PoseStack matrices, MultiBufferSource vcp, Style s,
                                              float progress, float maxRadius, float alpha) {
        if (progress < 0.0f || progress > 1.0f || alpha <= 0.02f) return;
        float eased = 1.0f - (1.0f - progress) * (1.0f - progress);
        float radius = 2.0f + eased * maxRadius;
        float fade = alpha * (1.0f - progress);
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());

        // Pass 1：BeaconBeam 半透明半球纬经网格穹顶
        VertexConsumer vc = vcp.getBuffer(RenderType.beaconBeam(WHITE_TEX, true));
        Matrix4f mat = matrices.last().pose();
        int ri = c(p[0]), gi = c(p[1]), bi = c(p[2]), ai = c(fade * 0.36f);
        int qi = c(q[0]), qgi = c(q[1]), qbi = c(q[2]), qai = c(fade * 0.50f);
        int lat = 6, lon = 18;
        for (int i = 0; i < lat; i++) {
            double p0 = (i / (double) lat) * (Math.PI * 0.5);
            double p1 = ((i + 1) / (double) lat) * (Math.PI * 0.5);
            float y0 = (float) Math.sin(p0) * radius * 0.72f;
            float y1 = (float) Math.sin(p1) * radius * 0.72f;
            float r0 = (float) Math.cos(p0) * radius;
            float r1 = (float) Math.cos(p1) * radius;
            for (int j = 0; j < lon; j++) {
                double t0 = (j / (double) lon) * Math.PI * 2.0;
                double t1 = ((j + 1) / (double) lon) * Math.PI * 2.0;
                float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0);
                float c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
                quad2(vc, mat, c0 * r0, y0, s0 * r0, c1 * r0, y0, s1 * r0,
                        c1 * r1, y1, s1 * r1, c0 * r1, y1, s0 * r1, ri, gi, bi, ai, 0);
                quad2(vc, mat, c0 * r1, y1, s0 * r1, c1 * r1, y1, s1 * r1,
                        c1 * r0, y0, s1 * r0, c0 * r0, y0, s0 * r0, ri, gi, bi, 0, ai);
            }
            // 纬环亮线
            float lineW = Math.max(0.18f, radius * 0.015f);
            for (int j = 0; j < lon; j++) {
                double t0 = (j / (double) lon) * Math.PI * 2.0;
                double t1 = ((j + 1) / (double) lon) * Math.PI * 2.0;
                float x0 = (float) Math.cos(t0) * r0, z0 = (float) Math.sin(t0) * r0;
                float x1 = (float) Math.cos(t1) * r0, z1 = (float) Math.sin(t1) * r0;
                quad2(vc, mat, x0, y0, z0, x1, y0, z1, x1, y0 + lineW, z1, x0, y0 + lineW, z0, qi, qgi, qbi, qai, qai);
                quad2(vc, mat, x1, y0, z1, x0, y0, z0, x0, y0 + lineW, z0, x1, y0 + lineW, z1, qi, qgi, qbi, qai, qai);
            }
        }

        // Pass 2：独立 Lightning 双色色散冲击赤道光环 + 纵轴冲击星环
        VertexConsumer addVc = vcp.getBuffer(RenderType.lightning());
        Matrix4f am = matrices.last().pose();
        float rw = 0.45f + maxRadius * 0.032f * (1.0f - progress);
        addGlowRing(addVc, am, 0.35f, radius * 1.03f, rw, p[0], p[1], p[2], fade * 0.72f);
        addGlowRing(addVc, am, 0.45f, radius * 0.96f, rw * 0.85f, q[0], q[1], q[2], fade * 0.65f);
    }

    public static float[] rgb(int hex) {
        return new float[]{((hex >> 16) & 0xFF) / 255f, ((hex >> 8) & 0xFF) / 255f, (hex & 0xFF) / 255f};
    }

    private static int c(float v) {
        return Math.max(0, Math.min(255, (int) (v * 255)));
    }
}
