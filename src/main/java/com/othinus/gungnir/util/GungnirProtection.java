package com.othinus.gungnir.util;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.entity.ThrownGungnirEntity;
import com.othinus.gungnir.entity.WorldRiftEntity;
import com.othinus.gungnir.platform.PlatformServices;
import com.othinus.gungnir.magic.ImagineBreakerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * 主神之枪持有者保护与绝对抹杀核心工具。
 */
public final class GungnirProtection {

    // 记录正在投掷主神之枪的玩家 UUID（投掷期间枪尚未回到手中，仍视作持有者）
    private static final Map<UUID, Integer> ACTIVE_THROWERS = new ConcurrentHashMap<>();
    // 记录曾经获得飞行权限的持有者 UUID，用于在失去主神之枪后准确回收飞行权限
    private static final Set<UUID> GRANTED_FLIGHT_PLAYERS = ConcurrentHashMap.newKeySet();
    // 普洛塞庇娜【春之女神】赐予的一次免疫死亡效果标记（适用于任意实体）
    private static final Set<UUID> SPRING_DEATH_IMMUNITY = ConcurrentHashMap.newKeySet();

    private GungnirProtection() {}

    public static void grantSpringDeathImmunity(UUID uuid) {
        if (uuid != null) SPRING_DEATH_IMMUNITY.add(uuid);
    }

    public static boolean consumeSpringDeathImmunity(UUID uuid) {
        return uuid != null && SPRING_DEATH_IMMUNITY.remove(uuid);
    }

    public static void markThrower(UUID uuid) {
        ACTIVE_THROWERS.merge(uuid, 1, Integer::sum);
    }

    public static void unmarkThrower(UUID uuid) {
        ACTIVE_THROWERS.compute(uuid, (k, v) -> (v == null || v <= 1) ? null : v - 1);
    }

    public static void markFlightGranted(UUID uuid) {
        GRANTED_FLIGHT_PLAYERS.add(uuid);
    }

    public static boolean hadFlightGranted(UUID uuid) {
        return GRANTED_FLIGHT_PLAYERS.contains(uuid);
    }

    public static void clearFlightGranted(UUID uuid) {
        GRANTED_FLIGHT_PLAYERS.remove(uuid);
    }

