package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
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
 * 蔷薇十字顶级超绝者双模式 3D 终极领域实体：
 * - MODE_KINGSFORD (0)：安娜·金斯福德「唱歌的圆盘 · 大宇宙行星封印」（苍白金色行星轨道圆盘 + 52 格近乎无穷裁决）；
 * - MODE_CRC (1)：CRC「假地狱相位 & 78 张塔罗无限光 (Ain Soph Aur)」（绯红黑金研钵假地狱 + 78 塔罗圆环 + 56 格近乎无穷无限光裁决）。
 */
public class RosicrucianDomainEntity extends Entity {

    public static final int MODE_KINGSFORD = 0;
    public static final int MODE_CRC = 1;
    public static final int MAX_LIFETIME = 110; // 5.5 秒凌厉超绝者演出

    private static final TrackedData<Integer> DOMAIN_AGE =
            DataTracker.registerData(RosicrucianDomainEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> DOMAIN_MODE =
            DataTracker.registerData(RosicrucianDomainEntity.class, TrackedDataHandlerRegistry.INTEGER);

    @Nullable
    private UUID ownerUuid;

    public RosicrucianDomainEntity(EntityType<? extends RosicrucianDomainEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static void spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d center, int mode) {
        RosicrucianDomainEntity entity = new RosicrucianDomainEntity(GungnirMod.ROSICRUCIAN_DOMAIN_ENTITY, world);
        entity.setPosition(center.x, center.y, center.z);
        entity.ownerUuid = owner.getUuid();
        entity.dataTracker.set(DOMAIN_MODE, mode);
        world.spawnEntity(entity);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(DOMAIN_AGE, 0);
        builder.add(DOMAIN_MODE, MODE_KINGSFORD);
    }

    public int getDomainAge() { return this.dataTracker.get(DOMAIN_AGE); }
    public int getDomainMode() { return this.dataTracker.get(DOMAIN_MODE); }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient()) {
            int a = getDomainAge();
            int mode = getDomainMode();
            if (a % 2 == 0) {
                double ang = a * 0.22;
                double r = 14.0;
                this.getWorld().addParticle(
                        mode == MODE_CRC ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                        this.getX() + Math.cos(ang) * r,
                        this.getY() + 1.0 + (a % 10) * 0.4,
                        this.getZ() + Math.sin(ang) * r,
                        0, 0.12, 0);
            }
            return;
        }

        ServerWorld sw = (ServerWorld) this.getWorld();
        int age = getDomainAge() + 1;
        this.dataTracker.set(DOMAIN_AGE, age);
        int mode = getDomainMode();
        ServerPlayerEntity owner = ownerUuid != null ? sw.getServer().getPlayerManager().getPlayer(ownerUuid) : null;

        double radius = (mode == MODE_CRC) ? 56.0 : 52.0;
        Box area = new Box(this.getX() - radius, this.getY() - 20, this.getZ() - radius,
                this.getX() + radius, this.getY() + 38, this.getZ() + radius);

        if (age == 1) {
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.8f, mode == MODE_CRC ? 0.65f : 1.15f);
        }

        // 0~65t：领域封锁压制
        if (age <= 65 && age % 10 == 0) {
            for (Entity e : sw.getOtherEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 5));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 30, 4));
                }
            }
        }

        // 72t & 92t：近乎无穷裁决爆发（彻底击杀非完美魔神与一切非完美魔神生物）
        if (age == 72 || age == 92) {
            if (age == 72) {
                sw.playSound(null, this.getX(), this.getY() + 5, this.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 4.2f, mode == MODE_CRC ? 0.7f : 1.05f);
                sw.playSound(null, this.getX(), this.getY() + 5, this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 3.8f, 0.55f);
                sw.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 4.0, this.getZ(), 260, 18.0, 10.0, 18.0, 0.35);
                if (mode == MODE_CRC) {
                    sw.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 3.0, this.getZ(), 220, 18.0, 8.0, 18.0, 0.25);
                }
            }
            for (Entity e : sw.getOtherEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    if (living.squaredDistanceTo(this.getX(), this.getY(), this.getZ()) > radius * radius) continue;
                    TranscendentHelper.dealTranscendentDamage(sw, owner, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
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
        this.dataTracker.set(DOMAIN_AGE, nbt.getInt("Age"));
        this.dataTracker.set(DOMAIN_MODE, nbt.getInt("Mode"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getDomainAge());
        nbt.putInt("Mode", getDomainMode());
        if (this.ownerUuid != null) nbt.putUuid("Owner", this.ownerUuid);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}