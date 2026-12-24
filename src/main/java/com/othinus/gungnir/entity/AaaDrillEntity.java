package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A.A.A. 战术彻甲切削锥（钨钢电磁加速钻头）：
 * 以 25 格/秒高速旋转贯穿前进，一路钻穿所有非基岩方块开出直径 5 格的圆形隧道，
 * 对沿途非魔神实体造成毁灭性多段贯穿重创，并在终点引发亚雷斯塔意志冲击爆裂！
 */
public class AaaDrillEntity extends Entity {

    public static final int MAX_LIFETIME = 55; // 持续 2.75 秒（高速贯穿 165 格）
    public static final double SPEED_PER_TICK = 3.0; // 60 格/秒 超高速电磁加速贯穿

    private static final TrackedData<Float> DIR_X = DataTracker.registerData(AaaDrillEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> DIR_Y = DataTracker.registerData(AaaDrillEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> DIR_Z = DataTracker.registerData(AaaDrillEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> AGE = DataTracker.registerData(AaaDrillEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private UUID ownerUuid;

    public AaaDrillEntity(EntityType<? extends AaaDrillEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public AaaDrillEntity(World world, PlayerEntity owner, Vec3d startPos, Vec3d dir) {
        this(GungnirMod.AAA_DRILL_ENTITY, world);
        this.ownerUuid = owner.getUuid();
        this.setPosition(startPos.x, startPos.y, startPos.z);
        Vec3d norm = dir.normalize();
        this.dataTracker.set(DIR_X, (float) norm.x);
        this.dataTracker.set(DIR_Y, (float) norm.y);
        this.dataTracker.set(DIR_Z, (float) norm.z);
        updateRot(norm);
    }

    private void updateRot(Vec3d dir) {
        double horiz = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        this.setYaw((float) (MathHelper.atan2(dir.x, dir.z) * (180.0 / Math.PI)));
        this.setPitch((float) (MathHelper.atan2(dir.y, horiz) * (180.0 / Math.PI)));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(DIR_X, 0.0f);
        builder.add(DIR_Y, 0.0f);
        builder.add(DIR_Z, 1.0f);
        builder.add(AGE, 0);
    }

    public Vec3d getDir() {
        return new Vec3d(this.dataTracker.get(DIR_X), this.dataTracker.get(DIR_Y), this.dataTracker.get(DIR_Z));
    }

    public int getDrillAge() {
        return this.dataTracker.get(AGE);
    }

    @Nullable
    private PlayerEntity getOwner() {
        return ownerUuid != null ? this.getWorld().getPlayerByUuid(ownerUuid) : null;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3d dir = getDir();
        if (dir.lengthSquared() > 1e-6) {
            updateRot(dir);
        }

        if (this.getWorld().isClient()) {
            // 钻头高速旋转青金电弧与碎屑粒子
            for (int i = 0; i < 6; i++) {
                double ox = (this.random.nextDouble() - 0.5) * 2.4;
                double oy = (this.random.nextDouble() - 0.5) * 2.4;
                double oz = (this.random.nextDouble() - 0.5) * 2.4;
                this.getWorld().addParticle(
                        i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD,
                        this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                        -dir.x * 0.25, -dir.y * 0.25, -dir.z * 0.25
                );
            }
            return;
        }

        ServerWorld world = (ServerWorld) this.getWorld();
        PlayerEntity owner = getOwner();
        Vec3d start = this.getPos();
        Vec3d end = start.add(dir.normalize().multiply(SPEED_PER_TICK));
        this.setPosition(end.x, end.y, end.z);

        // 1. 分 3 段插值贯穿沿途所有非基岩方块，高速 60 格/秒下依然钻出平滑连续的直径 5 格圆形隧道
        int r = 2;
        BlockPos.Mutable mut = new BlockPos.Mutable();
        for (int step = 1; step <= 3; step++) {
            Vec3d samplePos = start.lerp(end, step / 3.0);
            BlockPos center = BlockPos.ofFloored(samplePos);
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dy * dy + dz * dz > 5) continue;
                        mut.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        if (mut.getY() <= world.getBottomY() + 1 || mut.getY() >= world.getTopYInclusive()) continue;
                        BlockState st = world.getBlockState(mut);
                        if (!st.isAir() && !st.isOf(Blocks.BEDROCK)) {
                            world.setBlockState(mut, Blocks.AIR.getDefaultState(), 2);
                        }
                    }
                }
            }
        }

        // 2. 贯穿重创沿途一切非魔神实体（对持有主神之枪的完美魔神无效）
        Box hitBox = new Box(start, end).expand(2.6);
        for (Entity target : world.getOtherEntities(this, hitBox)) {
            if (target == owner || GungnirProtection.isProtectedEntity(target)
                    || target instanceof AaaDrillEntity || target instanceof AaaBeamEntity || target instanceof AaaMissileEntity) {
                continue;
            }
            if (target instanceof LivingEntity living) {
                living.hurtTime = 0;
                living.timeUntilRegen = 0;
                try {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    living.damage(world, owner != null ? world.getDamageSources().playerAttack(owner) : world.getDamageSources().magic(), 500.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
            }
        }

        int age = getDrillAge() + 1;
        this.dataTracker.set(AGE, age);
        if (age >= MAX_LIFETIME) {
            // 终点引发强烈电磁爆裂
            world.createExplosion(owner != null ? owner : this, this.getX(), this.getY(), this.getZ(), 7.0f, World.ExplosionSourceType.TNT);
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 3.0f, 0.6f);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY(), this.getZ(), 4, 2.5, 2.5, 2.5, 0.0);
            this.discard();
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
        this.dataTracker.set(DIR_X, nbt.getFloat("DirX"));
        this.dataTracker.set(DIR_Y, nbt.getFloat("DirY"));
        this.dataTracker.set(DIR_Z, nbt.getFloat("DirZ"));
        this.dataTracker.set(AGE, nbt.getInt("Age"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (this.ownerUuid != null) nbt.putUuid("Owner", this.ownerUuid);
        nbt.putFloat("DirX", this.dataTracker.get(DIR_X));
        nbt.putFloat("DirY", this.dataTracker.get(DIR_Y));
        nbt.putFloat("DirZ", this.dataTracker.get(DIR_Z));
        nbt.putInt("Age", getDrillAge());
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}