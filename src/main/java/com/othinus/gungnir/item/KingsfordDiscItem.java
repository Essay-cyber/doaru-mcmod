package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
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
 * 蔷薇十字 · 魔法之母「安娜·金斯福德 (Anna Kingsford)」灵装 —— 「始祖之印 · 唱歌的圆盘」：
 * 仅次于完美魔神的顶级超绝者（仅限创造模式/指令，生存不可合成）：
 * - 被动：近乎无穷的防御（免疫一切常规与低阶伤害，仅同等位阶强者与魔神可伤）；
 * - 短按 / [Z]：「直线 & 占星术水象散弹」划出世界分割直线并齐射水象星座高压星流（近乎无穷伤害，秒杀非完美魔神）；
 * - 潜行+右键 / [Shift+Z]：「四大元素吞噬 & 偏移」剥夺 24 格空间活力令敌人窒息寂灭，同时恢复自身全状态；
 * - [N] 终极大招 / 手持长按 2.5s：「唱歌的圆盘 (Soror, Kingsford, 1888)」大宇宙行星圆盘封缄与近乎无穷裁决！
 */
public class KingsfordDiscItem extends Item {

    private static final int CHARGE_TICKS = 50;

    public KingsfordDiscItem() {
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
            castFourElementsDevour(sp);
            return InteractionResult.SUCCESS;
        }
        sp.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayer sp)) return;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            castSingingDiscUltimate(sp);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castStraightLineAstrology(sp);
        }
        return true;
    }

    public void castStraightLineAstrology(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        ServerLevel sw = sp.serverLevel();

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 2.4f, 1.35f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.0f, 1.3f);

        Vec3 eye = sp.getEyePosition();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 48; i++) {
            Vec3 p = eye.add(dir.scale(i));
            sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 0.25, 0.25, 0.25, 0.02);
            if (i % 2 == 0) sw.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 6, 0.5, 0.5, 0.5, 0.1);
            AABB box = new AABB(p.x - 2.6, p.y - 2.4, p.z - 2.6, p.x + 2.6, p.y + 2.4, p.z + 2.6);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
                }
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✿ 直线 · 水象占星术 ✿", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.45f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 24);
    }

    public void castFourElementsDevour(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        ServerLevel sw = sp.serverLevel();

        sp.removeAllEffects();
        sp.setHealth(sp.getMaxHealth());
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.5, sp.getZ(), 120, 8.0, 3.0, 8.0, 0.15);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.6f, 0.9f);

        AABB box = sp.getBoundingBox().inflate(24.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✿ 四大元素吞噬 · 偏移 ✿", RainbowTextUtil.GOD_GOLD_PALETTE, 1.45f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 45);
    }

    public void castSingingDiscUltimate(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        ServerLevel sw = sp.serverLevel();

        Vec3 target = sp.pick(32.0, 0.0f, false).getLocation();
        RosicrucianDomainEntity.spawn(sw, sp, target, RosicrucianDomainEntity.MODE_KINGSFORD);

        sp.displayClientMessage(RainbowTextUtil.rainbow("✿ 唱歌的圆盘 · Soror, Kingsford, 1888 ✿", 1.65f, true), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 100);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("安娜·金斯福德 · 唱歌的圆盘", RainbowTextUtil.GOD_GOLD_PALETTE, 1.55f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.flowing("✿ 魔法之母 · 唱歌的圆盘 ✿", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false));
        tooltip.add(Component.literal("短按 / [Z]：占星术 | 潜行：四元素偏移").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("[N] / 长按右键：大宇宙行星封缄").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
