package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * 投掷出去的主神之枪实体：
 * - 阶段 0（飞行）：5 格/秒（0.25 格/tick）匀速直线飞行，留下持续 10 秒的时空撕裂特效，击杀路径上一切实体。
 * - 阶段 1（法阵展开）：撞到方块后停下，以自身为圆心缓慢展开半径 10 格的华丽魔法阵（2.5 秒）。
 * - 阶段 2（蓄能等待）：法阵展开完毕后等待 3 秒（60 ticks）。
 * - 阶段 3（冲天激光）：从法阵中心向天空射出一束魔法激光，持续 3 秒（60 ticks）。
 * - 结束：发生半径 30 格的抹杀爆炸，随后主神之枪自动回到玩家手中。
 */
public class ThrownGungnirEntity extends Entity {

    public static final double SPEED_PER_TICK = 30.0 / 20.0; // 每秒 30 格方块 = 1.5 格/tick
    public static final int PHASE_FLYING = 0;
    public static final int PHASE_EXPANDING = 1;
    public static final int PHASE_WAITING = 2;
    public static final int PHASE_BEAM = 3;

    public static final int EXPAND_DURATION = 50;   // 法阵缓慢展开：2.5 秒
    public static final int WAIT_DURATION = 60;     // 展开完毕后等待：3 秒
    public static final int BEAM_DURATION = 60;     // 冲天激光持续：3 秒
    public static final int TRAIL_LIFETIME = 200;   // 时空裂隙轨迹存续：10 秒（200 ticks）
    public static final float CIRCLE_MAX_RADIUS = 10.0f;
    public static final double EXPLOSION_RADIUS = 30.0;

