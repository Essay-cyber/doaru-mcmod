package com.othinus.gungnir.magic;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 「半步魔神（不完全魔神 · 50% 成败）」状态判定、A.A.A. 破防标记与欧雷尔斯「妖精化」剥离魔神体质管理器。
 */
public final class HalfMagicGodHelper {

    private static final ThreadLocal<Boolean> AAA_PIERCING_DAMAGE = ThreadLocal.withInitial(() -> false);

    // 欧雷尔斯「妖精化」侵蚀中（持续衰弱，结束后彻底失去非完美魔神体质）
    private static final Map<UUID, Integer> FAIRY_ERODE_TICKS = new ConcurrentHashMap<>();
    // 已被「妖精化」彻底剥离魔神体质的剩余 ticks（期间半步魔神体质完全失效）
    private static final Map<UUID, Integer> FAIRY_SEAL_TICKS = new ConcurrentHashMap<>();

    private HalfMagicGodHelper() {}

    public static void beginAaaPiercingDamage() { AAA_PIERCING_DAMAGE.set(true); }
    public static void endAaaPiercingDamage() { AAA_PIERCING_DAMAGE.set(false); }
    public static boolean isAaaPiercingDamage() { return Boolean.TRUE.equals(AAA_PIERCING_DAMAGE.get()); }

    public static boolean isFairySealed(UUID uuid) {
        return FAIRY_SEAL_TICKS.getOrDefault(uuid, 0) > 0;
    }

    /**
     * 对非完美魔神施加「妖精化」特攻侵蚀：持续衰弱 8 秒，若重复命中则立即彻底剥离魔神体质 25 秒！
     */
    public static boolean applyFairySpellToHalfGod(ServerPlayer target) {
        if (GungnirProtection.hasGungnir(target)) {
            return false; // 对完美魔神无效
        }
        if (!hasHalfGodCoreItem(target)) {
            return false;
        }
        UUID id = target.getUUID();
        if (FAIRY_ERODE_TICKS.getOrDefault(id, 0) > 0) {
            // 叠加第二次妖精化：瞬间完成衰弱，彻底剥离魔神体质！
            FAIRY_ERODE_TICKS.remove(id);
            FAIRY_SEAL_TICKS.put(id, 500); // 25 秒失去魔神体质
            target.displayClientMessage(RainbowTextUtil.flowing("✖ 妖精化完成！你的非完美魔神体质已被彻底剥离（25秒）！ ✖",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.5f, true, false), false);
        } else {
            FAIRY_ERODE_TICKS.put(id, 160); // 8 秒持续衰弱
            target.displayClientMessage(RainbowTextUtil.flowing("✖ 遭受「妖精化」特攻！非完美魔神体质正在持续衰弱崩溃... ✖",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), false);
        }
        return true;
    }

    /**
     * 服务端每 tick 处理「妖精化」持续衰弱与剥离倒计时。
     */
    public static void tickFairyStatus(ServerPlayer player) {
        UUID id = player.getUUID();
        ServerLevel sw = player.serverLevel();

        Integer erode = FAIRY_ERODE_TICKS.get(id);
        if (erode != null && erode > 0) {
            if (GungnirProtection.hasGungnir(player)) {
                FAIRY_ERODE_TICKS.remove(id);
                return;
            }
            // 每秒持续衰弱：抽干魔力、附加虚弱/缓慢、造成无视减伤的真实侵蚀伤害
            if (erode % 20 == 0) {
                PlayerMagicData.State st = PlayerMagicData.get(id);
                st.mana = Math.max(0f, st.mana - 220f);
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45, 3));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
                sw.sendParticles(ParticleTypes.WITCH, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.8, 1.0, 0.8, 0.08);
                try {
                    beginAaaPiercingDamage();
                    player.hurtServer(sw, sw.damageSources().magic(), 12.0f);
                } finally {
                    endAaaPiercingDamage();
                }
            }
            if (erode <= 1) {
                FAIRY_ERODE_TICKS.remove(id);
                FAIRY_SEAL_TICKS.put(id, 500); // 衰弱完毕：彻底剥离半步魔神体质 25 秒！
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0f, 0.5f);
                player.displayClientMessage(RainbowTextUtil.flowing("✖ 妖精化侵蚀终结！你的非完美魔神体质已彻底失去（25秒）！ ✖",
                        RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.5f, true, false), false);
            } else {
                FAIRY_ERODE_TICKS.put(id, erode - 1);
            }
        }

        Integer seal = FAIRY_SEAL_TICKS.get(id);
        if (seal != null && seal > 0) {
            if (seal <= 1) {
                FAIRY_SEAL_TICKS.remove(id);
                player.displayClientMessage(RainbowTextUtil.flowing("✦ 妖精化封印消退，半步魔神体质重新凝聚 ✦",
                        RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.2f, false, false), true);
            } else {
                FAIRY_SEAL_TICKS.put(id, seal - 1);
            }
        }
    }

    private static boolean hasHalfGodCoreItem(Player player) {
        if (player.getMainHandItem().is(GungnirMod.INCOMPLETE_MAGIC_GOD_CORE)
                || player.getOffhandItem().is(GungnirMod.INCOMPLETE_MAGIC_GOD_CORE)
                || MagicCoreInventory.hasItemInCoreBox(player.getUUID(), GungnirMod.INCOMPLETE_MAGIC_GOD_CORE)) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(GungnirMod.INCOMPLETE_MAGIC_GOD_CORE)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isHalfMagicGod(@Nullable Entity entity) {
        if (!(entity instanceof Player player) || player.getInventory() == null) {
            return false;
        }
        if (GungnirProtection.hasGungnir(player)) {
            return false; // 已晋升完美魔神
        }
        if (player.getUUID() != null && isFairySealed(player.getUUID())) {
            return false; // 已被欧雷尔斯「妖精化」剥离非完美魔神体质！
        }
        return hasHalfGodCoreItem(player);
    }

    public static void resetAll() {
        FAIRY_ERODE_TICKS.clear();
        FAIRY_SEAL_TICKS.clear();
    }
}
