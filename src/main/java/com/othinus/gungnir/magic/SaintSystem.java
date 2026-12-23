package com.othinus.gungnir.magic;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 《魔法禁书目录》跨魔法体系通用「圣人（Saint）」体质系统：
 * 基于神秘学「偶像理论」，肉体特征与神之子高度相似的个体可分润部分神之子灵格：
 * - 常驻圣人体质：+20 生命上限（10 颗心）、超凡移速/抗击退/近战体术强化；
 * - 主动解放「圣人崩坏（Stigma）」（X 键）：12 秒内进入超音速全解放状态，近战自带音爆真空斩击波；
 *   结束时承受肉体过载反噬（完美魔神免疫反噬）。
 */
public final class SaintSystem {

    public enum SaintType {
        NONE("无"),
        NORSE_VALKYRIE("北欧圣人 · 女武神"),
        ROYAL_SILVIA("王室圣人 · 席微亚"),
        CHRISTIAN_STIGMA("十字教圣人"),
        GOLDEN_STIGMA("黄金系圣痕者"),
        ENOCHIAN_VESSEL("以诺天使容器"),
        EGYPTIAN_AVATAR("埃及神格化身");

        public final String displayName;
        SaintType(String displayName) { this.displayName = displayName; }
    }

    public static final int STIGMA_DURATION_TICKS = 240; // 12 秒圣人崩坏解放
    public static final int STIGMA_COOLDOWN_TICKS = 400; // 20 秒冷却

    private static final UUID SAINT_HEALTH_UUID = UUID.fromString("8a1e2f30-7c4b-4a5d-9e6f-112233445501");
    private static final UUID SAINT_DAMAGE_UUID = UUID.fromString("8a1e2f30-7c4b-4a5d-9e6f-112233445502");
    private static final UUID SAINT_ARMOR_UUID = UUID.fromString("8a1e2f30-7c4b-4a5d-9e6f-112233445503");
    private static final UUID SAINT_TOUGHNESS_UUID = UUID.fromString("8a1e2f30-7c4b-4a5d-9e6f-112233445504");

    private static final Map<UUID, Integer> STIGMA_ACTIVE_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> STIGMA_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private SaintSystem() {}

    public static boolean isSaint(ServerPlayerEntity player) {
        return PlayerMagicData.get(player.getUuid()).saintType != SaintType.NONE;
    }

    public static boolean isStigmaActive(UUID uuid) {
        return STIGMA_ACTIVE_TICKS.getOrDefault(uuid, 0) > 0;
    }

    public static int getStigmaRemainingSeconds(UUID uuid) {
        int ticks = STIGMA_ACTIVE_TICKS.getOrDefault(uuid, 0);
        return (ticks + 19) / 20;
    }

    public static void awakenSaint(ServerPlayerEntity player, SaintType type) {
        PlayerMagicData.State st = PlayerMagicData.get(player.getUuid());
        st.saintType = type;
        applyPermanentSaintAttributes(player, type);
        MagicNetworking.syncToPlayer(player, st);
    }

    /**
     * 触发「圣人崩坏（Stigma）」主动解放（X 键）。
     */
    public static void activateStigma(ServerPlayerEntity player) {
        PlayerMagicData.State st = PlayerMagicData.get(player.getUuid());
        if (st.saintType == SaintType.NONE) {
            player.sendMessage(RainbowTextUtil.flowing("✦ 你尚未觉醒「圣人」体质，无法解放圣痕 ✦",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.1f, false, false), true);
            return;
        }
        ServerWorld sw = player.getServerWorld();
        long now = sw.getTime();
        if (isStigmaActive(player.getUuid())) {
            return;
        }
        long cdUntil = STIGMA_COOLDOWN_UNTIL.getOrDefault(player.getUuid(), 0L);
        if (now < cdUntil) {
            long sec = (cdUntil - now + 19) / 20;
            player.sendMessage(RainbowTextUtil.flowing("✦ 肉体过载恢复中，圣痕冷却剩余 " + sec + " 秒 ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), true);
            return;
        }

        STIGMA_ACTIVE_TICKS.put(player.getUuid(), STIGMA_DURATION_TICKS);
        STIGMA_COOLDOWN_UNTIL.put(player.getUuid(), now + STIGMA_DURATION_TICKS + STIGMA_COOLDOWN_TICKS);

        // 圣人崩坏爆发视听特效（Tier 3 三重神圣光轮 + 音爆冲击）
        MagicCastEffectEntity.spawn(sw, player.getPos(), player.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 90, 2.2, 2.2, 2.2, 0.25);
        sw.spawnParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0, 0, 0, 0);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.5f, 1.25f);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.6f, 1.1f);

