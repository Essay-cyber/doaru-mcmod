package com.othinus.gungnir.item;

import com.othinus.gungnir.magic.MagicCoreInventory;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 「世界树魔导杖（Runic Staff）」——便捷施放魔法核心的专属魔导法杖：
 * - 右键：直接引导施放「魔导核心匣」中当前激活的魔法核心技能，且魔力消耗降低 20%！
 * - 潜行 + 右键：快速循环切换魔导核心匣中已装载的魔法核心，无需记忆快捷键！
 */
public class RunicStaffItem extends Item {

    public RunicStaffItem() {
        super(new Settings().maxCount(1).rarity(Rarity.RARE));
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("世界树魔导杖", RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, true, false);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            if (sp.isSneaking()) {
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
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("「镌刻世界树卢恩回路的魔导催化法杖」", RainbowTextUtil.PHASE_COSMIC_PALETTE, 0.95f, false));
        tooltip.add(Text.literal("§e【右键】§f直接施放魔导核心匣中当前激活的魔法技能（§a魔力消耗 -20%§f）"));
        tooltip.add(Text.literal("§b【潜行 + 右键】§f快速切换魔导核心匣中的下一个魔法核心"));
        tooltip.add(Text.literal("§7※ 按 [K] 键打开魔导核心匣装入卢恩石板、托尔雷核或不完全魔神核心"));
    }
}
