package com.othinus.gungnir.mixin;

import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * 拦截所有针对主神之枪持有者的伤害、/kill 指令、虚空致死与扣血操作（NeoForge 1.21.4）。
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

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float gungnir$tierAndSaintDefenseReduction(float amount) {
        // 幻想杀手阶段 0：没有绝对防御，仅有基础防御（15% 减伤）
        if (ImagineBreakerHelper.getStage(this) == ImagineBreakerHelper.STAGE_IB) {
            return amount * 0.85f;
        }
        // 半步魔神免疫 90% 普通伤害，但对【A.A.A. 对魔术式驱动铠】的穿透武装毫无防御力！
        if (HalfMagicGodHelper.isHalfMagicGod(this)) {
            return HalfMagicGodHelper.isAaaPiercingDamage() ? amount : (amount * 0.1f);
        }
        // 各魔法境界与圣人体质对应阶梯防御减伤（全体系有效）
        if ((Object) this instanceof ServerPlayer sp) {
            PlayerMagicData.State st = PlayerMagicData.get(sp.getUUID());
            int effectiveTier = PlayerMagicData.getEffectiveTier(sp, st);
            float mult = switch (effectiveTier) {
                case PlayerMagicData.TIER_RUNE_MAGE -> 0.85f;
                case PlayerMagicData.TIER_YGGDRASIL_PRIEST -> 0.65f;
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

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventAllDamage(ServerLevel world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;

        if (ImagineBreakerHelper.isKamijouNoTouma(this)) {
            if (!(ImagineBreakerHelper.isKamijouGodSlaying() && source.getEntity() != this && ImagineBreakerHelper.isKamijouNoTouma(source.getEntity()))) {
                cir.setReturnValue(false);
                return;
            }
        }

        if (GungnirProtection.hasGungnir(this) && !ImagineBreakerHelper.isKamijouGodSlaying()) {
            cir.setReturnValue(false);
            return;
        }

        if (ImagineBreakerHelper.isDragonStrike(this)) {
            if (!ImagineBreakerHelper.isMagicGodAttacker(source.getEntity())) {
                cir.setReturnValue(false);
                return;
            }
        }

        if (self instanceof ServerPlayer sp) {
            if (SlashBladeCombatManager.tryPerfectParryOrDodge(sp, source, amount)) {
                cir.setReturnValue(false);
                return;
            }
        }

        if (amount >= self.getHealth() + self.getAbsorptionAmount()) {
            if (ImagineBreakerHelper.tryInterceptLethal(self, source.getEntity())) {
                cir.setReturnValue(false);
                return;
            }
            if (GungnirProtection.consumeSpringDeathImmunity(self.getUUID())) {
                self.setHealth(self.getMaxHealth());
                self.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4));
                self.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 2));
                world.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        self.getX(), self.getY() + 1.0, self.getZ(), 40, 0.7, 1.0, 0.7, 0.2);
                world.playSound(null, self.getX(), self.getY(), self.getZ(),
                        SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.2f, 1.1f);
                cir.setReturnValue(false);
                return;
            }
        }

        if (TranscendentHelper.hasApexRosicrucianDefense(this)) {
            if (!TranscendentHelper.canAttackerHarmApexRosicrucian(source.getEntity())) {
                cir.setReturnValue(false);
                return;
            }
        }

        if (AaaArmorItem.isWearingAaa(self)
                && (source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.FALL))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "kill", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventKillCommand(ServerLevel world, CallbackInfo ci) {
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
