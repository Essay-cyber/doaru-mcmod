package com.othinus.gungnir.blade;

import com.othinus.gungnir.entity.PhantomSwordEntity;
import com.othinus.gungnir.entity.SlashEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 拔刀剑核心服务端战斗引擎：
 * - 5 段地面连招 + 潜行上挑浮空斩 + 滞空回旋斩 / 兜割下劈 + 瞬步拔刀一闪
 * - 右键拔刀格挡与 0.35 秒窗口「完美见切弹反」
 * - 华丽度评分与经典 7 档评级（D → C → B → A → S → SS → SSS），带动作多样性衰减与受击扣分
 * - 斩敌数 / 耀魂累积与自动升华锻造
 * - 拔刀态维持与自动纳刀（含收鞘音效）
 */
public final class SlashBladeCombatManager {

    public static final String[] RANK_LABELS = {"D", "C", "B", "A", "S", "SS", "SSS"};
    public static final String[] RANK_SUBTITLES = {
            "Dull", "Cool", "Bravo", "Awesome", "Stylish", "Showtime!", "Smokin' Sexy Style!!"
    };
    public static final float[] RANK_THRESHOLDS = {0f, 15f, 35f, 65f, 105f, 155f, 220f};
    public static final float[] RANK_DAMAGE_MULT = {1.0f, 1.08f, 1.16f, 1.25f, 1.35f, 1.48f, 1.65f};

    public static final int DECAY_MAX_TICKS = 110; // 5.5 秒停止战斗后衰减
    public static final int DRAWN_DURATION_TICKS = 70; // 3.5 秒未挥刀自动纳刀入鞘

    private static final Map<UUID, CombatState> STATES = new ConcurrentHashMap<>();

    public static final class CombatState {
        public float styleScore = 0f;
        public int decayTicks = 0;
        public int comboStep = 0;         // 0..4 循环
        public int comboWindowTicks = 0;  // 连段衔接窗口
        public int swingCooldownTicks = 0;
        public int phantomCooldownTicks = 0;
        public int dashCooldownTicks = 0;
        public int invulnTicks = 0;       // 瞬步 / 完美见切短暂无敌帧
        public int dashSlashWindowTicks = 0; // 瞬步后 0.6s 内左键触发「瞬步拔刀一闪」
        public int drawnTicks = 0;        // >0 处于拔刀态，归零瞬间播放纳刀音效
        public int guardStartTick = -100; // 右键开始格挡时的 player.age
        public int lastMoveId = -1;
        public int repeatCount = 0;
        public String lastMoveName = "";
        public int lastAccentColor = 0xFFD166;
        public boolean dirty = false;
    }

    private SlashBladeCombatManager() {}

    public static CombatState get(UUID uuid) {
        return STATES.computeIfAbsent(uuid, k -> new CombatState());
    }

    public static int computeRankIndex(float score) {
        int idx = 0;
        for (int i = 1; i < RANK_THRESHOLDS.length; i++) {
            if (score >= RANK_THRESHOLDS[i]) idx = i;
        }
        return idx;
    }

