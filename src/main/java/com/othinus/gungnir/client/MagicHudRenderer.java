package com.othinus.gungnir.client;

import com.othinus.gungnir.magic.LeyLineManager;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;

/**
 * 魔禁魔力、地脉、圣人体质与「当前激活魔导核心」HUD 渲染器。
 */
public final class MagicHudRenderer {

    private static float clientMana = 100f;
    private static float clientMaxMana = 100f;
    private static float clientLey = 0.2f;
    private static int clientTier = 0;
    private static int clientSaintOrdinal = 0;
    private static int clientStigmaSec = 0;
    private static int clientLearnedMask = 0;
    private static int clientActiveCoreSlot = 0;
    private static ItemStack clientActiveCoreStack = ItemStack.EMPTY;
    private static int clientChristianTier = 0;
    private static int clientChristianMask = 0;
    private static int clientGoldenTier = 0;
    private static int clientGoldenMask = 0;

    private MagicHudRenderer() {}

    public static void updateState(float mana, float maxMana, float ley, int tier,
                                   int saintOrdinal, int stigmaSec, int learnedMask,
                                   int activeCoreSlot, ItemStack activeCoreStack,
                                   int christianTier, int christianMask,
                                   int goldenTier, int goldenMask) {
        clientMana = mana;
        clientMaxMana = Math.max(1f, maxMana);
        clientLey = ley;
        clientTier = tier;
        clientSaintOrdinal = saintOrdinal;
        clientStigmaSec = stigmaSec;
        clientLearnedMask = learnedMask;
        clientActiveCoreSlot = activeCoreSlot;
        clientActiveCoreStack = activeCoreStack == null ? ItemStack.EMPTY : activeCoreStack;
        clientChristianTier = christianTier;
        clientChristianMask = christianMask;
        clientGoldenTier = goldenTier;
        clientGoldenMask = goldenMask;
    }

    public static float getClientLey() { return clientLey; }
    public static int getClientTier() { return clientTier; }
    public static int getClientSaintOrdinal() { return clientSaintOrdinal; }
    public static int getClientLearnedMask() { return clientLearnedMask; }
    public static int getClientActiveCoreSlot() { return clientActiveCoreSlot; }
    public static int getClientChristianTier() { return clientChristianTier; }
    public static int getClientChristianMask() { return clientChristianMask; }
    public static int getClientGoldenTier() { return clientGoldenTier; }
    public static int getClientGoldenMask() { return clientGoldenMask; }

    public static void register() {
        HudRenderCallback.EVENT.register(MagicHudRenderer::render);
    }

    private static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int screenH = client.getWindow().getScaledHeight();
        boolean isSaint = clientSaintOrdinal > 0 && clientSaintOrdinal < SaintSystem.SaintType.values().length;
        int x = 10;
        int y = screenH - (isSaint ? 82 : 72);
        int barW = 132;
        int barH = 8;

        int bottomPad = isSaint ? 58 : 48;
        ctx.fill(x - 4, y - 16, x + barW + 8, y + bottomPad, 0x880B0D18);
        ctx.fill(x - 4, y - 16, x + barW + 8, y - 15, isSaint ? 0xFFFFD166 : 0xCC6C5CE7);

