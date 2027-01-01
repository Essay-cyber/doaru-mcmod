package com.othinus.gungnir.blade;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.RainbowTextUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * 拔刀剑物品通用生命周期辅助类：
 * 统一接管 use / usageTick / onStoppedUsing / 极简成长 Tooltip，
 * 让任何实现 {@link SlashBladeWeapon} 的武器仅需几行即可拥有完整格挡、居合蓄力 SA、闪光提示与成长展示！
 */
public final class SlashBladeItemHelper {

    public static final int MAX_USE_TIME = 72000;

    private SlashBladeItemHelper() {}

    public static ItemUseAnimation getUseAction() {
        return ItemUseAnimation.BLOCK;
    }

    public static InteractionResult handleUse(Level world, Player user, InteractionHand hand, SlashBladeWeapon blade) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        user.startUsingItem(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer sp) {
            SlashBladeCombatManager.onStartGuard(sp, stack);
        }
        return InteractionResult.CONSUME;
    }

    public static void handleUsageTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks, SlashBladeWeapon blade) {
        int used = MAX_USE_TIME - remainingUseTicks;
        SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();

        if (world.isClientSide()) {
            // 蓄力到达 SA 阈值与二段满蓄时，刀身/身侧闪出标志性居合闪光粒子
            if (used == p.saChargeTicks() || used == p.fullChargeTicks()) {
                for (int i = 0; i < 10; i++) {
                    double a = i * (Math.PI * 2.0 / 10.0);
                    world.addParticle(ParticleTypes.END_ROD,
                            user.getX() + Math.cos(a) * 0.9,
                            user.getY() + 1.05,
                            user.getZ() + Math.sin(a) * 0.9,
                            Math.cos(a) * 0.08, 0.03, Math.sin(a) * 0.08);
                }
            } else if (used > 8 && used % 3 == 0) {
                double a = used * 0.42;
                double r = 1.1 + Math.min(1.2, used * 0.015);
                world.addParticle(ParticleTypes.CRIT,
                        user.getX() + Math.cos(a) * r,
                        user.getY() + 0.9 + (used % 12) * 0.04,
                        user.getZ() + Math.sin(a) * r,
                        0, 0.02, 0);
            }
            return;
        }

        if (!(user instanceof ServerPlayer sp)) return;
        ServerLevel sw = sp.serverLevel();

        // 允许特定武器在长蓄期间触发额外终极技（如科隆尊 5 秒 FLAMING_SWORD）
        if (blade.onBladeChargeTick(sw, sp, stack, used)) {
            return;
        }

        if (used == p.saChargeTicks()) {
            // SA 一段蓄满清脆刀鸣！
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.15f, 1.55f);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.65f, 1.85f);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ SA 就绪 · " + p.saName() + " ✦", p.titlePalette(), 1.4f, true, false), true);
        } else if (used == p.fullChargeTicks()) {
            // 二段极蓄共鸣！
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.45f, 1.95f);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, 1.95f);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 极蓄完成 · " + p.saName() + " ✦", p.titlePalette(), 1.6f, true, false), true);
        }
    }

    public static boolean handleStoppedUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks, SlashBladeWeapon blade) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(stack)) return false;

        int used = MAX_USE_TIME - remainingUseTicks;
        SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();
        ServerLevel sw = sp.serverLevel();

        if (used >= p.saChargeTicks()) {
            if (p.saManaCost() > 0 && !PlayerMagicData.consumeMana(sp, p.saManaCost())) {
                return false;
            }
            boolean fullCharge = used >= p.fullChargeTicks();
            SlashBladeCombatManager.CombatState st = SlashBladeCombatManager.get(sp.getUUID());
            int rank = SlashBladeCombatManager.computeRankIndex(st.styleScore);
            SlashBladeCombatManager.markBladeDrawn(sp, stack);
            blade.triggerSlashArt(sw, sp, stack, rank, fullCharge);
            SlashBladeCombatManager.addStyleScore(sp, fullCharge ? 48f : 32f, 50,
                    (fullCharge ? "极·" : "") + p.saName(), p.primaryColor());
            SlashBladeWeapon.addProudSoul(stack, fullCharge ? 18 : 10);
            sp.getCooldowns().addCooldown(stack, fullCharge ? 24 : 18);
            return true;
        } else if (used <= 14) {
            // 短按松手触发快捷剑技（若武器定义了快捷技）
            if (blade.triggerQuickArt(sw, sp, stack, sp.isShiftKeyDown())) {
                SlashBladeCombatManager.markBladeDrawn(sp, stack);
                return true;
            }
        }
        return false;
    }

    /** 极简拔刀剑成长行（严守 Tooltip 极简规范：不堆砌长文，只留斩敌/耀魂/锻造一行）。 */
    public static void appendBladeGrowthLine(ItemStack stack, List<Component> tooltip) {
        int kills = SlashBladeWeapon.getKills(stack);
        int soul = SlashBladeWeapon.getProudSoul(stack);
        int refine = SlashBladeWeapon.getRefine(stack);
        String line = "斩敌 " + kills + " | 耀魂 " + soul + (refine > 0 ? " | 锻造 +" + refine : "");
        tooltip.add(Component.literal(line).withStyle(ChatFormatting.DARK_AQUA));
    }
}
