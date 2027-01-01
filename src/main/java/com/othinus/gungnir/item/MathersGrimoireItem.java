package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.MathersRitualEntity;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 黄金黎明双顶点之一（10°=1□ 至圣者，与亚雷斯塔同位阶）：
 * 黄金黎明创始者 · 麦奎恩·马瑟斯（S. L. MacGregor Mathers）——「四象秘仪圣典与布莱斯路秘宝」
 *
 * 核心宗师级玩法：
 * 1. 潜行+右键 / [Shift+Z]：在【火之莲花杖 / 水之阿布拉梅林圣杯 / 风之无形魔导剑 / 土之布莱斯路星币防壁】间切换，
 *    每次切换立即触发对应秘仪防壁/拆解增益！
 * 2. 短按右键 / [Z]：施放当前选定象征武器的满威能术式（140~210 真伤，可破半步魔神）；
 *    灵活切换并集齐 4 种元素印记 (火/水/风/土) 时，自动引爆「卡巴拉四元素合一 · 绝对拆解爆破」(+260 真伤)！
 * 3. [N] 终极大招 / 手持长按 2.5 秒：展开「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」！
 */
public class MathersGrimoireItem extends Item {

    private static final int CHARGE_TICKS = 50; // 2.5 秒

    // 玩家当前激活的四象征武器形态（0=火杖, 1=水杯, 2=风剑, 3=土盘）与四象共鸣印记（4 bits）
    private static final Map<UUID, Integer> ACTIVE_WEAPON = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> ELEMENT_RESONANCE_MASK = new ConcurrentHashMap<>();