    private static final TrackedData<Integer> PHASE = DataTracker.registerData(ThrownGungnirEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> PHASE_TICKS = DataTracker.registerData(ThrownGungnirEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> DIR_X = DataTracker.registerData(ThrownGungnirEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> DIR_Y = DataTracker.registerData(ThrownGungnirEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> DIR_Z = DataTracker.registerData(ThrownGungnirEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private UUID ownerUuid;
    private ItemStack spearStack = new ItemStack(GungnirMod.GUNGNIR_ITEM);
    private boolean returnedToOwner = false;

    // 客户端渲染用的时空撕裂轨迹队列（每个点存续 200 ticks = 10 秒）
    public record RiftNode(Vec3d pos, long createdWorldTime, float seed) {}
    public final Deque<RiftNode> riftTrail = new ArrayDeque<>();

    public ThrownGungnirEntity(EntityType<? extends ThrownGungnirEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public ThrownGungnirEntity(World world, PlayerEntity owner, ItemStack stack) {
        this(GungnirMod.THROWN_GUNGNIR_ENTITY, world);
        this.ownerUuid = owner.getUuid();
        this.spearStack = stack.copy();
    }

    public void launch(Vec3d direction) {
        Vec3d dir = direction.normalize();
        this.dataTracker.set(DIR_X, (float) dir.x);
        this.dataTracker.set(DIR_Y, (float) dir.y);
        this.dataTracker.set(DIR_Z, (float) dir.z);
        this.setVelocity(dir.multiply(SPEED_PER_TICK));
        updateRotationFromDir(dir);
    }

    private void updateRotationFromDir(Vec3d dir) {
        double horiz = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        this.setYaw((float) (MathHelper.atan2(dir.x, dir.z) * (180.0 / Math.PI)));
        this.setPitch((float) (MathHelper.atan2(dir.y, horiz) * (180.0 / Math.PI)));
        this.prevYaw = this.getYaw();
        this.prevPitch = this.getPitch();
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(PHASE, PHASE_FLYING);
        builder.add(PHASE_TICKS, 0);
        builder.add(DIR_X, 0.0f);
        builder.add(DIR_Y, 0.0f);
        builder.add(DIR_Z, 1.0f);
    }

    public int getPhase() {
        return this.dataTracker.get(PHASE);
    }

    public int getPhaseTicks() {
        return this.dataTracker.get(PHASE_TICKS);
    }

    public Vec3d getFlightDir() {
        return new Vec3d(
                this.dataTracker.get(DIR_X),
                this.dataTracker.get(DIR_Y),
                this.dataTracker.get(DIR_Z)
        );
    }

    /**
     * 获取当前魔法阵展开半径（0 ~ 10 格）。
     */
    public float getCircleRadius(float tickDelta) {
        int phase = getPhase();
        if (phase == PHASE_FLYING) return 0.0f;
        if (phase == PHASE_EXPANDING) {
            float t = MathHelper.clamp((getPhaseTicks() + tickDelta) / (float) EXPAND_DURATION, 0.0f, 1.0f);
            // SmoothStep 缓慢优雅展开
            float smooth = t * t * (3.0f - 2.0f * t);
            return CIRCLE_MAX_RADIUS * smooth;
        }
        return CIRCLE_MAX_RADIUS;
    }

    @Nullable
    public PlayerEntity getOwner() {
        if (this.ownerUuid == null) return null;
        return this.getWorld().getPlayerByUuid(this.ownerUuid);
    }

    @Override
    public void tick() {
        super.tick();

        int phase = getPhase();
        int ticks = getPhaseTicks();
        Vec3d dir = getFlightDir();
        if (dir.lengthSquared() > 1e-6) {
            updateRotationFromDir(dir);
        }

        // 客户端维护持续 10 秒的时空撕裂轨迹与粒子
        if (this.getWorld().isClient()) {
            long now = this.getWorld().getTime();
            if (phase == PHASE_FLYING) {
                // 超高速（30格/秒）飞行时每 tick 沿轨迹插值 5 个节点，保证时空裂缝致密连贯
                Vec3d currPos = this.getPos();
                Vec3d prevPos = new Vec3d(this.prevX, this.prevY, this.prevZ);
                if (prevPos.squaredDistanceTo(currPos) > 0.001 && prevPos.squaredDistanceTo(currPos) < 25.0) {
                    for (int s = 1; s <= 5; s++) {
                        double frac = s / 5.0;
                        riftTrail.addLast(new RiftNode(prevPos.lerp(currPos, frac), now, this.random.nextFloat() * 6.28318f));
                    }
                } else {
                    riftTrail.addLast(new RiftNode(currPos, now, this.random.nextFloat() * 6.28318f));
                }
                // 飞行时空撕裂粒子
                for (int i = 0; i < 3; i++) {
                    double ox = (this.random.nextDouble() - 0.5) * 0.7;
                    double oy = (this.random.nextDouble() - 0.5) * 0.7;
                    double oz = (this.random.nextDouble() - 0.5) * 0.7;
                    this.getWorld().addParticle(
                            i == 0 ? ParticleTypes.PORTAL : ParticleTypes.END_ROD,
                            this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                            ox * 0.05, oy * 0.05, oz * 0.05
                    );
                }
            }
            // 移除超过 10 秒（200 ticks）的旧裂隙节点
            while (!riftTrail.isEmpty() && now - riftTrail.peekFirst().createdWorldTime() > TRAIL_LIFETIME) {
                riftTrail.pollFirst();
            }

            // 魔法阵与冲天激光阶段粒子
            if (phase == PHASE_EXPANDING || phase == PHASE_WAITING) {
                float r = getCircleRadius(0.0f);
                for (int i = 0; i < 6; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    double px = this.getX() + Math.cos(a) * r;
                    double pz = this.getZ() + Math.sin(a) * r;
                    this.getWorld().addParticle(ParticleTypes.ENCHANT, px, this.getY() + 0.15, pz, 0, 0.15, 0);
                }
            } else if (phase == PHASE_BEAM) {
                for (int i = 0; i < 12; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    double dist = this.random.nextDouble() * 3.5;
                    this.getWorld().addParticle(
                            ParticleTypes.END_ROD,
                            this.getX() + Math.cos(a) * dist,
                            this.getY() + this.random.nextDouble() * 18.0,
                            this.getZ() + Math.sin(a) * dist,
                            0, 0.45, 0
                    );
                }
            }
            return;
        }

        // 服务端逻辑
        ServerWorld serverWorld = (ServerWorld) this.getWorld();
        if (phase == PHASE_FLYING) {
            tickFlying(serverWorld, dir, ticks);
        } else if (phase == PHASE_EXPANDING) {
            if (ticks == 0) {
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.8f, 1.0f);
            }
            if (ticks >= EXPAND_DURATION) {
                this.dataTracker.set(PHASE, PHASE_WAITING);
                this.dataTracker.set(PHASE_TICKS, 0);
            } else {
                this.dataTracker.set(PHASE_TICKS, ticks + 1);
            }
        } else if (phase == PHASE_WAITING) {
            if (ticks == 20 || ticks == 40) {
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.PLAYERS, 2.0f, 1.1f + ticks * 0.01f);
            }
            if (ticks >= WAIT_DURATION) {
                this.dataTracker.set(PHASE, PHASE_BEAM);
                this.dataTracker.set(PHASE_TICKS, 0);
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 3.5f, 1.0f);
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 2.4f, 0.85f);
            } else {
                this.dataTracker.set(PHASE_TICKS, ticks + 1);
            }
        } else if (phase == PHASE_BEAM) {
            // 激光柱持续期间也会抹杀触碰到光柱的实体
            Box beamBox = new Box(
                    this.getX() - 2.5, this.getY() - 1.0, this.getZ() - 2.5,
                    this.getX() + 2.5, this.getY() + 180.0, this.getZ() + 2.5
            );
            PlayerEntity owner = getOwner();
            for (Entity e : serverWorld.getOtherEntities(this, beamBox)) {
                GungnirProtection.obliterate(e, owner);
            }

            if (ticks >= BEAM_DURATION) {
                detonateAndReturn(serverWorld);
            } else {
                this.dataTracker.set(PHASE_TICKS, ticks + 1);
            }
        }
    }

    private void tickFlying(ServerWorld world, Vec3d dir, int ticks) {
        Vec3d start = this.getPos();
        Vec3d step = dir.normalize().multiply(SPEED_PER_TICK);
        Vec3d end = start.add(step);

        // 检测飞行路径上的方块碰撞
        BlockHitResult hit = world.raycast(new RaycastContext(
                start, end,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                this
        ));

        Vec3d targetPos = (hit.getType() == HitResult.Type.BLOCK) ? hit.getPos() : end;

        // 抹杀飞行路径上的一切非持枪实体
        Box pathBox = new Box(start, targetPos).expand(1.8);
        PlayerEntity owner = getOwner();
        List<Entity> targets = world.getOtherEntities(this, pathBox);
        for (Entity entity : targets) {
            GungnirProtection.obliterate(entity, owner);
        }

        this.setPosition(targetPos.x, targetPos.y, targetPos.z);

        // 撞到方块（或飞行超过 10 秒 / 200 ticks 未撞到方块）自动视为落地并展开半径 10 格魔法阵
        if (hit.getType() == HitResult.Type.BLOCK || ticks >= 200) {
            this.setVelocity(Vec3d.ZERO);
            this.dataTracker.set(PHASE, PHASE_EXPANDING);
            this.dataTracker.set(PHASE_TICKS, 0);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_HIT_GROUND, SoundCategory.PLAYERS, 2.0f, 0.7f);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.PLAYERS, 2.0f, 0.8f);
        } else {
            this.dataTracker.set(PHASE_TICKS, ticks + 1);
        }
    }

