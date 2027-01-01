package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(ThrownGungnirEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(ThrownGungnirEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DIR_X = SynchedEntityData.defineId(ThrownGungnirEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y = SynchedEntityData.defineId(ThrownGungnirEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z = SynchedEntityData.defineId(ThrownGungnirEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private ItemStack spearStack = new ItemStack(GungnirMod.GUNGNIR_ITEM);
    private boolean returnedToOwner = false;

    // 客户端渲染用的时空撕裂轨迹队列（每个点存续 200 ticks = 10 秒）
    public record RiftNode(Vec3 pos, long createdWorldTime, float seed) {}
    public final Deque<RiftNode> riftTrail = new ArrayDeque<>();

    public ThrownGungnirEntity(EntityType<? extends ThrownGungnirEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public ThrownGungnirEntity(Level world, Player owner, ItemStack stack) {
        this(GungnirMod.THROWN_GUNGNIR_ENTITY, world);
        this.ownerUuid = owner.getUUID();
        this.spearStack = stack.copy();
    }

    public void launch(Vec3 direction) {
        Vec3 dir = direction.normalize();
        this.entityData.set(DIR_X, (float) dir.x);
        this.entityData.set(DIR_Y, (float) dir.y);
        this.entityData.set(DIR_Z, (float) dir.z);
        this.setDeltaMovement(dir.scale(SPEED_PER_TICK));
        updateRotationFromDir(dir);
    }

    private void updateRotationFromDir(Vec3 dir) {
        double horiz = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        this.setYRot((float) (Mth.atan2(dir.x, dir.z) * (180.0 / Math.PI)));
        this.setXRot((float) (Mth.atan2(dir.y, horiz) * (180.0 / Math.PI)));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PHASE, PHASE_FLYING);
        builder.define(PHASE_TICKS, 0);
        builder.define(DIR_X, 0.0f);
        builder.define(DIR_Y, 0.0f);
        builder.define(DIR_Z, 1.0f);
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    public int getPhaseTicks() {
        return this.entityData.get(PHASE_TICKS);
    }

    public Vec3 getFlightDir() {
        return new Vec3(
                this.entityData.get(DIR_X),
                this.entityData.get(DIR_Y),
                this.entityData.get(DIR_Z)
        );
    }

    /**
     * 获取当前魔法阵展开半径（0 ~ 10 格）。
     */
    public float getCircleRadius(float tickDelta) {
        int phase = getPhase();
        if (phase == PHASE_FLYING) return 0.0f;
        if (phase == PHASE_EXPANDING) {
            float t = Mth.clamp((getPhaseTicks() + tickDelta) / (float) EXPAND_DURATION, 0.0f, 1.0f);
            // SmoothStep 缓慢优雅展开
            float smooth = t * t * (3.0f - 2.0f * t);
            return CIRCLE_MAX_RADIUS * smooth;
        }
        return CIRCLE_MAX_RADIUS;
    }

    @Nullable
    public Player getOwner() {
        if (this.ownerUuid == null) return null;
        return this.level().getPlayerByUUID(this.ownerUuid);
    }

    @Override
    public void tick() {
        super.tick();

        int phase = getPhase();
        int ticks = getPhaseTicks();
        Vec3 dir = getFlightDir();
        if (dir.lengthSqr() > 1e-6) {
            updateRotationFromDir(dir);
        }

        // 客户端维护持续 10 秒的时空撕裂轨迹与粒子
        if (this.level().isClientSide()) {
            long now = this.level().getGameTime();
            if (phase == PHASE_FLYING) {
                // 超高速（30格/秒）飞行时每 tick 沿轨迹插值 5 个节点，保证时空裂缝致密连贯
                Vec3 currPos = this.position();
                Vec3 prevPos = new Vec3(this.xo, this.yo, this.zo);
                if (prevPos.distanceToSqr(currPos) > 0.001 && prevPos.distanceToSqr(currPos) < 25.0) {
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
                    this.level().addParticle(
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
                    this.level().addParticle(ParticleTypes.ENCHANT, px, this.getY() + 0.15, pz, 0, 0.15, 0);
                }
            } else if (phase == PHASE_BEAM) {
                for (int i = 0; i < 12; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    double dist = this.random.nextDouble() * 3.5;
                    this.level().addParticle(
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
        ServerLevel serverWorld = (ServerLevel) this.level();
        if (phase == PHASE_FLYING) {
            tickFlying(serverWorld, dir, ticks);
        } else if (phase == PHASE_EXPANDING) {
            if (ticks == 0) {
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.8f, 1.0f);
            }
            if (ticks >= EXPAND_DURATION) {
                this.entityData.set(PHASE, PHASE_WAITING);
                this.entityData.set(PHASE_TICKS, 0);
            } else {
                this.entityData.set(PHASE_TICKS, ticks + 1);
            }
        } else if (phase == PHASE_WAITING) {
            if (ticks == 20 || ticks == 40) {
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 2.0f, 1.1f + ticks * 0.01f);
            }
            if (ticks >= WAIT_DURATION) {
                this.entityData.set(PHASE, PHASE_BEAM);
                this.entityData.set(PHASE_TICKS, 0);
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 3.5f, 1.0f);
                serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.4f, 0.85f);
            } else {
                this.entityData.set(PHASE_TICKS, ticks + 1);
            }
        } else if (phase == PHASE_BEAM) {
            // 激光柱持续期间也会抹杀触碰到光柱的实体
            AABB beamBox = new AABB(
                    this.getX() - 2.5, this.getY() - 1.0, this.getZ() - 2.5,
                    this.getX() + 2.5, this.getY() + 180.0, this.getZ() + 2.5
            );
            Player owner = getOwner();
            for (Entity e : serverWorld.getEntities(this, beamBox)) {
                GungnirProtection.obliterate(e, owner);
            }

            if (ticks >= BEAM_DURATION) {
                detonateAndReturn(serverWorld);
            } else {
                this.entityData.set(PHASE_TICKS, ticks + 1);
            }
        }
    }

    private void tickFlying(ServerLevel world, Vec3 dir, int ticks) {
        Vec3 start = this.position();
        Vec3 step = dir.normalize().scale(SPEED_PER_TICK);
        Vec3 end = start.add(step);

        // 检测飞行路径上的方块碰撞
        BlockHitResult hit = world.clip(new ClipContext(
                start, end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                this
        ));

        Vec3 targetPos = (hit.getType() == HitResult.Type.BLOCK) ? hit.getLocation() : end;

        // 抹杀飞行路径上的一切非持枪实体
        AABB pathBox = new AABB(start, targetPos).inflate(1.8);
        Player owner = getOwner();
        List<Entity> targets = world.getEntities(this, pathBox);
        for (Entity entity : targets) {
            GungnirProtection.obliterate(entity, owner);
        }

        this.setPos(targetPos.x, targetPos.y, targetPos.z);

        // 撞到方块（或飞行超过 10 秒 / 200 ticks 未撞到方块）自动视为落地并展开半径 10 格魔法阵
        if (hit.getType() == HitResult.Type.BLOCK || ticks >= 200) {
            this.setDeltaMovement(Vec3.ZERO);
            this.entityData.set(PHASE, PHASE_EXPANDING);
            this.entityData.set(PHASE_TICKS, 0);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 2.0f, 0.7f);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 2.0f, 0.8f);
        } else {
            this.entityData.set(PHASE_TICKS, ticks + 1);
        }
    }

    private void detonateAndReturn(ServerLevel world) {
        Player owner = getOwner();

        // 半径 30 格范围抹杀一切实体（对持枪玩家无效）
        AABB blastBox = new AABB(
                this.getX() - EXPLOSION_RADIUS, this.getY() - EXPLOSION_RADIUS, this.getZ() - EXPLOSION_RADIUS,
                this.getX() + EXPLOSION_RADIUS, this.getY() + EXPLOSION_RADIUS, this.getZ() + EXPLOSION_RADIUS
        );
        double radiusSq = EXPLOSION_RADIUS * EXPLOSION_RADIUS;
        for (Entity entity : world.getEntities(this, blastBox)) {
            if (entity.distanceToSqr(this) <= radiusSq) {
                GungnirProtection.obliterate(entity, owner);
            }
        }

        // 真实地形破坏效果：轰出震撼的球形魔导巨坑（保留基岩）+ 原版 TNT 级爆炸冲击波
        BlockPos centerPos = this.blockPosition();
        int craterRadius = 18;
        int craterSq = craterRadius * craterRadius;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int dx = -craterRadius; dx <= craterRadius; dx++) {
            for (int dy = -craterRadius; dy <= craterRadius; dy++) {
                int y = centerPos.getY() + dy;
                if (y <= world.getMinY() + 1 || y >= world.getMaxY()) continue;
                for (int dz = -craterRadius; dz <= craterRadius; dz++) {
                    int dSq = dx * dx + dy * dy + dz * dz;
                    // 边缘略带自然崎岖锯齿感
                    if (dSq > craterSq - (this.random.nextInt(36))) continue;
                    mutable.set(centerPos.getX() + dx, y, centerPos.getZ() + dz);
                    BlockState state = world.getBlockState(mutable);
                    if (!state.isAir() && !state.is(Blocks.BEDROCK)) {
                        world.setBlock(mutable, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        world.explode(
                owner != null ? owner : this,
                this.getX(), this.getY(), this.getZ(),
                10.0f,
                Level.ExplosionInteraction.TNT
        );
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 4.0f, 0.55f);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.PLAYERS, 4.0f, 0.6f);

        // 爆炸冲击波粒子
        world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 1.0, this.getZ(), 12, 6.0, 4.0, 6.0, 0.0);
        world.sendParticles(ParticleTypes.FLASH, this.getX(), this.getY() + 2.0, this.getZ(), 4, 2.0, 2.0, 2.0, 0.0);
        world.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0, this.getZ(), 180, 12.0, 6.0, 12.0, 0.35);

        returnSpearNow();
        this.discard();
    }

    private void returnSpearNow() {
        if (this.returnedToOwner || this.level().isClientSide()) {
            return;
        }
        this.returnedToOwner = true;
        if (this.ownerUuid != null) {
            GungnirProtection.unmarkThrower(this.ownerUuid);
            Player owner = getOwner();
            if (owner != null) {
                GungnirProtection.returnSpearToPlayer(owner, this.spearStack.copy());
                this.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                        SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.5f, 1.0f);
            }
        }
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        returnSpearNow();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        if (nbt.hasUUID("Owner")) {
            this.ownerUuid = nbt.getUUID("Owner");
        }
        if (nbt.contains("Spear")) {
            this.spearStack = ItemStack.parseOptional(this.registryAccess(), nbt.getCompound("Spear"));
        }
        this.entityData.set(PHASE, nbt.getInt("Phase"));
        this.entityData.set(PHASE_TICKS, nbt.getInt("PhaseTicks"));
        this.entityData.set(DIR_X, nbt.getFloat("DirX"));
        this.entityData.set(DIR_Y, nbt.getFloat("DirY"));
        this.entityData.set(DIR_Z, nbt.getFloat("DirZ"));
        this.returnedToOwner = nbt.getBoolean("Returned");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        if (this.ownerUuid != null) {
            nbt.putUUID("Owner", this.ownerUuid);
        }
        if (!this.spearStack.isEmpty()) {
            nbt.put("Spear", this.spearStack.save(this.registryAccess()));
        }
        nbt.putInt("Phase", getPhase());
        nbt.putInt("PhaseTicks", getPhaseTicks());
        nbt.putFloat("DirX", this.entityData.get(DIR_X));
        nbt.putFloat("DirY", this.entityData.get(DIR_Y));
        nbt.putFloat("DirZ", this.entityData.get(DIR_Z));
        nbt.putBoolean("Returned", this.returnedToOwner);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
