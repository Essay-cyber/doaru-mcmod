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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 大恶魔科隆尊（Coronzon）双终极仪式实体：
 * - MODE_FLAMING_SWORD (0)：【Magick: FLAMING_SWORD】
 *   · 0~35t：前方展开巨大竖直「卡巴拉生命之树（十质点）」，火焰闪电沿火焰剑之路逐级曲折下降；
 *   · 35t：沿视线方向轰出 64 格贯通天地的火焰圣剑光柱，并引发数值 333 扩散连环大爆炸，抹杀路径与终点 48 格内所有非完美魔神！
 * - MODE_ADIKALIKA (1)：【阿蒂迦梨迦 · 红雪灭绝领域】
 *   · 0~55t：天降漫天猩红之雪（红雪），地面展开直径 60 格血红-漆黑四臂女神法阵；
 *   · 55t：整片领域化为血海崩塌，引发剧烈爆炸并抹杀半径 60 格内一切非完美魔神！
 */
public class CoronzonRitualEntity extends Entity {

    public static final int MODE_FLAMING_SWORD = 0;
    public static final int MODE_ADIKALIKA = 1;

    public static final int SWORD_FIRE_TICK = 35;
    public static final int ADIKALIKA_TRIGGER_TICK = 55;
    public static final int MAX_LIFETIME = 145;

