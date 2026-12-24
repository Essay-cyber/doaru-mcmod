package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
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
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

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

    private static final TrackedData<Integer> AGE_TICKS = DataTracker.registerData(
            CoronzonRitualEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> RITUAL_MODE = DataTracker.registerData(
            CoronzonRitualEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> AIM_YAW = DataTracker.registerData(
            CoronzonRitualEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> AIM_PITCH = DataTracker.registerData(
            CoronzonRitualEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private UUID ownerUuid;
    private Vec3d aimDir = new Vec3d(0, 0, 1);
    private boolean triggered = false;

    public CoronzonRitualEntity(EntityType<? extends CoronzonRitualEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static CoronzonRitualEntity spawnFlamingSword(ServerWorld world, ServerPlayerEntity owner, Vec3d pos, Vec3d dir) {
        CoronzonRitualEntity e = new CoronzonRitualEntity(GungnirMod.CORONZON_RITUAL_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        e.aimDir = dir.normalize();
        float yaw = (float) (MathHelper.atan2(-e.aimDir.x, e.aimDir.z) * (180.0 / Math.PI));
        float pitch = (float) (-Math.asin(MathHelper.clamp(e.aimDir.y, -1.0, 1.0)) * (180.0 / Math.PI));
        e.dataTracker.set(RITUAL_MODE, MODE_FLAMING_SWORD);
        e.dataTracker.set(AIM_YAW, yaw);
        e.dataTracker.set(AIM_PITCH, pitch);
        world.spawnEntity(e);
        return e;
    }

    public static CoronzonRitualEntity spawnAdikalika(ServerWorld world, ServerPlayerEntity owner, Vec3d pos) {
        CoronzonRitualEntity e = new CoronzonRitualEntity(GungnirMod.CORONZON_RITUAL_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        e.dataTracker.set(RITUAL_MODE, MODE_ADIKALIKA);
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(AGE_TICKS, 0);
        this.dataTracker.startTracking(RITUAL_MODE, MODE_FLAMING_SWORD);
        this.dataTracker.startTracking(AIM_YAW, 0.0f);
        this.dataTracker.startTracking(AIM_PITCH, 0.0f);
    }

    public int getRitualAge() {
        return this.dataTracker.get(AGE_TICKS);
    }

    public int getRitualMode() {
        return this.dataTracker.get(RITUAL_MODE);
    }

    public float getAimYaw() {
        return this.dataTracker.get(AIM_YAW);
    }

    public float getAimPitch() {
        return this.dataTracker.get(AIM_PITCH);
    }

    @Override
    public void tick() {
        super.tick();
        int mode = getRitualMode();

        if (this.getWorld().isClient()) {
            int age = getRitualAge();
            if (mode == MODE_ADIKALIKA && age < MAX_LIFETIME - 15) {
                // 象征终焉的漫天红雪（Crimson Snow）
                for (int i = 0; i < 22; i++) {
                    double rx = (this.random.nextDouble() - 0.5) * 56.0;
                    double rz = (this.random.nextDouble() - 0.5) * 56.0;
                    this.getWorld().addParticle(ParticleTypes.CRIMSON_SPORE,
                            this.getX() + rx, this.getY() + 18.0 + this.random.nextDouble() * 10.0, this.getZ() + rz,
                            0, -0.22, 0);
                }
            } else if (mode == MODE_FLAMING_SWORD && age >= SWORD_FIRE_TICK && age < SWORD_FIRE_TICK + 18) {
                for (int i = 0; i < 6; i++) {
                    this.getWorld().addParticle(ParticleTypes.FLAME,
                            this.getX() + (this.random.nextDouble() - 0.5) * 8.0,
                            this.getY() + 2.0 + this.random.nextDouble() * 10.0,
                            this.getZ() + (this.random.nextDouble() - 0.5) * 8.0,
                            0, 0.12, 0);
                }
            }
            return;
        }

        int age = getRitualAge() + 1;
        this.dataTracker.set(AGE_TICKS, age);
        ServerWorld sw = (ServerWorld) this.getWorld();
        Entity owner = ownerUuid != null ? sw.getEntity(ownerUuid) : null;

        if (mode == MODE_FLAMING_SWORD && !triggered && age >= SWORD_FIRE_TICK) {
            triggered = true;
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 4.0f, 0.72f);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 4.0f, 0.5f);

            Vec3d start = this.getPos().add(0, 2.0, 0);
            // 沿 64 格光柱路径彻底切断并抹杀一切非完美魔神
            for (int d = 4; d <= 64; d += 4) {
                Vec3d p = start.add(this.aimDir.multiply(d));
                if (d % 16 == 0) {
                    sw.createExplosion(owner, p.x, p.y, p.z, 11.0f, World.ExplosionSourceType.TNT);
                    sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y, p.z, 4, 2.5, 2.5, 2.5, 0.1);
                }
                Box segBox = new Box(p.x - 6.5, p.y - 6.5, p.z - 6.5, p.x + 6.5, p.y + 6.5, p.z + 6.5);
                for (Entity target : sw.getOtherEntities(this, segBox)) {
                    if (target == owner || target instanceof CoronzonRitualEntity || GungnirProtection.isProtectedEntity(target)) continue;
                    GungnirProtection.obliterate(target, owner);
                }
            }

            // 终点数值 333「扩散」终极爆破
            Vec3d end = start.add(this.aimDir.multiply(44.0));
            sw.createExplosion(owner, end.x, end.y, end.z, 18.0f, World.ExplosionSourceType.TNT);
            Box endBox = new Box(end.x - 42, end.y - 28, end.z - 42, end.x + 42, end.y + 28, end.z + 42);
            for (Entity target : sw.getOtherEntities(this, endBox)) {
                if (target == owner || target instanceof CoronzonRitualEntity || GungnirProtection.isProtectedEntity(target)) continue;
                GungnirProtection.obliterate(target, owner);
            }
        } else if (mode == MODE_ADIKALIKA && !triggered && age >= ADIKALIKA_TRIGGER_TICK) {
            triggered = true;
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 4.0f, 0.6f);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 3.0f, 0.55f);

            // 领域崩塌爆破（中心 + 8 方位红雪血海爆破）
            sw.createExplosion(owner, this.getX(), this.getY() + 1.0, this.getZ(), 16.0f, World.ExplosionSourceType.TNT);
            for (int i = 0; i < 8; i++) {
                double ang = (i / 8.0) * Math.PI * 2.0;
                sw.createExplosion(owner,
                        this.getX() + Math.cos(ang) * 20.0,
                        this.getY() + 1.0,
                        this.getZ() + Math.sin(ang) * 20.0,
                        9.0f, World.ExplosionSourceType.TNT);
            }

            Box area = this.getBoundingBox().expand(60.0, 48.0, 60.0);
            for (Entity target : sw.getOtherEntities(this, area)) {
                if (target == owner || target instanceof CoronzonRitualEntity || GungnirProtection.isProtectedEntity(target)) continue;
                GungnirProtection.obliterate(target, owner);
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 320.0 * 320.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(AGE_TICKS, nbt.getInt("Age"));
        this.dataTracker.set(RITUAL_MODE, nbt.getInt("Mode"));
        this.dataTracker.set(AIM_YAW, nbt.getFloat("Yaw"));
        this.dataTracker.set(AIM_PITCH, nbt.getFloat("Pitch"));
        this.triggered = nbt.getBoolean("Triggered");
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
        this.aimDir = new Vec3d(nbt.getDouble("Dx"), nbt.getDouble("Dy"), nbt.getDouble("Dz"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getRitualAge());
        nbt.putInt("Mode", getRitualMode());
        nbt.putFloat("Yaw", getAimYaw());
        nbt.putFloat("Pitch", getAimPitch());
        nbt.putBoolean("Triggered", triggered);
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        nbt.putDouble("Dx", aimDir.x);
        nbt.putDouble("Dy", aimDir.y);
        nbt.putDouble("Dz", aimDir.z);
    }

    @Override
    public Packet<ClientPlayPacketListener> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
