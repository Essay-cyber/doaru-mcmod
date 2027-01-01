package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 娘娘 · 仙人「宝貝（パオペイ）」飞兵实体：
 * - 支持 6 种经典东方仙人武具形态（0=青龙刀, 1=仙剑, 2=混天金环, 3=画戟, 4=长枪, 5=紫金玉锤）；
 * - 每件宝貝均封装在独立发光小型相位「框（枠）」内高速突刺（2.3 格/tick）；
 * - 命中非完美魔神目标时触发魔神级绝对抹杀，并在路径留下青玉金光粒子。
 */
public class NiangNiangPaopeiEntity extends Entity {

    public static final int MAX_LIFETIME = 28; // 约 64 格射程
    private static final double SPEED = 2.3;

    private static final EntityDataAccessor<Integer> AGE_TICKS = SynchedEntityData.defineId(
            NiangNiangPaopeiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WEAPON_KIND = SynchedEntityData.defineId(
            NiangNiangPaopeiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SHOT_YAW = SynchedEntityData.defineId(
            NiangNiangPaopeiEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SHOT_PITCH = SynchedEntityData.defineId(
            NiangNiangPaopeiEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private Vec3 dir = new Vec3(0, 0, 1);

    public NiangNiangPaopeiEntity(EntityType<? extends NiangNiangPaopeiEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static NiangNiangPaopeiEntity spawn(ServerLevel world, ServerPlayer owner, Vec3 pos, Vec3 direction, int kind) {
        NiangNiangPaopeiEntity e = new NiangNiangPaopeiEntity(GungnirMod.NIANGNIANG_PAOPEI_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUUID();
        e.dir = direction.normalize();
        float yaw = (float) (Mth.atan2(-e.dir.x, e.dir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(e.dir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.entityData.set(WEAPON_KIND, kind % 6);
        e.entityData.set(SHOT_YAW, yaw);
        e.entityData.set(SHOT_PITCH, pitch);
        world.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AGE_TICKS, 0);
        builder.define(WEAPON_KIND, 0);
        builder.define(SHOT_YAW, 0.0f);
        builder.define(SHOT_PITCH, 0.0f);
    }

    public int getPaopeiAge() { return this.entityData.get(AGE_TICKS); }
    public int getWeaponKind() { return this.entityData.get(WEAPON_KIND); }
    public float getShotYaw() { return this.entityData.get(SHOT_YAW); }
    public float getShotPitch() { return this.entityData.get(SHOT_PITCH); }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            for (int i = 0; i < 2; i++) {
                this.level().addParticle(
                        i == 0 ? ParticleTypes.WAX_ON : ParticleTypes.ELECTRIC_SPARK,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
                        0, 0.02, 0);
            }
            return;
        }

        int age = getPaopeiAge() + 1;
        this.entityData.set(AGE_TICKS, age);

        Vec3 next = this.position().add(this.dir.scale(SPEED));
        this.setPos(next.x, next.y, next.z);

        ServerLevel sw = (ServerLevel) this.level();
        Entity owner = ownerUuid != null ? sw.getEntity(ownerUuid) : null;

        AABB hitBox = this.getBoundingBox().inflate(2.4);
        for (Entity target : sw.getEntities(this, hitBox)) {
            if (target == owner || target instanceof NiangNiangPaopeiEntity || target instanceof NiangNiangRitualEntity) {
                continue;
            }
            if (GungnirProtection.isProtectedEntity(target)) continue;
            if (target instanceof LivingEntity) {
                sw.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.5, 0.6, 0.5, 0.16);
                sw.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.4, 0.5, 0.4, 0.08);
                GungnirProtection.obliterate(target, owner);
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(AGE_TICKS, nbt.getInt("Age"));
        this.entityData.set(WEAPON_KIND, nbt.getInt("Kind"));
        this.entityData.set(SHOT_YAW, nbt.getFloat("Yaw"));
        this.entityData.set(SHOT_PITCH, nbt.getFloat("Pitch"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
        this.dir = new Vec3(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getPaopeiAge());
        nbt.putInt("Kind", getWeaponKind());
        nbt.putFloat("Yaw", getShotYaw());
        nbt.putFloat("Pitch", getShotPitch());
        if (ownerUuid != null) nbt.putUUID("Owner", ownerUuid);
        nbt.putDouble("Dx", dir.x);
        nbt.putDouble("Dy", dir.y);
        nbt.putDouble("Dz", dir.z);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity entity) { return new ClientboundAddEntityPacket(this, entity); }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
