package com.othinus.gungnir.client;

import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.blade.SlashBladeItemHelper;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

/**
 * 拔刀剑经典风格 HUD（屏幕右侧中部，绝不遮挡左下角魔力/地脉/核心匣 HUD）：
 * - 超大艺术字连击评级徽章：D / C / B / A / S / SS / SSS（升段弹跳缩放 + SSS 流光霓虹）
 * - 连击评级衰减进度条与当前连段招式名
 * - 居合 SA 蓄力进度条（按住右键蓄力时实时呈现「一段 SA 就绪 / 二段极蓄」）
 * - 底部紧凑数据行：斩敌数 / 耀魂值 / 锻造阶位
 */
public final class SlashBladeHudRenderer {

    private static final int[] RANK_COLORS = {
            0xFF95A5A6, // D - 银灰
            0xFF55EFC4, // C - 青翠
            0xFF74B9FF, // B - 天蓝
            0xFFFFE66D, // A - 耀金
            0xFFFF9F43, // S - 炽橙
            0xFFFF5252, // SS - 绯红
            0xFFE056FD  // SSS - 霓虹幻紫（动态流光覆盖）
    };

    private static int clientRank = 0;
    private static float clientStyleScore = 0f;
    private static int clientDecayTicks = 0;
    private static int clientComboStep = 0;
    private static int clientComboAnimTicks = 0;
    private static boolean clientDrawn = false;
    private static String clientLastMove = "";
    private static int clientAccentColor = 0xFFD166;
    private static float rankPopScale = 1.0f;
    private static int prevRank = 0;

    private SlashBladeHudRenderer() {}

    public static void updateState(int rankIndex, float styleScore, int decayTicks,
                                   int comboStep, int comboAnimTicks, boolean drawn,
                                   String lastMove, int accentColor) {
        if (rankIndex > prevRank || (styleScore > clientStyleScore + 5f)) {
            rankPopScale = 1.42f;
        }
        prevRank = rankIndex;
        clientRank = Math.max(0, Math.min(rankIndex, SlashBladeCombatManager.RANK_LABELS.length - 1));
        clientStyleScore = styleScore;
        clientDecayTicks = decayTicks;
        clientComboStep = comboStep;
        clientComboAnimTicks = comboAnimTicks;
        clientDrawn = drawn;
        clientLastMove = lastMove == null ? "" : lastMove;
        clientAccentColor = accentColor;
    }

    public static void clientTick() {
        if (rankPopScale > 1.0f) {
            rankPopScale = Math.max(1.0f, rankPopScale - 0.06f);
        }
        if (clientComboAnimTicks > 0) {
            clientComboAnimTicks--;
        }
    }

    public static int getClientComboStep() { return clientComboStep; }
    public static int getClientComboAnimTicks() { return clientComboAnimTicks; }
    public static boolean isClientDrawn() { return clientDrawn; }

    public static void register() {
        HudRenderCallback.EVENT.register(SlashBladeHudRenderer::render);
    }

    private static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        ItemStack main = client.player.getMainHandStack();
        boolean holdingBlade = SlashBladeWeapon.isSlashBlade(main);
        if (!holdingBlade && clientStyleScore <= 0.1f) return;

        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();

