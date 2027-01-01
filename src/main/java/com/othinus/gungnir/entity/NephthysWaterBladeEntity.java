package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.util.GungnirProtection;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 奈芙蒂斯「水の刃」实体 —— 尼罗河无防御巨型水刃：
 * - 高速推进（2.4 格/tick，约 48 格/秒），穿透一切常规阻挡；
 * - 沿途抽取水源（将路径上的水方块蒸发为水雾），并对附近生物施加脱水减速；
 * - 刃身命中半径 4.5 格内的所有非完美魔神实体直接触发魔神级无防御绝对抹杀！
 */
public class NephthysWaterBladeEntity extends Entity {

    public static final int MAX_LIFETIME = 24; // 约 58 格射程
    private static final double SPEED = 2.4;

    private static final EntityDataAccessor<Integer> AGE_TICKS = SynchedEntityData.defineId(
            NephthysWaterBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BLADE_YAW = SynchedEntityData.defineId(
            NephthysWaterBladeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BLADE_PITCH = SynchedEntityData.defineId(
            NephthysWaterBladeEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private Vec3 dir = new Vec3(0, 0, 1);

    public NephthysWaterBladeEntity(EntityType<? extends NephthysWaterBladeEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static NephthysWaterBladeEntity spawn(ServerLevel world, ServerPlayer owner, Vec3 pos, Vec3 direction) {
        NephthysWaterBladeEntity e = new NephthysWaterBladeEntity(GungnirMod.NEPHTHYS_WATER_BLADE_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUUID();
        e.dir = direction.normalize();
        float yaw = (float) (Mth.atan2(-e.dir.x, e.dir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(e.dir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.entityData.set(BLADE_YAW, yaw);
        e.entityData.set(BLADE_PITCH, pitch);
        world.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AGE_TICKS, 0);
        builder.define(BLADE_YAW, 0.0f);
        builder.define(BLADE_PITCH, 0.0f);
    }

    public int getBladeAge() {
        return this.entityData.get(AGE_TICKS);
    }

    public float getBladeYaw() {
        return this.entityData.get(BLADE_YAW);
    }

    public float getBladePitch() {
        return this.entityData.get(BLADE_PITCH);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // 客户端飞溅水沫拖尾
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(ParticleTypes.SPLASH,
                        this.getX() + (this.random.nextDouble() - 0.5) * 4.0,
                        this.getY() + (this.random.nextDouble() - 0.5) * 1.8,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 4.0,
                        0, 0.05, 0);
            }
            return;
        }

        int age = getBladeAge() + 1;
        this.entityData.set(AGE_TICKS, age);

        // 向前推进
        Vec3 nextPos = this.position().add(this.dir.scale(SPEED));
        this.setPos(nextPos.x, nextPos.y, nextPos.z);

        ServerLevel sw = (ServerLevel) this.level();
        Entity owner = ownerUuid != null ? sw.getEntity(ownerUuid) : null;

        // 1. 沿途抽干水源方块（半径 2 格内水方块转为空气并喷出水雾）
        BlockPos center = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos bp = center.offset(dx, dy, dz);
                    BlockState st = sw.getBlockState(bp);
                    if (st.is(Blocks.WATER)) {
                        sw.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        // 2. 外圈脱水压制（半径 9 格）
        AABB dehydrateBox = this.getBoundingBox().inflate(9.0, 4.0, 9.0);
        for (LivingEntity near : sw.getEntitiesOfClass(LivingEntity.class, dehydrateBox,
                e -> e != owner && e.isAlive() && !GungnirProtection.hasGungnir(e))) {
            near.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
        }

        // 3. 巨型水刃本体绝对斩杀（半径 4.5 格）
        AABB hitBox = this.getBoundingBox().inflate(4.5, 2.6, 4.5);
        for (Entity target : sw.getEntities(this, hitBox)) {
            if (target == owner || GungnirProtection.isProtectedEntity(target)) continue;
            if (target instanceof NephthysWaterBladeEntity || target instanceof NephthysRitualEntity) continue;
            GungnirProtection.obliterate(target, owner);
        }

        if (age >= MAX_LIFETIME) {
            sw.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 20, 2.5, 0.8, 2.5, 0.08);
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
        this.entityData.set(BLADE_YAW, nbt.getFloat("Yaw"));
        this.entityData.set(BLADE_PITCH, nbt.getFloat("Pitch"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
        this.dir = new Vec3(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getBladeAge());
        nbt.putFloat("Yaw", getBladeYaw());
        nbt.putFloat("Pitch", getBladePitch());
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
