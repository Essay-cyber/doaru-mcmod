package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.SpringPassingWorldManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    private static final TrackedData<Integer> RITUAL_AGE =
            DataTracker.registerData(ProserpinaRitualEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> RITUAL_MODE =
            DataTracker.registerData(ProserpinaRitualEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<NbtCompound> SPIKE_TIPS_NBT =
            DataTracker.registerData(ProserpinaRitualEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
    private static final TrackedData<Float> GROUND_OFFSET_Y =
            DataTracker.registerData(ProserpinaRitualEntity.class, TrackedDataHandlerRegistry.FLOAT);

    @Nullable
    private UUID ownerUuid;

    public ProserpinaRitualEntity(EntityType<? extends ProserpinaRitualEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static void spawn(ServerWorld world, ServerPlayerEntity owner, Vec3d pos, int mode) {
        ProserpinaRitualEntity entity = new ProserpinaRitualEntity(GungnirMod.PROSERPINA_RITUAL_ENTITY, world);
        entity.setPosition(pos.x, pos.y, pos.z);
        entity.ownerUuid = owner.getUuid();
        entity.dataTracker.set(RITUAL_MODE, mode);
        BlockPos ground = findFirstNonAirBelow(world, BlockPos.ofFloored(pos));
        entity.dataTracker.set(GROUND_OFFSET_Y, (float) (ground.getY() + 1.0 - pos.y));
        world.spawnEntity(entity);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(RITUAL_AGE, 0);
        builder.add(RITUAL_MODE, MODE_SPRING);
        builder.add(SPIKE_TIPS_NBT, new NbtCompound());
        builder.add(GROUND_OFFSET_Y, 0.0f);
    }

    public int getRitualAge() { return this.dataTracker.get(RITUAL_AGE); }
    public int getRitualMode() { return this.dataTracker.get(RITUAL_MODE); }
    public NbtCompound getSpikeTipsNbt() { return this.dataTracker.get(SPIKE_TIPS_NBT); }
    public float getGroundOffsetY() { return this.dataTracker.get(GROUND_OFFSET_Y); }

    @Override
    public void tick() {
        super.tick();
        int mode = getRitualMode();

        if (this.getWorld().isClient()) {
            int a = getRitualAge();
            if (mode == MODE_STYX && a >= TRIGGER_TICK) {
                for (int i = 0; i < 28; i++) {
                    double ox = (this.random.nextDouble() - 0.5) * 52.0;
                    double oy = this.random.nextDouble() * 26.0;
                    double oz = (this.random.nextDouble() - 0.5) * 52.0;
                    this.getWorld().addParticle(ParticleTypes.SNOWFLAKE,
                            this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                            (this.random.nextDouble() - 0.5) * 0.08, -0.18, (this.random.nextDouble() - 0.5) * 0.08);
                }
            } else if (mode == MODE_SPRING && a % 2 == 0) {
                for (int i = 0; i < 8; i++) {
                    double ang = this.random.nextDouble() * Math.PI * 2.0;
                    double r = this.random.nextDouble() * 14.0;
                    this.getWorld().addParticle(
                            i % 2 == 0 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.CHERRY_LEAVES,
                            this.getX() + Math.cos(ang) * r,
                            this.getY() + 0.5 + this.random.nextDouble() * 8.0,
                            this.getZ() + Math.sin(ang) * r,
                            0, 0.06, 0);
                }
            }
            return;
        }

        ServerWorld sw = (ServerWorld) this.getWorld();
        int age = getRitualAge() + 1;
        this.dataTracker.set(RITUAL_AGE, age);
        ServerPlayerEntity owner = ownerUuid != null ? sw.getServer().getPlayerManager().getPlayer(ownerUuid) : null;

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
            sw.playSound(null, this.getX(), this.getY() + 60, this.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 4.8f, 1.1f);
        }

        if (age == EXPLODE_TICK) {
            executeIcosahedronExplosionAndObliterate(sw, owner);
        }

        if (age >= TRIGGER_TICK && age % 4 == 0) {
            sw.spawnParticles(ParticleTypes.SNOWFLAKE,
                    this.getX(), this.getY() + 12.0, this.getZ(),
                    140, 24.0, 10.0, 24.0, 0.06);
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    private void executeSpringBlessing(ServerWorld sw) {
        sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.WORLD_RESTORE, SoundCategory.PLAYERS, 3.6f, 1.1f);
        sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 2.2f, 1.0f);

        // 若同维度还有尚未到达冻结时刻的【神罚·春逝】仪式实体，先中止它们，防止复原后又被重新冰封
        List<ProserpinaRitualEntity> styxToCancel = new ArrayList<>();
        sw.iterateEntities().forEach(e -> {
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
            SpringPassingWorldManager.fallbackMeltResidualIce(sw, this.getBlockPos());
        }

        Box entityArea = new Box(
                this.getX() - 128, sw.getBottomY(), this.getZ() - 128,
                this.getX() + 128, sw.getTopYInclusive(), this.getZ() + 128
        );
        for (Entity e : sw.getOtherEntities(this, entityArea)) {
            if (e instanceof LivingEntity living && living.isAlive()) {
                GungnirProtection.grantSpringDeathImmunity(living.getUuid());
                sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        living.getX(), living.getY() + 1.0, living.getZ(), 10, 0.5, 0.7, 0.5, 0.05);
            }
        }

        BlockPos center = this.getBlockPos();
        int r = 48;
        int minY = Math.max(sw.getBottomY(), center.getY() - 16);
        int maxY = Math.min(sw.getTopYInclusive() - 1, center.getY() + 24);
        BlockPos.Mutable mut = new BlockPos.Mutable();
        List<BlockPos> saplings = new ArrayList<>();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int y = minY; y <= maxY; y++) {
                    mut.set(center.getX() + dx, y, center.getZ() + dz);
                    BlockState st = sw.getBlockState(mut);
                    if (st.getBlock() instanceof CropBlock crop) {
                        if (!crop.isMature(st)) {
                            sw.setBlockState(mut, crop.withAge(crop.getMaxAge()), 2);
                        }
                    } else if (st.getBlock() instanceof SaplingBlock) {
                        saplings.add(mut.toImmutable());
                    }
                }
            }
        }
        for (BlockPos spPos : saplings) {
            BlockState st = sw.getBlockState(spPos);
            if (st.getBlock() instanceof SaplingBlock sapling) {
                sapling.generate(sw, spPos, st, sw.random);
            }
        }
    }

    /**
     * 第 3 秒：全图化为蓝冰/浮冰，半径 100 格圆周升起 16 柱冰刺，并同步 16 柱冰刺顶端坐标给客户端发射聚能光束！
     */
    private void executeStyxFreezeAndSpikes(ServerWorld sw) {
        sw.playSound(null, this.getX(), this.getY() + 8, this.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 4.0f, 0.65f);
        sw.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 3.5f, 0.5f);

        BlockPos origin = findFirstNonAirBelow(sw, this.getBlockPos());
        List<BlockPos> tips = SpringPassingWorldManager.activateSpringPassing(sw, origin);

        // 将 16 柱冰刺的顶端相对坐标同步给客户端渲染器
        NbtCompound root = new NbtCompound();
        NbtList list = new NbtList();
        for (BlockPos tip : tips) {
            NbtCompound pt = new NbtCompound();
            pt.putFloat("dx", (float) (tip.getX() + 0.5 - this.getX()));
            pt.putFloat("dy", (float) (tip.getY() + 0.5 - this.getY()));
            pt.putFloat("dz", (float) (tip.getZ() + 0.5 - this.getZ()));
            list.add(pt);
        }
        root.put("Tips", list);
        this.dataTracker.set(SPIKE_TIPS_NBT, root);
    }

    /**
     * 第 6.75 秒：16 道冰刺光束灌注完毕 → 正二十面体剧烈爆炸 → 抹杀当前维度除完美魔神外的所有实体！
     */
    private void executeIcosahedronExplosionAndObliterate(ServerWorld sw, @Nullable ServerPlayerEntity owner) {
        sw.playSound(null, this.getX(), this.getY() + 60, this.getZ(), ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 5.5f, 0.65f);
        sw.playSound(null, this.getX(), this.getY() + 60, this.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 5.5f, 0.45f);
        sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 60.0, this.getZ(), 20, 14.0, 10.0, 14.0, 0.0);
        sw.spawnParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 60.0, this.getZ(), 350, 26.0, 16.0, 26.0, 0.4);
        sw.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 60.0, this.getZ(), 260, 22.0, 14.0, 22.0, 0.35);

        List<Entity> allEntities = new ArrayList<>();
        sw.iterateEntities().forEach(allEntities::add);
        for (Entity e : allEntities) {
            if (e == this || GungnirProtection.isProtectedEntity(e)) continue;
            GungnirProtection.obliterate(e, owner);
        }
    }

    private static BlockPos findFirstNonAirBelow(ServerWorld sw, BlockPos start) {
        BlockPos.Mutable mut = start.mutableCopy();
        while (mut.getY() > sw.getBottomY() && sw.getBlockState(mut).isAir()) {
            mut.move(0, -1, 0);
        }
        return mut.toImmutable();
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.dataTracker.set(RITUAL_AGE, nbt.getInt("Age"));
        this.dataTracker.set(RITUAL_MODE, nbt.getInt("Mode"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Age", getRitualAge());
        nbt.putInt("Mode", getRitualMode());
        if (this.ownerUuid != null) nbt.putUuid("Owner", this.ownerUuid);
    }

    @Override
    public boolean damage(net.minecraft.server.world.ServerWorld world, net.minecraft.entity.damage.DamageSource source, float amount) {
        return false;
    }
}