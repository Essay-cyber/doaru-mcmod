package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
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

    private static final EntityDataAccessor<Integer> AGE_TICKS = SynchedEntityData.defineId(
            NiangNiangRitualEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;

    public NiangNiangRitualEntity(EntityType<? extends NiangNiangRitualEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static NiangNiangRitualEntity spawn(ServerLevel world, ServerPlayer owner, Vec3 pos) {
        NiangNiangRitualEntity e = new NiangNiangRitualEntity(GungnirMod.NIANGNIANG_RITUAL_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUUID();
        world.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AGE_TICKS, 0);
    }

    public int getRitualAge() {
        return this.entityData.get(AGE_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int age = getRitualAge();
            if (age >= CLASH_START_TICK && age < DETONATE_TICK + 10) {
                for (int i = 0; i < 8; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    double r = 3.0 + this.random.nextDouble() * 14.0;
                    double h = 1.0 + this.random.nextDouble() * 12.0;
                    this.level().addParticle(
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
        this.entityData.set(AGE_TICKS, age);
        ServerLevel sw = (ServerLevel) this.level();
        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        // 对撞蓄能阶段：高频道钟轰鸣与漫天火花迸射
        if (age >= CLASH_START_TICK && age < DETONATE_TICK && age % 10 == 0) {
            sw.playSound(null, this.getX(), this.getY() + 8.0, this.getZ(),
                    SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 3.0f, 0.65f + (age - CLASH_START_TICK) * 0.015f);
            sw.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 10.0, this.getZ(), 45, 7.0, 5.0, 7.0, 0.25);
            sw.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 10.0, this.getZ(), 30, 6.0, 4.0, 6.0, 0.16);
        }

        // 第 95 tick：万宝归框 · 相位大碰撞轰然引爆！
        if (age == DETONATE_TICK) {
            sw.playSound(null, this.getX(), this.getY() + 8.0, this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 5.0f, 0.85f);
            sw.playSound(null, this.getX(), this.getY() + 8.0, this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 5.0f, 0.55f);

            // 中心巨型相位破坏爆炸 + 外圈 6 点连环相位火花爆破
            sw.explode(owner, this.getX(), this.getY() + 2.0, this.getZ(), 14.0f, Level.ExplosionInteraction.TNT);
            for (int i = 0; i < 6; i++) {
                double a = i * (Math.PI * 2.0 / 6.0);
                double ex = this.getX() + Math.cos(a) * 18.0;
                double ez = this.getZ() + Math.sin(a) * 18.0;
                sw.explode(owner, ex, this.getY() + 1.5, ez, 8.0f, Level.ExplosionInteraction.TNT);
            }

            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 6.0, this.getZ(), 16, 12.0, 6.0, 12.0, 0.1);
            sw.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 10.0, this.getZ(), 6, 4.0, 3.0, 4.0, 0.05);
            sw.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 8.0, this.getZ(), 240, 22.0, 10.0, 22.0, 0.45);
            sw.sendParticles(ParticleTypes.WAX_ON, this.getX(), this.getY() + 8.0, this.getZ(), 180, 20.0, 9.0, 20.0, 0.35);

            // 84 格绝对抹杀（非完美魔神直接湮灭，敌对完美魔神施加位相震荡与击退）
            AABB area = this.getBoundingBox().inflate(84.0, 60.0, 84.0);
            for (Entity target : sw.getEntities(this, area)) {
                if (target == owner || target instanceof NiangNiangRitualEntity || target instanceof NiangNiangPaopeiEntity) {
                    continue;
                }
                if (GungnirProtection.hasGungnir(target)) {
                    if (target instanceof LivingEntity living) {
                        Vec3 push = living.position().subtract(this.position()).normalize().scale(2.4);
                        living.push(push.x, 0.8, push.z);
                        living.hurtMarked = true;
                        living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                        living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(AGE_TICKS, nbt.getInt("Age"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getRitualAge());
        if (ownerUuid != null) nbt.putUUID("Owner", ownerUuid);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity entity) { return new ClientboundAddEntityPacket(this, entity); }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
