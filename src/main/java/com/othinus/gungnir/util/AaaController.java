package com.othinus.gungnir.util;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.AaaBeamEntity;
import com.othinus.gungnir.entity.AaaDrillEntity;
import com.othinus.gungnir.entity.AaaMissileEntity;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
    public static void cycleSpeed(ServerPlayerEntity player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        int next = (getSpeedTier(player.getUuid()) + 1) % SPEED_TIERS.length;
        PLAYER_SPEED_TIER.put(player.getUuid(), next);
        player.sendMessage(
                RainbowTextUtil.flowing("✦ A.A.A. 引擎推进档位：" + SPEED_NAMES[next] + " ✦",
                        AaaArmorItem.AAA_CYBER_PALETTE, 1.3f, true, false),
                true
        );
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_BOOST, SoundCategory.PLAYERS, 1.6f, 0.85f + next * 0.14f);
    }

    /**
     * 鞘翅式自由方向飞行推进（服务端与客户端同步调用，保证高速飞行如丝顺滑、完全克服重力）。
     */
    public static void applyFlightThrust(PlayerEntity player, int tier) {
        if (!AaaArmorItem.isWearingAaa(player) || !player.isGliding()) {
            return;
        }
        double targetSpeed = SPEED_TIERS[Math.max(0, Math.min(tier, SPEED_TIERS.length - 1))];
        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d desiredVel = look.multiply(targetSpeed);
        Vec3d currentVel = player.getVelocity();
        // 平滑插值到目标方向与速度，既保留鞘翅飞行惯性，又能自由 360° 精准转向且不下坠
        Vec3d nextVel = currentVel.lerp(desiredVel, 0.28);
        player.setVelocity(nextVel);
        player.fallDistance = 0.0f;
    }

    /**
     * 服务端每 tick 驱动铠运行逻辑（飞行推力、尾焰粒子、全弹发射连发队列）。
     */
    public static void tickPlayerServer(ServerPlayerEntity player) {
        if (!AaaArmorItem.isWearingAaa(player)) {
            ACTIVE_BARRAGE_SHOTS.remove(player.getUuid());
            return;
        }

        // 1. 鞘翅式自由方向推进与离子尾焰
        if (player.isGliding()) {
            int tier = getSpeedTier(player.getUuid());
            applyFlightThrust(player, tier);
            ServerWorld world = player.getServerWorld();
            if (world.getTime() % 2 == 0) {
                Vec3d back = player.getPos().subtract(player.getRotationVec(1.0f).multiply(1.2)).add(0, 0.7, 0);
                world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, back.x, back.y, back.z, 2 + tier, 0.35, 0.35, 0.35, 0.04);
                if (tier >= 2) {
                    world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, back.x, back.y, back.z, 3, 0.5, 0.5, 0.5, 0.1);
                }
            }
        }

        // 2. 全弹发射连发队列（每 3 ticks 从左右双肩炮塔交替射出战术导弹）
        Integer remaining = ACTIVE_BARRAGE_SHOTS.get(player.getUuid());
        if (remaining != null && remaining > 0) {
            ServerWorld world = player.getServerWorld();
            if (world.getTime() % 3 == 0) {
                spawnBarrageMissile(world, player, remaining);
                if (remaining <= 1) {
                    ACTIVE_BARRAGE_SHOTS.remove(player.getUuid());
                } else {
                    ACTIVE_BARRAGE_SHOTS.put(player.getUuid(), remaining - 1);
                }
            }
        }
    }

    /**
     * R 键：要塞攻击用大口径电磁炮（Railway Gun）——120 格穿透轰炸，无法伤害完美魔神。
     */
    public static void fireRailgun(ServerPlayerEntity player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        ServerWorld world = player.getServerWorld();
        long now = world.getTime();
        if (now - RAILGUN_COOLDOWN.getOrDefault(player.getUuid(), -100L) < 35) return;
        RAILGUN_COOLDOWN.put(player.getUuid(), now);

        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
        if (right.lengthSquared() < 1e-4) right = new Vec3d(1, 0, 0);
        right = right.normalize();

        Vec3d start = player.getEyePos().add(right.multiply(0.85)).add(0, 0.35, 0).add(look.multiply(0.6));
        double range = 120.0;
        Vec3d end = start.add(look.multiply(range));

        // 沿 120 格光束路径轰穿方块与所有非魔神实体
        BlockPos.Mutable mut = new BlockPos.Mutable();
        for (double d = 2.0; d <= range; d += 1.2) {
            Vec3d p = start.add(look.multiply(d));
            BlockPos bp = BlockPos.ofFloored(p);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        mut.set(bp.getX() + dx, bp.getY() + dy, bp.getZ() + dz);
                        if (mut.getY() <= world.getBottomY() + 1 || mut.getY() >= world.getTopYInclusive()) continue;
                        BlockState st = world.getBlockState(mut);
                        if (!st.isAir() && !st.isOf(Blocks.BEDROCK)) {
                            world.setBlockState(mut, Blocks.AIR.getDefaultState(), 2);
                        }
                    }
                }
            }
            Box segBox = new Box(p.x - 2.2, p.y - 2.2, p.z - 2.2, p.x + 2.2, p.y + 2.2, p.z + 2.2);
            for (Entity target : world.getOtherEntities(player, segBox)) {
                if (GungnirProtection.isProtectedEntity(target)
                        || target instanceof AaaBeamEntity || target instanceof AaaDrillEntity || target instanceof AaaMissileEntity) {
                    continue;
                }
                if (target instanceof LivingEntity living) {
                    living.hurtTime = 0;
                    living.timeUntilRegen = 0;
                    try {
                        HalfMagicGodHelper.beginAaaPiercingDamage();
                        living.damage(world, world.getDamageSources().playerAttack(player), 220.0f);
                    } finally {
                        HalfMagicGodHelper.endAaaPiercingDamage();
                    }
                }
            }
        }

        // 终点电磁冲击波爆炸
        world.createExplosion(player, end.x, end.y, end.z, 5.5f, World.ExplosionSourceType.TNT);
        // 生成视觉光束实体
        world.spawnEntity(new AaaBeamEntity(world, start, end));
        // 沉重科技感电磁炮音效
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_RAILGUN, SoundCategory.PLAYERS, 3.2f, 1.0f);
        player.sendMessage(RainbowTextUtil.flowing("✦ 要塞攻击用大口径电磁炮 · 发射 ✦",
                AaaArmorItem.AAA_CYBER_PALETTE, 1.3f, true, false), true);
    }

    /**
     * G 键：要塞全弹发射（连续倾泻 16 发高速战术追踪导弹）
     */
    public static void startBarrage(ServerPlayerEntity player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        ServerWorld world = player.getServerWorld();
        long now = world.getTime();
        if (now - BARRAGE_COOLDOWN.getOrDefault(player.getUuid(), -100L) < 70) return;
        BARRAGE_COOLDOWN.put(player.getUuid(), now);

        ACTIVE_BARRAGE_SHOTS.put(player.getUuid(), 16);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_BARRAGE, SoundCategory.PLAYERS, 3.0f, 1.0f);
        player.sendMessage(RainbowTextUtil.flowing("✦ A.A.A. 全弹发射 · 火力倾泻 ✦",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false), true);
    }

    private static void spawnBarrageMissile(ServerWorld world, ServerPlayerEntity player, int index) {
        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
        if (right.lengthSquared() < 1e-4) right = new Vec3d(1, 0, 0);
        right = right.normalize();

        double side = (index % 2 == 0) ? 1.45 : -1.45;
        double up = 0.6 + (index % 3) * 0.45;
        Vec3d spawn = player.getEyePos().add(right.multiply(side)).add(0, up, 0).subtract(look.multiply(0.4));

        // 略微扩散后极速猛冲（3.4 格/tick = 68 格/秒）
        Vec3d spread = look.add(
                (world.random.nextDouble() - 0.5) * 0.14,
                (world.random.nextDouble() - 0.5) * 0.10,
                (world.random.nextDouble() - 0.5) * 0.14
        ).normalize().multiply(3.4);

        world.spawnEntity(new AaaMissileEntity(world, player, spawn, spread));
        world.spawnParticles(ParticleTypes.SMOKE, spawn.x, spawn.y, spawn.z, 4, 0.2, 0.2, 0.2, 0.05);
    }

    /**
     * H 键：战术彻甲切削锥（电磁加速钻头）+ 磁场排斥水体领域（新约 13 卷名场面）
     */
    public static void fireDrill(ServerPlayerEntity player) {
        if (!AaaArmorItem.isWearingAaa(player)) return;
        ServerWorld world = player.getServerWorld();
        long now = world.getTime();
        if (now - DRILL_COOLDOWN.getOrDefault(player.getUuid(), -100L) < 80) return;
        DRILL_COOLDOWN.put(player.getUuid(), now);

        // 展开圆形磁场领域，将周围半径 10 格内的水排开形成完美圆圈
        BlockPos center = player.getBlockPos();
        int r = 10;
        BlockPos.Mutable mut = new BlockPos.Mutable();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    mut.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (world.getBlockState(mut).isOf(Blocks.WATER)) {
                        world.setBlockState(mut, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d spawn = player.getEyePos().add(look.multiply(2.0));
        world.spawnEntity(new AaaDrillEntity(world, player, spawn, look));

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.AAA_DRILL, SoundCategory.PLAYERS, 3.4f, 1.0f);
        player.sendMessage(RainbowTextUtil.flowing("✦ 亚雷斯塔链接 · 战术彻甲切削锥发射 ✦",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
    }
}
