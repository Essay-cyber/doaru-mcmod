package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 奈芙蒂斯「水の刃」实体 —— 尼罗河无防御巨型水刃：
 * - 高速推进（2.4 格/tick，约 48 格/秒），穿透一切常规阻挡；
 * - 沿途抽取水源（将路径上的水方块蒸发为水雾），并对附近生物施加脱水减速；
 * - 刃身命中半径 4.5 格内的所有非完美魔神实体直接触发魔神级无防御绝对抹杀！
 */
public class NephthysWaterBladeEntity extends Entity {

    public static final int MAX_LIFETIME = 24; // 约 58 格射程
    private static final double SPEED = 2.4;

    private static final TrackedData<Integer> AGE_TICKS = DataTracker.registerData(
            NephthysWaterBladeEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> BLADE_YAW = DataTracker.registerData(
            NephthysWaterBladeEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> BLADE_PITCH = DataTracker.registerData(
            NephthysWaterBladeEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private UUID ownerUuid;
    private Vec3d dir = new Vec3d(0, 0, 1);

    public NephthysWaterBladeEntity(EntityType<? extends NephthysWaterBladeEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static NephthysWaterBladeEntity spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d pos, Vec3d direction) {
        NephthysWaterBladeEntity e = new NephthysWaterBladeEntity(GungnirMod.NEPHTHYS_WATER_BLADE_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        e.dir = direction.normalize();
        float yaw = (float) (MathHelper.atan2(-e.dir.x, e.dir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(MathHelper.clamp(e.dir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.dataTracker.set(BLADE_YAW, yaw);
        e.dataTracker.set(BLADE_PITCH, pitch);
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(AGE_TICKS, 0);
        this.dataTracker.startTracking(BLADE_YAW, 0.0f);
        this.dataTracker.startTracking(BLADE_PITCH, 0.0f);
    }

    public int getBladeAge() {
        return this.dataTracker.get(AGE_TICKS);
    }

    public float getBladeYaw() {
        return this.dataTracker.get(BLADE_YAW);
    }

    public float getBladePitch() {
        return this.dataTracker.get(BLADE_PITCH);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            // 客户端飞溅水沫拖尾
            for (int i = 0; i < 4; i++) {
                this.getWorld().addParticle(ParticleTypes.SPLASH,
                        this.getX() + (this.random.nextDouble() - 0.5) * 4.0,
                        this.getY() + (this.random.nextDouble() - 0.5) * 1.8,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 4.0,
                        0, 0.05, 0);
            }
            return;
        }

        int age = getBladeAge() + 1;
        this.dataTracker.set(AGE_TICKS, age);

        // 向前推进
        Vec3d nextPos = this.getPos().add(this.dir.multiply(SPEED));
        this.setPosition(nextPos.x, nextPos.y, nextPos.z);

        ServerWorld sw = (ServerWorld) this.getWorld();
        Entity owner = ownerUuid != null ? sw.getEntity(ownerUuid) : null;

        // 1. 沿途抽干水源方块（半径 2 格内水方块转为空气并喷出水雾）
        BlockPos center = BlockPos.ofFloored(this.getX(), this.getY(), this.getZ());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos bp = center.add(dx, dy, dz);
                    BlockState st = sw.getBlockState(bp);
                    if (st.isOf(Blocks.WATER)) {
                        sw.setBlockState(bp, Blocks.AIR.getDefaultState(), 3);
                    }
                }
            }
        }

        // 2. 外圈脱水压制（半径 9 格）
        Box dehydrateBox = this.getBoundingBox().expand(9.0, 4.0, 9.0);
        for (LivingEntity near : sw.getEntitiesByClass(LivingEntity.class, dehydrateBox,
                e -> e != owner && e.isAlive() && !GungnirProtection.hasGungnir(e))) {
            near.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 2));
        }

        // 3. 巨型水刃本体绝对斩杀（半径 4.5 格）
        Box hitBox = this.getBoundingBox().expand(4.5, 2.6, 4.5);
        for (Entity target : sw.getOtherEntities(this, hitBox)) {
            if (target == owner || GungnirProtection.isProtectedEntity(target)) continue;
            if (target instanceof NephthysWaterBladeEntity || target instanceof NephthysRitualEntity) continue;
            GungnirProtection.obliterate(target, owner);
        }

        if (age >= MAX_LIFETIME) {
            sw.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 20, 2.5, 0.8, 2.5, 0.08);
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
        this.dataTracker.set(BLADE_YAW, nbt.getFloat("Yaw"));
        this.dataTracker.set(BLADE_PITCH, nbt.getFloat("Pitch"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
        this.dir = new Vec3d(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getBladeAge());
        nbt.putFloat("Yaw", getBladeYaw());
        nbt.putFloat("Pitch", getBladePitch());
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
