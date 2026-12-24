package com.othinus.gungnir.mixin;

import com.othinus.gungnir.magic.ImagineBreakerHelper;
import com.othinus.gungnir.magic.MagicCoreInventory;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截 PlayerEntity 伤害判定，并持久化保存玩家的魔力与已习得魔法术式 NBT。
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityImmortalMixin extends LivingEntity {

    protected PlayerEntityImmortalMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void gungnir$preventPlayerDamage(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (ImagineBreakerHelper.isKamijouGodSlaying()) {
            return;
        }
        if (GungnirProtection.hasGungnir(this) || ImagineBreakerHelper.isKamijouNoTouma(this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void gungnir$writeMagicData(NbtCompound nbt, CallbackInfo ci) {
        if (this.getUuid() != null) {
            PlayerMagicData.writeNbt(this.getUuid(), nbt);
            MagicCoreInventory.writeNbt(this.getUuid(), nbt, this.getRegistryManager());
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void gungnir$readMagicData(NbtCompound nbt, CallbackInfo ci) {
        if (this.getUuid() != null) {
            PlayerMagicData.readNbt(this.getUuid(), nbt);
            MagicCoreInventory.readNbt(this.getUuid(), nbt, this.getRegistryManager());
        }
    }
}
