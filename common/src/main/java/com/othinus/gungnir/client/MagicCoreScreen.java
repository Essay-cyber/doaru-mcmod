package com.othinus.gungnir.client;

import com.othinus.gungnir.magic.MagicCoreInventory;
import com.othinus.gungnir.screen.MagicCoreScreenHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/**
 * 「魔导核心匣」客户端图形化界面（深邃星空紫金装帧 + 6 格专属高亮槽位 + 玩家背包）。
 */
public class MagicCoreScreen extends AbstractContainerScreen<MagicCoreScreenHandler> {

    public MagicCoreScreen(MagicCoreScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 146;
        this.inventoryLabelY = 52;
    }

    @Override
    protected void init() {
        super.init();
        int bw = 130;
        int bh = 18;
        int bx = this.leftPos + (this.imageWidth - bw) / 2;
        int by = this.topPos + this.imageHeight + 4;
        addRenderableWidget(Button.builder(getVfxButtonLabel(), btn -> {
            boolean on = VfxConfig.toggleEnhanced();
            btn.setMessage(getVfxButtonLabel());
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.95f, on ? 1.45f : 0.72f);
            }
        }).bounds(bx, by, bw, bh).build());
    }

    private Component getVfxButtonLabel() {
        return VfxConfig.isEnhanced()
                ? Component.literal("§a✦ 特效增强: 开")
                : Component.literal("§7特效增强: 关");
    }

    @Override
    protected void renderBg(GuiGraphics ctx, float delta, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // 外金框 + 深紫星海底板
        ctx.fill(x - 2, y - 2, x + imageWidth + 2, y + imageHeight + 2, 0xFFD4AF37);
        ctx.fill(x, y, x + imageWidth, y + imageHeight, 0xF0111426);
        ctx.fill(x, y, x + imageWidth, y + 19, 0xFF1C2140);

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
    protected void renderLabels(GuiGraphics ctx, int mouseX, int mouseY) {
        ctx.drawCenteredString(this.font, this.title, this.imageWidth / 2, 6, 0xFFFFD166);
        ctx.drawString(this.font, "§7[B]切换核心  [Z]释放  [Shift+Z]副技", 14, 48, 0xB8C5E8);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx);
        super.render(ctx, mouseX, mouseY, delta);
        this.renderTooltip(ctx, mouseX, mouseY);
    }
}
