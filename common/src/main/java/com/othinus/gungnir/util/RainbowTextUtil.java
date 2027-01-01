package com.othinus.gungnir.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * 炫彩动态文字工具类（参考 arcanevortex 的 RainbowTextUtil 与 ColorUtils 设计）
 * 基于实时毫秒时间逐字符计算 RGB 插值，呈现流畅的彩虹流光、金辉波浪、星海呼吸与闪耀效果。
 */
public final class RainbowTextUtil {

    // 经典彩虹全光谱调色板
    public static final int[] RAINBOW_PALETTE = {
            0xFF4B4B, 0xFF9F1C, 0xFFE66D, 0x4ECDC4, 0x38A3FF, 0x8A5CFF, 0xFF5ACD
    };

    // 魔神流金神辉调色板（对应主神之枪金色世界树外观）
    public static final int[] GOD_GOLD_PALETTE = {
            0xFFF3B0, 0xFFD166, 0xF4A261, 0xFFE89E, 0xD4AF37, 0xFFFDF0
    };

    // 相位星海紫金调色板
    public static final int[] PHASE_COSMIC_PALETTE = {
            0x9D4EDD, 0x5A189A, 0x48BFE3, 0xC77DFF, 0xFFD166, 0xE0AAFF
    };

    // 终焉绯红深渊调色板
    public static final int[] ABYSS_CRIMSON_PALETTE = {
            0xFF3366, 0xC9184A, 0xFF758F, 0x7209B7, 0xFFB703
    };

    // 记录启动基准时间戳，避免直接将 13 位 System.currentTimeMillis() 转 float 造成精度截断导致文字静止！
    private static final long START_TIME_MS = System.currentTimeMillis();

    private RainbowTextUtil() {}

    private static double elapsedSeconds() {
        return (System.currentTimeMillis() - START_TIME_MS) * 0.001;
    }

    /**
     * 流动炫彩彩虹文字（用于“主神之枪”物品名称，60FPS 丝滑流变 + 周期性白金扫光）
     */
    public static MutableComponent rainbow(String text, float speed, boolean bold) {
        MutableComponent result = Component.empty();
        double sec = elapsedSeconds();
        float basePhase = (float) ((sec * 0.55 * speed) % 1.0);
        float shimmerPos = (float) (((sec * 1.4 * speed) % 2.2) - 0.4);
        int len = Math.max(text.length(), 1);
        for (int i = 0; i < text.length(); i++) {
            float hue = (basePhase - i * 0.22f) % 1.0f;
            if (hue < 0) hue += 1.0f;
            int rgb = hsbToRgb(hue, 0.90f, 1.0f);
            float charNorm = (float) i / len;
            float dist = Math.abs(charNorm - shimmerPos);
            float boost = Math.max(0.0f, 1.0f - dist * 4.5f);
            if (boost > 0.0f) {
                rgb = lerpColor(rgb, 0xFFFFFF, boost * 0.65f);
            }
            Style style = Style.EMPTY.withColor(TextColor.fromRgb(rgb)).withBold(bold).withItalic(false);
            result.append(Component.literal(String.valueOf(text.charAt(i))).setStyle(style));
        }
        return result;
    }

    /**
     * 多色流动渐变文字
     */
    public static MutableComponent flowing(String text, int[] palette, float speed, boolean bold, boolean italic) {
        MutableComponent result = Component.empty();
        double sec = elapsedSeconds();
        float basePhase = (float) ((sec * 0.65 * speed) % 1.0);
        int len = Math.max(text.length(), 1);
        for (int i = 0; i < text.length(); i++) {
            float t = (basePhase - (float) i / Math.max(len * 0.85f, 8.0f)) % 1.0f;
            if (t < 0) t += 1.0f;
            int rgb = sampleGradient(palette, t);
            Style style = Style.EMPTY.withColor(TextColor.fromRgb(rgb)).withBold(bold).withItalic(italic);
            result.append(Component.literal(String.valueOf(text.charAt(i))).setStyle(style));
        }
        return result;
    }

