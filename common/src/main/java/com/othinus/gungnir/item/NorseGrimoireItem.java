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
 * 《北欧卢恩魔导书》：可打开的图形化分支引导书！
 * 右键打开交互式北欧魔法分支界面，查看所有分支节点、实时术式掌握进度与 7×7 祭坛仪式。
 */
public class NorseGrimoireItem extends Item {

    public NorseGrimoireItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("《北欧卢恩魔导书》", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, true, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) {
            GrimoireClientOpener.openNorseGrimoire();
        } else if (user instanceof ServerPlayer sp) {
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_RUNE_MAGE);
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2f, 0.9f);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("记载着世界树、布伦希德圣人与全能神托尔的北欧魔导书。", RainbowTextUtil.PHASE_COSMIC_PALETTE, 0.9f, true));
        tooltip.add(Component.literal("§e右键翻开引导书：§f浏览完整分支节点树、实时术式进度与 7×7 神殿祭坛仪式"));
    }
}
