package com.othinus.gungnir.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * 终极大招通用高级特效库：
 * - 发光描边的「咒文/符文文字环」（每个体系使用各自的真实咒文）；
 * - 带外晕辉光的多层圆环、刻度表盘、{n/k} 星形多边形；
 * - 扩散冲击波（地面光环 + 渐隐光墙）与爆发光球。
 * 每个体系通过 {@link Style} 定义专属配色、咒文与几何图形，确保视觉差异化。
 */
public final class UltimateFx {

    private static final Identifier WHITE_TEX = new Identifier("minecraft", "textures/misc/white.png");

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
     * 外辉光环 → 外圈咒文（顺转）→ 刻度表盘 → 中环（逆转）→ 星形 {n/k} → 内圈咒文（逆转）→ 内辉光环。
     */
    public static void drawSigilArray(MatrixStack matrices, VertexConsumerProvider vcp, Style s,
                                      float radius, float timeSec, float alpha) {
        if (radius < 0.6f || alpha <= 0.02f) return;
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());

        matrices.push();
        // 外辉光环（静止）
        drawGlowRing(matrices, vcp, 0.0f, radius, radius * 0.022f + 0.12f, p[0], p[1], p[2], alpha);
        drawGlowRing(matrices, vcp, 0.0f, radius * 0.83f, radius * 0.012f + 0.08f, q[0], q[1], q[2], alpha * 0.85f);

        // 外圈咒文（顺时针缓转，放大字号确保高空与远距清晰可辨）
        drawTextRing(matrices, vcp, s.outerText(), radius * 0.915f, 0.03f, timeSec * 0.18f,
                s.secondary(), s.primary(), radius * 0.0105f + 0.025f, alpha, true);

