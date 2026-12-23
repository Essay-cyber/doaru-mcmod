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
 * 《黄金黎明秘仪典籍》：黄金黎明体系专属交互式引导魔导书！
 * 右键打开交互式引导书并自动切换至「黄金黎明」页签，解锁外阵新参者 (0°=0□) 位阶。
 */
public class GoldenGrimoireItem extends Item {

    public GoldenGrimoireItem() {
        super(new Settings().maxCount(1).rarity(Rarity.RARE));
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("《黄金黎明秘仪典籍》", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            GrimoireClientOpener.openGoldenGrimoire();
        } else if (user instanceof ServerPlayerEntity sp) {
            PlayerMagicData.unlockGoldenTier(sp, 1);
            sp.getServerWorld().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.2f, 1.0f);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("记载着黄金黎明位阶、小秘仪塔罗、黎明晨光与马瑟斯/亚雷斯塔双顶点秘仪。", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, true));
        tooltip.add(Text.literal("§e右键翻开典籍：§f浏览 5×5 布莱斯路神殿搭法、术式进度与双顶点晋升路线"));
    }
}
