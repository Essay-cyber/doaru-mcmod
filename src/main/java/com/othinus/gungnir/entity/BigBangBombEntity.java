package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.item.MathersGrimoireItem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 亚雷斯塔·克劳利顶点术式 —— 「冲击之杖 · 十倍宇宙大爆炸 (Big Bang Bomb ×10)」：
 * - [0~45t] 奇点坍缩：目标上空 8 格凝聚黑紫金色宇宙奇点，半径 44 格强引力向奇点拖拽所有敌人；
 * - [45~68t] 冲击之杖·十倍认知增幅：奇点外围极速炸开 10 层增幅冲击波环（伴随沉重压迫脉冲音效）；
 * - [70t] 十倍宇宙大爆炸爆发！超新星光球瞬间吞没半径 44 格，造成 620 点毁灭穿透伤害（可击杀半步魔神，对完美魔神无效）。
 */
public class BigBangBombEntity extends Entity {

    public static final int MAX_LIFETIME = 115; // 5.75 秒凌厉超新星演出

    private static final TrackedData<Integer> BOMB_AGE =
            DataTracker.registerData(BigBangBombEntity.class, TrackedDataHandlerRegistry.INTEGER);

    @Nullable
    private UUID ownerUuid;

    public BigBangBombEntity(EntityType<? extends BigBangBombEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static void spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d groundPos) {
        BigBangBombEntity entity = new BigBangBombEntity(GungnirMod.BIG_BANG_BOMB_ENTITY, world);
        entity.setPosition(groundPos.x, groundPos.y, groundPos.z);
        entity.ownerUuid = owner.getUuid();
        world.spawnEntity(entity);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(BOMB_AGE, 0);
    }

    public int getBombAge() {
        return this.dataTracker.get(BOMB_AGE);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            int a = getBombAge();
            if (a < 68) {
                for (int i = 0; i < 6; i++) {
                    double r = 10.0 * (1.0 - a / 72.0) + 1.5;
                    double th = this.random.nextDouble() * Math.PI * 2.0;
                    double ph = (this.random.nextDouble() - 0.5) * Math.PI;
                    double ox = Math.cos(th) * Math.cos(ph) * r;
                    double oy = Math.sin(ph) * r;
                    double oz = Math.sin(th) * Math.cos(ph) * r;
                    this.getWorld().addParticle(ParticleTypes.REVERSE_PORTAL,
                            this.getX() + ox, this.getY() + 8.0 + oy, this.getZ() + oz,
                            -ox * 0.08, -oy * 0.08, -oz * 0.08);
                }
            }
            return;
        }

        ServerWorld sw = (ServerWorld) this.getWorld();
        int age = getBombAge() + 1;
        this.dataTracker.set(BOMB_AGE, age);
        ServerPlayerEntity owner = ownerUuid != null ? sw.getServer().getPlayerManager().getPlayer(ownerUuid) : null;

        double radius = 44.0;
        Box area = new Box(this.getX() - radius, this.getY() - 18, this.getZ() - radius,
                this.getX() + radius, this.getY() + 36, this.getZ() + radius);
        Vec3d singularity = new Vec3d(this.getX(), this.getY() + 8.0, this.getZ());

        if (age == 1) {
            sw.playSound(null, singularity.x, singularity.y, singularity.z, ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.6f, 0.55f);
        }

        // 0~65t：宇宙奇点强引力拉扯
        if (age <= 65 && age % 4 == 0) {
            for (Entity e : sw.getOtherEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    Vec3d to = singularity.subtract(living.getPos());
                    if (to.lengthSquared() > 4.0) {
                        Vec3d pull = to.normalize().multiply(0.75);
                        living.addVelocity(pull.x, pull.y * 0.65, pull.z);
                    }
                }
            }
        }

        // 46~66t：十倍增幅心跳低频脉冲音
        if (age >= 46 && age <= 66 && age % 5 == 0) {
            sw.playSound(null, singularity.x, singularity.y, singularity.z,
                    SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.PLAYERS, 4.0f, 0.7f + (age - 46) * 0.03f);
        }

        // 70t：十倍宇宙大爆炸超新星爆发！
        if (age == 70) {
            sw.playSound(null, singularity.x, singularity.y, singularity.z, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 4.5f, 0.65f);
            sw.playSound(null, singularity.x, singularity.y, singularity.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 4.5f, 0.45f);
            sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, singularity.x, singularity.y, singularity.z, 18, 12.0, 8.0, 12.0, 0);
            sw.spawnParticles(ParticleTypes.END_ROD, singularity.x, singularity.y, singularity.z, 300, 18.0, 12.0, 18.0, 0.45);
            sw.spawnParticles(ParticleTypes.FLAME, singularity.x, singularity.y, singularity.z, 220, 16.0, 10.0, 16.0, 0.35);

            for (Entity e : sw.getOtherEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    if (living.squaredDistanceTo(singularity) > radius * radius) continue;
                    MathersGrimoireItem.dealApexDamage(sw, living, 620.0f);
                    Vec3d blast = living.getPos().subtract(singularity).normalize().multiply(3.2);
                    living.addVelocity(blast.x, 1.2, blast.z);
                }
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(BOMB_AGE, nbt.getInt("Age"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getBombAge());
        if (this.ownerUuid != null) nbt.putUuid("Owner", this.ownerUuid);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}