        // 刻度表盘（与中环同步逆转）
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-timeSec * 0.35f));
        drawTickDial(matrices, vcp, radius * 0.80f, radius * 0.74f, 72, radius * 0.006f + 0.04f, q[0], q[1], q[2], alpha * 0.75f);
        drawGlowRing(matrices, vcp, 0.01f, radius * 0.70f, radius * 0.010f + 0.07f, p[0], p[1], p[2], alpha * 0.9f);
        matrices.pop();

        // 星形多边形（主体系几何）
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(timeSec * 0.5f));
        drawStarPolygon(matrices, vcp, radius * 0.70f, s.starPoints(), s.starSkip(), radius * 0.010f + 0.07f,
                p[0], p[1], p[2], alpha * 0.95f);
        drawStarPolygon(matrices, vcp, radius * 0.70f, s.starPoints(), 1, radius * 0.006f + 0.05f,
                q[0], q[1], q[2], alpha * 0.6f);
        matrices.pop();

        // 内圈咒文（逆时针）
        drawTextRing(matrices, vcp, s.innerText(), radius * 0.36f, 0.04f, -timeSec * 0.42f,
                s.secondary(), s.primary(), radius * 0.0045f + 0.016f, alpha, true);
        drawGlowRing(matrices, vcp, 0.02f, radius * 0.30f, radius * 0.010f + 0.06f, p[0], p[1], p[2], alpha);
        drawGlowRing(matrices, vcp, 0.02f, radius * 0.42f, radius * 0.006f + 0.04f, q[0], q[1], q[2], alpha * 0.7f);
        matrices.pop();
    }

    /**
     * 在给定进度 progress (0~1) 绘制一次扩散冲击波：地面辉光环 + 向上渐隐的光墙 + 中心爆发光球。
     */
    public static void drawShockwave(MatrixStack matrices, VertexConsumerProvider vcp, Style s,
                                     float progress, float maxRadius, float alpha) {
        if (progress < 0.0f || progress > 1.0f || alpha <= 0.02f) return;
        float eased = 1.0f - (1.0f - progress) * (1.0f - progress) * (1.0f - progress);
        float r = 1.5f + eased * maxRadius;
        float fade = alpha * (1.0f - progress);
        float[] p = rgb(s.primary());
        float[] q = rgb(s.secondary());

        drawGlowRing(matrices, vcp, 0.15f, r, 0.6f + maxRadius * 0.04f * (1.0f - progress), p[0], p[1], p[2], fade);
        drawGlowRing(matrices, vcp, 0.25f, r * 0.82f, 0.3f + maxRadius * 0.02f, q[0], q[1], q[2], fade * 0.8f);
        drawWall(matrices, vcp, r, 2.0f + maxRadius * 0.18f * (1.0f - progress), p[0], p[1], p[2], fade * 0.55f);

        if (progress < 0.45f) {
            float bp = progress / 0.45f;
            float ba = alpha * (1.0f - bp) * (1.0f - bp);
            drawSphere(matrices, vcp, 1.0f + bp * maxRadius * 0.35f, q[0], q[1], q[2], ba * 0.6f);
            drawSphere(matrices, vcp, 0.6f + bp * maxRadius * 0.20f, 1.0f, 1.0f, 1.0f, ba * 0.75f);
        }
    }

    // ===================== 基础图元 =====================

    /**
     * 沿圆周排列的霓虹辉光文字环（水平平铺，双面可见，高性能双层发光渲染）。
     */
    public static void drawTextRing(MatrixStack matrices, VertexConsumerProvider vcp, String text,
                                    float radius, float y, float rotation,
                                    int color, int glowColor, float scale, float alpha, boolean repeatToFill) {
        if (alpha < 0.05f || radius < 0.5f || text.isEmpty()) return;
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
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
            float w = tr.getWidth(ch);
            for (int face = 0; face < 2; face++) {
                float flip = (face == 0 ? 1.0f : -1.0f);
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-ang));
                matrices.translate(0.0, y + face * 0.006, -radius);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(face == 0 ? 90.0f : -90.0f));

                // 底层微放大外晕字形
                matrices.push();
                matrices.scale(scale * 1.22f, scale * 1.22f * flip, scale * 1.22f);
                tr.draw(ch, -w / 2.0f, -4.0f, gl, false,
                        matrices.peek().getPositionMatrix(), vcp, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
                matrices.pop();

                // 顶层高亮锐利符文核心
                matrices.scale(scale, scale * flip, scale);
                tr.draw(ch, -w / 2.0f, -4.0f, fg, false,
                        matrices.peek().getPositionMatrix(), vcp, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
                matrices.pop();
            }
        }
    }

    /** 带两层外晕的辉光圆环（核心亮环 + 宽散光晕）。 */
    public static void drawGlowRing(MatrixStack matrices, VertexConsumerProvider vcp, float y, float radius,
                                    float width, float r, float g, float b, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        ring(matrices, vcp, y, radius + width * 0.5f, width, r, g, b, a * 0.95f, a * 0.95f);
        ring(matrices, vcp, y, radius + width * 2.2f, width * 1.7f, r, g, b, 0.0f, a * 0.35f);
        ring(matrices, vcp, y, radius - width * 0.5f, width * 1.7f, r, g, b, a * 0.35f, 0.0f);
        // 白热细芯
        ring(matrices, vcp, y + 0.005f, radius + width * 0.15f, width * 0.3f, 1.0f, 1.0f, 1.0f, a * 0.8f, a * 0.8f);
    }

    /** 径向刻度（每 6 个刻度加长一次）。 */
    public static void drawTickDial(MatrixStack matrices, VertexConsumerProvider vcp, float outerR, float innerR,
                                    int count, float width, float r, float g, float b, float a) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
        int ri = c(r), gi = c(g), bi = c(b), ai = c(a);
        for (int i = 0; i < count; i++) {
            double ang = i * Math.PI * 2.0 / count;
            float in = (i % 6 == 0) ? innerR - (outerR - innerR) * 0.8f : innerR;
            float cx = (float) Math.cos(ang), cz = (float) Math.sin(ang);
            float px = -cz * width * 0.5f, pz = cx * width * 0.5f;
            float x0 = cx * in, z0 = cz * in, x1 = cx * outerR, z1 = cz * outerR;
            quad2(vc, mat, x0 - px, 0.02f, z0 - pz, x1 - px, 0.02f, z1 - pz, x1 + px, 0.02f, z1 + pz, x0 + px, 0.02f, z0 + pz,
                    ri, gi, bi, ai, ai);
        }
    }

    /** {n/k} 星形多边形（k=1 时为正多边形）。 */
    public static void drawStarPolygon(MatrixStack matrices, VertexConsumerProvider vcp, float radius,
                                       int n, int k, float width, float r, float g, float b, float a) {
        if (n < 3 || a <= 0.01f) return;
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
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
    public static void drawWall(MatrixStack matrices, VertexConsumerProvider vcp, float radius, float height,
                                float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
        int segs = 64;
        int ri = c(r), gi = c(g), bi = c(b), ab = c(a);
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2.0 / segs, a1 = (i + 1) * Math.PI * 2.0 / segs;
            float x0 = (float) Math.cos(a0) * radius, z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;
            quad2(vc, mat, x0, 0, z0, x1, 0, z1, x1, height, z1, x0, height, z0, ri, gi, bi, ab, 0);
            quad2(vc, mat, x0, height, z0, x1, height, z1, x1, 0, z1, x0, 0, z0, ri, gi, bi, 0, ab);
        }
    }

    public static void drawSphere(MatrixStack matrices, VertexConsumerProvider vcp, float radius,
                                  float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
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
    private static void ring(MatrixStack matrices, VertexConsumerProvider vcp, float y, float outerR, float width,
                             float r, float g, float b, float aOuter, float aInner) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getBeaconBeam(WHITE_TEX, true));
        int segs = Math.max(32, Math.min(128, (int) (outerR * 4)));
        float inR = Math.max(0.02f, outerR - width);
        int ri = c(r), gi = c(g), bi = c(b), ao = c(aOuter), ain = c(aInner);
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2.0 / segs, a1 = (i + 1) * Math.PI * 2.0 / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            quad2(vc, mat, c0 * outerR, y, s0 * outerR, c1 * outerR, y, s1 * outerR, c1 * inR, y, s1 * inR, c0 * inR, y, s0 * inR,
                    ri, gi, bi, ao, ain);
            quad2(vc, mat, c0 * inR, y, s0 * inR, c1 * inR, y, s1 * inR, c1 * outerR, y, s1 * outerR, c0 * outerR, y, s0 * outerR,
                    ri, gi, bi, ain, ao);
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
        vc.vertex(m, x0, y0, z0).color(r, g, b, aA).texture(0, 0).overlay(0).light(0xF000F0).normal(0, 1, 0).next();
        vc.vertex(m, x1, y1, z1).color(r, g, b, aA).texture(1, 0).overlay(0).light(0xF000F0).normal(0, 1, 0).next();
        vc.vertex(m, x2, y2, z2).color(r, g, b, aB).texture(1, 1).overlay(0).light(0xF000F0).normal(0, 1, 0).next();
        vc.vertex(m, x3, y3, z3).color(r, g, b, aB).texture(0, 1).overlay(0).light(0xF000F0).normal(0, 1, 0).next();
    }

    public static float[] rgb(int hex) {
        return new float[]{((hex >> 16) & 0xFF) / 255f, ((hex >> 8) & 0xFF) / 255f, (hex & 0xFF) / 255f};
    }

    private static int c(float v) {
        return Math.max(0, Math.min(255, (int) (v * 255)));
    }
}