        // 1. 右侧经典华丽度评级面板
        if (clientStyleScore > 0.1f || holdingBlade) {
            int panelW = 114;
            int panelX = screenW - panelW - 10;
            int panelY = screenH / 2 - 42;

            // 半透明黑曜底框与主题色亮边
            int borderColor = 0xFF000000 | (clientAccentColor & 0xFFFFFF);
            ctx.fill(panelX - 4, panelY - 4, panelX + panelW, panelY + 62, 0x8A0A0D16);
            ctx.fill(panelX + panelW - 2, panelY - 4, panelX + panelW, panelY + 62, borderColor);

            // 评级字母放大渲染
            int rankColor = RANK_COLORS[clientRank];
            if (clientRank == 6) {
                // SSS 动态流光色
                float hue = ((System.currentTimeMillis() % 1800L) / 1800.0f);
                rankColor = 0xFF000000 | MathHelper.hsvToRgb(hue, 0.72f, 1.0f);
            }
            String rankLabel = clientStyleScore > 0.1f ? SlashBladeCombatManager.RANK_LABELS[clientRank] : "-";
            String subLabel = clientStyleScore > 0.1f ? SlashBladeCombatManager.RANK_SUBTITLES[clientRank]
                    : (clientDrawn ? "拔刀态 · 临战" : "纳刀态 · 居合");

            ctx.getMatrices().push();
            float scale = 2.35f * rankPopScale;
            int textW = client.textRenderer.getWidth(rankLabel);
            float centerX = panelX + 20f;
            float centerY = panelY + 13f;
            ctx.getMatrices().translate(centerX, centerY, 0);
            ctx.getMatrices().scale(scale, scale, 1.0f);
            ctx.drawTextWithShadow(client.textRenderer, rankLabel, -textW / 2, -4, rankColor);
            ctx.getMatrices().pop();

            // 右侧副标题与当前招式名
            ctx.drawTextWithShadow(client.textRenderer, subLabel, panelX + 42, panelY + 2, rankColor);
            if (!clientLastMove.isEmpty()) {
                String shortMove = clientLastMove.length() > 12 ? clientLastMove.substring(0, 12) : clientLastMove;
                ctx.drawTextWithShadow(client.textRenderer, shortMove, panelX + 42, panelY + 14, 0xFFEAF6FF);
            } else {
                ctx.drawTextWithShadow(client.textRenderer, "[J]幻影剑 [Y]瞬步", panelX + 42, panelY + 14, 0xFFA4B0BE);
            }

            // 评级衰减条
            int barX = panelX + 2;
            int barY = panelY + 28;
            int barW = panelW - 8;
            ctx.fill(barX, barY, barX + barW, barY + 4, 0xFF1A1E2E);
            float decayFrac = clientStyleScore > 0.1f
                    ? Math.max(0f, Math.min(1f, clientDecayTicks / (float) SlashBladeCombatManager.DECAY_MAX_TICKS))
                    : 0f;
            ctx.fill(barX, barY, barX + (int) (barW * decayFrac), barY + 4, rankColor);

            // 底部斩敌 / 耀魂 / 锻造数据行
            if (holdingBlade) {
                int kills = SlashBladeWeapon.getKills(main);
                int soul = SlashBladeWeapon.getProudSoul(main);
                int refine = SlashBladeWeapon.getRefine(main);
                ctx.drawTextWithShadow(client.textRenderer,
                        "斩敌:" + kills + "  耀魂:" + soul, barX, panelY + 37, 0xFFD2E4F8);
                String refLine = refine > 0
                        ? ("锻造 +" + refine + "  [J]幻影 [Y]瞬步")
                        : "右键格挡/蓄SA  [J]幻影";
                ctx.drawTextWithShadow(client.textRenderer, refLine, barX, panelY + 48,
                        refine > 0 ? 0xFFFFD166 : 0xFF8C9BB5);
            }
        }

        // 2. 右键蓄力 SA 进度条（居中于准星下方，极其直观）
        if (holdingBlade && client.player.isUsingItem() && client.player.getActiveItem() == main) {
            SlashBladeWeapon.SlashBladeProfile p = SlashBladeWeapon.asBlade(main).getBladeProfile();
            int used = SlashBladeItemHelper.MAX_USE_TIME - client.player.getItemUseTimeLeft();
            if (used >= 3) {
                int cw = 84;
                int cx = screenW / 2 - cw / 2;
                int cy = screenH / 2 + 18;
                float frac = Math.min(1.0f, used / (float) p.fullChargeTicks());
                boolean saReady = used >= p.saChargeTicks();
                boolean fullReady = used >= p.fullChargeTicks();

                ctx.fill(cx - 1, cy - 1, cx + cw + 1, cy + 6, 0xAA080A12);
                int fillColor = fullReady ? 0xFFFFD166 : (saReady ? 0xFF74F9FF : 0xFF9AA5B8);
                ctx.fill(cx, cy, cx + (int) (cw * frac), cy + 5, fillColor);

                // SA 一段刻度标记线
                int markX = cx + (int) (cw * (p.saChargeTicks() / (float) p.fullChargeTicks()));
                ctx.fill(markX, cy - 1, markX + 1, cy + 6, 0xFFFFFFFF);

                String hint = fullReady ? ("✦ 极·" + p.saName() + " ✦")
                        : (saReady ? ("SA 就绪: " + p.saName()) : "格挡 / 居合蓄力...");
                int hw = client.textRenderer.getWidth(hint);
                ctx.drawTextWithShadow(client.textRenderer, hint, screenW / 2 - hw / 2, cy + 9, fillColor);
            }
        }
    }
}
