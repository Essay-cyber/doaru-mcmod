package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 罗马正教暗部 · 神之右席「前方之风（Vento of the Front）」核心：
 * - 右键 / [Z]：「空气钝器」——虚空具现铁丝巨槌砸击落点，造成 78 点重创与巨幅击飞；
 * - 潜行+右键 / [Shift+Z]：「天谴术式（天罚术式）」——夺取半径 28 格内所有敌意目标的意识（窒息/失明/缓慢 IV/虚弱 III/重创）。
 */
public class VentoHammerCoreItem extends Item {

    public VentoHammerCoreItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        ServerPlayer sp = (ServerPlayer) user;
        if (sp.isShiftKeyDown()) {
            castDivinePunishment(sp);
        } else {
            castAirHammer(sp);
        }
        return InteractionResult.SUCCESS;
    }

    public void castAirHammer(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 95f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        HitResult hit = sp.pick(26.0, 0.0f, false);
        Vec3 target = hit.getLocation();

        MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 3, MagicCastEffectEntity.COLOR_THUNDER);
        sw.sendParticles(ParticleTypes.CLOUD, target.x, target.y + 1.2, target.z, 65, 3.0, 2.0, 3.0, 0.25);
        sw.sendParticles(ParticleTypes.SONIC_BOOM, target.x, target.y + 1.5, target.z, 2, 1.0, 0.5, 1.0, 0);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 2.4f, 0.85f);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5f, 0.8f);

        AABB box = new AABB(target.x - 7.5, target.y - 4.0, target.z - 7.5, target.x + 7.5, target.y + 6.0, target.z + 7.5);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.hurtServer(sw, sw.damageSources().magic(), 78.0f);
                Vec3 push = living.position().subtract(target).normalize().scale(2.0);
                living.push(push.x, 1.1, push.z);
            }
        }
        sp.getCooldowns().addCooldown(new ItemStack(this), 36);
    }

    public void castDivinePunishment(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 140f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_COSMIC);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.6f, 0.6f);

        AABB box = new AABB(sp.getX() - 28, sp.getY() - 12, sp.getZ() - 28, sp.getX() + 28, sp.getY() + 16, sp.getZ() + 28);
        int affected = 0;
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                boolean hostile = (living instanceof Monster)
                        || (living.getLastHurtByMob() == sp)
                        || (living instanceof Player && living != sp);
                if (!hostile) continue;
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 140, 0));
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 3));
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 64.0f);
                sw.sendParticles(ParticleTypes.SMOKE, living.getX(), living.getY() + 1.2, living.getZ(), 18, 0.5, 0.8, 0.5, 0.05);
                affected++;
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 天谴术式 ✟",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 80);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神之右席 · 前方之风 (天罚核心)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("罗马正教暗部 · 神之右席「前方之风 (Vento)」").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("右键 / [Z]：召唤虚空「空气钝器」巨槌轰击落点 (78 伤害 + 强击飞，耗魔 95)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("潜行+右键 / [Shift+Z]：「天谴术式」夺取 28 格内敌意目标意识并窒息压制 (耗魔 140)").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("※ 可装入「魔导核心匣」[K] | 升华伯利恒之星必备媒介").withStyle(ChatFormatting.GRAY));
    }
}
