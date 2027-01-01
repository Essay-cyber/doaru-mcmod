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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 黄金黎明 · 马瑟斯派 · 狄翁·弗琼（Dion Fortune）—— 「不可预测黑盒子 (Black Box)」：
 * 连施法者本人都无法预测会出现何种现象的混沌魔导黑箱！
 * 右键 / [Z]：随机爆发 6 种强力超常现象之一（重力坍缩 / 雷霆风暴 / 空间乱流瞬移 / 黄金满血庇护 / 极寒冻结 / 超强反重力冲击波）。
 */
public class FortuneBlackBoxItem extends Item {

    public FortuneBlackBoxItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        castBlackBox((ServerPlayer) user);
        return InteractionResult.SUCCESS;
    }

    public void castBlackBox(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 65f)) return;

        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockGoldenTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLACKBOX);

        int roll = sw.random.nextInt(6);
        AABB area = sp.getBoundingBox().inflate(14.0);
        List<Entity> targets = sw.getEntities(sp, area);

        switch (roll) {
            case 0 -> {
                // 1. 重力坍缩：把周围敌人拉向落点并重砸
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_COSMIC);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        Vec3 pull = sp.position().subtract(living.position()).normalize().scale(1.4);
                        living.push(pull.x, -0.8, pull.z);
                        living.hurtServer(sw, sw.damageSources().magic(), 58.0f);
                    }
                }
                sp.displayClientMessage(RainbowTextUtil.flowing("✡ 黑箱 · 重力坍缩 ✡",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false), true);
            }
            case 1 -> {
                // 2. 漫天雷爆：对范围内所有敌人劈落神雷
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_THUNDER);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sw, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                        if (bolt != null) {
                            bolt.moveTo(living.getX(), living.getY(), living.getZ());
                            bolt.setVisualOnly(true);
                            sw.addFreshEntity(bolt);
                        }
                        living.hurtServer(sw, sw.damageSources().lightningBolt(), 66.0f);
                    }
                }
                sp.displayClientMessage(RainbowTextUtil.flowing("✡ 黑箱 · 混沌雷狱 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
            }
            case 2 -> {
                // 3. 空间乱流：把敌群全部随机弹飞抛射至半空并混乱
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_COSMIC);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.push((sw.random.nextDouble() - 0.5) * 3.0, 1.6, (sw.random.nextDouble() - 0.5) * 3.0);
                        living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 2));
                        living.hurtServer(sw, sw.damageSources().magic(), 45.0f);
                    }
                }
                sp.displayClientMessage(RainbowTextUtil.flowing("✡ 黑箱 · 反重力混乱 ✡",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false), true);
            }
            case 3 -> {
                // 4. 黄金奇迹庇护：回满血 + 强护盾 + 加速
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_GOLD);
                sp.removeAllEffects();
                sp.setHealth(sp.getMaxHealth());
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 3));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));
                sp.displayClientMessage(RainbowTextUtil.flowing("✡ 黑箱 · 黄金奇迹 ✡",
                        RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
            }
            case 4 -> {
                // 5. 极寒绝对零度：冰封范围内所有敌人
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_FROST);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.setTicksFrozen(240);
                        living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
                        living.hurtServer(sw, sw.damageSources().freeze(), 56.0f);
                    }
                }
                sp.displayClientMessage(RainbowTextUtil.flowing("✡ 黑箱 · 极寒冰狱 ✡",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false), true);
            }
            default -> {
                // 6. 烈焰爆冲：猛烈震飞所有敌人并剧烈灼烧
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_FIRE);
                sw.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 100, 4.5, 2.0, 4.5, 0.15);
                for (Entity e : targets) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        Vec3 push = living.position().subtract(sp.position()).normalize().scale(2.4);
                        living.push(push.x, 0.8, push.z);
                        living.igniteForSeconds(10);
                        living.hurtServer(sw, sw.damageSources().inFire(), 62.0f);
                    }
                }
                sp.displayClientMessage(RainbowTextUtil.flowing("✡ 黑箱 · 绯红爆炎 ✡",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 1.8f, 0.85f + roll * 0.08f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENDER_CHEST_OPEN, SoundSource.PLAYERS, 1.2f, 1.2f);
        sp.getCooldowns().addCooldown(new ItemStack(this), 36);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("狄翁·弗琼 · 不可预测黑盒子", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.25f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("黄金黎明 · 马瑟斯派 · 狄翁·弗琼混沌灵装").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("右键 / [Z]：开启黑箱，随机爆发 6 种不可预测的强力超常现象 (耗魔 65)").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("※ 可装入「魔导核心匣」[K] | 晋升马瑟斯双顶点必备媒介").withStyle(ChatFormatting.GRAY));
    }
}
