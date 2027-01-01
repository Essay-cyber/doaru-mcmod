package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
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
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 罗马正教暗部 · 神之右席「后方之水（Acqua of the Back）」核心：
 * 圣人与圣母双重资质，执掌「圣母的慈悲（惩罚缓和）」与水系大魔法！
 * - 右键 / [Z]：高压水龙卷冲击，24 格贯穿击飞并造成 82 点魔法伤害；
 * - 潜行+右键 / [Shift+Z]：「圣母的慈悲」——瞬间消除自身一切负面与圣人反噬、恢复满血，并剥离 14 格内敌人增益。
 */
public class AcquaMercyCoreItem extends Item {

    public AcquaMercyCoreItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResultHolder.success(stack);
        ServerPlayer sp = (ServerPlayer) user;
        if (sp.isShiftKeyDown()) {
            castMercyOfMary(sp);
        } else {
            castHydroTorrent(sp);
        }
        return InteractionResultHolder.success(stack);
    }

    public void castHydroTorrent(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 90f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 2.2f, 0.7f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.0f, 0.85f);

        Vec3 start = sp.getEyePosition();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 24; i++) {
            Vec3 p = start.add(dir.scale(i));
            sw.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 12, 0.8, 0.8, 0.8, 0.12);
            sw.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 6, 0.6, 0.6, 0.6, 0.08);
            AABB box = new AABB(p.x - 2.2, p.y - 2.0, p.z - 2.2, p.x + 2.2, p.y + 2.0, p.z + 2.2);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.clearFire();
                    living.hurtTime = 0;
                    living.invulnerableTime = 0;
                    living.hurt(sw.damageSources().magic(), 82.0f);
                    living.push(dir.x * 1.9, 0.75, dir.z * 1.9);
                }
            }
        }
        sp.getCooldowns().addCooldown(this, 34);
    }

    public void castMercyOfMary(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 115f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        sp.removeAllEffects();
        sp.clearFire();
        sp.setHealth(sp.getMaxHealth());
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 2));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 2));

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_FROST);
        sw.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 1.2, sp.getZ(), 90, 3.0, 2.0, 3.0, 0.2);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.2f, 1.15f);

        AABB box = new AABB(sp.getX() - 14, sp.getY() - 5, sp.getZ() - 14, sp.getX() + 14, sp.getY() + 7, sp.getZ() + 14);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.removeAllEffects();
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 圣母的慈悲 ✟",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(this, 90);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神之右席 · 后方之水 (圣母的慈悲)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("罗马正教暗部 · 神之右席「后方之水 (Acqua)」").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("右键 / [Z]：高压水龙卷冲击，24 格贯穿击飞 (82 伤害，耗魔 90)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("潜行+右键 / [Shift+Z]：「圣母的慈悲」满血净化一切负面/圣人反噬并剥离敌方增益 (耗魔 115)").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("※ 可装入「魔导核心匣」[K] | 升华伯利恒之星必备媒介").withStyle(ChatFormatting.GRAY));
    }
}
