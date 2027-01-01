package com.othinus.gungnir.item;

import com.othinus.gungnir.client.GrimoireClientOpener;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * 《十字教魔导圣典》：十字教体系专属交互式分支引导书！
 * 右键打开交互式引导界面并直接跳转至「十字教体系」分支树，同时解锁「十字教魔术师」位阶。
 */
public class ChristianGrimoireItem extends Item {

    public ChristianGrimoireItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("《十字教魔导圣典》", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) {
            GrimoireClientOpener.openChristianGrimoire();
        } else if (user instanceof ServerPlayer sp) {
            PlayerMagicData.unlockChristianTier(sp, 1);
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2f, 1.05f);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("记载着三大旧教、天草式圣人、神之右席与伯利恒之星的十字教圣典。", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, true));
        tooltip.add(Component.literal("§e右键翻开圣典：§f查看 5×5 大圣堂搭法、十字教术式进度与全派系仪式"));
        tooltip.add(Component.literal("§7※ 手持本圣典右键 5×5 大圣堂圣坛可升华为「魔道书原典 · 自动书记」"));
    }
}
