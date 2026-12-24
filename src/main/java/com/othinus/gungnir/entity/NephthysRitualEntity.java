package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.item.NephthysBandageItem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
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
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 埃及神话魔神 · 奈芙蒂斯终极仪式实体 —— 「泣女终焉 · 尼罗河大潮与万千殉葬者」：
 * - 0~50t（2.5 秒）：脚下与高空展开巨型古埃及黄金-碧蓝象形魔法阵，阵心升起旋转黄金倒金字塔与 4 道螺旋白绷带光带；
 * - 50t（触发时刻）：天空倾泻漫天银蓝泣女泪雨，360° 爆发尼罗河水刃大潮，抹杀半径 80 格内一切非完美魔神实体；
 *   若施法时脸部干燥（TEARS_ACTIVE = true），同时发动全范围「伝播の涙」精神共鸣，令范围内其他完美魔神也承受精神震荡！
 * - 50~150t：尼罗河扩散水潮光环持续席卷并渐渐消散。
 */
public class NephthysRitualEntity extends Entity {

    public static final int TRIGGER_TICK = 50;
    public static final int MAX_LIFETIME = 150;
    public static final double KILL_RADIUS = 80.0;

    private static final TrackedData<Integer> AGE_TICKS = DataTracker.registerData(
            NephthysRitualEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> TEARS_ACTIVE = DataTracker.registerData(
            NephthysRitualEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private UUID ownerUuid;
    private boolean triggered = false;

    public NephthysRitualEntity(EntityType<? extends NephthysRitualEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static NephthysRitualEntity spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d pos, boolean tearsActive) {
        NephthysRitualEntity e = new NephthysRitualEntity(GungnirMod.NEPHTHYS_RITUAL_ENTITY, world);
        e.setPosition(pos.x, pos.y, pos.z);
        e.ownerUuid = owner.getUuid();
        e.dataTracker.set(TEARS_ACTIVE, tearsActive);
        world.spawnEntity(e);
        return e;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(AGE_TICKS, 0);
        this.dataTracker.startTracking(TEARS_ACTIVE, true);
    }

    public int getRitualAge() {
        return this.dataTracker.get(AGE_TICKS);
    }

    public boolean isTearsActive() {
        return this.dataTracker.get(TEARS_ACTIVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            int age = getRitualAge();
            if (age >= TRIGGER_TICK && age < TRIGGER_TICK + 12) {
                for (int i = 0; i < 8; i++) {
                    double ang = this.random.nextDouble() * Math.PI * 2.0;
                    double rad = this.random.nextDouble() * 14.0;
                    this.getWorld().addParticle(
                            i % 2 == 0 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.SONIC_BOOM,
                            this.getX() + Math.cos(ang) * rad,
                            this.getY() + 1.5 + this.random.nextDouble() * 10.0,
                            this.getZ() + Math.sin(ang) * rad,
                            0, 0.1, 0);
                }
            }
            if (age >= TRIGGER_TICK && age < MAX_LIFETIME - 15) {
                // 泣女泪雨 & 尼罗河水雾粒子
                for (int i = 0; i < 16; i++) {
                    double rx = (this.random.nextDouble() - 0.5) * 36.0;
                    double rz = (this.random.nextDouble() - 0.5) * 36.0;
                    this.getWorld().addParticle(
                            (i % 3 == 0 && isTearsActive()) ? ParticleTypes.GLOW : ParticleTypes.FALLING_WATER,
                            this.getX() + rx, this.getY() + 18.0 + this.random.nextDouble() * 8.0, this.getZ() + rz,
                            0, -0.35, 0);
                }
            }
            return;
        }

        int age = getRitualAge() + 1;
        this.dataTracker.set(AGE_TICKS, age);
        ServerWorld sw = (ServerWorld) this.getWorld();

        if (!triggered && age >= TRIGGER_TICK) {
            triggered = true;
            Entity owner = ownerUuid != null ? sw.getEntity(ownerUuid) : null;
            boolean tears = isTearsActive();

            sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 4.0f, 0.85f);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.PLAYERS, 2.2f, 0.75f);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 4.0f, 0.55f);
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 3.0f, 0.7f);

            // 尼罗河大潮物理破坏爆炸：中心巨爆 + 外圈 6 点环状连环爆破
            sw.createExplosion(owner, this.getX(), this.getY() + 1.0, this.getZ(), 18.0f, World.ExplosionSourceType.TNT);
            for (int i = 0; i < 6; i++) {
                double ang = (i / 6.0) * Math.PI * 2.0;
                double ex = this.getX() + Math.cos(ang) * 14.0;
                double ez = this.getZ() + Math.sin(ang) * 14.0;
                sw.createExplosion(owner, ex, this.getY() + 1.0, ez, 10.0f, World.ExplosionSourceType.TNT);
            }
            sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 3.0, this.getZ(), 16, 8.0, 4.0, 8.0, 0.1);
            sw.spawnParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getY() + 5.0, this.getZ(), 10, 6.0, 4.0, 6.0, 0.05);
            sw.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 2.0, this.getZ(), 80, 10.0, 5.0, 10.0, 0.35);

            Box area = this.getBoundingBox().expand(KILL_RADIUS, 64.0, KILL_RADIUS);
            for (Entity target : sw.getOtherEntities(this, area)) {
                if (target == owner || target instanceof NephthysRitualEntity || target instanceof NephthysWaterBladeEntity) {
                    continue;
                }
                if (GungnirProtection.hasGungnir(target)) {
                    // 干燥环境下，泣女终焉的「伝播の涙」仍能震荡其他完美魔神的精神！
                    if (tears && target instanceof LivingEntity living) {
                        living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 140, 1));
                        living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 70, 0));
                        living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1));
                        if (living instanceof ServerPlayerEntity tp) {
                            tp.sendMessage(RainbowTextUtil.flowing("◈ 万千殉葬者之泪 · 精神共鸣 ◈",
                                    NephthysBandageItem.TEAR_PALETTE, 1.4f, true, false), true);
                        }
                    }
                    continue;
                }
                if (GungnirProtection.isProtectedEntity(target)) continue;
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
        this.dataTracker.set(TEARS_ACTIVE, nbt.getBoolean("Tears"));
        this.triggered = nbt.getBoolean("Triggered");
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getRitualAge());
        nbt.putBoolean("Tears", isTearsActive());
        nbt.putBoolean("Triggered", triggered);
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
    }

    @Override
    public Packet<ClientPlayPacketListener> createSpawnPacket() {
        return new EntitySpawnS2CPacket(this);
    }
}
