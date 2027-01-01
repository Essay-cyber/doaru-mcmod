package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.util.GungnirProtection;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A.A.A. 战术彻甲切削锥（钨钢电磁加速钻头）：
 * 以 25 格/秒高速旋转贯穿前进，一路钻穿所有非基岩方块开出直径 5 格的圆形隧道，
 * 对沿途非魔神实体造成毁灭性多段贯穿重创，并在终点引发亚雷斯塔意志冲击爆裂！
 */
public class AaaDrillEntity extends Entity {

    public static final int MAX_LIFETIME = 55; // 持续 2.75 秒（高速贯穿 165 格）
    public static final double SPEED_PER_TICK = 3.0; // 60 格/秒 超高速电磁加速贯穿

    private static final EntityDataAccessor<Float> DIR_X = SynchedEntityData.defineId(AaaDrillEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y = SynchedEntityData.defineId(AaaDrillEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z = SynchedEntityData.defineId(AaaDrillEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(AaaDrillEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;

    public AaaDrillEntity(EntityType<? extends AaaDrillEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public AaaDrillEntity(Level world, Player owner, Vec3 startPos, Vec3 dir) {
        this(GungnirMod.AAA_DRILL_ENTITY, world);
        this.ownerUuid = owner.getUUID();
        this.setPos(startPos.x, startPos.y, startPos.z);
        Vec3 norm = dir.normalize();
        this.entityData.set(DIR_X, (float) norm.x);
        this.entityData.set(DIR_Y, (float) norm.y);
        this.entityData.set(DIR_Z, (float) norm.z);
        updateRot(norm);
    }

    private void updateRot(Vec3 dir) {
        double horiz = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        this.setYRot((float) (Mth.atan2(dir.x, dir.z) * (180.0 / Math.PI)));
        this.setXRot((float) (Mth.atan2(dir.y, horiz) * (180.0 / Math.PI)));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DIR_X, 0.0f);
        builder.define(DIR_Y, 0.0f);
        builder.define(DIR_Z, 1.0f);
        builder.define(AGE, 0);
    }

    public Vec3 getDir() {
        return new Vec3(this.entityData.get(DIR_X), this.entityData.get(DIR_Y), this.entityData.get(DIR_Z));
    }

    public int getDrillAge() {
        return this.entityData.get(AGE);
    }

    @Nullable
    private Player getOwner() {
        return ownerUuid != null ? this.level().getPlayerByUUID(ownerUuid) : null;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 dir = getDir();
        if (dir.lengthSqr() > 1e-6) {
            updateRot(dir);
        }

        if (this.level().isClientSide()) {
            // 钻头高速旋转青金电弧与碎屑粒子
            for (int i = 0; i < 6; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 2.4;
                double oy = (this.random.nextDouble() - 0.5) * 2.4;
                double oz = (this.random.nextDouble() - 0.5) * 2.4;
                this.level().addParticle(
                        i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD,
                        this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                        -dir.x * 0.25, -dir.y * 0.25, -dir.z * 0.25
                );
            }
            return;
        }

        ServerLevel world = (ServerLevel) this.level();
        Player owner = getOwner();
        Vec3 start = this.position();
        Vec3 end = start.add(dir.normalize().scale(SPEED_PER_TICK));
        this.setPos(end.x, end.y, end.z);

        // 1. 分 3 段插值贯穿沿途所有非基岩方块，高速 60 格/秒下依然钻出平滑连续的直径 5 格圆形隧道
        int r = 2;
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        for (int step = 1; step <= 3; step++) {
            Vec3 samplePos = start.lerp(end, step / 3.0);
            BlockPos center = BlockPos.containing(samplePos);
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dy * dy + dz * dz > 5) continue;
                        mut.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        if (mut.getY() <= world.getMinY() + 1 || mut.getY() >= world.getMaxY()) continue;
                        BlockState st = world.getBlockState(mut);
                        if (!st.isAir() && !st.is(Blocks.BEDROCK)) {
                            world.setBlock(mut, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        // 2. 贯穿重创沿途一切非魔神实体（对持有主神之枪的完美魔神无效）
        AABB hitBox = new AABB(start, end).inflate(2.6);
        for (Entity target : world.getEntities(this, hitBox)) {
            if (target == owner || GungnirProtection.isProtectedEntity(target)
                    || target instanceof AaaDrillEntity || target instanceof AaaBeamEntity || target instanceof AaaMissileEntity) {
                continue;
            }
            if (target instanceof LivingEntity living) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.hurtServer(world, owner != null ? world.damageSources().playerAttack(owner) : world.damageSources().magic(), 500.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
            }
        }

        int age = getDrillAge() + 1;
        this.entityData.set(AGE, age);
        if (age >= MAX_LIFETIME) {
            // 终点引发强烈电磁爆裂
            world.explode(owner != null ? owner : this, this.getX(), this.getY(), this.getZ(), 7.0f, Level.ExplosionInteraction.TNT);
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 3.0f, 0.6f);
            world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 4, 2.5, 2.5, 2.5, 0.0);
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
        this.entityData.set(DIR_X, nbt.getFloat("DirX"));
        this.entityData.set(DIR_Y, nbt.getFloat("DirY"));
        this.entityData.set(DIR_Z, nbt.getFloat("DirZ"));
        this.entityData.set(AGE, nbt.getInt("Age"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        if (this.ownerUuid != null) nbt.putUUID("Owner", this.ownerUuid);
        nbt.putFloat("DirX", this.entityData.get(DIR_X));
        nbt.putFloat("DirY", this.entityData.get(DIR_Y));
        nbt.putFloat("DirZ", this.entityData.get(DIR_Z));
        nbt.putInt("Age", getDrillAge());
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
