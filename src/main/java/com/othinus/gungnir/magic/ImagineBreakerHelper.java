package com.othinus.gungnir.magic;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.DragonStrikeEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 上条当麻 · 幻想杀手（Imagine Breaker）三阶段状态与「神净讨魔」弑神穿透管理器：
 * - 阶段 0（STAGE_IB）：幻想杀手。仅有基础防御（15%减伤），无绝对防御，会被强敌杀死；
 * - 阶段 1（STAGE_DRAGON）：第一次死亡时免疫死亡并解放「龙王之颚」！
 *   · 强度约等于 CRC / 金斯福德，强于绝大多数魔法师；
 *   · 弱于魔神（包括非完美魔神/半步魔神与完美魔神），设定上【只能被魔神杀死】！
 * - 阶段 2（STAGE_KAMIJOU）：在龙王之颚状态下第二次死亡（被魔神击杀）时再次免疫死亡，进入「神净讨魔」！
 *   · 强度超越完美魔神，免疫一切伤害与魔神抹杀；
 *   · 全模组【唯一可以击杀完美魔神】的能力！
 */
public final class ImagineBreakerHelper {

    public static final int STAGE_IB = 0;      // 阶段 0：幻想杀手（基础防御）
    public static final int STAGE_DRAGON = 1;  // 阶段 1：龙王之颚（约等于 CRC/金斯福德，仅魔神可杀）
    public static final int STAGE_KAMIJOU = 2; // 阶段 2：神净讨魔（超越完美魔神，唯一可杀完美魔神）

    private static final String NBT_STAGE = "IBStage";

    // 玩家当前阶段缓存（同步到所持幻想杀手灵装 NBT）
    private static final Map<UUID, Integer> PLAYER_STAGE = new ConcurrentHashMap<>();
    // 复活瞬间防连击保护时间戳（worldTime）
    private static final Map<UUID, Long> AWAKEN_GRACE_UNTIL = new ConcurrentHashMap<>();

    // 神净讨魔弑神穿透标记：仅在神净讨魔执行抹杀时开启，允许击穿完美魔神的不死拦截！
    private static final ThreadLocal<Boolean> KAMIJOU_GOD_SLAYING = ThreadLocal.withInitial(() -> false);
    // 魔神攻击上下文标记（用于 obliterate 等直接调用路径判定攻击者是否为魔神）
    private static final ThreadLocal<Boolean> MAGIC_GOD_ATTACK_CONTEXT = ThreadLocal.withInitial(() -> false);

    public static final int[] IB_PALETTE = {0xDCE6F2, 0x95A5A6, 0x74B9FF, 0xF5F6FA};
    public static final int[] DRAGON_PALETTE = {0xFF2E63, 0x1E272E, 0xFF9F43, 0x55EFC4};
    public static final int[] KAMIJOU_PALETTE = {0xFF4F9A, 0x2EE59D, 0xFFFFFF, 0xFF2E63};

    private ImagineBreakerHelper() {}

    public static void beginKamijouGodSlaying() { KAMIJOU_GOD_SLAYING.set(true); }
    public static void endKamijouGodSlaying() { KAMIJOU_GOD_SLAYING.set(false); }
    public static boolean isKamijouGodSlaying() { return Boolean.TRUE.equals(KAMIJOU_GOD_SLAYING.get()); }

    public static void beginMagicGodAttack() { MAGIC_GOD_ATTACK_CONTEXT.set(true); }
    public static void endMagicGodAttack() { MAGIC_GOD_ATTACK_CONTEXT.set(false); }
    public static boolean isMagicGodAttackContext() { return Boolean.TRUE.equals(MAGIC_GOD_ATTACK_CONTEXT.get()); }

    /**
     * 判断玩家背包/手持中是否持有「幻想杀手（灵装）」。
     */
    public static boolean hasImagineBreaker(@Nullable Entity entity) {
        if (!(entity instanceof Player player) || player.getInventory() == null) {
            return false;
        }
        return !findImagineBreakerStack(player).isEmpty();
    }

