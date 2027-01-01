package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.SpringPassingWorldManager;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 魔神普洛塞庇娜双形态终极仪式实体（固定在施法位置，不跟随玩家）：
 * - MODE_SPRING (0)【春之女神】：
 *   0~60t：以施法点为中心升起红绿色魔法阵；
 *   60t（3 秒后）：向地面释放光束，赐予所有实体一次免疫死亡效果，强制催熟周围农作物与树苗；若已释放【神罚·春逝】则完整恢复世界原样！
 * - MODE_STYX (1)【冥河女神 · 神罚·春逝】：
 *   0~60t：头顶 13 格高空展开蓝白色魔法阵 + 阵心旋转 3D 正二十面体；
 *   60t（3 秒后）：大雪纷飞，全图随机化为蓝冰/浮冰，半径 100 格圆周升起 16 柱巨型冰刺并同步顶端坐标；
 *   65~135t（3.25~6.75s）：16 柱冰刺顶端同时发射冰蓝白光束，汇聚集中至魔法阵中心的正二十面体！
 *   135t（第 6.75 秒）：正二十面体剧烈爆炸，抹杀除完美魔神外的所有实体！
 */
public class ProserpinaRitualEntity extends Entity {

    public static final int MODE_SPRING = 0;
    public static final int MODE_STYX = 1;
    public static final int TRIGGER_TICK = 60;      // 3.0s：冰封 & 升起 16 柱冰刺 / 春之女神降光束
    public static final int BEAM_START_TICK = 65;   // 3.25s：16 柱冰刺顶端开始向正二十面体发射聚能光束
    public static final int EXPLODE_TICK = 135;     // 6.75s：正二十面体轰然爆炸，抹杀除完美魔神外的所有实体！
    public static final int MAX_LIFETIME = 205;     // 10.25s 完整史诗演出

