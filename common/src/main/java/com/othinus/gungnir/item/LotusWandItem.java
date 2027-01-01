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
 * 罗马正教 / 英国清教 · 雅妮丝部队灵装「莲花杖（Lotus Wand）」：
 * 象征第五元素「以太」的银制仪式灵装，是十字教体系的入门核心装备。
 * - 右键：释放「以太波动冲击」，沿准星 20 格穿透造成魔法伤害并击退敌人；
 * - 潜行+右键：发动「净化祈祷」，清除自身负面效果并恢复 6 点生命。
 */
public class LotusWandItem extends Item {

    public LotusWandItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResultHolder.success(stack);

        ServerPlayer sp = (ServerPlayer) user;
        ServerLevel sw = (ServerLevel) world;

        if (sp.isShiftKeyDown()) {
            if (!PlayerMagicData.consumeMana(sp, 35f)) return InteractionResultHolder.fail(stack);
            PlayerMagicData.unlockChristianTier(sp, 1);
            PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_LOTUS);
            sp.removeAllEffects();
            sp.heal(6.0f);
            sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0));
            MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 1, MagicCastEffectEntity.COLOR_GOLD);
            sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 28, 0.8, 1.0, 0.8, 0.06);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4f, 1.15f);
            sp.getCooldowns().addCooldown(this, 35);
            return InteractionResultHolder.success(stack);
        }

        if (!PlayerMagicData.consumeMana(sp, 25f)) return InteractionResultHolder.fail(stack);
        PlayerMagicData.unlockChristianTier(sp, 1);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_LOTUS);

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 1, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 1.6f, 1.15f);

        Vec3 start = sp.getEyePosition();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        for (int i = 1; i <= 20; i++) {
            Vec3 p = start.add(dir.scale(i));
            sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.02);
            AABB box = new AABB(p.x - 1.3, p.y - 1.3, p.z - 1.3, p.x + 1.3, p.y + 1.3, p.z + 1.3);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.invulnerableTime = 0;
                    living.hurt(sw.damageSources().magic(), 18.0f);
                    living.push(dir.x * 1.1, 0.35, dir.z * 1.1);
                }
            }
        }
        sp.getCooldowns().addCooldown(this, 18);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("莲花杖 · 以太灵装 (Lotus Wand)", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("罗马正教 / 英国清教 · 雅妮丝部队制式灵装").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("右键：发射 20 格以太圣光冲击波 (耗魔 25)").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("潜行+右键：净化祈祷，驱散负面并回复生命 (耗魔 35)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("※ 十字教体系入门道具，解锁「莲花杖·以太冲击」术式").withStyle(ChatFormatting.GRAY));
    }
}
