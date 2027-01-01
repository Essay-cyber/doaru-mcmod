package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 拔刀剑 3D 弧形刀光特效实体：
 * 纯视觉表现，以极速挥斩展开双层弯月光刃，支持任意空间倾斜角 (yaw / pitch / roll) 与双弧交叉。
 */
public class SlashEffectEntity extends Entity {

    private static final EntityDataAccessor<Float> SLASH_YAW = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SLASH_PITCH = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SLASH_ROLL = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PRIMARY_COLOR = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CORE_COLOR = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_AGE = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DOUBLE_ARC = SynchedEntityData.defineId(SlashEffectEntity.class, EntityDataSerializers.BOOLEAN);

    public SlashEffectEntity(EntityType<?> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static SlashEffectEntity spawn(ServerLevel world, Vec3 pos, float yaw, float pitch, float roll,
                                          float radius, int primaryColor, int coreColor, int maxAge, boolean doubleArc) {
        SlashEffectEntity e = new SlashEffectEntity(GungnirMod.SLASH_EFFECT_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.entityData.set(SLASH_YAW, yaw);
        e.entityData.set(SLASH_PITCH, pitch);
        e.entityData.set(SLASH_ROLL, roll);
        e.entityData.set(RADIUS, radius);
        e.entityData.set(PRIMARY_COLOR, primaryColor);
        e.entityData.set(CORE_COLOR, coreColor);
        e.entityData.set(MAX_AGE, Math.max(4, maxAge));
        e.entityData.set(DOUBLE_ARC, doubleArc);
        world.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SLASH_YAW, 0f);
        builder.define(SLASH_PITCH, 0f);
        builder.define(SLASH_ROLL, 0f);
        builder.define(RADIUS, 3.2f);
        builder.define(PRIMARY_COLOR, 0xFFD166);
        builder.define(CORE_COLOR, 0xFFFFFF);
        builder.define(MAX_AGE, 8);
        builder.define(DOUBLE_ARC, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount >= getMaxAge()) {
            this.discard();
        }
    }

    public float getSlashYaw() { return this.entityData.get(SLASH_YAW); }
    public float getSlashPitch() { return this.entityData.get(SLASH_PITCH); }
    public float getSlashRoll() { return this.entityData.get(SLASH_ROLL); }
    public float getRadius() { return this.entityData.get(RADIUS); }
    public int getPrimaryColor() { return this.entityData.get(PRIMARY_COLOR); }
    public int getCoreColor() { return this.entityData.get(CORE_COLOR); }
    public int getMaxAge() { return this.entityData.get(MAX_AGE); }
    public boolean isDoubleArc() { return this.entityData.get(DOUBLE_ARC); }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        if (nbt.contains("MaxAge")) this.entityData.set(MAX_AGE, nbt.getInt("MaxAge"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("MaxAge", getMaxAge());
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