    private static final EntityDataAccessor<Integer> RITUAL_AGE =
            SynchedEntityData.defineId(ProserpinaRitualEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RITUAL_MODE =
            SynchedEntityData.defineId(ProserpinaRitualEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> SPIKE_TIPS_NBT =
            SynchedEntityData.defineId(ProserpinaRitualEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> GROUND_OFFSET_Y =
            SynchedEntityData.defineId(ProserpinaRitualEntity.class, EntityDataSerializers.FLOAT);

    @Nullable
    private UUID ownerUuid;

    public ProserpinaRitualEntity(EntityType<? extends ProserpinaRitualEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static void spawn(ServerLevel world, ServerPlayer owner, Vec3 pos, int mode) {
        ProserpinaRitualEntity entity = new ProserpinaRitualEntity(GungnirMod.PROSERPINA_RITUAL_ENTITY, world);
        entity.setPos(pos.x, pos.y, pos.z);
        entity.ownerUuid = owner.getUUID();
        entity.entityData.set(RITUAL_MODE, mode);
        BlockPos ground = findFirstNonAirBelow(world, BlockPos.containing(pos));
        entity.entityData.set(GROUND_OFFSET_Y, (float) (ground.getY() + 1.0 - pos.y));
        world.addFreshEntity(entity);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RITUAL_AGE, 0);
        builder.define(RITUAL_MODE, MODE_SPRING);
        builder.define(SPIKE_TIPS_NBT, new CompoundTag());
        builder.define(GROUND_OFFSET_Y, 0.0f);
    }

    public int getRitualAge() { return this.entityData.get(RITUAL_AGE); }
    public int getRitualMode() { return this.entityData.get(RITUAL_MODE); }
    public CompoundTag getSpikeTipsNbt() { return this.entityData.get(SPIKE_TIPS_NBT); }
    public float getGroundOffsetY() { return this.entityData.get(GROUND_OFFSET_Y); }

    @Override
    public void tick() {
        super.tick();
        int mode = getRitualMode();

        if (this.level().isClientSide()) {
            int a = getRitualAge();
            if (mode == MODE_STYX && a >= TRIGGER_TICK) {
                for (int i = 0; i < 28; i++) {
                    double ox = (this.random.nextDouble() - 0.5) * 52.0;
                    double oy = this.random.nextDouble() * 26.0;
                    double oz = (this.random.nextDouble() - 0.5) * 52.0;
                    this.level().addParticle(ParticleTypes.SNOWFLAKE,
                            this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                            (this.random.nextDouble() - 0.5) * 0.08, -0.18, (this.random.nextDouble() - 0.5) * 0.08);
                }
            } else if (mode == MODE_SPRING && a % 2 == 0) {
                for (int i = 0; i < 8; i++) {
                    double ang = this.random.nextDouble() * Math.PI * 2.0;
                    double r = this.random.nextDouble() * 14.0;
                    this.level().addParticle(
                            i % 2 == 0 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.CHERRY_LEAVES,
                            this.getX() + Math.cos(ang) * r,
                            this.getY() + 0.5 + this.random.nextDouble() * 8.0,
                            this.getZ() + Math.sin(ang) * r,
                            0, 0.06, 0);
                }
            }
            return;
        }

        ServerLevel sw = (ServerLevel) this.level();
        int age = getRitualAge() + 1;
        this.entityData.set(RITUAL_AGE, age);
        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        if (mode == MODE_SPRING) {
            if (age == TRIGGER_TICK) {
                executeSpringBlessing(sw);
            }
            if (age >= 145) {
                this.discard();
            }
            return;
        }

        // === 【冥河女神 · 神罚·春逝】多阶段演出 ===
        if (age == TRIGGER_TICK) {
            executeStyxFreezeAndSpikes(sw);
        }

        if (age == BEAM_START_TICK) {
            sw.playSound(null, this.getX(), this.getY() + 60, this.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 4.8f, 1.1f);
        }

        if (age == EXPLODE_TICK) {
            executeIcosahedronExplosionAndObliterate(sw, owner);
        }

        if (age >= TRIGGER_TICK && age % 4 == 0) {
            sw.sendParticles(ParticleTypes.SNOWFLAKE,
                    this.getX(), this.getY() + 12.0, this.getZ(),
                    140, 24.0, 10.0, 24.0, 0.06);
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    private void executeSpringBlessing(ServerLevel sw) {
        sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.WORLD_RESTORE, SoundSource.PLAYERS, 3.6f, 1.1f);
        sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 2.2f, 1.0f);

        // 若同维度还有尚未到达冻结时刻的【神罚·春逝】仪式实体，先中止它们，防止复原后又被重新冰封
        List<ProserpinaRitualEntity> styxToCancel = new ArrayList<>();
        sw.getAllEntities().forEach(e -> {
            if (e instanceof ProserpinaRitualEntity other && other != this
                    && other.getRitualMode() == MODE_STYX && other.getRitualAge() < TRIGGER_TICK) {
                styxToCancel.add(other);
            }
        });
        for (ProserpinaRitualEntity other : styxToCancel) {
            other.discard();
        }

        // 1. 优先走精确快照完整还原；若因崩溃/重启丢失了内存快照，则自动融化周围残留的蓝冰/浮冰冰刺并恢复生机地表！
        if (SpringPassingWorldManager.hasFrozenOrSnapshot(sw)) {
            SpringPassingWorldManager.restoreWorld(sw);
        } else {
            SpringPassingWorldManager.fallbackMeltResidualIce(sw, this.blockPosition());
        }

        AABB entityArea = new AABB(
                this.getX() - 128, sw.getMinY(), this.getZ() - 128,
                this.getX() + 128, sw.getMaxY(), this.getZ() + 128
        );
        for (Entity e : sw.getEntities(this, entityArea)) {
            if (e instanceof LivingEntity living && living.isAlive()) {
                GungnirProtection.grantSpringDeathImmunity(living.getUUID());
                sw.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        living.getX(), living.getY() + 1.0, living.getZ(), 10, 0.5, 0.7, 0.5, 0.05);
            }
        }

        BlockPos center = this.blockPosition();
        int r = 48;
        int minY = Math.max(sw.getMinY(), center.getY() - 16);
        int maxY = Math.min(sw.getMaxY() - 1, center.getY() + 24);
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        List<BlockPos> saplings = new ArrayList<>();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int y = minY; y <= maxY; y++) {
                    mut.set(center.getX() + dx, y, center.getZ() + dz);
                    BlockState st = sw.getBlockState(mut);
                    if (st.getBlock() instanceof CropBlock crop) {
                        if (!crop.isMaxAge(st)) {
                            sw.setBlock(mut, crop.getStateForAge(crop.getMaxAge()), 2);
                        }
                    } else if (st.getBlock() instanceof SaplingBlock) {
                        saplings.add(mut.immutable());
                    }
                }
            }
        }
        for (BlockPos spPos : saplings) {
            BlockState st = sw.getBlockState(spPos);
            if (st.getBlock() instanceof SaplingBlock sapling) {
                sapling.advanceTree(sw, spPos, st, sw.random);
            }
        }
    }

    /**
     * 第 3 秒：全图化为蓝冰/浮冰，半径 100 格圆周升起 16 柱冰刺，并同步 16 柱冰刺顶端坐标给客户端发射聚能光束！
     */
    private void executeStyxFreezeAndSpikes(ServerLevel sw) {
        sw.playSound(null, this.getX(), this.getY() + 8, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 4.0f, 0.65f);
        sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.5f, 0.5f);

        BlockPos origin = findFirstNonAirBelow(sw, this.blockPosition());
        List<BlockPos> tips = SpringPassingWorldManager.activateSpringPassing(sw, origin);

        // 将 16 柱冰刺的顶端相对坐标同步给客户端渲染器
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (BlockPos tip : tips) {
            CompoundTag pt = new CompoundTag();
            pt.putFloat("dx", (float) (tip.getX() + 0.5 - this.getX()));
            pt.putFloat("dy", (float) (tip.getY() + 0.5 - this.getY()));
            pt.putFloat("dz", (float) (tip.getZ() + 0.5 - this.getZ()));
            list.add(pt);
        }
        root.put("Tips", list);
        this.entityData.set(SPIKE_TIPS_NBT, root);
    }

    /**
     * 第 6.75 秒：16 道冰刺光束灌注完毕 → 正二十面体剧烈爆炸 → 抹杀当前维度除完美魔神外的所有实体！
     */
    private void executeIcosahedronExplosionAndObliterate(ServerLevel sw, @Nullable ServerPlayer owner) {
        sw.playSound(null, this.getX(), this.getY() + 60, this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 5.5f, 0.65f);
        sw.playSound(null, this.getX(), this.getY() + 60, this.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 5.5f, 0.45f);
        sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 60.0, this.getZ(), 20, 14.0, 10.0, 14.0, 0.0);
        sw.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 60.0, this.getZ(), 350, 26.0, 16.0, 26.0, 0.4);
        sw.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 60.0, this.getZ(), 260, 22.0, 14.0, 22.0, 0.35);

        List<Entity> allEntities = new ArrayList<>();
        sw.getAllEntities().forEach(allEntities::add);
        for (Entity e : allEntities) {
            if (e == this || GungnirProtection.isProtectedEntity(e)) continue;
            GungnirProtection.obliterate(e, owner);
        }
    }

    private static BlockPos findFirstNonAirBelow(ServerLevel sw, BlockPos start) {
        BlockPos.MutableBlockPos mut = start.mutable();
        while (mut.getY() > sw.getMinY() && sw.getBlockState(mut).isAir()) {
            mut.move(0, -1, 0);
        }
        return mut.immutable();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(RITUAL_AGE, nbt.getInt("Age"));
        this.entityData.set(RITUAL_MODE, nbt.getInt("Mode"));
        if (nbt.hasUUID("Owner")) this.ownerUuid = nbt.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("Age", getRitualAge());
        nbt.putInt("Mode", getRitualMode());
        if (this.ownerUuid != null) nbt.putUUID("Owner", this.ownerUuid);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
