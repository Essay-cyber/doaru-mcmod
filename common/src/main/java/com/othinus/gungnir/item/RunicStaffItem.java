package com.othinus.gungnir.item;

import com.othinus.gungnir.magic.MagicCoreInventory;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * 「世界树魔导杖（Runic Staff）」——便捷施放魔法核心的专属魔导法杖：
 * - 右键：直接引导施放「魔导核心匣」中当前激活的魔法核心技能，且魔力消耗降低 20%！
 * - 潜行 + 右键：快速循环切换魔导核心匣中已装载的魔法核心，无需记忆快捷键！
 */
public class RunicStaffItem extends Item {

    public RunicStaffItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("世界树魔导杖", RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, true, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                MagicCoreInventory.cycleActiveCore(sp);
            } else {
                PlayerMagicData.beginStaffDiscount();
                try {
                    MagicCoreInventory.castActiveCore(sp);
                } finally {
                    PlayerMagicData.endStaffDiscount();
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("「镌刻世界树卢恩回路的魔导催化法杖」", RainbowTextUtil.PHASE_COSMIC_PALETTE, 0.95f, false));
        tooltip.add(Component.literal("§e【右键】§f直接施放魔导核心匣中当前激活的魔法技能（§a魔力消耗 -20%§f）"));
        tooltip.add(Component.literal("§b【潜行 + 右键】§f快速切换魔导核心匣中的下一个魔法核心"));
        tooltip.add(Component.literal("§7※ 按 [K] 键打开魔导核心匣装入卢恩石板、托尔雷核或不完全魔神核心"));
    }
}