        player.sendMessage(RainbowTextUtil.flowing("✦ 偶像理论 · 圣人崩坏 (Stigma) 解放！[" + st.saintType.displayName + "] ✦",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
        MagicNetworking.syncToPlayer(player, st);
    }

    /**
     * 圣人崩坏期间近战攻击触发超音速真空斩击波。
     */
    public static void onSaintMeleeAttack(ServerPlayerEntity attacker, Entity primaryTarget) {
        if (!isStigmaActive(attacker.getUuid())) return;
        ServerWorld sw = attacker.getServerWorld();
        Vec3d look = attacker.getRotationVec(1.0f).normalize();
        Vec3d center = attacker.getEyePos().add(look.multiply(3.5));

        sw.spawnParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 5, 1.6, 0.8, 1.6, 0.0);
        sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 25, 2.0, 1.0, 2.0, 0.2);
        sw.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.8f, 0.7f);

        Box box = new Box(center.x - 4.5, center.y - 3.0, center.z - 4.5, center.x + 4.5, center.y + 3.0, center.z + 4.5);
        for (Entity e : sw.getOtherEntities(attacker, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.damage(sw.getDamageSources().playerAttack(attacker), 38.0f);
                living.takeKnockback(1.4, attacker.getX() - living.getX(), attacker.getZ() - living.getZ());
            }
        }
    }

    /**
     * 服务端每 tick 维护圣人常驻体质与圣人崩坏持续/过载反噬。
     */
    public static void tickPlayer(ServerPlayerEntity player) {
        PlayerMagicData.State st = PlayerMagicData.get(player.getUuid());
        if (st.saintType == SaintType.NONE) return;

        applyPermanentSaintAttributes(player, st.saintType);
        player.fallDistance = 0.0f; // 圣人超凡肉体免疫常规高空摔落

        // 常驻圣人体术增益（速度 I + 跳跃 I）
        if (player.age % 20 == 0) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 45, 0, true, false, false));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 45, 1, true, false, false));
        }

        // 圣人崩坏持续状态
        Integer remain = STIGMA_ACTIVE_TICKS.get(player.getUuid());
        if (remain != null && remain > 0) {
            if (remain % 10 == 0) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 25, 4, true, false, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 25, 3, true, false, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 25, 3, true, false, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 25, 2, true, false, false));
            }
            ServerWorld sw = player.getServerWorld();
            if (remain % 3 == 0) {
                sw.spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 4, 0.6, 0.8, 0.6, 0.05);
            }

            if (remain <= 1) {
                STIGMA_ACTIVE_TICKS.remove(player.getUuid());
                // 肉体过载反噬（完美魔神免疫）
                if (!GungnirProtection.hasGungnir(player)) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 1));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0));
                    if (player.getHealth() > 4.5f) {
                        player.setHealth(player.getHealth() - 4.0f);
                    }
                    player.sendMessage(RainbowTextUtil.flowing("✦ 圣人崩坏结束 · 肉体承受神之子灵格过载反噬 ✦",
                            RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, false, true), true);
                }
            } else {
                STIGMA_ACTIVE_TICKS.put(player.getUuid(), remain - 1);
            }
        }
    }

    private static void applyPermanentSaintAttributes(ServerPlayerEntity player, SaintType type) {
        if (type == SaintType.NONE) return;
        EntityAttributeInstance maxHp = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHp != null && maxHp.getModifier(SAINT_HEALTH_UUID) == null) {
            maxHp.addPersistentModifier(new EntityAttributeModifier(
                    SAINT_HEALTH_UUID, "Saint Max Health", 20.0, EntityAttributeModifier.Operation.ADDITION));
        }
        EntityAttributeInstance atk = player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (atk != null && atk.getModifier(SAINT_DAMAGE_UUID) == null) {
            atk.addPersistentModifier(new EntityAttributeModifier(
                    SAINT_DAMAGE_UUID, "Saint Physical Power", 6.0, EntityAttributeModifier.Operation.ADDITION));
        }
        EntityAttributeInstance armor = player.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor != null && armor.getModifier(SAINT_ARMOR_UUID) == null) {
            armor.addPersistentModifier(new EntityAttributeModifier(
                    SAINT_ARMOR_UUID, "Saint Body Defense", 10.0, EntityAttributeModifier.Operation.ADDITION));
        }
        EntityAttributeInstance tough = player.getAttributeInstance(EntityAttributes.GENERIC_ARMOR_TOUGHNESS);
        if (tough != null && tough.getModifier(SAINT_TOUGHNESS_UUID) == null) {
            tough.addPersistentModifier(new EntityAttributeModifier(
                    SAINT_TOUGHNESS_UUID, "Saint Toughness", 6.0, EntityAttributeModifier.Operation.ADDITION));
        }
    }
}
