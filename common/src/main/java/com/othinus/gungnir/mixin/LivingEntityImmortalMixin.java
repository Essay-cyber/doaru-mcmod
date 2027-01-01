package com.othinus.gungnir.mixin;

import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截所有针对主神之枪持有者的伤害、/kill 指令、虚空致死与扣血操作。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityImmortalMixin extends Entity {

    @Shadow
    public abstract float getMaxHealth();

    @Shadow
    public abstract void setHealth(float health);

    protected LivingEntityImmortalMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float gungnir$tierAndSaintDefenseReduction(float amount) {
        // 幻想杀手阶段 0：没有绝对防御，仅有基础防御（15% 减伤）
        if (ImagineBreakerHelper.getStage(this) == ImagineBreakerHelper.STAGE_IB) {
            return amount * 0.85f;
        }
        // 半步魔神免疫 90% 普通伤害，但对【A.A.A. 对魔术式驱动铠】的穿透武装毫无防御力！
        if (HalfMagicGodHelper.isHalfMagicGod(this)) {
            return HalfMagicGodHelper.isAaaPiercingDamage() ? amount : (amount * 0.1f);
        }
        // 各魔法境界与圣人体质对应阶梯防御减伤（彻底告别高攻低防）
        if ((Object) this instanceof net.minecraft.server.level.ServerPlayer sp) {
            PlayerMagicData.State st = PlayerMagicData.get(sp.getUUID());
            int effectiveTier = PlayerMagicData.getEffectiveTier(sp, st);
            float mult = switch (effectiveTier) {
                case PlayerMagicData.TIER_RUNE_MAGE -> 0.85f;        // 15% 魔力护盾减伤
                case PlayerMagicData.TIER_YGGDRASIL_PRIEST -> 0.65f; // 35% 魔力护盾减伤
                case PlayerMagicData.TIER_HALF_MAGIC_GOD -> 0.25f;
                default -> 1.0f;
            };
            if (st.saintType != SaintSystem.SaintType.NONE) {
                mult *= SaintSystem.isStigmaActive(sp.getUUID()) ? 0.35f : 0.65f;
            }
            mult *= SlashBladeCombatManager.getGuardDamageMultiplier(sp);
            return amount * mult;
        }
        return amount;
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventAllDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;

        // 1. 神净讨魔状态：超越完美魔神，除非是另一位神净讨魔的弑神攻击，否则免疫一切伤害！
        if (ImagineBreakerHelper.isKamijouNoTouma(this)) {
            if (!(ImagineBreakerHelper.isKamijouGodSlaying() && source.getEntity() != this && ImagineBreakerHelper.isKamijouNoTouma(source.getEntity()))) {
                cir.setReturnValue(false);
                return;
            }
        }

        // 2. 完美魔神绝对不死（但会被【神净讨魔】的弑神穿透强行击穿！）
        if (GungnirProtection.hasGungnir(this) && !ImagineBreakerHelper.isKamijouGodSlaying()) {
            cir.setReturnValue(false);
            return;
        }

        // 3. 龙王之颚状态（阶段 1）：设定上只能被魔神（半步魔神 / 完美魔神）杀死，非魔神攻击全部免疫！
        if (ImagineBreakerHelper.isDragonStrike(this)) {
            if (!ImagineBreakerHelper.isMagicGodAttacker(source.getEntity())) {
                cir.setReturnValue(false);
                return;
            }
        }

        // 3.5. 拔刀剑瞬步无敌帧与「完美见切 · 居合弹反」拦截
        if (!self.level().isClientSide() && self instanceof net.minecraft.server.level.ServerPlayer sp) {
            if (SlashBladeCombatManager.tryPerfectParryOrDodge(sp, source, amount)) {
                cir.setReturnValue(false);
                return;
            }
        }

        // 4. 致死伤害拦截：优先检测幻想杀手三阶段免死觉醒（第一次死亡→龙王之颚，第二次被魔神击杀→神净讨魔）
        if (!self.level().isClientSide() && amount >= self.getHealth() + self.getAbsorptionAmount()) {
            if (ImagineBreakerHelper.tryInterceptLethal(self, source.getEntity())) {
                cir.setReturnValue(false);
                return;
            }
            // 普洛塞庇娜【春之女神】赐予的一次免疫死亡效果：受到致死伤害时消耗标记并满血复活！
            if (GungnirProtection.consumeSpringDeathImmunity(self.getUUID())) {
                self.setHealth(self.getMaxHealth());
                self.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 60, 4));
                self.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.REGENERATION, 80, 2));
                if (self.level() instanceof net.minecraft.server.level.ServerLevel sw) {
                    sw.sendParticles(net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING,
                            self.getX(), self.getY() + 1.0, self.getZ(), 40, 0.7, 1.0, 0.7, 0.2);
                    sw.playSound(null, self.getX(), self.getY(), self.getZ(),
                            net.minecraft.sounds.SoundEvents.TOTEM_USE, net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1.1f);
                }
                cir.setReturnValue(false);
                return;
            }
        }
        // 蔷薇十字顶级超绝者（金斯福德 / CRC）近乎无穷防御：
        // 免疫一切常规/低阶伤害，仅同等位阶强者（亚雷斯塔、马瑟斯、右方之火、欧雷尔斯、蔷薇十字、龙王之颚）与魔神可伤！
        if (TranscendentHelper.hasApexRosicrucianDefense(this)) {
            if (!TranscendentHelper.canAttackerHarmApexRosicrucian(source.getEntity())) {
                cir.setReturnValue(false);
                return;
            }
        }
        // 穿戴对魔术式驱动铠时，免疫高速飞行撞墙与高空摔落伤害
        if (AaaArmorItem.isWearingAaa((LivingEntity) (Object) this)
                && (source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.FALL))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "kill", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventKillCommand(CallbackInfo ci) {
        if (ImagineBreakerHelper.isKamijouGodSlaying()) return;
        if (GungnirProtection.hasGungnir(this) || ImagineBreakerHelper.isKamijouNoTouma(this)) {
            ci.cancel();
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide() && ImagineBreakerHelper.tryInterceptLethal(self, null)) {
            ci.cancel();
        }
    }

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventZeroHealth(float health, CallbackInfo ci) {
        if (ImagineBreakerHelper.isKamijouGodSlaying()) return;
        if (health < this.getMaxHealth() && (GungnirProtection.hasGungnir(this) || ImagineBreakerHelper.isKamijouNoTouma(this))) {
            ci.cancel();
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (health <= 0.0f && !self.level().isClientSide() && ImagineBreakerHelper.tryInterceptLethal(self, self.getLastHurtByMob())) {
            ci.cancel();
        }
    }

    @Inject(method = "isDeadOrDying", at = @At("HEAD"), cancellable = true)
    private void gungnir$neverDead(CallbackInfoReturnable<Boolean> cir) {
        if (ImagineBreakerHelper.isKamijouGodSlaying()) return;
        if (GungnirProtection.hasGungnir(this) || ImagineBreakerHelper.isKamijouNoTouma(this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isAlive", at = @At("HEAD"), cancellable = true)
    private void gungnir$alwaysAlive(CallbackInfoReturnable<Boolean> cir) {
        if (ImagineBreakerHelper.isKamijouGodSlaying()) return;
        if (GungnirProtection.hasGungnir(this) || ImagineBreakerHelper.isKamijouNoTouma(this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventDeath(DamageSource damageSource, CallbackInfo ci) {
        if (ImagineBreakerHelper.isKamijouGodSlaying()) return;
        if (GungnirProtection.hasGungnir(this) || ImagineBreakerHelper.isKamijouNoTouma(this)) {
            this.setHealth(this.getMaxHealth());
            ci.cancel();
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide() && ImagineBreakerHelper.tryInterceptLethal(self, damageSource != null ? damageSource.getEntity() : null)) {
            this.setHealth(this.getMaxHealth());
            ci.cancel();
        }
    }
}
