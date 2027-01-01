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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 亚雷斯塔·克劳利顶点术式 —— 「冲击之杖 · 十倍宇宙大爆炸 (Big Bang Bomb ×10)」：
 * - [0~45t] 奇点坍缩：目标上空 8 格凝聚黑紫金色宇宙奇点，半径 44 格强引力向奇点拖拽所有敌人；
 * - [45~68t] 冲击之杖·十倍认知增幅：奇点外围极速炸开 10 层增幅冲击波环（伴随沉重压迫脉冲音效）；
 * - [70t] 十倍宇宙大爆炸爆发！超新星光球瞬间吞没半径 44 格，造成 620 点毁灭穿透伤害（可击杀半步魔神，对完美魔神无效）。
 */
public class BigBangBombEntity extends Entity {

    public static final int MAX_LIFETIME = 115; // 5.75 秒凌厉超新星演出

    private static final EntityDataAccessor<Integer> BOMB_AGE =
            SynchedEntityData.defineId(BigBangBombEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUuid;

    public BigBangBombEntity(EntityType<? extends BigBangBombEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static void spawn(ServerLevel world, ServerPlayer owner, Vec3 groundPos) {
        BigBangBombEntity entity = new BigBangBombEntity(GungnirMod.BIG_BANG_BOMB_ENTITY, world);
        entity.setPos(groundPos.x, groundPos.y, groundPos.z);
        entity.ownerUuid = owner.getUUID();
        world.addFreshEntity(entity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOMB_AGE, 0);
    }

    public int getBombAge() {
        return this.entityData.get(BOMB_AGE);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int a = getBombAge();
            if (a < 68) {
                for (int i = 0; i < 6; i++) {
                    double r = 10.0 * (1.0 - a / 72.0) + 1.5;
                    double th = this.random.nextDouble() * Math.PI * 2.0;
                    double ph = (this.random.nextDouble() - 0.5) * Math.PI;
                    double ox = Math.cos(th) * Math.cos(ph) * r;
                    double oy = Math.sin(ph) * r;
                    double oz = Math.sin(th) * Math.cos(ph) * r;
                    this.level().addParticle(ParticleTypes.REVERSE_PORTAL,
                            this.getX() + ox, this.getY() + 8.0 + oy, this.getZ() + oz,
                            -ox * 0.08, -oy * 0.08, -oz * 0.08);
                }
            }
            return;
        }

        ServerLevel sw = (ServerLevel) this.level();
        int age = getBombAge() + 1;
        this.entityData.set(BOMB_AGE, age);
        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        double radius = 44.0;
        AABB area = new AABB(this.getX() - radius, this.getY() - 18, this.getZ() - radius,
                this.getX() + radius, this.getY() + 36, this.getZ() + radius);
        Vec3 singularity = new Vec3(this.getX(), this.getY() + 8.0, this.getZ());

        if (age == 1) {
            sw.playSound(null, singularity.x, singularity.y, singularity.z, ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.6f, 0.55f);
        }

        // 0~65t：宇宙奇点强引力拉扯
        if (age <= 65 && age % 4 == 0) {
            for (Entity e : sw.getEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    Vec3 to = singularity.subtract(living.position());
                    if (to.lengthSqr() > 4.0) {
                        Vec3 pull = to.normalize().scale(0.75);
                        living.push(pull.x, pull.y * 0.65, pull.z);
                    }
                }
            }
        }

        // 46~66t：十倍增幅心跳低频脉冲音
        if (age >= 46 && age <= 66 && age % 5 == 0) {
            sw.playSound(null, singularity.x, singularity.y, singularity.z,
                    SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 4.0f, 0.7f + (age - 46) * 0.03f);
        }

        // 70t：十倍宇宙大爆炸超新星爆发！
        if (age == 70) {
            sw.playSound(null, singularity.x, singularity.y, singularity.z, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.5f, 0.65f);
            sw.playSound(null, singularity.x, singularity.y, singularity.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 4.5f, 0.45f);
            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, singularity.x, singularity.y, singularity.z, 18, 12.0, 8.0, 12.0, 0);
            sw.sendParticles(ParticleTypes.END_ROD, singularity.x, singularity.y, singularity.z, 300, 18.0, 12.0, 18.0, 0.45);
            sw.sendParticles(ParticleTypes.FLAME, singularity.x, singularity.y, singularity.z, 220, 16.0, 10.0, 16.0, 0.35);

            for (Entity e : sw.getEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    if (living.distanceToSqr(singularity) > radius * radius) continue;
                    MathersGrimoireItem.dealApexDamage(sw, living, 620.0f);
                    Vec3 blast = living.position().subtract(singularity).normalize().scale(3.2);
                    living.push(blast.x, 1.2, blast.z);
                }
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(BOMB_AGE, nbt.getInt("Age"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getBombAge());
        if (this.ownerUuid != null) nbt.putUUID("Owner", this.ownerUuid);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
