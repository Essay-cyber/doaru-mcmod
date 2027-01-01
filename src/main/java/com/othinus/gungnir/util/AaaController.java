package com.othinus.gungnir.util;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.AaaBeamEntity;
import com.othinus.gungnir.entity.AaaDrillEntity;
import com.othinus.gungnir.entity.AaaMissileEntity;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A.A.A. 对魔术式驱动铠核心控制器：
 * - 鞘翅式自由方向高速飞行 + 4 档速度切换
 * - 要塞大口径电磁炮（R）
 * - 要塞全弹发射（G）
 * - 战术彻甲切削锥 / 电磁加速钻头 + 磁场排斥水体领域（H）
 */
public final class AaaController {

    public static final double[] SPEED_TIERS = {0.95, 1.85, 3.10, 4.80};
    public static final String[] SPEED_NAMES = {
            "Ⅰ档 · 低空巡航 (1.0x)",
            "Ⅱ档 · 音速突进 (2.0x)",
            "Ⅲ档 · 超音速巡航 (3.5x)",
            "Ⅳ档 · 20马赫极限推进 (5.5x)"
    };

    private static final Map<UUID, Integer> PLAYER_SPEED_TIER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> RAILGUN_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> BARRAGE_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DRILL_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> ACTIVE_BARRAGE_SHOTS = new ConcurrentHashMap<>();

    private AaaController() {}

    public static int getSpeedTier(UUID uuid) {
        return PLAYER_SPEED_TIER.getOrDefault(uuid, 1);
    }

    public static void setSpeedTier(UUID uuid, int tier) {
        PLAYER_SPEED_TIER.put(uuid, Math.floorMod(tier, SPEED_TIERS.length));
    }