    private static final EntityDataAccessor<Integer> AGE_TICKS = SynchedEntityData.defineId(
            CoronzonRitualEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RITUAL_MODE = SynchedEntityData.defineId(
            CoronzonRitualEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AIM_YAW = SynchedEntityData.defineId(
            CoronzonRitualEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_PITCH = SynchedEntityData.defineId(
            CoronzonRitualEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private Vec3 aimDir = new Vec3(0, 0, 1);
    private boolean triggered = false;

    public CoronzonRitualEntity(EntityType<? extends CoronzonRitualEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static CoronzonRitualEntity spawnFlamingSword(ServerLevel world, ServerPlayer owner, Vec3 pos, Vec3 dir) {
        CoronzonRitualEntity e = new CoronzonRitualEntity(GungnirMod.CORONZON_RITUAL_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUUID();
        e.aimDir = dir.normalize();
        float yaw = (float) (Mth.atan2(-e.aimDir.x, e.aimDir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(e.aimDir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.entityData.set(RITUAL_MODE, MODE_FLAMING_SWORD);
        e.entityData.set(AIM_YAW, yaw);
        e.entityData.set(AIM_PITCH, pitch);
        world.addFreshEntity(e);
        return e;
    }

    public static CoronzonRitualEntity spawnAdikalika(ServerLevel world, ServerPlayer owner, Vec3 pos) {
        CoronzonRitualEntity e = new CoronzonRitualEntity(GungnirMod.CORONZON_RITUAL_ENTITY, world);
        e.setPos(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUUID();
        e.entityData.set(RITUAL_MODE, MODE_ADIKALIKA);
        world.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AGE_TICKS, 0);
        builder.define(RITUAL_MODE, MODE_FLAMING_SWORD);
        builder.define(AIM_YAW, 0.0f);
        builder.define(AIM_PITCH, 0.0f);
    }

    public int getRitualAge() {
        return this.entityData.get(AGE_TICKS);
    }

    public int getRitualMode() {
        return this.entityData.get(RITUAL_MODE);
    }

    public float getAimYaw() {
        return this.entityData.get(AIM_YAW);
    }

    public float getAimPitch() {
        return this.entityData.get(AIM_PITCH);
    }

    @Override
    public void tick() {
        super.tick();
        int mode = getRitualMode();

        if (this.level().isClientSide()) {
            int age = getRitualAge();
            if (mode == MODE_ADIKALIKA && age < MAX_LIFETIME - 15) {
                // 象征终焉的漫天红雪（Crimson Snow）
                for (int i = 0; i < 22; i++) {
                    double rx = (this.random.nextDouble() - 0.5) * 56.0;
                    double rz = (this.random.nextDouble() - 0.5) * 56.0;
                    this.level().addParticle(ParticleTypes.CRIMSON_SPORE,
                            this.getX() + rx, this.getY() + 18.0 + this.random.nextDouble() * 10.0, this.getZ() + rz,
                            0, -0.22, 0);
                }
            } else if (mode == MODE_FLAMING_SWORD && age >= SWORD_FIRE_TICK && age < SWORD_FIRE_TICK + 18) {
                for (int i = 0; i < 6; i++) {
                    this.level().addParticle(ParticleTypes.FLAME,
                            this.getX() + (this.random.nextDouble() - 0.5) * 8.0,
                            this.getY() + 2.0 + this.random.nextDouble() * 10.0,
                            this.getZ() + (this.random.nextDouble() - 0.5) * 8.0,
                            0, 0.12, 0);
                }
            }
            return;
        }

        int age = getRitualAge() + 1;
        this.entityData.set(AGE_TICKS, age);
        ServerLevel sw = (ServerLevel) this.level();
        Entity owner = ownerUuid != null ? sw.getEntity(ownerUuid) : null;

        if (mode == MODE_FLAMING_SWORD && !triggered && age >= SWORD_FIRE_TICK) {
            triggered = true;
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.0f, 0.72f);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 4.0f, 0.5f);

            Vec3 start = this.position().add(0, 2.0, 0);
            // 沿 64 格光柱路径彻底切断并抹杀一切非完美魔神
            for (int d = 4; d <= 64; d += 4) {
                Vec3 p = start.add(this.aimDir.scale(d));
                if (d % 16 == 0) {
                    sw.explode(owner, p.x, p.y, p.z, 11.0f, Level.ExplosionInteraction.TNT);
                    sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y, p.z, 4, 2.5, 2.5, 2.5, 0.1);
                }
                AABB segBox = new AABB(p.x - 6.5, p.y - 6.5, p.z - 6.5, p.x + 6.5, p.y + 6.5, p.z + 6.5);
                for (Entity target : sw.getEntities(this, segBox)) {
                    if (target == owner || target instanceof CoronzonRitualEntity || GungnirProtection.isProtectedEntity(target)) continue;
                    GungnirProtection.obliterate(target, owner);
                }
            }

            // 终点数值 333「扩散」终极爆破
            Vec3 end = start.add(this.aimDir.scale(44.0));
            sw.explode(owner, end.x, end.y, end.z, 18.0f, Level.ExplosionInteraction.TNT);
            AABB endBox = new AABB(end.x - 42, end.y - 28, end.z - 42, end.x + 42, end.y + 28, end.z + 42);
            for (Entity target : sw.getEntities(this, endBox)) {
                if (target == owner || target instanceof CoronzonRitualEntity || GungnirProtection.isProtectedEntity(target)) continue;
                GungnirProtection.obliterate(target, owner);
            }
        } else if (mode == MODE_ADIKALIKA && !triggered && age >= ADIKALIKA_TRIGGER_TICK) {
            triggered = true;
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.0f, 0.6f);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 3.0f, 0.55f);

            // 领域崩塌爆破（中心 + 8 方位红雪血海爆破）
            sw.explode(owner, this.getX(), this.getY() + 1.0, this.getZ(), 16.0f, Level.ExplosionInteraction.TNT);
            for (int i = 0; i < 8; i++) {
                double ang = (i / 8.0) * Math.PI * 2.0;
                sw.explode(owner,
                        this.getX() + Math.cos(ang) * 20.0,
                        this.getY() + 1.0,
                        this.getZ() + Math.sin(ang) * 20.0,
                        9.0f, Level.ExplosionInteraction.TNT);
            }

            AABB area = this.getBoundingBox().inflate(60.0, 48.0, 60.0);
            for (Entity target : sw.getEntities(this, area)) {
                if (target == owner || target instanceof CoronzonRitualEntity || GungnirProtection.isProtectedEntity(target)) continue;
                GungnirProtection.obliterate(target, owner);
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 320.0 * 320.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(AGE_TICKS, nbt.getInt("Age"));
        this.entityData.set(RITUAL_MODE, nbt.getInt("Mode"));
        this.entityData.set(AIM_YAW, nbt.getFloat("Yaw"));
        this.entityData.set(AIM_PITCH, nbt.getFloat("Pitch"));
        this.triggered = nbt.getBoolean("Triggered");
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
        this.aimDir = new Vec3(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getRitualAge());
        nbt.putInt("Mode", getRitualMode());
        nbt.putFloat("Yaw", getAimYaw());
        nbt.putFloat("Pitch", getAimPitch());
        nbt.putBoolean("Triggered", triggered);
        if (ownerUuid != null) nbt.putUUID("Owner", ownerUuid);
        nbt.putDouble("Dx", aimDir.x);
        nbt.putDouble("Dy", aimDir.y);
        nbt.putDouble("Dz", aimDir.z);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(net.minecraft.server.level.ServerEntity entity) { return new ClientboundAddEntityPacket(this, entity); }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
