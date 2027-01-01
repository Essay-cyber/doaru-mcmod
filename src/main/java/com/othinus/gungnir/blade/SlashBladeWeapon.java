package com.othinus.gungnir.blade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 通用拔刀剑武器协议接口。
 * 模组内所有近战刀剑类武器只需实现本接口并提供 {@link SlashBladeProfile}，
 * 即可自动获得腰间挂鞘、拔刀/纳刀切换、多段连招、3D 弧形刀光、完美见切格挡、
 * 蓄力 SA 必杀、幻影剑齐射、瞬步突进及经典 D~SSS 华丽度评级 HUD！
 */
public interface SlashBladeWeapon {

    /** 返回该拔刀剑的视觉与战斗属性配置。 */
    SlashBladeProfile getBladeProfile();

    /**
     * 蓄力达到 {@link SlashBladeProfile#saChargeTicks()} 后松开右键触发的专属拔刀必杀技 (SA)。
     *
     * @param fullCharge 是否达到二段满蓄
     */
    void triggerSlashArt(ServerLevel world, ServerPlayer player, ItemStack stack, int rankIndex, boolean fullCharge);

    /**
     * 未达到 SA 蓄力阈值即松开右键时触发的快捷剑技（潜行 / 非潜行均可自定义）。
     * 若返回 false 表示仅作为普通格挡松开，不触发额外快捷技。
     */
    default boolean triggerQuickArt(ServerLevel world, ServerPlayer player, ItemStack stack, boolean sneaking) {
        return false;
    }

    /**
     * 按住右键持续蓄力时每 tick 的自定义回调（例如科隆尊火焰剑长按 5 秒触发终极 FLAMING_SWORD）。
     * 返回 true 表示已接管并中断本次蓄力。
     */
    default boolean onBladeChargeTick(ServerLevel world, ServerPlayer player, ItemStack stack, int usedTicks) {
        return false;
    }

    /**
     * 拔刀剑每次命中目标时的额外特效/机制钩子（默认常规伤害与魔神/圣人判定已在核心处理）。
     */
    default void onBladeHitTarget(ServerLevel world, ServerPlayer player, ItemStack stack,
                                  net.minecraft.world.entity.Entity target, float finalDamage, int comboStep) {
    }

    /** 是否属于大恶魔/魔神级别的绝对抹杀刀锋（如科隆尊火焰剑）。 */
    default boolean isObliteratingBlade() {
        return false;
    }

    /**
     * 拔刀剑的配色、鞘尺寸与战斗参数档案。
     */
    record SlashBladeProfile(
            String id,
            int primaryColor,       // 刀光主色 RGB
            int coreColor,          // 刀光锋刃高光色 RGB
            int sheathColor,        // 刀鞘漆面色 RGB
            int accentColor,        // 护手/铭文/下绪点缀色 RGB
            float sheathLength,     // 3D 腰间刀鞘长度（方块比例，约 1.65~2.2）
            float sheathWidth,      // 3D 刀鞘宽度倍率（太刀 1.0，重剑 1.45）
            float baseDamage,       // 基础单刀斩击伤害
            float slashRadius,      // 3D 弧形刀光与横扫判定半径
            int saChargeTicks,      // SA 蓄力就绪所需 ticks（如 20 = 1.0 秒）
            int fullChargeTicks,    // 二段极蓄所需 ticks（如 45 = 2.25 秒，火焰剑终极另算）
            float saManaCost,       // 释放 SA 的魔力消耗（0 表示免蓝）
            float phantomManaCost,  // 释放幻影剑的魔力消耗
            String saName,          // SA 招式名
            int[] titlePalette      // 招式炫彩流光色板
    ) {}

    // ===================== NBT 成长数据工具 =====================

    String KEY_KILLS = "SlashBladeKills";
    String KEY_PROUD_SOUL = "SlashBladeProudSoul";
    String KEY_REFINE = "SlashBladeRefine";
    String KEY_DRAWN_UNTIL = "SlashBladeDrawnUntil";

    static boolean isSlashBlade(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof SlashBladeWeapon;
    }

    static SlashBladeWeapon asBlade(ItemStack stack) {
        return isSlashBlade(stack) ? (SlashBladeWeapon) stack.getItem() : null;
    }

    static int getKills(ItemStack stack) {
        return com.othinus.gungnir.util.NbtUtil.getInt(stack, KEY_KILLS);
    }

    static int getProudSoul(ItemStack stack) {
        return com.othinus.gungnir.util.NbtUtil.getInt(stack, KEY_PROUD_SOUL);
    }

    static int getRefine(ItemStack stack) {
        return com.othinus.gungnir.util.NbtUtil.getInt(stack, KEY_REFINE);
    }

    /** 累加耀魂并根据阈值自动锻造升华（最高 +10 阶）。 */
    static boolean addProudSoul(ItemStack stack, int amount) {
        if (stack.isEmpty() || amount <= 0) return false;
        boolean[] upgraded = {false};
        com.othinus.gungnir.util.NbtUtil.updateTag(stack, nbt -> {
            int soul = Math.min(999999, nbt.getInt(KEY_PROUD_SOUL) + amount);
            nbt.putInt(KEY_PROUD_SOUL, soul);
            int oldRefine = nbt.getInt(KEY_REFINE);
            int newRefine = computeRefineFromSoul(soul);
            if (newRefine > oldRefine) {
                nbt.putInt(KEY_REFINE, newRefine);
                upgraded[0] = true;
            }
        });
        return upgraded[0];
    }

    static void addKill(ItemStack stack) {
        if (stack.isEmpty()) return;
        com.othinus.gungnir.util.NbtUtil.updateTag(stack, nbt ->
                nbt.putInt(KEY_KILLS, Math.min(999999, nbt.getInt(KEY_KILLS) + 1)));
    }

    /** 耀魂自动升华阶梯（100 → +1，300 → +2，…，10000 → +10）。 */
    static int computeRefineFromSoul(int soul) {
        int[] thresholds = {100, 300, 650, 1200, 2000, 3200, 4800, 6800, 9200, 12000};
        int lv = 0;
        for (int t : thresholds) {
            if (soul >= t) lv++;
        }
        return lv;
    }

    /** 锻造等级带来的伤害倍率（每阶 +8%，满阶 +80%）。 */
    static float getRefineDamageMultiplier(ItemStack stack) {
        return 1.0f + getRefine(stack) * 0.08f;
    }

    /** 标记拔刀状态维持到指定 worldTime（客户端与服务端通用读取，用于腰间拔刀/纳刀表现）。 */
    static void markDrawn(ItemStack stack, long worldTime, int durationTicks) {
        if (stack.isEmpty()) return;
        com.othinus.gungnir.util.NbtUtil.putLong(stack, KEY_DRAWN_UNTIL, worldTime + durationTicks);
    }

    static boolean isDrawn(ItemStack stack, long worldTime) {
        CompoundTag nbt = com.othinus.gungnir.util.NbtUtil.getTag(stack);
        if (!nbt.contains(KEY_DRAWN_UNTIL)) return false;
        long until = nbt.getLong(KEY_DRAWN_UNTIL);
        // 兼容切换维度或时间跳变
        return until >= worldTime && (until - worldTime) <= 400L;
    }

    static Vec3 horizontalForward(ServerPlayer player) {
        Vec3 look = player.getViewVector(1.0f);
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        return flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
    }
}
