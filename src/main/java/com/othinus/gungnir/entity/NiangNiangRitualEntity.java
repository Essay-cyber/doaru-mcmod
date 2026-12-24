package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 魔神娘娘终极仪式实体 —— 「万宝归框 · 相位大碰撞」：
 * - 固定在施法点原地展开（绝不跟随玩家）；
 * - 0~45 ticks：脚下展开巨型先天八卦阵、悬浮 3D 阴阳太极、12 道凌空镇额黄符与 24 个悬浮宝貝小相位「框」；
 * - 45~90 ticks：24 个宝貝小相位框急速向阵心聚拢对撞，迸发漫天青金与朱红「位相の火花」；
 * - 95 tick（4.75s）：相位大碰撞轰然引爆！爆发中心+外圈 6 点连环破坏爆炸与 84 格绝对抹杀，对敌对完美魔神施加位相震荡！
 * - 95~155 ticks：余韵缓散消逝。
 */
public class NiangNiangRitualEntity extends Entity {

    public static final int CLASH_START_TICK = 45;
    public static final int DETONATE_TICK = 95;
    public static final int MAX_LIFETIME = 155;

    private static final TrackedData<Integer> AGE_TICKS = DataTracker.registerData(
            NiangNiangRitualEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private UUID ownerUuid;

    public NiangNiangRitualEntity(EntityType<? extends NiangNiangRitualEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static NiangNiangRitualEntity spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d pos) {
        NiangNiangRitualEntity e = new NiangNiangRitualEntity(GungnirMod.NIANGNIANG_RITUAL_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(AGE_TICKS, 0);
    }

    public int getRitualAge() {
        return this.dataTracker.get(AGE_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            int age = getRitualAge();
            if (age >= CLASH_START_TICK && age < DETONATE_TICK + 10) {
                for (int i = 0; i < 8; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    double r = 3.0 + this.random.nextDouble() * 14.0;
                    double h = 1.0 + this.random.nextDouble() * 12.0;
                    this.getWorld().addParticle(
                            i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.WAX_ON,
                            this.getX() + Math.cos(a) * r,
                            this.getY() + h,
                            this.getZ() + Math.sin(a) * r,
                            -Math.cos(a) * 0.25, 0.08, -Math.sin(a) * 0.25);
                }
            }
            return;
        }

        int age = getRitualAge() + 1;
        this.dataTracker.set(AGE_TICKS, age);
        ServerWorld sw = (ServerWorld) this.getWorld();
        ServerPlayerEntity owner = ownerUuid != null ? sw.getServer().getPlayerManager().getPlayer(ownerUuid) : null;

        // 对撞蓄能阶段：高频道钟轰鸣与漫天火花迸射
        if (age >= CLASH_START_TICK && age < DETONATE_TICK && age % 10 == 0) {
            sw.playSound(null, this.getX(), this.getY() + 8.0, this.getZ(),
                    SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 3.0f, 0.65f + (age - CLASH_START_TICK) * 0.015f);
            sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 10.0, this.getZ(), 45, 7.0, 5.0, 7.0, 0.25);
            sw.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 10.0, this.getZ(), 30, 6.0, 4.0, 6.0, 0.16);
        }

        // 第 95 tick：万宝归框 · 相位大碰撞轰然引爆！
        if (age == DETONATE_TICK) {
            sw.playSound(null, this.getX(), this.getY() + 8.0, this.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 5.0f, 0.85f);
            sw.playSound(null, this.getX(), this.getY() + 8.0, this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 5.0f, 0.55f);

            // 中心巨型相位破坏爆炸 + 外圈 6 点连环相位火花爆破
            sw.createExplosion(owner, this.getX(), this.getY() + 2.0, this.getZ(), 14.0f, World.ExplosionSourceType.TNT);
            for (int i = 0; i < 6; i++) {
                double a = i * (Math.PI * 2.0 / 6.0);
                double ex = this.getX() + Math.cos(a) * 18.0;
                double ez = this.getZ() + Math.sin(a) * 18.0;
                sw.createExplosion(owner, ex, this.getY() + 1.5, ez, 8.0f, World.ExplosionSourceType.TNT);
            }

            sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 6.0, this.getZ(), 16, 12.0, 6.0, 12.0, 0.1);
            sw.spawnParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 10.0, this.getZ(), 6, 4.0, 3.0, 4.0, 0.05);
            sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 8.0, this.getZ(), 240, 22.0, 10.0, 22.0, 0.45);
            sw.spawnParticles(ParticleTypes.WAX_ON, this.getX(), this.getY() + 8.0, this.getZ(), 180, 20.0, 9.0, 20.0, 0.35);

            // 84 格绝对抹杀（非完美魔神直接湮灭，敌对完美魔神施加位相震荡与击退）
            Box area = this.getBoundingBox().expand(84.0, 60.0, 84.0);
            for (Entity target : sw.getOtherEntities(this, area)) {
                if (target == owner || target instanceof NiangNiangRitualEntity || target instanceof NiangNiangPaopeiEntity) {
                    continue;
                }
                if (GungnirProtection.hasGungnir(target)) {
                    if (target instanceof LivingEntity living) {
                        Vec3d push = living.getPos().subtract(this.getPos()).normalize().multiply(2.4);
                        living.addVelocity(push.x, 0.8, push.z);
                        living.velocityModified = true;
                        living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
                        living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 1));
                    }
                    continue;
                }
                if (!GungnirProtection.isProtectedEntity(target)) {
                    GungnirProtection.obliterate(target, owner);
                }
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(AGE_TICKS, nbt.getInt("Age"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getRitualAge());
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
    }

    @Override
    public Packet<ClientPlayPacketListener> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