    /**
     * 扫光闪耀文字（在底色流光上叠加一道高速掠过的纯白金高光）
     */
    public static MutableComponent shimmer(String text, int[] palette, float speed, boolean italic) {
        MutableComponent result = Component.empty();
        double sec = elapsedSeconds();
        float shimmerPos = (float) (((sec * 1.2 * speed) % 2.4) - 0.5);
        int len = Math.max(text.length(), 1);
        for (int i = 0; i < text.length(); i++) {
            float charNorm = (float) i / len;
            int baseRgb = sampleGradient(palette, (float) ((charNorm + sec * 0.3) % 1.0));
            float dist = Math.abs(charNorm - shimmerPos);
            float boost = Math.max(0.0f, 1.0f - dist * 5.5f);
            int rgb = lerpColor(baseRgb, 0xFFFFFF, boost * 0.85f);
            Style style = Style.EMPTY.withColor(TextColor.fromRgb(rgb)).withItalic(italic);
            result.append(Component.literal(String.valueOf(text.charAt(i))).setStyle(style));
        }
        return result;
    }

    /**
     * 呼吸脉动渐变文字
     */
    public static MutableComponent breathing(String text, int[] palette, float speed, boolean italic) {
        double sec = elapsedSeconds();
        float wave = (float) (0.5 + 0.5 * Math.sin(sec * 2.5 * speed));
        int rgb = sampleGradient(palette, wave);
        Style style = Style.EMPTY.withColor(TextColor.fromRgb(rgb)).withItalic(italic);
        return Component.literal(text).setStyle(style);
    }

    public static int sampleGradient(int[] palette, float t) {
        if (palette.length == 0) return 0xFFFFFF;
        if (palette.length == 1) return palette[0];
        float scaled = (t - (float) Math.floor(t)) * palette.length;
        int idx0 = (int) Math.floor(scaled) % palette.length;
        int idx1 = (idx0 + 1) % palette.length;
        float frac = scaled - (float) Math.floor(scaled);
        return lerpColor(palette[idx0], palette[idx1], frac);
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (r << 16) | (g << 8) | b;
    }

    public static int hsbToRgb(float hue, float saturation, float brightness) {
        int r = 0, g = 0, b = 0;
        if (saturation == 0) {
            r = g = b = (int) (brightness * 255.0f + 0.5f);
        } else {
            float h = (hue - (float) Math.floor(hue)) * 6.0f;
            float f = h - (float) Math.floor(h);
            float p = brightness * (1.0f - saturation);
            float q = brightness * (1.0f - saturation * f);
            float t = brightness * (1.0f - (saturation * (1.0f - f)));
            switch ((int) h) {
                case 0 -> { r = (int) (brightness * 255 + 0.5f); g = (int) (t * 255 + 0.5f); b = (int) (p * 255 + 0.5f); }
                case 1 -> { r = (int) (q * 255 + 0.5f); g = (int) (brightness * 255 + 0.5f); b = (int) (p * 255 + 0.5f); }
                case 2 -> { r = (int) (p * 255 + 0.5f); g = (int) (brightness * 255 + 0.5f); b = (int) (t * 255 + 0.5f); }
                case 3 -> { r = (int) (p * 255 + 0.5f); g = (int) (q * 255 + 0.5f); b = (int) (brightness * 255 + 0.5f); }
                case 4 -> { r = (int) (t * 255 + 0.5f); g = (int) (p * 255 + 0.5f); b = (int) (brightness * 255 + 0.5f); }
                case 5 -> { r = (int) (brightness * 255 + 0.5f); g = (int) (p * 255 + 0.5f); b = (int) (q * 255 + 0.5f); }
            }
        }
        return (r << 16) | (g << 8) | b;
    }
}