    /**
     * 判断实体是否持有主神之枪（含背包、主副手、鼠标抓取槽，或正在投掷中）。
     */
    public static boolean hasGungnir(@Nullable Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        // PlayerEntity 构造期间父类 LivingEntity.<init> 会调用 setHealth，此时 inventory 尚未初始化
        if (player.getInventory() == null) {
            return false;
        }
        if (player.getUUID() != null && ACTIVE_THROWERS.containsKey(player.getUUID())) {
            return true;
        }
        if (isPerfectGodWeapon(player.getMainHandItem())
                || isPerfectGodWeapon(player.getOffhandItem())) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isPerfectGodWeapon(player.getInventory().getItem(i))) {
                return true;
            }
        }
        if (player.containerMenu != null) {
            ItemStack cursor = player.containerMenu.getCarried();
            if (cursor != null && isPerfectGodWeapon(cursor)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPerfectGodWeapon(ItemStack stack) {
        return stack.is(GungnirMod.GUNGNIR_ITEM)
                || stack.is(GungnirMod.STYX_TORCH_ITEM)
                || stack.is(GungnirMod.NEPHTHYS_BANDAGE_ITEM)
                || stack.is(GungnirMod.CORONZON_FLAMING_SWORD_ITEM)
                || stack.is(GungnirMod.NIANGNIANG_PAOPEI_ITEM)
                || PlatformServices.INSTANCE.isExternalCoronzonBlade(stack);
    }

    /**
     * 判断实体是否为本模组 19 种特效、仪式或投射物实体（防止魔神大招误删正在演出的魔法阵与刀光）。
     */
    public static boolean isModEffectEntity(@Nullable Entity entity) {
        return entity instanceof ThrownGungnirEntity
                || entity instanceof WorldRiftEntity
                || entity instanceof com.othinus.gungnir.entity.ProserpinaRitualEntity
                || entity instanceof com.othinus.gungnir.entity.NephthysWaterBladeEntity
                || entity instanceof com.othinus.gungnir.entity.NephthysRitualEntity
                || entity instanceof com.othinus.gungnir.entity.CoronzonRitualEntity
                || entity instanceof com.othinus.gungnir.entity.DragonStrikeEntity
                || entity instanceof com.othinus.gungnir.entity.NiangNiangPaopeiEntity
                || entity instanceof com.othinus.gungnir.entity.NiangNiangRitualEntity
                || entity instanceof com.othinus.gungnir.entity.BethlehemStarEntity
                || entity instanceof com.othinus.gungnir.entity.MathersRitualEntity
                || entity instanceof com.othinus.gungnir.entity.BigBangBombEntity
                || entity instanceof com.othinus.gungnir.entity.RosicrucianDomainEntity
                || entity instanceof com.othinus.gungnir.entity.MagicCastEffectEntity
                || entity instanceof com.othinus.gungnir.entity.SlashEffectEntity
                || entity instanceof com.othinus.gungnir.entity.PhantomSwordEntity
                || entity instanceof com.othinus.gungnir.entity.AaaBeamEntity
                || entity instanceof com.othinus.gungnir.entity.AaaMissileEntity
                || entity instanceof com.othinus.gungnir.entity.AaaDrillEntity;
    }

    /**
     * 判断目标是否为完美魔神自身的特效/掉落物实体，避免误删。
     */
    public static boolean isProtectedEntity(@Nullable Entity entity) {
        if (entity == null) return true;
        if (isModEffectEntity(entity)) {
            return true;
        }
        if (entity instanceof ItemEntity itemEntity && isPerfectGodWeapon(itemEntity.getItem())) {
            return true;
        }
        return hasGungnir(entity);
    }

    /**
     * 绝对抹杀任意目标实体（包括创造模式玩家、末影龙、无敌实体等）。
     * 规则：对任何持有主神之枪的玩家绝对无效！
     */
    public static boolean obliterate(@Nullable Entity target, @Nullable Entity attacker) {
        if (target == null || target.level().isClientSide()) {
            return false;
        }
        if (target instanceof EnderDragonPart part) {
            target = part.parentMob;
        }
        if (target == attacker) {
            return false;
        }
        // 若不是「神净讨魔」弑神穿透，则对所有完美魔神与特效实体绝对无效
        if (!ImagineBreakerHelper.isKamijouGodSlaying() && isProtectedEntity(target)) {
            return false;
        }
        // 特效/掉落物实体永远不误删
        if (isModEffectEntity(target)) {
            return false;
        }
        // 目标持有幻想杀手时，魔神级 obliterate 须经过三阶段免死判定（第一次免死→龙王之颚，第二次免死→神净讨魔！）
        if (target instanceof LivingEntity livingTarget) {
            ImagineBreakerHelper.beginMagicGodAttack();
            try {
                if (ImagineBreakerHelper.tryInterceptLethal(livingTarget, attacker)) {
                    return false;
                }
            } finally {
                ImagineBreakerHelper.endMagicGodAttack();
            }
        }

        ServerLevel world = (ServerLevel) target.level();
        DamageSource source = world.damageSources().fellOutOfWorld();
        if (attacker instanceof Player playerAttacker) {
            source = world.damageSources().playerAttack(playerAttacker);
        } else if (attacker instanceof LivingEntity livingAttacker) {
            source = world.damageSources().mobAttack(livingAttacker);
        }

        if (target instanceof ServerPlayer targetPlayer) {
            // 即使是创造模式/旁观模式玩家，也强制绕过无敌直接击杀
            GameType prevMode = targetPlayer.gameMode.getGameModeForPlayer();
            boolean wasInvuln = targetPlayer.getAbilities().invulnerable;
            targetPlayer.getAbilities().invulnerable = false;
            targetPlayer.setInvulnerable(false);
            targetPlayer.hurtTime = 0;
            targetPlayer.invulnerableTime = 0;
            targetPlayer.setAbsorptionAmount(0.0F);
            // 先尝试正常造成无穷大伤害以触发死亡消息和统计
            targetPlayer.hurtServer((ServerLevel) world, world.damageSources().fellOutOfWorld(), Float.POSITIVE_INFINITY);
            if (targetPlayer.isAlive()) {
                targetPlayer.setHealth(0.0F);
                targetPlayer.die(source);
            }
            if (prevMode == GameType.CREATIVE || prevMode == GameType.SPECTATOR) {
                targetPlayer.getAbilities().invulnerable = wasInvuln;
                targetPlayer.onUpdateAbilities();
            }
            return true;
        }

        if (target instanceof LivingEntity living) {
            living.setInvulnerable(false);
            living.hurtTime = 0;
            living.invulnerableTime = 0;
            living.setAbsorptionAmount(0.0F);
            living.hurtServer((ServerLevel) world, source, Float.POSITIVE_INFINITY);
            if (living.isAlive()) {
                living.setHealth(0.0F);
                living.die(source);
            }
            if (living.isAlive()) {
                living.remove(Entity.RemovalReason.KILLED);
            }
            return true;
        }

        // 非生物实体（盔甲架、末影水晶、矿车、船等）直接抹除
        target.discard();
        return true;
    }

    /**
     * 安全将主神之枪归还到玩家手中（优先主手或空槽，背包满则在玩家位置生成无敌不消失的掉落物）。
     */
    public static void returnSpearToPlayer(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            stack = new ItemStack(GungnirMod.GUNGNIR_ITEM);
        }
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        } else if (!player.getInventory().add(stack)) {
            ItemEntity drop = player.drop(stack, false);
            if (drop != null) {
                drop.setPickUpDelay(0);
                drop.setInvulnerable(true);
            }
        }
    }

    public static void resetAll() {
        ACTIVE_THROWERS.clear();
        GRANTED_FLIGHT_PLAYERS.clear();
        SPRING_DEATH_IMMUNITY.clear();
    }
}
