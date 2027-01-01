package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.ProserpinaRitualEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * 希腊-罗马神话系魔神 · 普洛塞庇娜（Proserpina）灵装 —— 「冥河一炬（Torch of Styx）」：
 * （生存模式不可获得，持有即成为完美魔神：绝对防御、免疫指令与虚空、无限魔力与创造飞行）
 * - 左键：无穷大绝对抹杀（可击杀创造模式玩家，但对另一位完美魔神无效）；
 * - 点击右键（短按）：切换形态【春之女神】（默认）↔【冥河女神】；
 * - 长按右键 10 秒（200 ticks）：
 *   · 【春之女神】：以玩家为中心升起红绿色魔法阵，3 秒后向地面释放光束，赐予所有实体一次免疫死亡效果并令农作物/树苗成熟；若已释放【神罚·春逝】则将世界恢复原样！
 *   · 【冥河女神】（神罚·春逝）：头顶 10 格以上展开蓝白色魔法阵与旋转正二十面体，3 秒后大雪纷飞，全图随机化为蓝冰/浮冰，半径 100 格圆周升起 16 柱巨型冰刺，抹杀除完美魔神外的所有实体！
 */
public class StyxTorchItem extends Item {

    public static final int CHARGE_TICKS = 200; // 长按 10 秒
    private static final String FORM_KEY = "ProserpinaForm"; // 0 = 春之女神(默认), 1 = 冥河女神

    public static final int[] SPRING_PALETTE = {0x2ECC71, 0xFF6B81, 0x55EFC4, 0xFF4757};
    public static final int[] STYX_PALETTE = {0x74B9FF, 0xE8F8FF, 0x00D2D3, 0xA4B0BE};

    public StyxTorchItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    public static boolean isStyxForm(ItemStack stack) {
        return com.othinus.gungnir.util.NbtUtil.getInt(stack, FORM_KEY) == 1;
    }

    public static void toggleForm(ItemStack stack) {
        int next = isStyxForm(stack) ? 0 : 1;
        com.othinus.gungnir.util.NbtUtil.putInt(stack, FORM_KEY, next);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide()) {
            GungnirProtection.obliterate(target, attacker);
        }
        return true;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return 72000;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.getCooldowns().isOnCooldown(new ItemStack(this))) {
            return InteractionResult.FAIL;
        }
        user.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getUseDuration(stack, user) - remainingUseTicks;
        boolean styx = isStyxForm(stack);

        if (world.isClientSide()) {
            // 蓄力粒子反馈
            if (used > 10 && used < CHARGE_TICKS && used % 2 == 0) {
                double r = 1.6 + (used / (double) CHARGE_TICKS) * 2.5;
                double a = used * 0.28;
                world.addParticle(
                        styx ? ParticleTypes.SNOWFLAKE : ParticleTypes.HAPPY_VILLAGER,
                        user.getX() + Math.cos(a) * r,
                        user.getY() + 1.0 + (styx ? 1.5 : 0.2),
                        user.getZ() + Math.sin(a) * r,
                        0, 0.08, 0);
            } else if (used >= CHARGE_TICKS) {
                if (user instanceof Player p) {
                    p.getCooldowns().addCooldown(new ItemStack(this), 40);
                }
                user.stopUsingItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayer sp)) return;

        // 蓄力倒计时简洁提示
        if (used == 20 || used == 60 || used == 100 || used == 140 || used == 180) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            String title = styx ? "❄ 神罚·春逝 蓄力 (" + leftSec + "s) ❄" : "✿ 春之女神 蓄力 (" + leftSec + "s) ✿";
            sp.displayClientMessage(RainbowTextUtil.flowing(title, styx ? STYX_PALETTE : SPRING_PALETTE, 1.3f, true, false), true);
        }

        // 满 10 秒：自动取消右键状态并设 2 秒防误触冷却，释放终极权能！
        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            sp.getCooldowns().addCooldown(new ItemStack(this), 40);
            ServerLevel sw = sp.serverLevel();

            ProserpinaRitualEntity.spawn(sw, sp, sp.position(),
                    styx ? ProserpinaRitualEntity.MODE_STYX : ProserpinaRitualEntity.MODE_SPRING);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.2f, styx ? 0.85f : 1.15f);

            if (styx) {
                sp.displayClientMessage(RainbowTextUtil.flowing("❄ 神罚 · 春逝 ❄", STYX_PALETTE, 1.6f, true, false), true);
            } else {
                sp.displayClientMessage(RainbowTextUtil.flowing("✿ 春之女神 · 万物苏生 ✿", SPRING_PALETTE, 1.6f, true, false), true);
            }
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;

        int used = getUseDuration(stack, user) - remainingUseTicks;
        // 短按/点击右键（未满 10 秒，且 ≤ 15 ticks 视为点击切换形态）
        if (used <= 15) {
            toggleForm(stack);
            boolean styx = isStyxForm(stack);
            sp.serverLevel().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, styx ? 0.75f : 1.35f);
            sp.displayClientMessage(RainbowTextUtil.flowing(
                    styx ? "❄ 形态切换：冥河女神 ❄" : "✿ 形态切换：春之女神 ✿",
                    styx ? STYX_PALETTE : SPRING_PALETTE, 1.4f, true, false), true);
        }
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        boolean styx = isStyxForm(stack);
        String label = styx ? "普洛塞庇娜 · 冥河一炬 [冥河女神]" : "普洛塞庇娜 · 冥河一炬 [春之女神]";
        return RainbowTextUtil.flowing(label, styx ? STYX_PALETTE : SPRING_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        boolean styx = isStyxForm(stack);
        tooltip.add(RainbowTextUtil.rainbow("✦ 冥后魔神 · 普洛塞庇娜 ✦", 1.3f, true));
        tooltip.add(Component.literal("点击右键：切换形态【" + (styx ? "冥河女神" : "春之女神") + "】").withStyle(styx ? ChatFormatting.AQUA : ChatFormatting.GREEN));
        tooltip.add(Component.literal("长按右键 10 秒：春之苏生 / 神罚·春逝").withStyle(ChatFormatting.YELLOW));
    }
}
