package com.othinus.gungnir.item;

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
 * 俄罗斯成教 · 歼灭白书首领 · 瓦西里莎「食人魔女圣像（生命之水）」：
 * 召唤“鸡脚小屋的食人婆婆（Baba Yaga）”掌管的「生命之水」：
 * - 右键 / [Z]：瞬间高额再生（回复 18 血 + 生命恢复 III + 伤害吸收 III）并震退周围 8 格敌对生物（对亡灵造成额外除魔重创）。
 */
public class BabaYagaRelicItem extends Item {

    public BabaYagaRelicItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResultHolder.success(stack);

        ServerPlayer sp = (ServerPlayer) user;
        castWaterOfLife(sp);
        return InteractionResultHolder.success(stack);
    }

    public void castWaterOfLife(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 85f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_BABA_YAGA);

        // 惊人的生命之水再生秘仪
        sp.heal(18.0f);
        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 2));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_FROST);
        sw.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 1.0, sp.getZ(), 80, 2.0, 1.5, 2.0, 0.2);
        sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 45, 2.2, 1.5, 2.2, 0.08);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 1.9f, 1.1f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.6f, 0.9f);

        AABB box = new AABB(sp.getX() - 8.5, sp.getY() - 3.0, sp.getZ() - 8.5, sp.getX() + 8.5, sp.getY() + 5.0, sp.getZ() + 8.5);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                float dmg = living.isInvertedHealAndHarm() ? 65.0f : 32.0f;
                living.hurt(sw.damageSources().magic(), dmg);
                Vec3 push = living.position().subtract(sp.position()).normalize().scale(1.6);
                living.push(push.x, 0.5, push.z);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 生命之水 ✟",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.2f, true, false), true);
        sp.getCooldowns().addCooldown(this, 80);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("食人魔女圣像 · 生命之水", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.2f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("俄罗斯成教 · 歼灭白书 · 瓦西里莎秘仪灵装").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("右键 / [Z]：汲取「生命之水」瞬间回复 18 血 + 再生/护盾，并除魔震退周围敌人 (耗魔 85)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("※ 对亡灵生物造成双倍除魔重创 | 可装入「魔导核心匣」[K]").withStyle(ChatFormatting.GRAY));
    }
}
