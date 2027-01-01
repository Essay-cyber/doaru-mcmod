package com.othinus.gungnir.entity;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 十字教顶点术式 —— 右方之火「伯利恒之星（Star of Bethlehem）」完整演出实体：
 * 1. [0~25t] 天空快速转换为深邃黑夜，以玩家脚下为圆心展开半径 18 格大型黄金魔法阵；
 * 2. [25~65t] 天空的西边（-X 方向）缓缓升起一颗极其明亮耀眼的「伯利恒之星」；
 * 3. [65~105t] 玩家脚下的大型魔法阵向西边星星射出一道粗壮炽金能量光束为其充能；
 * 4. [105~175t] 西边的伯利恒之星向视野内半径 64 格所有敌对生物（包括其他玩家）同时射出审判光束，将其彻底击杀！
 */
public class BethlehemStarEntity extends Entity {

    public static final int MAX_LIFETIME = 180; // 9 秒完整史诗演出

    // 西边天空星星的相对坐标（MC 西边 = -X；高悬苍穹 58 格高空）
    public static final float STAR_START_X = -56.0f;
    public static final float STAR_START_Y = 12.0f;
    public static final float STAR_END_X = -46.0f;
    public static final float STAR_END_Y = 58.0f;
    public static final float STAR_Z = 0.0f;

    private static final EntityDataAccessor<Integer> STAR_AGE =
            SynchedEntityData.defineId(BethlehemStarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> TARGETS_NBT =
            SynchedEntityData.defineId(BethlehemStarEntity.class, EntityDataSerializers.COMPOUND_TAG);

    @Nullable
    private UUID ownerUuid;
    private final List<UUID> lockedTargetUuids = new ArrayList<>();
    private long nightTransitionStart = -1L;
    private long nightTransitionDelta = 0L;
    private static final int NIGHT_TRANSITION_TICKS = 55; // 2.75 秒清晰呈现白天→黄昏→晚霞→黑夜过程

    public BethlehemStarEntity(EntityType<? extends BethlehemStarEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        // noCulling handled by Renderer.shouldRender()=true
    }

    public static void spawn(ServerLevel world, ServerPlayer owner, Vec3 playerFootPos) {
        BethlehemStarEntity star = new BethlehemStarEntity(GungnirMod.BETHLEHEM_STAR_ENTITY, world);
        star.setPos(playerFootPos.x, playerFootPos.y, playerFootPos.z);
        star.ownerUuid = owner.getUUID();
        world.addFreshEntity(star);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STAR_AGE, 0);
        builder.define(TARGETS_NBT, new CompoundTag());
    }

    public int getStarAge() {
        return this.entityData.get(STAR_AGE);
    }

    public CompoundTag getTargetsNbt() {
        return this.entityData.get(TARGETS_NBT);
    }

    /**
     * 计算当前时刻西边星星相对于本实体（玩家脚下魔法阵中心）的局部坐标。
     */
    public static Vec3 getStarLocalPos(float age) {
        float riseProgress = Math.max(0.0f, Math.min(1.0f, (age - 22.0f) / 43.0f));
        // 平滑缓出曲线
        float eased = 1.0f - (1.0f - riseProgress) * (1.0f - riseProgress);
        double x = STAR_START_X + (STAR_END_X - STAR_START_X) * eased;
        double y = STAR_START_Y + (STAR_END_Y - STAR_START_Y) * eased;
        return new Vec3(x, y, STAR_Z);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int a = getStarAge();
            if (a % 2 == 0) {
                double r = Math.min(18.0, a * 0.7);
                for (int i = 0; i < 6; i++) {
                    double ang = this.random.nextDouble() * Math.PI * 2.0;
                    this.level().addParticle(ParticleTypes.END_ROD,
                            this.getX() + Math.cos(ang) * r,
                            this.getY() + 0.3,
                            this.getZ() + Math.sin(ang) * r,
                            0, 0.14, 0);
                }
            }
            return;
        }

        ServerLevel sw = (ServerLevel) this.level();
        int age = getStarAge() + 1;
        this.entityData.set(STAR_AGE, age);

