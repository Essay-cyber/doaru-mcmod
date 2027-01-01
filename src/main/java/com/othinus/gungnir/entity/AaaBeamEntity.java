package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A.A.A. 要塞攻击用大口径电磁炮光束视觉实体（青蓝炽白超粗电磁炮束 + 多重音爆冲击环）。
 */
public class AaaBeamEntity extends Entity {

    public static final int MAX_LIFETIME = 26;

    private static final EntityDataAccessor<Float> END_X = SynchedEntityData.defineId(AaaBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Y = SynchedEntityData.defineId(AaaBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Z = SynchedEntityData.defineId(AaaBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(AaaBeamEntity.class, EntityDataSerializers.INT);

    public AaaBeamEntity(EntityType<? extends AaaBeamEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public AaaBeamEntity(Level world, Vec3 start, Vec3 end) {
        this(GungnirMod.AAA_BEAM_ENTITY, world);
        this.setPos(start.x, start.y, start.z);
        this.entityData.set(END_X, (float) end.x);
        this.entityData.set(END_Y, (float) end.y);
        this.entityData.set(END_Z, (float) end.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(END_X, 0.0f);
        builder.define(END_Y, 0.0f);
        builder.define(END_Z, 0.0f);
        builder.define(AGE, 0);
    }

    public Vec3 getEndPos() {
        return new Vec3(this.entityData.get(END_X), this.entityData.get(END_Y), this.entityData.get(END_Z));
    }

    public int getBeamAge() {
        return this.entityData.get(AGE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            int age = getBeamAge() + 1;
            if (age >= MAX_LIFETIME) {
                this.discard();
            } else {
                this.entityData.set(AGE, age);
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(END_X, nbt.getFloat("EndX"));
        this.entityData.set(END_Y, nbt.getFloat("EndY"));
        this.entityData.set(END_Z, nbt.getFloat("EndZ"));
        this.entityData.set(AGE, nbt.getInt("Age"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putFloat("EndX", this.entityData.get(END_X));
        nbt.putFloat("EndY", this.entityData.get(END_Y));
        nbt.putFloat("EndZ", this.entityData.get(END_Z));
        nbt.putInt("Age", getBeamAge());
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
