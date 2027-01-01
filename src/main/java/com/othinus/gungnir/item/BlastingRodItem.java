package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.BigBangBombEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 黄金黎明双顶点之一（10°=1□ 至圣者，人类最强魔术师）：
 * 亚雷斯塔·克劳利 [Beast666 / Perdurabo] —— 「冲击之杖 (Blasting Rod)」
 * - 精致纯 3D 黑色刻金符文魔杖建模！
 * - 短按 / [Z]：「冲击之杖 · 精神爆破 ×10」——将敌人认知中的威力放大十倍，在 42 格落点引爆 240 点穿透真伤（可破半步魔神）；
 * - 潜行+右键 / [Shift+Z]：「十亿可能性折射」——瞬间闪避脱离 14 格并在原地留影爆破 130 真伤 + 5 秒隐身抗性；
 * - [N] 终极大招 / 手持长按 2.5 秒：顶点术式「十倍宇宙大爆炸 (Big Bang Bomb ×10)」奇点坍缩→十倍增幅→超新星毁灭！
 */
public class BlastingRodItem extends Item {

    private static final int CHARGE_TICKS = 50; // 2.5 秒

    public BlastingRodItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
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
        if (world.isClientSide()) {
            if (!user.isShiftKeyDown()) user.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        ServerPlayer sp = (ServerPlayer) user;
        if (sp.isShiftKeyDown()) {
            castPossibilityShift(sp);
            return InteractionResult.SUCCESS;
        }
        sp.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayer sp)) return;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used == 10) {
            sp.displayClientMessage(RainbowTextUtil.flowing("✡ 十倍宇宙大爆炸 · 蓄力中 ✡",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        }
        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            castBigBangX10Ultimate(sp);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castTenfoldMentalBlast(sp);
        }
        return true;
    }

    /**
     * [Z] / 短按：冲击之杖 · 精神爆破 ×10。
     */
    public void castTenfoldMentalBlast(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 145f)) return;

        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLASTING_ROD);

        Vec3 target = sp.pick(42.0, 0.0f, false).getLocation();
        MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 3, MagicCastEffectEntity.COLOR_COSMIC);
        sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.5, target.z, 3, 2.0, 1.5, 2.0, 0);
        sw.sendParticles(ParticleTypes.REVERSE_PORTAL, target.x, target.y + 1.5, target.z, 90, 4.0, 3.0, 4.0, 0.25);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 2.8f, 1.05f);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4f, 0.65f);

        AABB box = new AABB(target.x - 9.0, target.y - 5.0, target.z - 9.0, target.x + 9.0, target.y + 7.0, target.z + 9.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                MathersGrimoireItem.dealApexDamage(sw, living, 240.0f);
                Vec3 push = living.position().subtract(target).normalize().scale(2.2);
                living.push(push.x, 0.9, push.z);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✡ 冲击之杖 · 精神爆破 ×10 ✡",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.45f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 34);
    }

    /**
     * [Shift+Z] / 潜行+右键：十亿可能性折射（瞬移脱离 + 原地残影爆破）。
     */
    public void castPossibilityShift(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 130f)) return;

        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLASTING_ROD);

        Vec3 origin = sp.position();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        Vec3 dest = origin;
        for (int i = 1; i <= 14; i++) {
            Vec3 p = origin.add(dir.scale(i));
            if (sw.getBlockState(BlockPos.containing(p.x, p.y + 1.0, p.z)).isSolid()) break;
            dest = p;
        }

        // 原地留影爆破
        MagicCastEffectEntity.spawn(sw, origin, sp.getYRot(), 2, MagicCastEffectEntity.COLOR_COSMIC);
        sw.sendParticles(ParticleTypes.END_ROD, origin.x, origin.y + 1.0, origin.z, 70, 3.0, 2.0, 3.0, 0.16);
        sw.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 2.0f, 0.7f);

        AABB box = new AABB(origin.x - 14, origin.y - 5, origin.z - 14, origin.x + 14, origin.y + 7, origin.z + 14);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                MathersGrimoireItem.dealApexDamage(sw, living, 130.0f);
            }
        }

        sp.teleportTo(sw, dest.x, dest.y, dest.z, java.util.Set.of(), sp.getYRot(), sp.getXRot(), true);
        sp.removeAllEffects();
        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 3));
        sp.displayClientMessage(RainbowTextUtil.flowing("✡ 十亿可能性折射 ✡",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.35f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 60);
    }

    /**
     * [N] 终极大招 / 手持长按 2.5 秒：顶点术式「十倍宇宙大爆炸 (Big Bang Bomb ×10)」！
     */
    public void castBigBangX10Ultimate(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 380f)) return;

        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLASTING_ROD);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BIG_BANG);

        Vec3 target = sp.pick(26.0, 0.0f, false).getLocation();
        BigBangBombEntity.spawn(sw, sp, target);

        sp.displayClientMessage(RainbowTextUtil.rainbow("✡ 十倍宇宙大爆炸 ✡", 1.7f, true), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 180);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("亚雷斯塔 · 冲击之杖 (Blasting Rod)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.55f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.flowing("✡ 10°=1□ 至圣者 · 亚雷斯塔 [Beast666] ✡", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Component.literal("短按 / [Z]：精神爆破 ×10 | 潜行：可能性折射").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("[N] / 长按右键：十倍宇宙大爆炸").withStyle(ChatFormatting.GOLD));
    }
}
