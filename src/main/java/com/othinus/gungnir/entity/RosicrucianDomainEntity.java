package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 蔷薇十字顶级超绝者双模式 3D 终极领域实体：
 * - MODE_KINGSFORD (0)：安娜·金斯福德「唱歌的圆盘 · 大宇宙行星封印」（苍白金色行星轨道圆盘 + 52 格近乎无穷裁决）；
 * - MODE_CRC (1)：CRC「假地狱相位 & 78 张塔罗无限光 (Ain Soph Aur)」（绯红黑金研钵假地狱 + 78 塔罗圆环 + 56 格近乎无穷无限光裁决）。
 */
public class RosicrucianDomainEntity extends Entity {

    public static final int MODE_KINGSFORD = 0;
    public static final int MODE_CRC = 1;
    public static final int MAX_LIFETIME = 110; // 5.5 秒凌厉超绝者演出

    private static final EntityDataAccessor<Integer> DOMAIN_AGE =
            SynchedEntityData.defineId(RosicrucianDomainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DOMAIN_MODE =
            SynchedEntityData.defineId(RosicrucianDomainEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUuid;

    public RosicrucianDomainEntity(EntityType<? extends RosicrucianDomainEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static void spawn(ServerLevel world, ServerPlayer owner, Vec3 center, int mode) {
        RosicrucianDomainEntity entity = new RosicrucianDomainEntity(GungnirMod.ROSICRUCIAN_DOMAIN_ENTITY, world);
        entity.setPos(center.x, center.y, center.z);
        entity.ownerUuid = owner.getUUID();
        entity.entityData.set(DOMAIN_MODE, mode);
        world.addFreshEntity(entity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DOMAIN_AGE, 0);
        builder.define(DOMAIN_MODE, MODE_KINGSFORD);
    }

    public int getDomainAge() { return this.entityData.get(DOMAIN_AGE); }
    public int getDomainMode() { return this.entityData.get(DOMAIN_MODE); }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int a = getDomainAge();
            int mode = getDomainMode();
            if (a % 2 == 0) {
                double ang = a * 0.22;
                double r = 14.0;
                this.level().addParticle(
                        mode == MODE_CRC ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                        this.getX() + Math.cos(ang) * r,
                        this.getY() + 1.0 + (a % 10) * 0.4,
                        this.getZ() + Math.sin(ang) * r,
                        0, 0.12, 0);
            }
            return;
        }

        ServerLevel sw = (ServerLevel) this.level();
        int age = getDomainAge() + 1;
        this.entityData.set(DOMAIN_AGE, age);
        int mode = getDomainMode();
        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        double radius = (mode == MODE_CRC) ? 56.0 : 52.0;
        AABB area = new AABB(this.getX() - radius, this.getY() - 20, this.getZ() - radius,
                this.getX() + radius, this.getY() + 38, this.getZ() + radius);

        if (age == 1) {
            sw.playSound(null, this.getX(), this.getY() + 4, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.8f, mode == MODE_CRC ? 0.65f : 1.15f);
        }

        // 0~65t：领域封锁压制
        if (age <= 65 && age % 10 == 0) {
            for (Entity e : sw.getEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5));
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 4));
                }
            }
        }

        // 72t & 92t：近乎无穷裁决爆发（彻底击杀非完美魔神与一切非完美魔神生物）
        if (age == 72 || age == 92) {
            if (age == 72) {
                sw.playSound(null, this.getX(), this.getY() + 5, this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.2f, mode == MODE_CRC ? 0.7f : 1.05f);
                sw.playSound(null, this.getX(), this.getY() + 5, this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.8f, 0.55f);
                sw.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 4.0, this.getZ(), 260, 18.0, 10.0, 18.0, 0.35);
                if (mode == MODE_CRC) {
                    sw.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 3.0, this.getZ(), 220, 18.0, 8.0, 18.0, 0.25);
                }
            }
            for (Entity e : sw.getEntities(owner, area)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    if (living.distanceToSqr(this.getX(), this.getY(), this.getZ()) > radius * radius) continue;
                    TranscendentHelper.dealTranscendentDamage(sw, owner, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
                }
            }
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(DOMAIN_AGE, nbt.getInt("Age"));
        this.entityData.set(DOMAIN_MODE, nbt.getInt("Mode"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getDomainAge());
        nbt.putInt("Mode", getDomainMode());
        if (this.ownerUuid != null) nbt.putUUID("Owner", this.ownerUuid);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
