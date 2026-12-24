package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 娘娘 · 仙人「宝貝（パオペイ）」飞兵实体：
 * - 支持 6 种经典东方仙人武具形态（0=青龙刀, 1=仙剑, 2=混天金环, 3=画戟, 4=长枪, 5=紫金玉锤）；
 * - 每件宝貝均封装在独立发光小型相位「框（枠）」内高速突刺（2.3 格/tick）；
 * - 命中非完美魔神目标时触发魔神级绝对抹杀，并在路径留下青玉金光粒子。
 */
public class NiangNiangPaopeiEntity extends Entity {

    public static final int MAX_LIFETIME = 28; // 约 64 格射程
    private static final double SPEED = 2.3;

    private static final TrackedData<Integer> AGE_TICKS = DataTracker.registerData(
            NiangNiangPaopeiEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> WEAPON_KIND = DataTracker.registerData(
            NiangNiangPaopeiEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> SHOT_YAW = DataTracker.registerData(
            NiangNiangPaopeiEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> SHOT_PITCH = DataTracker.registerData(
            NiangNiangPaopeiEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private UUID ownerUuid;
    private Vec3d dir = new Vec3d(0, 0, 1);

    public NiangNiangPaopeiEntity(EntityType<? extends NiangNiangPaopeiEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static NiangNiangPaopeiEntity spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d pos, Vec3d direction, int kind) {
        NiangNiangPaopeiEntity e = new NiangNiangPaopeiEntity(GungnirMod.NIANGNIANG_PAOPEI_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        e.dir = direction.normalize();
        float yaw = (float) (MathHelper.atan2(-e.dir.x, e.dir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(MathHelper.clamp(e.dir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.dataTracker.set(WEAPON_KIND, kind % 6);
        e.dataTracker.set(SHOT_YAW, yaw);
        e.dataTracker.set(SHOT_PITCH, pitch);
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(AGE_TICKS, 0);
        this.dataTracker.startTracking(WEAPON_KIND, 0);
        this.dataTracker.startTracking(SHOT_YAW, 0.0f);
        this.dataTracker.startTracking(SHOT_PITCH, 0.0f);
    }

    public int getPaopeiAge() { return this.dataTracker.get(AGE_TICKS); }
    public int getWeaponKind() { return this.dataTracker.get(WEAPON_KIND); }
    public float getShotYaw() { return this.dataTracker.get(SHOT_YAW); }
    public float getShotPitch() { return this.dataTracker.get(SHOT_PITCH); }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            for (int i = 0; i < 2; i++) {
                this.getWorld().addParticle(
                        i == 0 ? ParticleTypes.WAX_ON : ParticleTypes.ELECTRIC_SPARK,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
                        0, 0.02, 0);
            }
            return;
        }

        int age = getPaopeiAge() + 1;
        this.dataTracker.set(AGE_TICKS, age);

        Vec3d next = this.getPos().add(this.dir.multiply(SPEED));
        this.setPosition(next.x, next.y, next.z);

        ServerWorld sw = (ServerWorld) this.getWorld();
        Entity owner = ownerUuid != null ? sw.getEntity(ownerUuid) : null;

        Box hitBox = this.getBoundingBox().expand(2.4);
        for (Entity target : sw.getOtherEntities(this, hitBox)) {
            if (target == owner || target instanceof NiangNiangPaopeiEntity || target instanceof NiangNiangRitualEntity) {
                continue;
            }
            if (GungnirProtection.isProtectedEntity(target)) continue;
            if (target instanceof LivingEntity) {
                sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.5, 0.6, 0.5, 0.16);
                sw.spawnParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.4, 0.5, 0.4, 0.08);
                GungnirProtection.obliterate(target, owner);
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(AGE_TICKS, nbt.getInt("Age"));
        this.dataTracker.set(WEAPON_KIND, nbt.getInt("Kind"));
        this.dataTracker.set(SHOT_YAW, nbt.getFloat("Yaw"));
        this.dataTracker.set(SHOT_PITCH, nbt.getFloat("Pitch"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
        this.dir = new Vec3d(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getPaopeiAge());
        nbt.putInt("Kind", getWeaponKind());
        nbt.putFloat("Yaw", getShotYaw());
        nbt.putFloat("Pitch", getShotPitch());
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        nbt.putDouble("Dx", dir.x);
        nbt.putDouble("Dy", dir.y);
        nbt.putDouble("Dz", dir.z);
    }

    @Override
    public Packet<ClientPlayPacketListener> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
