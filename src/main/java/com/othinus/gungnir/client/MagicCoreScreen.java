package com.othinus.gungnir.client;

import com.othinus.gungnir.magic.MagicCoreInventory;
import com.othinus.gungnir.screen.MagicCoreScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/**
 * 「魔导核心匣」客户端图形化界面（深邃星空紫金装帧 + 6 格专属高亮槽位 + 玩家背包）。
 */
public class MagicCoreScreen extends HandledScreen<MagicCoreScreenHandler> {

    public MagicCoreScreen(MagicCoreScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 176;
        this.backgroundHeight = 146;
        this.playerInventoryTitleY = 52;
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        int x = this.x;
        int y = this.y;

        // 外金框 + 深紫星海底板
        ctx.fill(x - 2, y - 2, x + backgroundWidth + 2, y + backgroundHeight + 2, 0xFFD4AF37);
        ctx.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xF0111426);
        ctx.fill(x, y, x + backgroundWidth, y + 19, 0xFF1C2140);

        // 顶部 6 格魔导核心专属槽位绘制（高亮当前激活槽位）
        int activeIdx = MagicHudRenderer.getClientActiveCoreSlot();
        for (int i = 0; i < MagicCoreInventory.SLOT_COUNT; i++) {
            int sx = x + 34 + i * 18;
            int sy = y + 25;
            int border = (i == activeIdx) ? 0xFF00F5FF : 0xAA8E7CC3;
            ctx.fill(sx - 1, sy - 1, sx + 19, sy + 19, border);
            ctx.fill(sx, sy, sx + 18, sy + 18, 0xFF1D223D);
        }

        // 玩家背包与快捷栏格子底纹
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int sx = x + 7 + col * 18;
                int sy = y + 63 + row * 18;
                ctx.fill(sx, sy, sx + 18, sy + 18, 0xFF23273D);
                ctx.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF16192B);
            }
        }
        for (int col = 0; col < 9; col++) {
            int sx = x + 7 + col * 18;
            int sy = y + 121;
            ctx.fill(sx, sy, sx + 18, sy + 18, 0xFF23273D);
            ctx.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF16192B);
        }
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.backgroundWidth / 2, 6, 0xFFFFD166);
        ctx.drawTextWithShadow(this.textRenderer, "§7[B]切换核心  [Z]释放  [Shift+Z]副技", 14, 48, 0xB8C5E8);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        this.drawMouseoverTooltip(ctx, mouseX, mouseY);
    }
}
