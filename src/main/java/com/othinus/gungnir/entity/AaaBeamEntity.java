package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A.A.A. 要塞攻击用大口径电磁炮光束视觉实体（青蓝炽白超粗电磁炮束 + 多重音爆冲击环）。
 */
public class AaaBeamEntity extends Entity {

    public static final int MAX_LIFETIME = 26;

    private static final TrackedData<Float> END_X = DataTracker.registerData(AaaBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> END_Y = DataTracker.registerData(AaaBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> END_Z = DataTracker.registerData(AaaBeamEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> AGE = DataTracker.registerData(AaaBeamEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public AaaBeamEntity(EntityType<? extends AaaBeamEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public AaaBeamEntity(World world, Vec3d start, Vec3d end) {
        this(GungnirMod.AAA_BEAM_ENTITY, world);
        this.setPosition(start.x, start.y, start.z);
        this.dataTracker.set(END_X, (float) end.x);
        this.dataTracker.set(END_Y, (float) end.y);
        this.dataTracker.set(END_Z, (float) end.z);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(END_X, 0.0f);
        builder.add(END_Y, 0.0f);
        builder.add(END_Z, 0.0f);
        builder.add(AGE, 0);
    }

    public Vec3d getEndPos() {
        return new Vec3d(this.dataTracker.get(END_X), this.dataTracker.get(END_Y), this.dataTracker.get(END_Z));
    }

    public int getBeamAge() {
        return this.dataTracker.get(AGE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getWorld().isClient()) {
            int age = getBeamAge() + 1;
            if (age >= MAX_LIFETIME) {
                this.discard();
            } else {
                this.dataTracker.set(AGE, age);
            }
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(END_X, nbt.getFloat("EndX"));
        this.dataTracker.set(END_Y, nbt.getFloat("EndY"));
        this.dataTracker.set(END_Z, nbt.getFloat("EndZ"));
        this.dataTracker.set(AGE, nbt.getInt("Age"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putFloat("EndX", this.dataTracker.get(END_X));
        nbt.putFloat("EndY", this.dataTracker.get(END_Y));
        nbt.putFloat("EndZ", this.dataTracker.get(END_Z));
        nbt.putInt("Age", getBeamAge());
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}