        ServerPlayer owner = ownerUuid != null ? sw.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        // === 阶段 1（0~55t）：20Hz 逐 tick 平滑将白天推进至黄昏晚霞再到深邃黑夜，肉眼清晰可见太阳落山与入夜过程 ===
        if (age == 1) {
            sw.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.2f, 0.8f);
            long curDayTime = sw.getDayTime();
            long mod = Math.floorMod(curDayTime, 24000L);
            long targetNight = 18000L;
            long diff = targetNight - mod;
            if (diff < 0) diff += 24000L;
            // 若已在深夜范围（16500~19500）则仅轻微微调，否则平滑推进跨越黄昏与晚霞
            if (mod >= 16500L && mod <= 19500L) {
                diff = 0L;
            }
            this.nightTransitionStart = curDayTime;
            this.nightTransitionDelta = diff;
        }
        if (age <= NIGHT_TRANSITION_TICKS && this.nightTransitionDelta > 0L && this.nightTransitionStart >= 0L) {
            float p = age / (float) NIGHT_TRANSITION_TICKS;
            // 平滑 S 曲线（缓入缓出）：起步加速日落，经过晚霞后沉入深夜
            float smooth = p * p * (3.0f - 2.0f * p);
            long nextDayTime = this.nightTransitionStart + Math.round(this.nightTransitionDelta * smooth);
            sw.setDayTime(nextDayTime);
            // 主动每 tick 同步时间包给客户端（突破原版每 20t 才同步一次的卡顿跳变限制）
            boolean doDaylight = sw.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
            ClientboundSetTimePacket pkt = new ClientboundSetTimePacket(sw.getGameTime(), nextDayTime, doDaylight);
            for (ServerPlayer player : sw.players()) {
                player.connection.send(pkt);
            }
        }

        // === 阶段 2（25~65t）：西边天空升起明亮的伯利恒之星 ===
        if (age == 25) {
            sw.playSound(null, this.getX() + STAR_END_X, this.getY() + 15, this.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4.0f, 1.25f);
        }

        // === 阶段 3（65~105t）：脚下魔法阵向西边星星射出一道能量光束 ===
        if (age == 65) {
            sw.playSound(null, this.getX(), this.getY() + 2, this.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 3.8f, 0.95f);
            sw.playSound(null, this.getX(), this.getY() + 2, this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 3.0f, 1.15f);
        }

        // === 阶段 4（105~175t）：伯利恒之星向视野内所有敌对生物（包括其他玩家）释放审判光束并将其击杀！ ===
        if (age == 105) {
            lockAllTargets(sw, owner);
            sw.playSound(null, this.getX(), this.getY() + 8, this.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.0f, 0.85f);
            sw.playSound(null, this.getX(), this.getY() + 8, this.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 4.0f, 1.2f);
        }

        // 在 106~155t 期间实时更新目标位置（确保光束死死锁住移动中的目标），并于 120t / 145t 彻底处决击杀！
        if (age > 105 && age <= 155 && age % 4 == 0) {
            syncTargetPositions(sw);
        }

        if (age == 120 || age == 145) {
            executeTargets(sw, owner);
        }

        if (age >= MAX_LIFETIME) {
            this.discard();
        }
    }

    private void lockAllTargets(ServerLevel sw, @Nullable ServerPlayer owner) {
        lockedTargetUuids.clear();
        double range = 64.0;
        AABB box = new AABB(
                this.getX() - range, this.getY() - 32, this.getZ() - range,
                this.getX() + range, this.getY() + 48, this.getZ() + range
        );
        for (Entity e : sw.getEntities(owner, box)) {
            if (!(e instanceof LivingEntity living) || !living.isAlive()) continue;
            if (GungnirProtection.hasGungnir(living)) continue;

            // 锁定所有敌对生物（Monster / HostileEntity / 攻击过施法者的生物）以及所有其他玩家！
            boolean isOtherPlayer = (living instanceof Player) && (owner == null || !living.getUUID().equals(owner.getUUID()));
            boolean isHostile = (living instanceof Enemy)
                    || (living instanceof Monster)
                    || (owner != null && living.getLastHurtByMob() == owner);

            if (isOtherPlayer || isHostile) {
                lockedTargetUuids.add(living.getUUID());
            }
        }
        syncTargetPositions(sw);
    }

    private void syncTargetPositions(ServerLevel sw) {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (UUID id : lockedTargetUuids) {
            Entity e = sw.getEntity(id);
            if (e != null && e.isAlive()) {
                CompoundTag pt = new CompoundTag();
                pt.putFloat("dx", (float) (e.getX() - this.getX()));
                pt.putFloat("dy", (float) (e.getY() + e.getBbHeight() * 0.5 - this.getY()));
                pt.putFloat("dz", (float) (e.getZ() - this.getZ()));
                list.add(pt);
            }
        }
        root.put("Pts", list);
        this.entityData.set(TARGETS_NBT, root);
    }

    private int executeTargets(ServerLevel sw, @Nullable ServerPlayer owner) {
        int count = 0;
        for (UUID id : lockedTargetUuids) {
            Entity e = sw.getEntity(id);
            if (!(e instanceof LivingEntity living) || !living.isAlive()) continue;
            if (GungnirProtection.hasGungnir(living)) continue;

            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, living.getX(), living.getY() + 1.0, living.getZ(), 1, 0, 0, 0, 0);
            sw.sendParticles(ParticleTypes.END_ROD, living.getX(), living.getY() + 1.0, living.getZ(), 28, 1.0, 1.2, 1.0, 0.18);
            sw.playSound(null, living.getX(), living.getY(), living.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.6f, 1.15f);

            living.hurtTime = 0;
            living.invulnerableTime = 0;
            living.igniteForSeconds(10);

            if (living instanceof ServerPlayer tp && HalfMagicGodHelper.isHalfMagicGod(tp)) {
                HalfMagicGodHelper.beginAaaPiercingDamage();
                try {
                    tp.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 999.0f);
                } finally {
                    HalfMagicGodHelper.endAaaPiercingDamage();
                }
            } else {
                living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 999.0f);
                if (living.isAlive() && !(living instanceof Player)) {
                    living.kill(sw);
                }
            }
            count++;
        }
        return count;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 384.0 * 384.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        this.entityData.set(STAR_AGE, nbt.getInt("StarAge"));
        if (nbt.hasUUID("Owner")) {
            this.ownerUuid = nbt.getUUID("Owner");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag nbt) {
        nbt.putInt("StarAge", getStarAge());
        if (this.ownerUuid != null) {
            nbt.putUUID("Owner", this.ownerUuid);
        }
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
}