    public static void addStyleScore(ServerPlayerEntity player, float basePoints, int moveId, String moveName, int accentColor) {
        CombatState st = get(player.getUuid());
        if (moveId == st.lastMoveId) {
            st.repeatCount++;
        } else {
            st.lastMoveId = moveId;
            st.repeatCount = 0;
        }
        // 连续复读同招时增分递减，鼓励混用连斩 / 挑空 / 下劈 / 幻影剑 / 瞬步 / 见切 / SA
        float diversity = Math.max(0.28f, 1.0f - st.repeatCount * 0.22f);
        int oldRank = computeRankIndex(st.styleScore);
        st.styleScore = Math.min(280f, st.styleScore + basePoints * diversity);
        st.decayTicks = DECAY_MAX_TICKS;
        st.lastMoveName = moveName;
        st.lastAccentColor = accentColor;
        st.dirty = true;

        int newRank = computeRankIndex(st.styleScore);
        if (newRank > oldRank && newRank >= 4) {
            // 升入 S / SS / SSS 时清脆提示音
            player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0f, 1.15f + (newRank - 4) * 0.22f);
        }
    }

    public static void markBladeDrawn(ServerPlayerEntity player, ItemStack stack) {
        CombatState st = get(player.getUuid());
        boolean wasSheathed = st.drawnTicks <= 0;
        st.drawnTicks = DRAWN_DURATION_TICKS;
        st.dirty = true;
        SlashBladeWeapon.markDrawn(stack, player.getWorld().getTime(), DRAWN_DURATION_TICKS);
        if (wasSheathed) {
            // 拔刀出鞘清脆金属铮鸣
            player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 0.7f, 1.95f);
            player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.22f, 2.0f);
        }
    }

    /** 服务端每 tick 维护所有拔刀剑玩家的连击衰减、自动纳刀与状态同步。 */
    public static void tickPlayer(ServerPlayerEntity player) {
        CombatState st = STATES.get(player.getUuid());
        if (st == null) return;

        if (st.swingCooldownTicks > 0) st.swingCooldownTicks--;
        if (st.phantomCooldownTicks > 0) st.phantomCooldownTicks--;
        if (st.dashCooldownTicks > 0) st.dashCooldownTicks--;
        if (st.invulnTicks > 0) st.invulnTicks--;
        if (st.dashSlashWindowTicks > 0) st.dashSlashWindowTicks--;
        if (st.comboWindowTicks > 0) {
            st.comboWindowTicks--;
            if (st.comboWindowTicks == 0) {
                st.comboStep = 0;
            }
        }

        // 蓄力格挡期间持续保持拔刀态
        ItemStack active = player.getActiveItem();
        if (player.isUsingItem() && SlashBladeWeapon.isSlashBlade(active)) {
            st.drawnTicks = Math.max(st.drawnTicks, 25);
            SlashBladeWeapon.markDrawn(active, player.getWorld().getTime(), 25);
        }

        // 自动纳刀入鞘
        if (st.drawnTicks > 0) {
            st.drawnTicks--;
            if (st.drawnTicks == 0) {
                st.dirty = true;
                ItemStack main = player.getMainHandStack();
                if (SlashBladeWeapon.isSlashBlade(main)) {
                    // 清脆「咔嚓」收鞘声与刀锷闪光
                    ServerWorld sw = player.getServerWorld();
                    sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.PLAYERS, 0.55f, 1.85f);
                    sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.35f, 1.95f);
                    sw.spawnParticles(ParticleTypes.END_ROD,
                            player.getX(), player.getY() + 0.95, player.getZ(), 5, 0.25, 0.2, 0.25, 0.03);
                }
            }
        }

        // 连击评级平滑衰减
        if (st.styleScore > 0f) {
            if (st.decayTicks > 0) {
                st.decayTicks--;
                if (st.decayTicks % 5 == 0) st.dirty = true;
            } else {
                st.styleScore = Math.max(0f, st.styleScore - 1.4f);
                st.dirty = true;
                if (st.styleScore <= 0f) {
                    st.lastMoveName = "";
                }
            }
        }

        if (st.dirty) {
            st.dirty = false;
            int rank = computeRankIndex(st.styleScore);
            SlashBladeNetworking.syncHud(player, rank, st.styleScore, st.decayTicks,
                    st.comboStep, st.swingCooldownTicks, st.drawnTicks > 0, st.lastMoveName, st.lastAccentColor);
        }
    }

    /** 右键按下开始格挡 / 蓄力时记录时间点，用于完美见切窗口。 */
    public static void onStartGuard(ServerPlayerEntity player, ItemStack stack) {
        CombatState st = get(player.getUuid());
        st.guardStartTick = player.age;
        markBladeDrawn(player, stack);
    }

    /**
     * 在 LivingEntity#damage HEAD 阶段调用：
     * 1) 瞬步或见切后的无敌帧 -> 完全免伤；
     * 2) 按下右键 0.4s (8 ticks) 内受击 -> 「完美见切 · 弹反！」无伤弹开 + 自动反手居合弧光反斩；
     * 3) 若处于常规持续格挡中，返回 false，由 ModifyVariable 阶段应用 85% 格挡减伤；
     * 4) 若未格挡受击，则扣减华丽度评级。
     *
     * @return true 表示本次伤害已被完全免疫/完美弹反，直接取消 damage。
     */
    public static boolean tryPerfectParryOrDodge(ServerPlayerEntity player, DamageSource source, float amount) {
        CombatState st = STATES.get(player.getUuid());
        if (st == null) return false;

        if (st.invulnTicks > 0) {
            ServerWorld sw = player.getServerWorld();
            sw.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.3, 0.4, 0.3, 0.04);
            return true;
        }

        ItemStack active = player.getActiveItem();
        if (player.isUsingItem() && SlashBladeWeapon.isSlashBlade(active)) {
            SlashBladeWeapon blade = SlashBladeWeapon.asBlade(active);
            SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();
            ServerWorld sw = player.getServerWorld();
            int guardElapsed = player.age - st.guardStartTick;

            if (guardElapsed >= 0 && guardElapsed <= 8) {
                // 【完美见切 · 弹反】！
                st.invulnTicks = 12;
                SlashBladeWeapon.addProudSoul(active, 18);
                addStyleScore(player, 42f, 90, "✦ 完美见切 · 弹反 ✦", p.primaryColor());

                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.75f, 1.85f);
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.8f, 1.5f);
                sw.spawnParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.1, player.getZ(), 1, 0, 0, 0, 0);
                sw.spawnParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.1, player.getZ(), 24, 0.7, 0.6, 0.7, 0.3);

                Vec3d center = player.getPos().add(0, 1.1, 0);
                SlashEffectEntity.spawn(sw, center, player.getYaw(), 0f, 12f,
                        p.slashRadius() * 1.45f, p.primaryColor(), p.coreColor(), 9, true);
                SlashEffectEntity.spawn(sw, center, player.getYaw() + 180f, 0f, -18f,
                        p.slashRadius() * 1.35f, p.accentColor(), 0xFFFFFF, 9, false);

                float counterDmg = computeFinalDamage(player, active, p.baseDamage() * 1.65f, computeRankIndex(st.styleScore));
                Box counterBox = player.getBoundingBox().expand(p.slashRadius() * 1.25, 2.2, p.slashRadius() * 1.25);
                for (Entity e : sw.getOtherEntities(player, counterBox)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        applyBladeDamage(sw, player, active, blade, living, counterDmg, 90);
                        Vec3d kb = living.getPos().subtract(player.getPos()).normalize().multiply(1.1);
                        living.addVelocity(kb.x, 0.45, kb.z);
                        living.velocityModified = true;
                    }
                }
                player.sendMessage(RainbowTextUtil.flowing("✦ 完美见切 · 居合反斩 ✦", p.titlePalette(), 1.5f, true, false), true);
                return true;
            } else {
                // 常规持续格挡反馈（减伤由 getGuardDamageMultiplier 应用）
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, 1.0f, 1.4f);
                sw.spawnParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.1, player.getZ(), 10, 0.4, 0.4, 0.4, 0.2);
                SlashBladeWeapon.addProudSoul(active, 4);
                return false;
            }
        }

        if (amount >= 1.5f && st.styleScore > 0f) {
            st.styleScore = Math.max(0f, st.styleScore - 28f);
            st.dirty = true;
        }
        return false;
    }

    /** 持续拔刀格挡状态下的伤害倍率（85% 减伤）。 */
    public static float getGuardDamageMultiplier(ServerPlayerEntity player) {
        if (player.isUsingItem() && SlashBladeWeapon.isSlashBlade(player.getActiveItem())) {
            return 0.15f;
        }
        return 1.0f;
    }

    /**
     * 左键多段拔刀连斩核心方法（空挥与打怪统一由此驱动！）：
     * - 瞬步后 0.6s 内 -> 「瞬步拔刀 · 一闪」
     * - 潜行状态 -> 「逆鳞 · 上挑浮空斩」
     * - 滞空且下坠 -> 「兜割 · 凌空下劈斩」
     * - 滞空上升/平飞 -> 「燕返 · 空中回旋斩」
     * - 地面常规 -> 5 连拔刀斩（右袈裟 → 左反斩 → 水平拔刀 → 双弧十字 → 五连终结居合斩）
     */
    public static void performComboSlash(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        SlashBladeWeapon blade = SlashBladeWeapon.asBlade(stack);
        if (blade == null) return;

        CombatState st = get(player.getUuid());
        if (st.swingCooldownTicks > 0) return;

        SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();
        ServerWorld sw = player.getServerWorld();
        markBladeDrawn(player, stack);

        int rank = computeRankIndex(st.styleScore);
        boolean airborne = !player.isOnGround() && !player.getAbilities().flying;
        boolean falling = airborne && player.getVelocity().y < -0.18;
        boolean sneaking = player.isSneaking();
        boolean dashSlash = st.dashSlashWindowTicks > 0;

        float yaw = player.getYaw();
        float pitch = player.getPitch();
        Vec3d forward = player.getRotationVec(1.0f).normalize();
        Vec3d slashCenter = player.getEyePos().add(forward.multiply(1.85)).add(0, -0.22, 0);

        int moveId;
        String moveName;
        float dmgMult;
        float radiusMult = 1.0f + rank * 0.06f + SlashBladeWeapon.getRefine(stack) * 0.025f;
        float roll;
        boolean doubleArc = false;
        boolean launchUp = false;
        boolean slamDown = false;

        if (dashSlash) {
            st.dashSlashWindowTicks = 0;
            moveId = 20;
            moveName = "瞬步拔刀 · 一闪";
            dmgMult = 1.55f;
            radiusMult *= 1.32f;
            roll = 8f;
            doubleArc = true;
            st.swingCooldownTicks = 6;
            st.comboStep = 2;
            st.comboWindowTicks = 28;
        } else if (sneaking && !airborne) {
            // 潜行上挑浮空斩：把前方敌人和自己微微挑空，开启空连！
            moveId = 10;
            moveName = "逆鳞 · 上挑浮空斩";
            dmgMult = 1.15f;
            roll = 84f;
            launchUp = true;
            st.swingCooldownTicks = 7;
            st.comboStep = 0;
            st.comboWindowTicks = 30;
        } else if (falling) {
            // 空中下劈斩（兜割）
            moveId = 12;
            moveName = "兜割 · 凌空下劈";
            dmgMult = 1.45f;
            radiusMult *= 1.25f;
            roll = 90f;
            doubleArc = true;
            slamDown = true;
            st.swingCooldownTicks = 8;
            st.comboStep = 0;
            st.comboWindowTicks = 28;
        } else if (airborne) {
            // 空中回旋斩（略微滞空托举方便空连）
            moveId = 11;
            moveName = "燕返 · 空中连斩";
            dmgMult = 1.18f;
            roll = (st.comboStep % 2 == 0) ? 26f : -26f;
            doubleArc = (st.comboStep % 2 == 1);
            st.swingCooldownTicks = 5;
            st.comboStep = (st.comboStep + 1) % 3;
            st.comboWindowTicks = 26;
            Vec3d vel = player.getVelocity();
            player.setVelocity(vel.x * 0.85, Math.max(vel.y, 0.24), vel.z * 0.85);
            player.velocityModified = true;
        } else {
            // 地面经典 5 连拔刀斩
            int step = st.comboStep;
            moveId = step;
            switch (step) {
                case 0 -> {
                    moveName = "一闪 · 袈裟斩";
                    dmgMult = 1.0f;
                    roll = -34f;
                    st.swingCooldownTicks = 5;
                }
                case 1 -> {
                    moveName = "二连 · 逆袈裟";
                    dmgMult = 1.08f;
                    roll = 34f;
                    st.swingCooldownTicks = 5;
                }
                case 2 -> {
                    moveName = "三连 · 横拔一文字";
                    dmgMult = 1.18f;
                    roll = 4f;
                    radiusMult *= 1.12f;
                    st.swingCooldownTicks = 5;
                }
                case 3 -> {
                    moveName = "四连 · 双弧十字斩";
                    dmgMult = 1.32f;
                    roll = -48f;
                    doubleArc = true;
                    radiusMult *= 1.18f;
                    st.swingCooldownTicks = 6;
                }
                default -> {
                    moveName = "五连终结 · 居合满月斩";
                    dmgMult = 1.65f;
                    roll = 0f;
                    doubleArc = true;
                    radiusMult *= 1.38f;
                    st.swingCooldownTicks = 9;
                }
            }
            st.comboStep = (step + 1) % 5;
            st.comboWindowTicks = 28;
        }

        float radius = p.slashRadius() * radiusMult;

        // 1. 生成华丽的 3D 弧形刀光实体
        SlashEffectEntity.spawn(sw, slashCenter, yaw, pitch * 0.45f, roll, radius,
                p.primaryColor(), p.coreColor(), doubleArc ? 9 : 7, doubleArc);
        if (moveId == 3 || moveId == 4 || dashSlash) {
            // 四连十字 / 五连终结 / 瞬步一闪 叠加第二道交叉刀光！
            SlashEffectEntity.spawn(sw, slashCenter, yaw, pitch * 0.45f, -roll + (moveId == 4 ? 72f : 0f),
                    radius * 0.96f, p.accentColor(), 0xFFFFFF, 9, false);
        }

        // 2. 凌厉金属挥刀音效
        float pitchSfx = 0.85f + (moveId % 5) * 0.11f;
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.35f, pitchSfx);
        if (doubleArc) {
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 0.85f, 1.65f);
        }

        // 3. 拔刀剑大范围锥形/球形横扫判定（打空气也能精准清场！）
        float finalDmg = computeFinalDamage(player, stack, p.baseDamage() * dmgMult, rank);
        double reach = Math.max(4.6, radius * 1.15);
        Vec3d hitOrigin = player.getEyePos().add(forward.multiply(reach * 0.48));
        Box box = new Box(
                hitOrigin.x - reach * 0.72, hitOrigin.y - 2.3, hitOrigin.z - reach * 0.72,
                hitOrigin.x + reach * 0.72, hitOrigin.y + 2.5, hitOrigin.z + reach * 0.72);

        Set<Entity> hitTargets = new HashSet<>();
        for (Entity target : sw.getOtherEntities(player, box)) {
            if (!(target instanceof LivingEntity living)) continue;
            if (GungnirProtection.hasGungnir(living)) continue;
            // 前方 200° 宽扇面（近身 2.2 格内 360° 全判定，手感极顺滑）
            Vec3d toTarget = living.getPos().add(0, living.getHeight() * 0.5, 0).subtract(player.getEyePos());
            double dist = toTarget.length();
            if (dist > reach + 1.2) continue;
            if (dist > 2.2 && toTarget.normalize().dotProduct(forward) < -0.15) continue;

            if (hitTargets.add(living)) {
                applyBladeDamage(sw, player, stack, blade, living, finalDmg, moveId);
                if (launchUp) {
                    living.setVelocity(living.getVelocity().x * 0.4, 0.82, living.getVelocity().z * 0.4);
                    living.velocityModified = true;
                } else if (slamDown) {
                    living.setVelocity(forward.x * 0.65, -0.95, forward.z * 0.65);
                    living.velocityModified = true;
                }
            }
        }

        // 上挑命中或起手时玩家同步轻跃，衔接空连；兜割下劈时加速下坠砸地
        if (launchUp && !hitTargets.isEmpty()) {
            player.setVelocity(player.getVelocity().x, 0.62, player.getVelocity().z);
            player.velocityModified = true;
        } else if (slamDown) {
            player.setVelocity(forward.x * 0.35, -0.75, forward.z * 0.35);
            player.velocityModified = true;
            player.fallDistance = 0f;
        }

        // 命中后计算华丽度评分与耀魂
        if (!hitTargets.isEmpty()) {
            float pts = (doubleArc ? 14f : 9f) + Math.min(18f, (hitTargets.size() - 1) * 4.5f);
            addStyleScore(player, pts, moveId, moveName, p.primaryColor());
            boolean refined = SlashBladeWeapon.addProudSoul(stack, hitTargets.size() * (doubleArc ? 5 : 3));
            if (refined) {
                notifyRefineUp(player, stack, p);
            }
        } else {
            // 空挥也刷新 HUD 招式名与动画帧
            st.lastMoveName = moveName;
            st.lastAccentColor = p.primaryColor();
            st.dirty = true;
        }
    }

    /**
     * [J] 幻影剑齐射（Phantom Swords）：
     * - 常规发射 4 支，评级 S 及以上翻倍为 7 支环绕展开齐射！
     * - 边挥刀边放，不打断普攻连段。
     */
    public static void castPhantomSwords(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        SlashBladeWeapon blade = SlashBladeWeapon.asBlade(stack);
        if (blade == null) return;

        CombatState st = get(player.getUuid());
        if (st.phantomCooldownTicks > 0) return;

        SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();
        if (p.phantomManaCost() > 0 && !PlayerMagicData.consumeMana(player, p.phantomManaCost())) {
            return;
        }

        ServerWorld sw = player.getServerWorld();
        markBladeDrawn(player, stack);
        int rank = computeRankIndex(st.styleScore);
        int refine = SlashBladeWeapon.getRefine(stack);
        int count = (rank >= 4 ? 7 : 4) + (refine >= 5 ? 2 : 0);

        Vec3d eye = player.getEyePos();
        Vec3d forward = player.getRotationVec(1.0f).normalize();
        Vec3d right = forward.crossProduct(new Vec3d(0, 1, 0));
        if (right.lengthSquared() < 1e-4) right = new Vec3d(1, 0, 0);
        right = right.normalize();
        Vec3d up = right.crossProduct(forward).normalize();

        // 优先微自瞄准星前方 26 格内的最近敌人
        Vec3d aimTarget = eye.add(forward.multiply(28.0));
        LivingEntity locked = findAimTarget(sw, player, 28.0);
        if (locked != null) {
            aimTarget = locked.getPos().add(0, locked.getHeight() * 0.55, 0);
        }

        float dmg = computeFinalDamage(player, stack, p.baseDamage() * 0.68f, rank);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * (0.12 + 0.76 * i / Math.max(1, count - 1));
            double rad = 1.35 + (i % 2) * 0.35;
            Vec3d spawnPos = eye
                    .add(right.multiply(Math.cos(angle) * rad))
                    .add(up.multiply(Math.sin(angle) * rad * 0.85 + 0.15))
                    .add(forward.multiply(-0.25));
            Vec3d dir = aimTarget.subtract(spawnPos).normalize();
            int delay = 4 + i * 2;
            PhantomSwordEntity.spawn(sw, player, spawnPos, dir, dmg, p.primaryColor(), p.coreColor(),
                    delay, blade.isObliteratingBlade());
        }

        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, SoundCategory.PLAYERS, 1.1f, 1.75f);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, SoundCategory.PLAYERS, 0.85f, 1.55f);

        addStyleScore(player, 12f, 30, "幻影剑 · 齐射", p.primaryColor());
        st.phantomCooldownTicks = rank >= 5 ? 14 : 20;
    }

    /**
     * [Y] 瞬步 / 居合突进（Trick Dash）：
     * - 向准星方向瞬步 9 格，附带 0.35s 无敌帧 + 落地清零摔伤 + 路径白银残影刀光；
     * - 突进后 0.6s 内按左键直接触发「瞬步拔刀 · 一闪」！
     */
    public static void performTrickDash(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        SlashBladeWeapon blade = SlashBladeWeapon.asBlade(stack);
        if (blade == null) return;

        CombatState st = get(player.getUuid());
        if (st.dashCooldownTicks > 0) return;

        SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();
        ServerWorld sw = player.getServerWorld();
        markBladeDrawn(player, stack);

        Vec3d start = player.getPos();
        Vec3d dir = player.getRotationVec(1.0f).normalize();
        Vec3d dest = start;
        for (int step = 1; step <= 9; step++) {
            Vec3d cand = start.add(dir.multiply(step));
            BlockPos foot = BlockPos.ofFloored(cand.x, cand.y + 0.2, cand.z);
            BlockPos head = BlockPos.ofFloored(cand.x, cand.y + 1.4, cand.z);
            if (sw.getBlockState(foot).isSolid() || sw.getBlockState(head).isSolid()) {
                break;
            }
            dest = cand;
            if (step % 2 == 0) {
                sw.spawnParticles(ParticleTypes.END_ROD, cand.x, cand.y + 1.0, cand.z, 3, 0.25, 0.4, 0.25, 0.02);
            }
        }

        // 起跳处留下残影闪光
        SlashEffectEntity.spawn(sw, start.add(0, 1.0, 0), player.getYaw(), 0f, 16f,
                p.slashRadius() * 0.8f, p.primaryColor(), 0xFFFFFF, 6, false);

        player.teleport(sw, dest.x, dest.y, dest.z, player.getYaw(), player.getPitch());
        player.fallDistance = 0f;
        player.setVelocity(dir.multiply(0.55));
        player.velocityModified = true;

        st.invulnTicks = 8;
        st.dashSlashWindowTicks = 14;
        st.dashCooldownTicks = 18;

        sw.playSound(null, dest.x, dest.y, dest.z,
                SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.85f, 1.65f);
        sw.playSound(null, dest.x, dest.y, dest.z,
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.9f, 1.8f);
        addStyleScore(player, 8f, 35, "瞬步 · 居合步法", p.accentColor());
    }

    /** 统一伤害计算：基础伤害 × 锻造阶位 × 连击评级 × 圣人崩坏加成。 */
    public static float computeFinalDamage(ServerPlayerEntity player, ItemStack stack, float rawDamage, int rankIndex) {
        float refineMult = SlashBladeWeapon.getRefineDamageMultiplier(stack);
        float rankMult = RANK_DAMAGE_MULT[Math.max(0, Math.min(rankIndex, RANK_DAMAGE_MULT.length - 1))];
        float saintMult = SaintSystem.isStigmaActive(player.getUuid()) ? 1.85f : 1.0f;
        return rawDamage * refineMult * rankMult * saintMult;
    }

    /** 统一拔刀伤害结算（同时统计斩敌数与耀魂、支持科隆尊大恶魔绝对抹杀）。 */
    public static void applyBladeDamage(ServerWorld sw, ServerPlayerEntity player, ItemStack stack,
                                        SlashBladeWeapon blade, Entity target, float damage, int moveId) {
        if (target == player || GungnirProtection.hasGungnir(target)) return;

        boolean wasAlive = target.isAlive();
        if (blade.isObliteratingBlade()) {
            GungnirProtection.obliterate(target, player);
        } else if (target instanceof LivingEntity living) {
            living.hurtTime = 0;
            living.damage(sw.getDamageSources().playerAttack(player), damage);
            // 高穿透附伤（确保对高护甲 Boss 依然具备爽快的拔刀锋利度）
            if (living.isAlive() && damage >= 28f) {
                living.hurtTime = 0;
                living.damage(sw.getDamageSources().outOfWorld(), damage * 0.32f);
            }
        }

        blade.onBladeHitTarget(sw, player, stack, target, damage, moveId);

        if (wasAlive && !target.isAlive()) {
            SlashBladeWeapon.addKill(stack);
            boolean refined = SlashBladeWeapon.addProudSoul(stack, 14);
            if (refined) {
                notifyRefineUp(player, stack, blade.getBladeProfile());
            }
        }
    }

    /** 幻影剑命中回调：累积华丽度、耀魂与斩敌数。 */
    public static void onPhantomSwordHit(ServerWorld sw, ServerPlayerEntity owner, Entity target, float damage, boolean obliterating) {
        if (owner == null || target == owner || GungnirProtection.hasGungnir(target)) return;
        ItemStack main = owner.getMainHandStack();
        SlashBladeWeapon blade = SlashBladeWeapon.asBlade(main);

        boolean wasAlive = target.isAlive();
        if (obliterating) {
            GungnirProtection.obliterate(target, owner);
        } else if (target instanceof LivingEntity living) {
            living.hurtTime = 0;
            living.damage(sw.getDamageSources().playerAttack(owner), damage);
        }

        if (blade != null) {
            SlashBladeWeapon.SlashBladeProfile p = blade.getBladeProfile();
            addStyleScore(owner, 6f, 31, "幻影剑 · 贯刺", p.primaryColor());
            SlashBladeWeapon.addProudSoul(main, 3);
            if (wasAlive && !target.isAlive()) {
                SlashBladeWeapon.addKill(main);
                if (SlashBladeWeapon.addProudSoul(main, 12)) {
                    notifyRefineUp(owner, main, p);
                }
            }
        }
    }

    private static void notifyRefineUp(ServerPlayerEntity player, ItemStack stack, SlashBladeWeapon.SlashBladeProfile p) {
        int lv = SlashBladeWeapon.getRefine(stack);
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.85f, 1.35f);
        player.sendMessage(RainbowTextUtil.flowing("✦ 耀魂共鸣 · 锻造升华 +" + lv + " ✦", p.titlePalette(), 1.5f, true, false), true);
    }

    private static LivingEntity findAimTarget(ServerWorld sw, ServerPlayerEntity player, double maxDist) {
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f).normalize();
        Box search = player.getBoundingBox().expand(maxDist);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : sw.getOtherEntities(player, search)) {
            if (!(e instanceof LivingEntity living) || !living.isAlive() || GungnirProtection.hasGungnir(living)) continue;
            Vec3d to = living.getPos().add(0, living.getHeight() * 0.5, 0).subtract(eye);
            double dist = to.length();
            if (dist > maxDist || dist < 0.8) continue;
            double dot = to.normalize().dotProduct(look);
            if (dot < 0.72) continue;
            double score = dist * (1.25 - dot);
            if (score < bestScore) {
                bestScore = score;
                best = living;
            }
        }
        return best;
    }

    public static void cleanup(UUID uuid) {
        STATES.remove(uuid);
    }
}
