package com.othinus.gungnir.magic;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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

    public static boolean isSaint(ServerPlayer player) {
        return PlayerMagicData.get(player.getUUID()).saintType != SaintType.NONE;
    }

    public static boolean isStigmaActive(UUID uuid) {
        return STIGMA_ACTIVE_TICKS.getOrDefault(uuid, 0) > 0;
    }

    public static int getStigmaRemainingSeconds(UUID uuid) {
        int ticks = STIGMA_ACTIVE_TICKS.getOrDefault(uuid, 0);
        return (ticks + 19) / 20;
    }

    public static void awakenSaint(ServerPlayer player, SaintType type) {
        PlayerMagicData.State st = PlayerMagicData.get(player.getUUID());
        st.saintType = type;
        applyPermanentSaintAttributes(player, type);
        MagicNetworking.syncToPlayer(player, st);
    }

    /**
     * 触发「圣人崩坏（Stigma）」主动解放（X 键）。
     */
    public static void activateStigma(ServerPlayer player) {
        PlayerMagicData.State st = PlayerMagicData.get(player.getUUID());
        if (st.saintType == SaintType.NONE) {
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 你尚未觉醒「圣人」体质，无法解放圣痕 ✦",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.1f, false, false), true);
            return;
        }
        ServerLevel sw = player.serverLevel();
        long now = sw.getGameTime();
        if (isStigmaActive(player.getUUID())) {
            return;
        }
        long cdUntil = STIGMA_COOLDOWN_UNTIL.getOrDefault(player.getUUID(), 0L);
        long cdLeft = cdUntil - now;
        if (cdLeft > 0L && cdLeft <= STIGMA_DURATION_TICKS + STIGMA_COOLDOWN_TICKS + 40L) {
            long sec = (cdLeft + 19) / 20;
            player.displayClientMessage(RainbowTextUtil.flowing("✦ 肉体过载恢复中，圣痕冷却剩余 " + sec + " 秒 ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, false, false), true);
            return;
        }

        STIGMA_ACTIVE_TICKS.put(player.getUUID(), STIGMA_DURATION_TICKS);
        STIGMA_COOLDOWN_UNTIL.put(player.getUUID(), now + STIGMA_DURATION_TICKS + STIGMA_COOLDOWN_TICKS);

        // 圣人崩坏爆发视听特效（Tier 3 三重神圣光轮 + 音爆冲击）
        MagicCastEffectEntity.spawn(sw, player.position(), player.getYRot(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 90, 2.2, 2.2, 2.2, 0.25);
        sw.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.2, player.getZ(), 1, 0, 0, 0, 0);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.5f, 1.25f);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6f, 1.1f);

        player.displayClientMessage(RainbowTextUtil.flowing("✦ 偶像理论 · 圣人崩坏 (Stigma) 解放！[" + st.saintType.displayName + "] ✦",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
        MagicNetworking.syncToPlayer(player, st);
    }

    /**
     * 圣人崩坏期间近战攻击触发超音速真空斩击波。
     */
    public static void onSaintMeleeAttack(ServerPlayer attacker, Entity primaryTarget) {
        if (!isStigmaActive(attacker.getUUID())) return;
        ServerLevel sw = attacker.serverLevel();
        Vec3 look = attacker.getViewVector(1.0f).normalize();
        Vec3 center = attacker.getEyePosition().add(look.scale(3.5));

        sw.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 5, 1.6, 0.8, 1.6, 0.0);
        sw.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 25, 2.0, 1.0, 2.0, 0.2);
        sw.playSound(null, center.x, center.y, center.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.8f, 0.7f);

        AABB box = new AABB(center.x - 4.5, center.y - 3.0, center.z - 4.5, center.x + 4.5, center.y + 3.0, center.z + 4.5);
        for (Entity e : sw.getEntities(attacker, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.hurtServer(sw, sw.damageSources().playerAttack(attacker), 38.0f);
                living.knockback(1.4, attacker.getX() - living.getX(), attacker.getZ() - living.getZ());
            }
        }
    }

    /**
     * 服务端每 tick 维护圣人常驻体质与圣人崩坏持续/过载反噬。
     */
    public static void tickPlayer(ServerPlayer player) {
        PlayerMagicData.State st = PlayerMagicData.get(player.getUUID());
        if (st.saintType == SaintType.NONE) return;

        applyPermanentSaintAttributes(player, st.saintType);
        player.fallDistance = 0.0f; // 圣人超凡肉体免疫常规高空摔落

        // 常驻圣人体术增益（速度 I + 跳跃 I）
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, true, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 45, 1, true, false, false));
        }

        // 圣人崩坏持续状态
        Integer remain = STIGMA_ACTIVE_TICKS.get(player.getUUID());
        if (remain != null && remain > 0) {
            if (remain % 10 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25, 4, true, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 25, 3, true, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 25, 3, true, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 25, 2, true, false, false));
            }
            ServerLevel sw = player.serverLevel();
            if (remain % 3 == 0) {
                sw.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 4, 0.6, 0.8, 0.6, 0.05);
            }

            if (remain <= 1) {
                STIGMA_ACTIVE_TICKS.remove(player.getUUID());
                // 肉体过载反噬（完美魔神免疫）
                if (!GungnirProtection.hasGungnir(player)) {
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
                    if (player.getHealth() > 4.5f) {
                        player.setHealth(player.getHealth() - 4.0f);
                    }
                    player.displayClientMessage(RainbowTextUtil.flowing("✦ 圣人崩坏结束 · 肉体承受神之子灵格过载反噬 ✦",
                            RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, false, true), true);
                }
            } else {
                STIGMA_ACTIVE_TICKS.put(player.getUUID(), remain - 1);
            }
        }
    }

    private static void applyPermanentSaintAttributes(ServerPlayer player, SaintType type) {
        if (type == SaintType.NONE) return;
        net.minecraft.resources.ResourceLocation hpId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gungnir", "saint_max_health");
        AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null && maxHp.getModifier(hpId) == null) {
            maxHp.addPermanentModifier(new AttributeModifier(hpId, 20.0, AttributeModifier.Operation.ADD_VALUE));
        }
        net.minecraft.resources.ResourceLocation atkId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gungnir", "saint_attack_damage");
        AttributeInstance atk = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null && atk.getModifier(atkId) == null) {
            atk.addPermanentModifier(new AttributeModifier(atkId, 6.0, AttributeModifier.Operation.ADD_VALUE));
        }
        net.minecraft.resources.ResourceLocation armId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gungnir", "saint_armor");
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null && armor.getModifier(armId) == null) {
            armor.addPermanentModifier(new AttributeModifier(armId, 10.0, AttributeModifier.Operation.ADD_VALUE));
        }
        net.minecraft.resources.ResourceLocation tghId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gungnir", "saint_toughness");
        AttributeInstance tough = player.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (tough != null && tough.getModifier(tghId) == null) {
            tough.addPermanentModifier(new AttributeModifier(tghId, 6.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void resetAll() {
        STIGMA_ACTIVE_TICKS.clear();
        STIGMA_COOLDOWN_UNTIL.clear();
    }
}
