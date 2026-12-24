package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.WorldPhaseManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 终极技实体（长按右键 10 秒触发）：
 * - 毁灭模式（相位终焉）：举枪 → 冲天光束 + 双巨大旋转魔法阵 → 头顶撕裂扩大 → 全视野区块备份并化为虚空 + 抹杀一切非持枪实体。
 * - 归还模式（世界归还）：同样华丽演出，随后逐圈从快照完整恢复所有地形与方块实体，纯黑虚空退散，天空与太阳恢复原样！
 */
public class WorldRiftEntity extends Entity {

    public static final int TOTAL_DURATION = 280; // 14 秒完整演出
    public static final int RAISE_END = 40;
    public static final int BEAM_START = 30;
    public static final int RIFT_START = 70;
    public static final int VOID_SWEEP_START = 90;
    public static final int MAX_VOID_CHUNK_RADIUS = 20; // 覆盖半径 20 区块（约 640 格直径），并配合 CHUNK_LOAD 抹除整个世界

    private static final TrackedData<Integer> AGE_TICKS = DataTracker.registerData(WorldRiftEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Optional<UUID>> OWNER_UUID = DataTracker.registerData(WorldRiftEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<Float> OWNER_YAW = DataTracker.registerData(WorldRiftEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> RESTORE_MODE = DataTracker.registerData(WorldRiftEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private int currentChunkRing = 0;

    public WorldRiftEntity(EntityType<? extends WorldRiftEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public WorldRiftEntity(World world, PlayerEntity owner, boolean restoreMode) {
        this(GungnirMod.WORLD_RIFT_ENTITY, world);
        this.dataTracker.set(OWNER_UUID, Optional.of(owner.getUuid()));
        this.dataTracker.set(OWNER_YAW, owner.getYaw());
        this.dataTracker.set(RESTORE_MODE, restoreMode);
        this.setPosition(owner.getX(), owner.getY(), owner.getZ());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(AGE_TICKS, 0);
        builder.add(OWNER_UUID, Optional.empty());
        builder.add(OWNER_YAW, 0.0f);
        builder.add(RESTORE_MODE, false);
    }

    public int getAgeTicks() {
        return this.dataTracker.get(AGE_TICKS);
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.dataTracker.get(OWNER_UUID).orElse(null);
    }

    public float getOwnerYaw() {
        return this.dataTracker.get(OWNER_YAW);
    }

    public boolean isRestoreMode() {
        return this.dataTracker.get(RESTORE_MODE);
    }

    public float getRaiseProgress(float tickDelta) {
        return MathHelper.clamp((getAgeTicks() + tickDelta) / (float) RAISE_END, 0.0f, 1.0f);
    }

    public float getCircleExpandProgress(float tickDelta) {
        float t = MathHelper.clamp((getAgeTicks() + tickDelta - BEAM_START) / 70.0f, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    /**
     * 撕裂/归还进度 0.0 -> 1.0（毁灭模式表示虚空吞噬进度；归还模式表示世界复原进度）
     */
    public float getVoidProgress(float tickDelta) {
        float t = MathHelper.clamp((getAgeTicks() + tickDelta - RIFT_START) / 140.0f, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    @Override
    public void tick() {
        super.tick();

        UUID ownerId = getOwnerUuid();
        PlayerEntity owner = ownerId != null ? this.getWorld().getPlayerByUuid(ownerId) : null;
        // 魔法阵、光柱与头顶裂缝固定留在施法原地，不再跟随玩家移动

        int age = getAgeTicks();
        boolean restore = isRestoreMode();

        if (this.getWorld().isClient()) {
            if (age >= BEAM_START) {
                for (int i = 0; i < 10; i++) {
                    double angle = this.random.nextDouble() * Math.PI * 2.0;
                    double r = 2.0 + this.random.nextDouble() * 14.0;
                    this.getWorld().addParticle(
                            (!restore && age >= RIFT_START && i % 2 == 0) ? ParticleTypes.PORTAL : ParticleTypes.END_ROD,
                            this.getX() + Math.cos(angle) * r,
                            this.getY() + this.random.nextDouble() * 16.0,
                            this.getZ() + Math.sin(angle) * r,
                            0, 0.25, 0
                    );
                }
            }
            return;
        }

        ServerWorld serverWorld = (ServerWorld) this.getWorld();

        // 关键节点魔法音效
        if (age == BEAM_START) {
            serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.5f, restore ? 1.15f : 0.85f);
            serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 3.2f, restore ? 1.1f : 0.9f);
        } else if (age == RIFT_START) {
            serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                    restore ? ModSounds.WORLD_RESTORE : ModSounds.PHASE_DESTROY,
                    SoundCategory.PLAYERS, 4.0f, 1.0f);
        } else if (!restore && age > RIFT_START && age % 40 == 0) {
            serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 3.0f, 0.5f);
        }

        // 每 3 ticks 向外处理一整圈区块（归还模式在开始时立即解除虚空拦截，确保任意位置都能立刻开始复原！）
        if (age >= VOID_SWEEP_START && currentChunkRing <= MAX_VOID_CHUNK_RADIUS && (age - VOID_SWEEP_START) % 3 == 0) {
            if (restore) {
                if (currentChunkRing == 0) {
                    WorldPhaseManager.clearWorldVoid(serverWorld);
                }
                restoreChunkRing(serverWorld, this.getChunkPos(), currentChunkRing);
            } else {
                WorldPhaseManager.markWorldVoid(serverWorld);
                clearChunkRing(serverWorld, this.getChunkPos(), currentChunkRing);
            }
            currentChunkRing++;
        }

        // 毁灭模式：抹杀整个已加载世界内的一切非持枪实体
        if (!restore && age >= VOID_SWEEP_START && (age % 10 == 0 || age == TOTAL_DURATION - 1)) {
            List<Entity> toObliterate = new ArrayList<>();
            for (Entity entity : serverWorld.iterateEntities()) {
                if (entity != this && !GungnirProtection.isProtectedEntity(entity)) {
                    toObliterate.add(entity);
                }
            }
            for (Entity target : toObliterate) {
                GungnirProtection.obliterate(target, owner);
            }
        }

        if (age >= TOTAL_DURATION) {
            if (restore) {
                // 立即恢复所有已加载备份区块，并将未加载的远方区块放入待恢复队列（飞回时自动复原）
                WorldPhaseManager.finalizeRestore(serverWorld);
            }
            this.discard();
        } else {
            this.dataTracker.set(AGE_TICKS, age + 1);
        }
    }

    private void clearChunkRing(ServerWorld world, ChunkPos center, int ring) {
        for (int dx = -ring; dx <= ring; dx++) {
            for (int dz = -ring; dz <= ring; dz++) {
                if (ring > 0 && Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                WorldChunk chunk = world.getChunkManager().getWorldChunk(center.x + dx, center.z + dz);
                if (chunk != null) {
                    WorldPhaseManager.snapshotAndClearChunk(world, chunk);
                }
            }
        }
    }

    private void restoreChunkRing(ServerWorld world, ChunkPos center, int ring) {
        for (int dx = -ring; dx <= ring; dx++) {
            for (int dz = -ring; dz <= ring; dz++) {
                if (ring > 0 && Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                WorldPhaseManager.restoreChunk(world, new ChunkPos(center.x + dx, center.z + dz));
            }
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return true;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(AGE_TICKS, nbt.getInt("AgeTicks"));
        if (nbt.containsUuid("Owner")) {
            this.dataTracker.set(OWNER_UUID, Optional.of(nbt.getUuid("Owner")));
        }
        this.dataTracker.set(OWNER_YAW, nbt.getFloat("OwnerYaw"));
        this.dataTracker.set(RESTORE_MODE, nbt.getBoolean("RestoreMode"));
        this.currentChunkRing = Math.max(0, nbt.getInt("ClearRing"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("AgeTicks", getAgeTicks());
        UUID owner = getOwnerUuid();
        if (owner != null) {
            nbt.putUuid("Owner", owner);
        }
        nbt.putFloat("OwnerYaw", getOwnerYaw());
        nbt.putBoolean("RestoreMode", isRestoreMode());
        nbt.putInt("ClearRing", this.currentChunkRing);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}