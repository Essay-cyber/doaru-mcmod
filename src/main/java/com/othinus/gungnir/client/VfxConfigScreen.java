package com.othinus.gungnir.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge 模组列表原生「配置」界面 —— 深紫金星空风格「魔法特效增强」设置面板。
 */
public class VfxConfigScreen extends Screen {

    @Nullable
    private final Screen parent;
    private Button toggleBtn;

    private static final int PANEL_W = 292;
    private static final int PANEL_H = 196;

    public VfxConfigScreen(@Nullable Screen parent) {
        super(Component.literal("✦ 魔法特效增强设置 ✦"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        this.toggleBtn = addRenderableWidget(Button.builder(getToggleLabel(), btn -> {
            boolean on = VfxConfig.toggleEnhanced();
            btn.setMessage(getToggleLabel());
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, on ? 1.45f : 0.72f);
            }
        }).bounds(left + 46, top + 40, 200, 22).build());

        addRenderableWidget(Button.builder(Component.literal("完成并返回"), btn -> onClose())
                .bounds(left + 86, top + PANEL_H - 30, 120, 20).build());
    }

    private Component getToggleLabel() {
        return VfxConfig.isEnhanced()
                ? Component.literal("§a✦ 特效增强：已开启 ✦")
                : Component.literal("§7特效增强：已关闭（标准）");
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        int left = (this.width - PANEL_W) / 2;
        int top = (this.height - PANEL_H) / 2;

        // 外金框 + 深邃星空紫底板
        ctx.fill(left - 2, top - 2, left + PANEL_W + 2, top + PANEL_H + 2, 0xFFD4AF37);
        ctx.fill(left, top, left + PANEL_W, top + PANEL_H, 0xF2101324);
        ctx.fill(left, top, left + PANEL_W, top + 24, 0xFF1C2140);
        ctx.drawCenteredString(this.font, this.title, left + PANEL_W / 2, top + 8, 0xFFFFD166);

        int tx = left + 18;
        int ty = top + 72;
        ctx.drawString(this.font, "§e快捷键：§f游戏内随时按 §b[O] 键 §f实时热切换", tx, ty, 0xFFE6ECFF);
        ctx.drawString(this.font, "§7无需重启游戏，切换后立即生效并自动保存。", tx, ty + 13, 0xFF9AA8C7);
        ctx.fill(tx, ty + 27, left + PANEL_W - 18, ty + 28, 0x66D4AF37);

        ctx.drawString(this.font, "§6开启「特效增强」后将激活：", tx, ty + 34, 0xFFFFD166);
        ctx.drawString(this.font, "§a• §f立体符文穹顶笼与跃动高压魔术电弧环", tx + 4, ty + 47, 0xFFD8E4FF);
        ctx.drawString(this.font, "§a• §f双层全息施法阵与元素串联悬浮星环", tx + 4, ty + 59, 0xFFD8E4FF);
        ctx.drawString(this.font, "§a• §f十大终极仪式专属映画级升级演出", tx + 4, ty + 71, 0xFFD8E4FF);
        ctx.drawString(this.font, "§a• §f龙王之颚破界雷霆（零魔法阵）", tx + 4, ty + 83, 0xFFD8E4FF);
        ctx.drawString(this.font, "§a• §f拔刀剑残影耀斑与电磁炮螺旋电弧", tx + 4, ty + 95, 0xFFD8E4FF);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