    public static ItemStack findImagineBreakerStack(Player player) {
        if (player.getMainHandItem().is(GungnirMod.IMAGINE_BREAKER_ITEM)) {
            return player.getMainHandItem();
        }
        if (player.getOffhandItem().is(GungnirMod.IMAGINE_BREAKER_ITEM)) {
            return player.getOffhandItem();
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(GungnirMod.IMAGINE_BREAKER_ITEM)) {
                return st;
            }
        }
        return ItemStack.EMPTY;
    }

    public static int getStackStage(ItemStack stack) {
        if (stack.isEmpty()) return STAGE_IB;
        return Math.max(STAGE_IB, Math.min(STAGE_KAMIJOU, com.othinus.gungnir.util.NbtUtil.getInt(stack, NBT_STAGE)));
    }

    public static int getStage(@Nullable Entity entity) {
        if (!(entity instanceof Player player) || player.getInventory() == null) {
            return -1;
        }
        ItemStack stack = findImagineBreakerStack(player);
        if (stack.isEmpty()) {
            return -1;
        }
        int nbtStage = getStackStage(stack);
        if (player.getUUID() != null) {
            int cached = PLAYER_STAGE.getOrDefault(player.getUUID(), nbtStage);
            if (nbtStage > cached) {
                PLAYER_STAGE.put(player.getUUID(), nbtStage);
                return nbtStage;
            }
            if (cached != nbtStage) {
                com.othinus.gungnir.util.NbtUtil.putInt(stack, NBT_STAGE, cached);
            }
            return cached;
        }
        return nbtStage;
    }

    public static void setStage(Player player, int stage) {
        int clamped = Math.max(STAGE_IB, Math.min(STAGE_KAMIJOU, stage));
        if (player.getUUID() != null) {
            PLAYER_STAGE.put(player.getUUID(), clamped);
        }
        // 同步到玩家背包中全部幻想杀手灵装
        if (player.getInventory() != null) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack st = player.getInventory().getItem(i);
                if (st.is(GungnirMod.IMAGINE_BREAKER_ITEM)) {
                    com.othinus.gungnir.util.NbtUtil.putInt(st, NBT_STAGE, clamped);
                }
            }
        }
        if (player.getOffhandItem().is(GungnirMod.IMAGINE_BREAKER_ITEM)) {
            com.othinus.gungnir.util.NbtUtil.putInt(player.getOffhandItem(), NBT_STAGE, clamped);
        }
    }

    public static boolean isDragonStrike(@Nullable Entity entity) {
        return getStage(entity) == STAGE_DRAGON;
    }

    public static boolean isKamijouNoTouma(@Nullable Entity entity) {
        return getStage(entity) == STAGE_KAMIJOU;
    }

    /**
     * 判断攻击者是否为【魔神】（半步魔神 / 完美魔神 / 魔神攻击上下文）。
     * 设定上：处于「龙王之颚」状态的玩家只能被魔神杀死！
     */
    public static boolean isMagicGodAttacker(@Nullable Entity attacker) {
        if (isMagicGodAttackContext() || isKamijouGodSlaying()) {
            return true;
        }
        if (attacker == null) return false;
        return GungnirProtection.hasGungnir(attacker)
                || HalfMagicGodHelper.isHalfMagicGod(attacker)
                || isKamijouNoTouma(attacker);
    }

    /**
     * 判断玩家是否正处于觉醒后的短暂免死保护帧内（防止同一 tick 连续多段伤害瞬间跳过两个阶段）。
     */
    public static boolean isInAwakenGrace(Player player) {
        if (player.getUUID() == null || player.level() == null) return false;
        long until = AWAKEN_GRACE_UNTIL.getOrDefault(player.getUUID(), 0L);
        long diff = until - player.level().getGameTime();
        return diff > 0L && diff <= 200L;
    }

    /**
     * 尝试触发幻想杀手的致死免疫与阶段觉醒：
     * - 阶段 0（幻想杀手）第一次死亡 → 免疫死亡，进入阶段 1【龙王之颚】并释放八龙齐袭！
     * - 阶段 1（龙王之颚）第二次死亡（仅在被魔神击杀时才会走到此处） → 免疫死亡，进入阶段 2【神净讨魔】！
     * - 阶段 2（神净讨魔） → 绝对不死（免疫一切伤害，仅另一位神净讨魔可与之对抗）。
     *
     * @return true 表示死亡已被拦截免疫，调用方应取消死亡/伤害。
     */
    public static boolean tryInterceptLethal(LivingEntity target, @Nullable Entity attacker) {
        if (!(target instanceof ServerPlayer sp)) {
            return false;
        }
        int stage = getStage(sp);
        if (stage < 0) return false;

        // 觉醒保护帧内，拦截所有余波防止同一瞬间连跳两阶
        if (isInAwakenGrace(sp)) {
            sp.setHealth(sp.getMaxHealth());
            return true;
        }

        // 阶段 2（神净讨魔）：超越完美魔神，除非攻击者是另一位神净讨魔，否则绝对不死
        if (stage == STAGE_KAMIJOU) {
            if (isKamijouGodSlaying() && attacker != sp && isKamijouNoTouma(attacker)) {
                return false;
            }
            sp.setHealth(sp.getMaxHealth());
            return true;
        }

        ServerLevel sw = sp.serverLevel();

        if (stage == STAGE_IB) {
            // === 第一次死亡免疫 → 解放【龙王之颚（Dragon Strike）】！ ===
            setStage(sp, STAGE_DRAGON);
            AWAKEN_GRACE_UNTIL.put(sp.getUUID(), sw.getGameTime() + 60L); // 3 秒觉醒保护

            sp.setHealth(sp.getMaxHealth());
            sp.setAbsorptionAmount(16.0f);
            sp.fallDistance = 0f;
            sp.removeAllEffects();
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1, false, false));

            // 爆发黑红空间裂口 + 8 条不同色彩的 3D 龙王之颚实体呼啸而出（无魔法阵！）
            Vec3 look = sp.getViewVector(1.0f).normalize();
            DragonStrikeEntity.spawn(sw, sp, sp.getEyePosition(), look, DragonStrikeEntity.MODE_DRAGON_STRIKE);

            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, sp.getX(), sp.getY() + 1.2, sp.getZ(), 4, 1.5, 1.2, 1.5, 0.05);
            sw.sendParticles(ParticleTypes.DRAGON_BREATH, sp.getX(), sp.getY() + 1.2, sp.getZ(), 80, 2.2, 1.8, 2.2, 0.16);
            sw.sendParticles(ParticleTypes.SMOKE, sp.getX(), sp.getY() + 1.2, sp.getZ(), 60, 2.0, 1.5, 2.0, 0.12);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 3.5f, 0.72f);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 3.0f, 0.85f);

            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 幻想杀手破损 · 龙王之颚解放 ✦", DRAGON_PALETTE, 1.6f, true, false), true);
            return true;
        }

        if (stage == STAGE_DRAGON) {
            // 阶段 1 设定上【只能被魔神杀死】：如果是非魔神尝试致死，直接免伤不触发第二阶段！
            if (!isMagicGodAttacker(attacker)) {
                sp.setHealth(sp.getMaxHealth());
                return true;
            }

            // === 第二次死亡免疫（被魔神击杀）→ 觉醒至高【神净讨魔】！ ===
            setStage(sp, STAGE_KAMIJOU);
            AWAKEN_GRACE_UNTIL.put(sp.getUUID(), sw.getGameTime() + 80L); // 4 秒破界无敌

            sp.setHealth(sp.getMaxHealth());
            sp.setAbsorptionAmount(20.0f);
            sp.fallDistance = 0f;
            sp.removeAllEffects();

            // 赋予超越完美魔神的飞行权限
            sp.getAbilities().mayfly = true;
            sp.onUpdateAbilities();
            GungnirProtection.markFlightGranted(sp.getUUID());

            // 爆发神净讨魔破界苍龙光爆（无魔法阵！）
            Vec3 look = sp.getViewVector(1.0f).normalize();
            DragonStrikeEntity.spawn(sw, sp, sp.getEyePosition(), look, DragonStrikeEntity.MODE_KAMIJOU_AWAKEN);

            sw.sendParticles(ParticleTypes.FLASH, sp.getX(), sp.getY() + 1.5, sp.getZ(), 4, 0.6, 0.6, 0.6, 0.02);
            sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.5, sp.getZ(), 140, 3.0, 2.5, 3.0, 0.28);
            sw.sendParticles(ParticleTypes.SONIC_BOOM, sp.getX(), sp.getY() + 1.5, sp.getZ(), 6, 2.0, 1.5, 2.0, 0.05);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 4.0f, 1.15f);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.5f, 0.55f);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 4.0f, 1.25f);

            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 神净讨魔 · 超越魔神之境 ✦", KAMIJOU_PALETTE, 1.75f, true, false), true);
            return true;
        }

        return false;
    }

    /**
     * 【神净讨魔】专属弑神抹杀：全模组唯一可以击杀完美魔神（主神之枪/普洛塞庇娜/奈芙蒂斯/科隆尊）的绝对手段！
     */
    public static boolean slayIncludingPerfectGod(@Nullable Entity target, @Nullable Entity attacker) {
        if (target == null || target.level().isClientSide() || target == attacker) {
            return false;
        }
        // 不误伤神净讨魔自身的龙王之颚特效实体
        if (target instanceof DragonStrikeEntity) {
            return false;
        }
        beginKamijouGodSlaying();
        try {
            return GungnirProtection.obliterate(target, attacker);
        } finally {
            endKamijouGodSlaying();
        }
    }

    public static void resetAll() {
        PLAYER_STAGE.clear();
        AWAKEN_GRACE_UNTIL.clear();
    }
}