    private void detonateAndReturn(ServerWorld world) {
        PlayerEntity owner = getOwner();

        // 半径 30 格范围抹杀一切实体（对持枪玩家无效）
        Box blastBox = new Box(
                this.getX() - EXPLOSION_RADIUS, this.getY() - EXPLOSION_RADIUS, this.getZ() - EXPLOSION_RADIUS,
                this.getX() + EXPLOSION_RADIUS, this.getY() + EXPLOSION_RADIUS, this.getZ() + EXPLOSION_RADIUS
        );
        double radiusSq = EXPLOSION_RADIUS * EXPLOSION_RADIUS;
        for (Entity entity : world.getOtherEntities(this, blastBox)) {
            if (entity.squaredDistanceTo(this) <= radiusSq) {
                GungnirProtection.obliterate(entity, owner);
            }
        }

        // 真实地形破坏效果：轰出震撼的球形魔导巨坑（保留基岩）+ 原版 TNT 级爆炸冲击波
        BlockPos centerPos = this.getBlockPos();
        int craterRadius = 18;
        int craterSq = craterRadius * craterRadius;
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int dx = -craterRadius; dx <= craterRadius; dx++) {
            for (int dy = -craterRadius; dy <= craterRadius; dy++) {
                int y = centerPos.getY() + dy;
                if (y <= world.getBottomY() + 1 || y >= world.getTopYInclusive()) continue;
                for (int dz = -craterRadius; dz <= craterRadius; dz++) {
                    int dSq = dx * dx + dy * dy + dz * dz;
                    // 边缘略带自然崎岖锯齿感
                    if (dSq > craterSq - (this.random.nextInt(36))) continue;
                    mutable.set(centerPos.getX() + dx, y, centerPos.getZ() + dz);
                    BlockState state = world.getBlockState(mutable);
                    if (!state.isAir() && !state.isOf(Blocks.BEDROCK)) {
                        world.setBlockState(mutable, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        world.createExplosion(
                owner != null ? owner : this,
                this.getX(), this.getY(), this.getZ(),
                10.0f,
                World.ExplosionSourceType.TNT
        );
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 4.0f, 0.55f);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.PLAYERS, 4.0f, 0.6f);

        // 爆炸冲击波粒子
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.0, this.getZ(), 12, 6.0, 4.0, 6.0, 0.0);
        world.spawnParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 2.0, this.getZ(), 4, 2.0, 2.0, 2.0, 0.0);
        world.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0, this.getZ(), 180, 12.0, 6.0, 12.0, 0.35);

