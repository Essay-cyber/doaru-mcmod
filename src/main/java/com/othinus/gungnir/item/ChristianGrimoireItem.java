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
 * 《十字教魔导圣典》：十字教体系专属交互式分支引导书！
 * 右键打开交互式引导界面并直接跳转至「十字教体系」分支树，同时解锁「十字教魔术师」位阶。
 */
public class ChristianGrimoireItem extends Item {

    public ChristianGrimoireItem() {
        super(new Settings().maxCount(1).rarity(Rarity.RARE));
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("《十字教魔导圣典》", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            GrimoireClientOpener.openChristianGrimoire();
        } else if (user instanceof ServerPlayerEntity sp) {
            PlayerMagicData.unlockChristianTier(sp, 1);
            sp.getServerWorld().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.2f, 1.05f);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("记载着三大旧教、天草式圣人、神之右席与伯利恒之星的十字教圣典。", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, true));
        tooltip.add(Text.literal("§e右键翻开圣典：§f查看 5×5 大圣堂搭法、十字教术式进度与全派系仪式"));
        tooltip.add(Text.literal("§7※ 手持本圣典右键 5×5 大圣堂圣坛可升华为「魔道书原典 · 自动书记」"));
    }
}
