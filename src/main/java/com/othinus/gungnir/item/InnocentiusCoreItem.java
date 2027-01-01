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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 英国清教 · 必要恶教会 · 史提尔·马格努斯（Fortis931）符文核心：
 * 「猎杀魔女之王（Innocentius / 纯白之炎）」——3000℃ 符文火焰巨人！
 * - 右键 / [Z]：在视线落点刻下火焰符文阵，降下 3000℃ 纯白之炎巨人猛击（半径 7 格高额烈焰爆炸）；
 * - 潜行+右键 / [Shift+Z]：以自身为中心展开半径 9 格「符文火域」，灼烧敌群并赋予自身抗火。
 */
public class InnocentiusCoreItem extends Item {

    public InnocentiusCoreItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResult.SUCCESS;

        ServerPlayer sp = (ServerPlayer) user;
        ServerLevel sw = (ServerLevel) world;

        if (sp.isShiftKeyDown()) {
            castRuneFireDomain(sp);
        } else {
            castInnocentiusStrike(sp);
        }
        return InteractionResult.SUCCESS;
    }

    public void castInnocentiusStrike(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 75f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_INNOCENTIUS);

        HitResult hit = sp.pick(28.0, 0.0f, false);
        Vec3 target = hit.getLocation();

        MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 2, MagicCastEffectEntity.COLOR_FIRE);
        sw.sendParticles(ParticleTypes.FLAME, target.x, target.y + 1.5, target.z, 120, 2.8, 3.5, 2.8, 0.14);
        sw.sendParticles(ParticleTypes.LAVA, target.x, target.y + 1.0, target.z, 40, 2.2, 2.0, 2.2, 0.1);
        sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.5, target.z, 2, 1.0, 1.0, 1.0, 0);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.2f, 0.85f);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 2.0f, 0.6f);

        AABB box = new AABB(target.x - 7.0, target.y - 4.0, target.z - 7.0, target.x + 7.0, target.y + 7.0, target.z + 7.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.igniteForSeconds(10);
                living.hurtServer(sw, sw.damageSources().inFire(), 52.0f);
                living.push(0, 0.65, 0);
            }
        }
        sp.getCooldowns().addCooldown(new ItemStack(this), 36);
    }

    public void castRuneFireDomain(ServerPlayer sp) {
        if (!PlayerMagicData.consumeMana(sp, 95f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_INNOCENTIUS);

        sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0));
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_FIRE);
        sw.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 0.5, sp.getZ(), 160, 5.5, 1.2, 5.5, 0.08);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.2f, 0.8f);

        AABB box = new AABB(sp.getX() - 9.0, sp.getY() - 3.0, sp.getZ() - 9.0, sp.getX() + 9.0, sp.getY() + 5.0, sp.getZ() + 9.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.igniteForSeconds(12);
                living.hurtServer(sw, sw.damageSources().magic(), 44.0f);
                Vec3 push = living.position().subtract(sp.position()).normalize().scale(1.4);
                living.push(push.x, 0.45, push.z);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 猎杀魔女之王 · 符文火域 ✟",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 60);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("符文核心 · 猎杀魔女之王 (Innocentius)", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("英国清教 · 必要恶教会 · 史提尔·马格努斯 [Fortis931]").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("右键 / [Z]：在落点召唤 3000℃ 纯白之炎巨人猛击 (耗魔 75)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("潜行+右键 / [Shift+Z]：展开 9 格符文火域并赋予自身抗火 (耗魔 95)").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("※ 可装入「魔导核心匣」[K] 快捷施放").withStyle(ChatFormatting.GRAY));
    }
}