        returnSpearNow();
        this.discard();
    }

    private void returnSpearNow() {
        if (this.returnedToOwner || this.getWorld().isClient()) {
            return;
        }
        this.returnedToOwner = true;
        if (this.ownerUuid != null) {
            GungnirProtection.unmarkThrower(this.ownerUuid);
            PlayerEntity owner = getOwner();
            if (owner != null) {
                GungnirProtection.returnSpearToPlayer(owner, this.spearStack.copy());
                this.getWorld().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.ITEM_TRIDENT_RETURN, SoundCategory.PLAYERS, 1.5f, 1.0f);
            }
        }
    }

    @Override
    public void onRemoved() {
        super.onRemoved();
        returnSpearNow();
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.containsUuid("Owner")) {
            this.ownerUuid = nbt.getUuid("Owner");
        }
        if (nbt.contains("Spear")) {
            this.spearStack = ItemStack.fromNbtOrEmpty(this.getRegistryManager(), nbt.getCompound("Spear"));
        }
        this.dataTracker.set(PHASE, nbt.getInt("Phase"));
        this.dataTracker.set(PHASE_TICKS, nbt.getInt("PhaseTicks"));
        this.dataTracker.set(DIR_X, nbt.getFloat("DirX"));
        this.dataTracker.set(DIR_Y, nbt.getFloat("DirY"));
        this.dataTracker.set(DIR_Z, nbt.getFloat("DirZ"));
        this.returnedToOwner = nbt.getBoolean("Returned");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (this.ownerUuid != null) {
            nbt.putUuid("Owner", this.ownerUuid);
        }
        if (!this.spearStack.isEmpty()) {
            nbt.put("Spear", this.spearStack.toNbt(this.getRegistryManager()));
        }
        nbt.putInt("Phase", getPhase());
        nbt.putInt("PhaseTicks", getPhaseTicks());
        nbt.putFloat("DirX", this.dataTracker.get(DIR_X));
        nbt.putFloat("DirY", this.dataTracker.get(DIR_Y));
        nbt.putFloat("DirZ", this.dataTracker.get(DIR_Z));
        nbt.putBoolean("Returned", this.returnedToOwner);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}