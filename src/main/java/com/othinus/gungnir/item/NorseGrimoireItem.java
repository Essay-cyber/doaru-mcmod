package com.othinus.gungnir.item;

import com.othinus.gungnir.client.GrimoireClientOpener;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 《北欧卢恩魔导书》：可打开的图形化分支引导书！
 * 右键打开交互式北欧魔法分支界面，查看所有分支节点、实时术式掌握进度与 7×7 祭坛仪式。
 */
public class NorseGrimoireItem extends Item {

    public NorseGrimoireItem() {
        super(new Settings().maxCount(1).rarity(Rarity.RARE));
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("《北欧卢恩魔导书》", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, true, false);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            GrimoireClientOpener.openNorseGrimoire();
        } else if (user instanceof ServerPlayerEntity sp) {
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_RUNE_MAGE);
            sp.getServerWorld().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.2f, 0.9f);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("记载着世界树、布伦希德圣人与全能神托尔的北欧魔导书。", RainbowTextUtil.PHASE_COSMIC_PALETTE, 0.9f, true));
        tooltip.add(Text.literal("§e右键翻开引导书：§f浏览完整分支节点树、实时术式进度与 7×7 神殿祭坛仪式"));
    }
}
