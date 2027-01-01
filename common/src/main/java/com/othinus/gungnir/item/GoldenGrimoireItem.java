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
 * 《黄金黎明秘仪典籍》：黄金黎明体系专属交互式引导魔导书！
 * 右键打开交互式引导书并自动切换至「黄金黎明」页签，解锁外阵新参者 (0°=0□) 位阶。
 */
public class GoldenGrimoireItem extends Item {

    public GoldenGrimoireItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("《黄金黎明秘仪典籍》", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) {
            GrimoireClientOpener.openGoldenGrimoire();
        } else if (user instanceof ServerPlayer sp) {
            PlayerMagicData.unlockGoldenTier(sp, 1);
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2f, 1.0f);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("记载着黄金黎明位阶、小秘仪塔罗、黎明晨光与马瑟斯/亚雷斯塔双顶点秘仪。", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, true));
        tooltip.add(Component.literal("§e右键翻开典籍：§f浏览 5×5 布莱斯路神殿搭法、术式进度与双顶点晋升路线"));
    }
}
