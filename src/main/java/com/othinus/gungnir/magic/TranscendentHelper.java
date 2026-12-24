package com.othinus.gungnir.magic;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.util.GungnirProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.jetbrains.annotations.Nullable;

/**
 * 蔷薇十字「顶级超绝者（安娜·金斯福德 / CRC）」近乎无穷攻防法则管理器：
 * - 防御法则：持有金斯福德「唱歌的圆盘」或 CRC「蔷薇黄金十字架」（背包/手持/魔导核心匣）时，
 *   免疫一切常规与低阶伤害；唯有【同等位阶强者（亚雷斯塔、马瑟斯、右方之火、欧雷尔斯、施普伦格尔、金斯福德、CRC）】
 *   或【魔神（半步魔神 / 完美魔神）】的攻击方可造成伤害！
 * - 攻击法则：金斯福德与 CRC 的技能自带近乎无穷伤害（100,000 真伤），可秒杀非完美魔神与一切非完美魔神目标，
 *   但对持有主神之枪的完美魔神无效。
 */
public final class TranscendentHelper {

    public static final float NEAR_INFINITE_DAMAGE = 100000.0f;

    private static final ThreadLocal<Boolean> TRANSCENDENT_PIERCING = ThreadLocal.withInitial(() -> false);

    private TranscendentHelper() {}

    public static void beginTranscendentPiercing() { TRANSCENDENT_PIERCING.set(true); }
    public static void endTranscendentPiercing() { TRANSCENDENT_PIERCING.set(false); }
    public static boolean isTranscendentPiercing() { return Boolean.TRUE.equals(TRANSCENDENT_PIERCING.get()); }

    /**
     * 判断实体是否拥有「顶级超绝者（金斯福德 / CRC）」近乎无穷防御。
     */
    public static boolean hasApexRosicrucianDefense(@Nullable Entity entity) {
        if (!(entity instanceof PlayerEntity player) || player.getInventory() == null) {
            return false;
        }
        return hasItemAnywhere(player, GungnirMod.KINGSFORD_DISC)
                || hasItemAnywhere(player, GungnirMod.CRC_ROSE_CROSS);
    }

    /**
     * 判断攻击者是否具备伤害顶级超绝者的同等位阶资格（魔神、亚雷斯塔、马瑟斯、右方之火、欧雷尔斯、蔷薇十字三人）。
     */
    public static boolean canAttackerHarmApexRosicrucian(@Nullable Entity attacker) {
        if (isTranscendentPiercing()) return true;
        if (!(attacker instanceof PlayerEntity p) || p.getInventory() == null) return false;
        if (GungnirProtection.hasGungnir(p)
                || HalfMagicGodHelper.isHalfMagicGod(p)
                || ImagineBreakerHelper.getStage(p) >= ImagineBreakerHelper.STAGE_DRAGON) return true;
        return hasItemAnywhere(p, GungnirMod.BLASTING_ROD)
                || hasItemAnywhere(p, GungnirMod.MATHERS_GRIMOIRE)
                || hasItemAnywhere(p, GungnirMod.FIAMMA_HOLY_RIGHT_CORE)
                || hasItemAnywhere(p, GungnirMod.OLLERUS_THRONE_CORE)
                || hasItemAnywhere(p, GungnirMod.SPRENGEL_ROSE_STAFF)
                || hasItemAnywhere(p, GungnirMod.KINGSFORD_DISC)
                || hasItemAnywhere(p, GungnirMod.CRC_ROSE_CROSS);
    }

    private static boolean hasItemAnywhere(PlayerEntity player, Item item) {
        if (player.getMainHandStack().isOf(item) || player.getOffHandStack().isOf(item)) return true;
        if (player.getUuid() != null && MagicCoreInventory.hasItemInCoreBox(player.getUuid(), item)) return true;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (st.isOf(item)) return true;
        }
        return false;
    }

    /**
     * 施加顶级超绝者级穿透伤害（可穿透半步魔神与同阶超绝者防御，对完美魔神无效）。
     */
    public static void dealTranscendentDamage(ServerWorld sw, @Nullable ServerPlayerEntity attacker, LivingEntity target, float damage) {
        if (GungnirProtection.hasGungnir(target)) return;
        target.hurtTime = 0;
        target.timeUntilRegen = 0;
        beginTranscendentPiercing();
        HalfMagicGodHelper.beginAaaPiercingDamage();
        try {
            if (attacker != null) {
                target.damage(sw, sw.getDamageSources().playerAttack(attacker), damage);
            } else {
                target.damage(sw, sw.getDamageSources().outOfWorld(), damage);
            }
            // 对非完美魔神的普通/Boss生物，若近乎无穷伤害仍未秒杀则强制处决
            if (damage >= NEAR_INFINITE_DAMAGE && target.isAlive() && !(target instanceof PlayerEntity)) {
                target.kill(sw);
            }
        } finally {
            HalfMagicGodHelper.endAaaPiercingDamage();
            endTranscendentPiercing();
        }
    }
}