    public MathersGrimoireItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return 72000;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) {
            if (!user.isShiftKeyDown()) user.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        ServerPlayer sp = (ServerPlayer) user;
        if (sp.isShiftKeyDown()) {
            cycleFourWeaponAndGuard(sp);
            return InteractionResult.SUCCESS;
        }
        sp.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayer sp)) return;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used == 10) {
            sp.displayClientMessage(RainbowTextUtil.flowing("✡ 布莱斯路的秘宝 · 构筑中 ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        }
        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            castBlytheRoadUltimate(sp);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castActiveFourWeapon(sp);
        }
        return true;
    }

    /**
     * [Shift+Z] / 潜行+右键：切换四大象征武器并立即触发对应的防御/反制演算！
     */
    public void cycleFourWeaponAndGuard(ServerPlayer sp) {
        ServerLevel sw = sp.serverLevel();
        int next = (ACTIVE_WEAPON.getOrDefault(sp.getUUID(), 0) + 1) % 4;
        ACTIVE_WEAPON.put(sp.getUUID(), next);

        String name;
        switch (next) {
            case 0 -> {
                name = "① 莲花火之杖 · 炎狱演算 (抗火+高爆)";
                sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
            }
            case 1 -> {
                name = "② 阿布拉梅林圣杯 · 净流拆解 (清异常+回血)";
                sp.removeAllEffects();
                sp.heal(8.0f);
            }
            case 2 -> {
                name = "③ 魔导风之剑 · 无形裂空斩 (超速步法+36格瞬斩)";
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 2));
            }
            default -> {
                name = "④ 布莱斯路星币盘 · 绝对防壁演算 (6秒抗性IV+强护盾)";
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 3));
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 3));
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1.1f, 1.25f);
        sp.displayClientMessage(RainbowTextUtil.flowing("✡ 马瑟斯四象切换 → " + name + " ✡",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.35f, true, false), true);
    }

    /**
     * [Z] / 短按：施放当前激活象征武器的满威能术式，并叠加「卡巴拉四元素共鸣」！
     */
    public void castActiveFourWeapon(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 125f)) return;

        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_FOUR_WEAPONS);

        int mode = ACTIVE_WEAPON.getOrDefault(sp.getUUID(), 0);
        HitResult hit = sp.pick(36.0, 0.0f, false);
        Vec3 target = hit.getLocation();

        switch (mode) {
            case 0 -> { // 火之杖：炎狱五芒爆破 (195 真伤)
                MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 3, MagicCastEffectEntity.COLOR_FIRE);
                sw.sendParticles(ParticleTypes.FLAME, target.x, target.y + 1.5, target.z, 130, 3.8, 3.0, 3.8, 0.16);
                sw.playSound(null, target.x, target.y, target.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2f, 0.8f);
                damageArea(sw, sp, target, 7.5, 195.0f, e -> e.igniteForSeconds(10));
            }
            case 1 -> { // 水之杯：阿布拉梅林净流（驱散敌方增益 + 150 真伤 + 回复自身）
                MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 3, MagicCastEffectEntity.COLOR_FROST);
                sw.sendParticles(ParticleTypes.SPLASH, target.x, target.y + 1.5, target.z, 110, 4.0, 2.5, 4.0, 0.2);
                sw.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 2.2f, 0.85f);
                int c = damageArea(sw, sp, target, 8.5, 150.0f, e -> {
                    e.removeAllEffects();
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                });
                if (c > 0) sp.heal(Math.min(14.0f, c * 4.0f));
            }
            case 2 -> { // 风之剑：36 格无形裂空瞬斩 (210 真伤直线穿透)
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_THUNDER);
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.4f, 0.5f);
                Vec3 eye = sp.getEyePosition();
                Vec3 dir = sp.getViewVector(1.0f).normalize();
                Set<Entity> hitSet = new HashSet<>();
                for (int i = 1; i <= 36; i++) {
                    Vec3 p = eye.add(dir.scale(i));
                    if (i % 3 == 0) sw.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.4, 0.4, 0.4, 0);
                    AABB box = new AABB(p.x - 1.9, p.y - 1.9, p.z - 1.9, p.x + 1.9, p.y + 1.9, p.z + 1.9);
                    for (Entity e : sw.getEntities(sp, box)) {
                        if (e instanceof LivingEntity living && hitSet.add(living) && !GungnirProtection.hasGungnir(living)) {
                            dealApexDamage(sw, living, 210.0f);
                        }
                    }
                }
            }
            default -> { // 土之星币盘：重力坍缩压制 + 绝对防壁 (165 真伤 + 强力定身)
                MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 3, MagicCastEffectEntity.COLOR_GOLD);
                sw.sendParticles(ParticleTypes.END_ROD, target.x, target.y + 1.0, target.z, 80, 4.5, 1.5, 4.5, 0.12);
                sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.4f, 0.7f);
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 3));
                damageArea(sw, sp, target, 9.0, 165.0f, e -> {
                    e.push(0, -1.5, 0);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
                });
            }
        }

        // 检查并累加「卡巴拉四元素共鸣」：火/水/风/土全部施放过一次即触发终极四象合一追击！
        int mask = ELEMENT_RESONANCE_MASK.getOrDefault(sp.getUUID(), 0) | (1 << mode);
        if (mask == 0xF) {
            ELEMENT_RESONANCE_MASK.put(sp.getUUID(), 0);
            MagicCastEffectEntity.spawn(sw, target, sp.getYRot(), 4, MagicCastEffectEntity.COLOR_GOLD);
            sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.5, target.z, 3, 2.5, 1.5, 2.5, 0);
            sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 2.6f, 1.15f);
            damageArea(sw, sp, target, 12.0, 260.0f, e -> e.removeAllEffects());
            sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 4));
            sp.displayClientMessage(RainbowTextUtil.rainbow("✡ 四元素合一 ✡", 1.5f, true), true);
        } else {
            ELEMENT_RESONANCE_MASK.put(sp.getUUID(), mask);
            int count = Integer.bitCount(mask);
            sp.displayClientMessage(RainbowTextUtil.flowing("✡ 四象共鸣 [" + count + "/4] ✡",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.2f, false, false), true);
        }

        sp.getCooldowns().addCooldown(new ItemStack(this), 30);
    }

    /**
     * [N] 终极大招 / 手持长按 2.5 秒：「布莱斯路的秘宝 · 四元素大融合与阿布拉梅林绝灭阵」！
     */
    public void castBlytheRoadUltimate(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 360f)) return;

        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_FOUR_WEAPONS);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BIG_BANG);

        Vec3 target = sp.pick(28.0, 0.0f, false).getLocation();
        MathersRitualEntity.spawn(sw, sp, target);

        sp.displayClientMessage(RainbowTextUtil.rainbow("✡ 布莱斯路的秘宝 ✡", 1.6f, true), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 180);
    }

    private static int damageArea(ServerLevel sw, ServerPlayer sp, Vec3 center, double r, float dmg,
                                  java.util.function.Consumer<LivingEntity> extra) {
        AABB box = new AABB(center.x - r, center.y - 4.0, center.z - r, center.x + r, center.y + 6.0, center.z + r);
        int count = 0;
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                dealApexDamage(sw, living, dmg);
                extra.accept(living);
                count++;
            }
        }
        return count;
    }

    public static void dealApexDamage(ServerLevel sw, LivingEntity living, float dmg) {
        if (GungnirProtection.hasGungnir(living)) return;
        living.hurtTime = 0;
        living.invulnerableTime = 0;
        com.othinus.gungnir.magic.TranscendentHelper.beginTranscendentPiercing();
        HalfMagicGodHelper.beginAaaPiercingDamage();
        try {
            living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), dmg);
        } finally {
            HalfMagicGodHelper.endAaaPiercingDamage();
            com.othinus.gungnir.magic.TranscendentHelper.endTranscendentPiercing();
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("马瑟斯 · 四象秘仪圣典与布莱斯路秘宝", RainbowTextUtil.GOD_GOLD_PALETTE, 1.55f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.flowing("✡ 10°=1□ 至圣者 · 创始者马瑟斯 ✡", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Component.literal("短按 / [Z]：四象秘仪 | 潜行：切换火/水/风/土象征").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("[N] / 长按右键：布莱斯路的秘宝").withStyle(ChatFormatting.GOLD));
    }

    public static void resetAll() {
        ACTIVE_WEAPON.clear();
        ELEMENT_RESONANCE_MASK.clear();
    }
}
