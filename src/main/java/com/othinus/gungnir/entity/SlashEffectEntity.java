package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 拔刀剑 3D 弧形刀光特效实体：
 * 纯视觉表现，以极速挥斩展开双层弯月光刃，支持任意空间倾斜角 (yaw / pitch / roll) 与双弧交叉。
 */
public class SlashEffectEntity extends Entity {

    private static final TrackedData<Float> SLASH_YAW = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> SLASH_PITCH = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> SLASH_ROLL = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> RADIUS = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> PRIMARY_COLOR = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> CORE_COLOR = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MAX_AGE = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> DOUBLE_ARC = DataTracker.registerData(SlashEffectEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public SlashEffectEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
        this.ignoreCameraFrustum = true;
    }

    public static SlashEffectEntity spawn(ServerWorld world, Vec3d pos, float yaw, float pitch, float roll,
                                          float radius, int primaryColor, int coreColor, int maxAge, boolean doubleArc) {
        SlashEffectEntity e = new SlashEffectEntity(GungnirMod.SLASH_EFFECT_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.dataTracker.set(SLASH_YAW, yaw);
        e.dataTracker.set(SLASH_PITCH, pitch);
        e.dataTracker.set(SLASH_ROLL, roll);
        e.dataTracker.set(RADIUS, radius);
        e.dataTracker.set(PRIMARY_COLOR, primaryColor);
        e.dataTracker.set(CORE_COLOR, coreColor);
        e.dataTracker.set(MAX_AGE, Math.max(4, maxAge));
        e.dataTracker.set(DOUBLE_ARC, doubleArc);
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(SLASH_YAW, 0f);
        this.dataTracker.startTracking(SLASH_PITCH, 0f);
        this.dataTracker.startTracking(SLASH_ROLL, 0f);
        this.dataTracker.startTracking(RADIUS, 3.2f);
        this.dataTracker.startTracking(PRIMARY_COLOR, 0xFFD166);
        this.dataTracker.startTracking(CORE_COLOR, 0xFFFFFF);
        this.dataTracker.startTracking(MAX_AGE, 8);
        this.dataTracker.startTracking(DOUBLE_ARC, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getWorld().isClient() && this.age >= getMaxAge()) {
            this.discard();
        }
    }

    public float getSlashYaw() { return this.dataTracker.get(SLASH_YAW); }
    public float getSlashPitch() { return this.dataTracker.get(SLASH_PITCH); }
    public float getSlashRoll() { return this.dataTracker.get(SLASH_ROLL); }
    public float getRadius() { return this.dataTracker.get(RADIUS); }
    public int getPrimaryColor() { return this.dataTracker.get(PRIMARY_COLOR); }
    public int getCoreColor() { return this.dataTracker.get(CORE_COLOR); }
    public int getMaxAge() { return this.dataTracker.get(MAX_AGE); }
    public boolean isDoubleArc() { return this.dataTracker.get(DOUBLE_ARC); }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.contains("MaxAge")) this.dataTracker.set(MAX_AGE, nbt.getInt("MaxAge"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("MaxAge", getMaxAge());
    }
}
