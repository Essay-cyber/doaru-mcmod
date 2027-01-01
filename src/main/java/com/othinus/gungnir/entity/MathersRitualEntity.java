package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.item.MathersGrimoireItem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 马瑟斯终极奥义实体 —— 「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」：
 * - [0~40t] 东/西/南/北四方同时亮起 火/水/风/土 四座独立几何魔法阵，封锁并向中心聚拢半径 38 格内敌人；
 * - [40~110t] 四元素汇聚中央卡巴拉生命之树，每 14 ticks 轮流触发 火→水→风→土 四象轮回审判（120 真伤/轮）；
 * - [120t] 四元素合一引爆「阿布拉梅林终极绝灭」，半径 38 格造成 580 点穿透伤害（可击杀半步魔神，对完美魔神无效）。
 */
public class MathersRitualEntity extends Entity {

    public static final int MAX_LIFETIME = 135; // 6.75 秒

    private static final EntityDataAccessor<Integer> RITUAL_AGE =
            SynchedEntityData.defineId(MathersRitualEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUuid;

    public MathersRitualEntity(EntityType<? extends MathersRitualEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static void spawn(ServerLevel world, ServerPlayer owner, Vec3 center) {
        MathersRitualEntity entity = new MathersRitualEntity(GungnirMod.MATHERS_RITUAL_ENTITY, world);
        entity.setPos(center.x, center.y, center.z);
        entity.ownerUuid = owner.getUUID();
        world.addFreshEntity(entity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RITUAL_AGE, 0);
    }

    public int getRitualAge() {
        return this.entityData.get(RITUAL_AGE);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int a = getRitualAge();
            if (a % 2 == 0) {
                double ang = a * 0.25;
                double r = 12.0;
                this.level().addParticle(ParticleTypes.FLAME, this.getX() + Math.cos(ang) * r, this.getY() + 0.6, this.getZ() + Math.sin(ang) * r, 0, 0.12, 0);
                this.level().addParticle(ParticleTypes.END_ROD, this.getX() - Math.cos(ang) * r, this.getY() + 0.6, this.getZ() - Math.sin(ang) * r, 0, 0.12, 0);
            }
            return;
        }

        ServerLevel sw = (ServerLevel) this.level();
        int age = getRitualAge() + 1;
        this.entityData.set(RITUAL_AGE, age);
        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        double radius = 38.0;
        AABB area = new AABB(this.getX() - radius, this.getY() - 14, this.getZ() - radius,
                this.getX() + radius, this.getY() + 28, this.getZ() + radius);

        if (age == 1) {
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.6f, 0.75f);
        }

        // 0~115t：四象结界重力向中心聚拢 + 剥离敌方增益
        if (age <= 115 && age % 8 == 0) {
            for (Entity e : sw.getEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    Vec3 pull = this.position().subtract(living.position());
                    if (pull.lengthSqr() > 9.0) {
                        Vec3 dir = pull.normalize().scale(0.55);
                        living.push(dir.x, 0.08, dir.z);
                    }
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3));
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 2));
                }
            }
        }

        // 40~100t：四象轮回审判（火 → 水 → 风 → 土）
        if (age == 45 || age == 62 || age == 79 || age == 96) {
            int phase = (age - 45) / 17;
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.8f, 0.9f + phase * 0.12f);
            for (Entity e : sw.getEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.removeAllEffects();
                    MathersGrimoireItem.dealApexDamage(sw, living, 120.0f);
                    if (phase == 0) living.igniteForSeconds(8);
                    else if (phase == 1) living.setTicksFrozen(180);
                    else if (phase == 2) living.push(0, 1.1, 0);
                    else living.push(0, -1.6, 0);
                }
            }
        }

        // 120t：布莱斯路秘宝 · 阿布拉梅林终极绝灭！
        if (age == 120) {
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.0f, 0.8f);
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.6f, 0.55f);
            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 3.0, this.getZ(), 14, 10.0, 5.0, 10.0, 0);
            sw.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 4.0, this.getZ(), 240, 15.0, 8.0, 15.0, 0.35);

            for (Entity e : sw.getEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    MathersGrimoireItem.dealApexDamage(sw, living, 580.0f);
                }
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 320.0 * 320.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(RITUAL_AGE, nbt.getInt("Age"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getRitualAge());
        if (this.ownerUuid != null) nbt.putUUID("Owner", this.ownerUuid);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
