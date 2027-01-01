package com.othinus.gungnir.mixin;

import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.MagicCoreInventory;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截 Player 伤害判定，并持久化保存玩家的魔力与已习得魔法术式 NBT（1.21.4）。
 */
@Mixin(Player.class)
public abstract class PlayerEntityImmortalMixin extends LivingEntity {

    protected PlayerEntityImmortalMixin(EntityType<? extends LivingEntity> entityType, Level world) {
        super(entityType, world);
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventPlayerDamage(ServerLevel world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (ImagineBreakerHelper.isKamijouGodSlaying()) {
            return;
        }
        if (GungnirProtection.hasGungnir(this) || ImagineBreakerHelper.isKamijouNoTouma(this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void gungnir$writeMagicData(CompoundTag nbt, CallbackInfo ci) {
        if (this.getUUID() != null) {
            PlayerMagicData.writeNbt(this.getUUID(), nbt);
            MagicCoreInventory.writeNbt(this.getUUID(), nbt, this.registryAccess());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void gungnir$readMagicData(CompoundTag nbt, CallbackInfo ci) {
        if (this.getUUID() != null) {
            PlayerMagicData.readNbt(this.getUUID(), nbt);
            MagicCoreInventory.readNbt(this.getUUID(), nbt, this.registryAccess());
        }
    }
}