        // 1. 境界标题（若玩家在十字教境界更高且非完美魔神，展示十字教位阶）
        String tierName;
        int tierColor;
        if (clientTier >= PlayerMagicData.TIER_PERFECT_MAGIC_GOD) {
            tierName = "✦ " + PlayerMagicData.TIER_NAMES[PlayerMagicData.TIER_PERFECT_MAGIC_GOD];
            tierColor = 0xFFD700;
        } else if (clientGoldenTier > 0 && clientGoldenTier >= clientChristianTier && clientGoldenTier >= clientTier) {
            int gIdx = Math.max(0, Math.min(clientGoldenTier, PlayerMagicData.GOLDEN_TIER_NAMES.length - 1));
            tierName = "✡ " + PlayerMagicData.GOLDEN_TIER_NAMES[gIdx];
            tierColor = (gIdx >= 4) ? 0xFFFFD166 : (gIdx == 3 ? 0xFFE056FD : 0xFFFFB142);
        } else if (clientChristianTier > 0 && clientChristianTier >= clientTier) {
            int cIdx = Math.max(0, Math.min(clientChristianTier, PlayerMagicData.CHRISTIAN_TIER_NAMES.length - 1));
            tierName = "✟ " + PlayerMagicData.CHRISTIAN_TIER_NAMES[cIdx];
            tierColor = (cIdx >= 4) ? 0xFF6B6B : (cIdx == 3 ? 0xFFFFAA00 : 0xFFFFE66D);
        } else {
            tierName = "✦ " + PlayerMagicData.TIER_NAMES[Math.max(0, Math.min(clientTier, PlayerMagicData.TIER_NAMES.length - 1))];
            tierColor = switch (clientTier) {
                case PlayerMagicData.TIER_HALF_MAGIC_GOD -> 0xFF6B81;
                case PlayerMagicData.TIER_YGGDRASIL_PRIEST -> 0xA29BFE;
                case PlayerMagicData.TIER_RUNE_MAGE -> 0x74B9FF;
                default -> 0xB2BEC3;
            };
        }
        ctx.drawTextWithShadow(client.textRenderer, tierName, x, y - 12, tierColor);

        // 2. 魔力进度条
        ctx.fill(x, y, x + barW, y + barH, 0xFF1A1D2E);
        boolean infinite = clientTier >= PlayerMagicData.TIER_PERFECT_MAGIC_GOD;
        float ratio = infinite ? 1.0f : Math.max(0f, Math.min(1f, clientMana / clientMaxMana));
        int fillW = (int) (barW * ratio);
        int barColor = infinite ? 0xFFFFD166 : (clientTier == PlayerMagicData.TIER_HALF_MAGIC_GOD ? 0xFFE056FD : 0xFF38A3FF);
        ctx.fill(x, y, x + fillW, y + barH, barColor);

        String manaText = infinite ? "魔力: ∞" : ("魔力: " + (int) clientMana + "/" + (int) clientMaxMana);
        ctx.drawTextWithShadow(client.textRenderer, manaText, x, y + 10, 0xE0F0FF);

        // 3. 脚下地脉浓度
        int leyPct = Math.round(clientLey * 100);
        boolean nexus = clientLey >= LeyLineManager.NEXUS_THRESHOLD;
        String leyText = nexus ? ("地脉: " + leyPct + "% [灵脉交汇]") : ("地脉: " + leyPct + "%");
        ctx.drawTextWithShadow(client.textRenderer, leyText, x, y + 19, nexus ? 0x55EFC4 : 0x95A5A6);

        // 4. 当前激活的魔导核心快捷栏预览（[K]打开核心匣 [B]切换 [Z]施放）
        int coreY = y + 29;
        if (!clientActiveCoreStack.isEmpty()) {
            ctx.drawItem(clientActiveCoreStack, x, coreY);
            ctx.drawTextWithShadow(client.textRenderer,
                    "[" + (clientActiveCoreSlot + 1) + "] " + clientActiveCoreStack.getName().getString(),
                    x + 19, coreY + 4, 0xFF74F9FF);
        } else {
            ctx.drawTextWithShadow(client.textRenderer, "魔导核心匣: 空 ([K]装载)", x, coreY + 4, 0xFF8892A8);
        }

        // 5. 圣人体质与圣人崩坏状态
        if (isSaint) {
            SaintSystem.SaintType sType = SaintSystem.SaintType.values()[clientSaintOrdinal];
            String saintLine = (clientStigmaSec > 0)
                    ? ("★ 圣人崩坏中 (" + clientStigmaSec + "s)")
                    : ("★ " + sType.displayName + " [X]");
            ctx.drawTextWithShadow(client.textRenderer, saintLine, x, coreY + 18, clientStigmaSec > 0 ? 0xFFFF7675 : 0xFFFFE66D);
        }
    }
}