    /**
     * 切换 4 档推进速度（V 键）
     */
    public static void cycleSpeed(ServerPlayer player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        int next = (getSpeedTier(player.getUUID()) + 1) % SPEED_TIERS.length;
        PLAYER_SPEED_TIER.put(player.getUUID(), next);
        player.displayClientMessage(
                RainbowTextUtil.flowing("✦ A.A.A. 引擎推进档位：" + SPEED_NAMES[next] + " ✦",
                        AaaArmorItem.AAA_CYBER_PALETTE, 1.3f, true, false),
                true
        );
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_BOOST, SoundSource.PLAYERS, 1.6f, 0.85f + next * 0.14f);
    }

    /**
     * 鞘翅式自由方向飞行推进（服务端与客户端同步调用，保证高速飞行如丝顺滑、完全克服重力）。
     */
    public static void applyFlightThrust(Player player, int tier) {
        if (!AaaArmorItem.isWearingAaa(player) || !player.isFallFlying()) {
            return;
        }
        double targetSpeed = SPEED_TIERS[Math.max(0, Math.min(tier, SPEED_TIERS.length - 1))];
        Vec3 look = player.getViewVector(1.0f).normalize();
        Vec3 desiredVel = look.scale(targetSpeed);
        Vec3 currentVel = player.getDeltaMovement();
        // 平滑插值到目标方向与速度，既保留鞘翅飞行惯性，又能自由 360° 精准转向且不下坠
        Vec3 nextVel = currentVel.lerp(desiredVel, 0.28);
        player.setDeltaMovement(nextVel);
        player.fallDistance = 0.0f;
    }

    /**
     * 服务端每 tick 驱动铠运行逻辑（飞行推力、尾焰粒子、全弹发射连发队列）。
     */
    public static void tickPlayerServer(ServerPlayer player) {
        if (!AaaArmorItem.isWearingAaa(player)) {
            ACTIVE_BARRAGE_SHOTS.remove(player.getUUID());
            return;
        }

        // 1. 鞘翅式自由方向推进与离子尾焰
        if (player.isFallFlying()) {
            int tier = getSpeedTier(player.getUUID());
            applyFlightThrust(player, tier);
            ServerLevel world = player.serverLevel();
            if (world.getGameTime() % 2 == 0) {
                Vec3 back = player.position().subtract(player.getViewVector(1.0f).scale(1.2)).add(0, 0.7, 0);
                world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, back.x, back.y, back.z, 2 + tier, 0.35, 0.35, 0.35, 0.04);
                if (tier >= 2) {
                    world.sendParticles(ParticleTypes.ELECTRIC_SPARK, back.x, back.y, back.z, 3, 0.5, 0.5, 0.5, 0.1);
                }
            }
        }

        // 2. 全弹发射连发队列（每 3 ticks 从左右双肩炮塔交替射出战术导弹）
        Integer remaining = ACTIVE_BARRAGE_SHOTS.get(player.getUUID());
        if (remaining != null && remaining > 0) {
            ServerLevel world = player.serverLevel();
            if (world.getGameTime() % 3 == 0) {
                spawnBarrageMissile(world, player, remaining);
                if (remaining <= 1) {
                    ACTIVE_BARRAGE_SHOTS.remove(player.getUUID());
                } else {
                    ACTIVE_BARRAGE_SHOTS.put(player.getUUID(), remaining - 1);
                }
            }
        }
    }

    /**
     * R 键：要塞攻击用大口径电磁炮（Railway Gun）——120 格穿透轰炸，无法伤害完美魔神。
     */
    public static void fireRailgun(ServerPlayer player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        ServerLevel world = player.serverLevel();
        long now = world.getGameTime();
        long lastRail = RAILGUN_COOLDOWN.getOrDefault(player.getUUID(), -1000L);
        if (now >= lastRail && now - lastRail < 35) return;
        RAILGUN_COOLDOWN.put(player.getUUID(), now);

        Vec3 look = player.getViewVector(1.0f).normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();

        Vec3 start = player.getEyePosition().add(right.scale(0.85)).add(0, 0.35, 0).add(look.scale(0.6));
        double range = 120.0;
        Vec3 end = start.add(look.scale(range));

        // 沿 120 格光束路径轰穿方块与所有非魔神实体
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        for (double d = 2.0; d <= range; d += 1.2) {
            Vec3 p = start.add(look.scale(d));
            BlockPos bp = BlockPos.containing(p);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        mut.set(bp.getX() + dx, bp.getY() + dy, bp.getZ() + dz);
                        if (mut.getY() <= world.getMinY() + 1 || mut.getY() >= world.getMaxY()) continue;
                        BlockState st = world.getBlockState(mut);
                        if (!st.isAir() && !st.is(Blocks.BEDROCK)) {
                            world.setBlock(mut, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
            AABB segBox = new AABB(p.x - 2.2, p.y - 2.2, p.z - 2.2, p.x + 2.2, p.y + 2.2, p.z + 2.2);
            for (Entity target : world.getEntities(player, segBox)) {
                if (GungnirProtection.isProtectedEntity(target)
                        || target instanceof AaaBeamEntity || target instanceof AaaDrillEntity || target instanceof AaaMissileEntity) {
                    continue;
                }
                if (target instanceof LivingEntity living) {
                    living.hurtTime = 0;
                    living.invulnerableTime = 0;
                    try {
                        HalfMagicGodHelper.beginAaaPiercingDamage();
                        living.hurtServer((ServerLevel) world, world.damageSources().playerAttack(player), 220.0f);
                    } finally {
                        HalfMagicGodHelper.endAaaPiercingDamage();
                    }
                }
            }
        }

        // 终点电磁冲击波爆炸
        world.explode(player, end.x, end.y, end.z, 5.5f, Level.ExplosionInteraction.TNT);
        // 生成视觉光束实体
        world.addFreshEntity(new AaaBeamEntity(world, start, end));
        // 沉重科技感电磁炮音效
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_RAILGUN, SoundSource.PLAYERS, 3.2f, 1.0f);
        player.displayClientMessage(RainbowTextUtil.flowing("✦ 要塞攻击用大口径电磁炮 · 发射 ✦",
                AaaArmorItem.AAA_CYBER_PALETTE, 1.3f, true, false), true);
    }

    /**
     * G 键：要塞全弹发射（连续倾泻 16 发高速战术追踪导弹）
     */
    public static void startBarrage(ServerPlayer player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        ServerLevel world = player.serverLevel();
        long now = world.getGameTime();
        long lastBarrage = BARRAGE_COOLDOWN.getOrDefault(player.getUUID(), -1000L);
        if (now >= lastBarrage && now - lastBarrage < 70) return;
        BARRAGE_COOLDOWN.put(player.getUUID(), now);

        ACTIVE_BARRAGE_SHOTS.put(player.getUUID(), 16);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_BARRAGE, SoundSource.PLAYERS, 3.0f, 1.0f);
        player.displayClientMessage(RainbowTextUtil.flowing("✦ A.A.A. 全弹发射 · 火力倾泻 ✦",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
    }

    private static void spawnBarrageMissile(ServerLevel world, ServerPlayer player, int index) {
        Vec3 look = player.getViewVector(1.0f).normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();

        double side = (index % 2 == 0) ? 1.45 : -1.45;
        double up = 0.6 + (index % 3) * 0.45;
        Vec3 spawn = player.getEyePosition().add(right.scale(side)).add(0, up, 0).subtract(look.scale(0.4));

        // 略微扩散后极速猛冲（3.4 格/tick = 68 格/秒）
        Vec3 spread = look.add(
                (world.random.nextDouble() - 0.5) * 0.14,
                (world.random.nextDouble() - 0.5) * 0.10,
                (world.random.nextDouble() - 0.5) * 0.14
        ).normalize().scale(3.4);

        world.addFreshEntity(new AaaMissileEntity(world, player, spawn, spread));
        world.sendParticles(ParticleTypes.SMOKE, spawn.x, spawn.y, spawn.z, 4, 0.2, 0.2, 0.2, 0.05);
    }

    /**
     * H 键：战术彻甲切削锥（电磁加速钻头）+ 磁场排斥水体领域（新约 13 卷名场面）
     */
    public static void fireDrill(ServerPlayer player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        ServerLevel world = player.serverLevel();
        long now = world.getGameTime();
        long lastDrill = DRILL_COOLDOWN.getOrDefault(player.getUUID(), -1000L);
        if (now >= lastDrill && now - lastDrill < 80) return;
        DRILL_COOLDOWN.put(player.getUUID(), now);

        // 展开圆形磁场领域，将周围半径 10 格内的水排开形成完美圆圈
        BlockPos center = player.blockPosition();
        int r = 10;
        BlockPos.MutableBlockPos mut = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    mut.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (world.getBlockState(mut).is(Blocks.WATER)) {
                        world.setBlock(mut, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        Vec3 look = player.getViewVector(1.0f).normalize();
        Vec3 spawn = player.getEyePosition().add(look.scale(2.0));
        world.addFreshEntity(new AaaDrillEntity(world, player, spawn, look));

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_DRILL, SoundSource.PLAYERS, 3.4f, 1.0f);
        player.displayClientMessage(RainbowTextUtil.flowing("✦ 亚雷斯塔链接 · 战术彻甲切削锥发射 ✦",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
    }

    public static void resetAll() {
        PLAYER_SPEED_TIER.clear();
        RAILGUN_COOLDOWN.clear();
        BARRAGE_COOLDOWN.clear();
        DRILL_COOLDOWN.clear();
        ACTIVE_BARRAGE_SHOTS.clear();
    }
}
