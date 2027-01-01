package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.NephthysRitualEntity;
import com.othinus.gungnir.entity.NephthysWaterBladeEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffect;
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
import net.minecraft.world.phys.Vec3;

/**
 * 埃及神话体系 · 真·格雷姆林完美魔神「奈芙蒂斯（Nephthys）」常驻准灵装 —— 「泣女裹布（Bandages of Nephthys）」：
 * （生存模式不可获得，持有即成为完美魔神：绝对防御、免疫指令与虚空、无限魔力与创造飞行）
 * - 被动（包帯）：防内外劣化与腐败，持续清除全部负面状态、维持满氧与饱和度（宇宙空间亦可生存）；
 * - 左键：无穷大绝对抹杀（可击杀创造模式玩家，对完美魔神无效）；
 * - 短按右键（非潜行）：「水の刃」——抽干周围水分并向前劈出 48 格尼罗河无防御巨型水刃；
 * - 潜行 + 短按右键：「涙の術式 · 伝播の涙」——强制精神共鸣令 36 格内敌对目标魔力超载自灭，对完美魔神亦能施加精神震荡；
 *   ※ 严格还原原著弱点：若玩家正在淋雨或浸水，脸部被打湿导致泪水无法辨认，术式发动失败！
 * - 长按右键 5 秒（100 ticks）：「泣女终焉 · 尼罗河大潮与万千殉葬者」——展开古埃及象形大阵、悬浮黄金倒金字塔与螺旋白绷带，释放尼罗河水刃大潮抹杀 80 格内一切非完美魔神！
 */
public class NephthysBandageItem extends Item {

    public static final int CHARGE_TICKS = 100; // 长按 5 秒
    public static final int[] NEPHTHYS_PALETTE = {0xF5F6FA, 0x00D2D3, 0xFECA57, 0x48DBFB};
    public static final int[] TEAR_PALETTE = {0x74B9FF, 0x55EFC4, 0xDFE6E9, 0x00CEC9};

    public NephthysBandageItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    /**
     * 常驻白绷带被动：防内外劣化腐败、宇宙真空生存防护。
     */
    @Override
    public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean selected) {
        if (world.isClientSide() || !(entity instanceof Player player)) return;
        if (world.getGameTime() % 10 != 0) return;

        // 清除一切负面状态（防劣化/腐败/毒/凋零/缓降等）
        List<net.minecraft.core.Holder<MobEffect>> harmful = new ArrayList<>();
        for (MobEffectInstance inst : player.getActiveEffects()) {
            if (!inst.getEffect().value().isBeneficial()) {
                harmful.add(inst.getEffect());
            }
        }
        for (net.minecraft.core.Holder<MobEffect> eff : harmful) {
            player.removeEffect(eff);
        }

        // 宇宙真空级防护：满氧气、清除着火与冰冻、维持饱食度
        if (player.getAirSupply() < player.getMaxAirSupply()) {
            player.setAirSupply(player.getMaxAirSupply());
        }
        if (player.isOnFire()) {
            player.clearFire();
        }
        if (player.getTicksFrozen() > 0) {
            player.setTicksFrozen(0);
        }
        if (player.getFoodData().getFoodLevel() < 20) {
            player.getFoodData().setFoodLevel(20);
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide()) {
            GungnirProtection.obliterate(target, attacker);
        }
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
        if (user.getCooldowns().isOnCooldown(new ItemStack(this))) {
            return InteractionResult.FAIL;
        }
        user.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getUseDuration(stack, user) - remainingUseTicks;

        if (world.isClientSide()) {
            if (used > 12 && used < CHARGE_TICKS && used % 2 == 0) {
                double r = 1.8 + (used / (double) CHARGE_TICKS) * 3.0;
                double a = used * 0.30;
                world.addParticle(ParticleTypes.DRIPPING_WATER,
                        user.getX() + Math.cos(a) * r,
                        user.getY() + 1.2 + Math.sin(used * 0.18) * 0.8,
                        user.getZ() + Math.sin(a) * r,
                        -Math.cos(a) * 0.08, 0.06, -Math.sin(a) * 0.08);
                if (used % 4 == 0) {
                    world.addParticle(ParticleTypes.END_ROD,
                            user.getX() - Math.cos(a) * r,
                            user.getY() + 0.5 + (used / (double) CHARGE_TICKS) * 2.2,
                            user.getZ() - Math.sin(a) * r,
                            0, 0.05, 0);
                }
            } else if (used >= CHARGE_TICKS) {
                if (user instanceof Player p) {
                    p.getCooldowns().addCooldown(new ItemStack(this), 30);
                }
                user.stopUsingItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayer sp)) return;

        if (used == 20 || used == 40 || used == 60 || used == 80) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            sp.displayClientMessage(RainbowTextUtil.flowing("◈ 泣女终焉 蓄力 (" + leftSec + "s) ◈", NEPHTHYS_PALETTE, 1.4f, true, false), true);
        }

        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            sp.getCooldowns().addCooldown(new ItemStack(this), 30);
            ServerLevel sw = sp.serverLevel();
            boolean faceWet = isFaceWet(sw, sp);
            NephthysRitualEntity.spawn(sw, sp, sp.position(), !faceWet);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.0f, 0.9f);
            sp.displayClientMessage(RainbowTextUtil.flowing(
                    faceWet ? "◈ 尼罗河大潮 · 万千殉葬者 ◈" : "◈ 泣女终焉 · 尼罗河大潮与伝播の涙 ◈",
                    NEPHTHYS_PALETTE, 1.6f, true, false), true);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;

        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used <= 15) {
            ServerLevel sw = sp.serverLevel();
            if (sp.isShiftKeyDown()) {
                castPropagationTears(sw, sp);
            } else {
                castWaterBlade(sw, sp);
            }
            sp.getCooldowns().addCooldown(new ItemStack(this), 10);
        }
        return true;
    }

    /**
     * 判断奈芙蒂斯的脸是否被打湿（淋雨或浸水）。
     * 原著唯一明确战术弱点：脸被打湿、泪水与外界水分无法区分时，涙の術式发动失败！
     */
    public static boolean isFaceWet(ServerLevel world, LivingEntity user) {
        if (user.isUnderWater() || user.isInWater()) {
            return true;
        }
        BlockPos eyePos = BlockPos.containing(user.getX(), user.getEyeY(), user.getZ());
        return world.isRainingAt(eyePos);
    }

    /**
     * 「水の刃」：抽取周围一切水分，向前挥出尼罗河无防御巨型水刃。
     */
    private void castWaterBlade(ServerLevel world, ServerPlayer sp) {
        Vec3 look = sp.getViewVector(1.0f).normalize();
        Vec3 spawnPos = sp.getEyePosition().add(look.scale(1.8));
        NephthysWaterBladeEntity.spawn(world, sp, spawnPos, look);

        // 蓄水瞬间从周围 10 格生物抽干水分（脱水压制）
        AABB drainBox = sp.getBoundingBox().inflate(10.0);
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, drainBox,
                e -> e != sp && e.isAlive() && !GungnirProtection.hasGungnir(e))) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 2));
            world.sendParticles(ParticleTypes.FALLING_WATER,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    14, 0.4, 0.5, 0.4, 0.08);
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.2f, 1.15f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.6f, 0.7f);
        sp.displayClientMessage(RainbowTextUtil.flowing("◈ 水の刃 · 尼罗河裁断 ◈", NEPHTHYS_PALETTE, 1.45f, true, false), true);
    }

    /**
     * 「涙の術式 · 伝播の涙」：强制精神共鸣，令目标魔力超载自灭；对完美魔神亦可施加精神干涉震荡。
     */
    private void castPropagationTears(ServerLevel world, ServerPlayer sp) {
        if (isFaceWet(world, sp)) {
            world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WATER_AMBIENT, SoundSource.PLAYERS, 1.0f, 1.4f);
            sp.displayClientMessage(Component.literal("✦ 泪水被雨水/水流遮蔽，涙の術式失效 ✦").withStyle(ChatFormatting.GRAY), true);
            return;
        }

        double radius = 36.0;
        AABB box = sp.getBoundingBox().inflate(radius);
        // 泣女泪光共鸣环特效
        for (int i = 0; i < 64; i++) {
            double a = (i / 64.0) * Math.PI * 2.0;
            world.sendParticles(ParticleTypes.GLOW,
                    sp.getX() + Math.cos(a) * 3.5, sp.getEyeY(), sp.getZ() + Math.sin(a) * 3.5,
                    1, 0, 0.04, 0, 0.02);
            world.sendParticles(ParticleTypes.FALLING_WATER,
                    sp.getX() + Math.cos(a) * 5.0, sp.getEyeY() + 0.5, sp.getZ() + Math.sin(a) * 5.0,
                    1, 0, -0.05, 0, 0.02);
        }

        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != sp && e.isAlive())) {
            // 仅对视野未完全阻隔的目标触发精神共鸣
            if (!sp.hasLineOfSight(target)) continue;

            world.sendParticles(ParticleTypes.END_ROD,
                    target.getX(), target.getY() + target.getBbHeight() * 0.8, target.getZ(),
                    18, 0.45, 0.55, 0.45, 0.08);
            world.sendParticles(ParticleTypes.FALLING_WATER,
                    target.getX(), target.getEyeY(), target.getZ(),
                    12, 0.25, 0.25, 0.25, 0.04);

            if (GungnirProtection.hasGungnir(target)) {
                // 对完美魔神无法致死，但原著明确设定“精神干涉级别高到对魔神也有效”！
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                if (target instanceof ServerPlayer tp) {
                    tp.displayClientMessage(RainbowTextUtil.flowing("◈ 泪之共鸣震荡 ◈", TEAR_PALETTE, 1.3f, true, false), true);
                }
            } else {
                // 非完美魔神：伝播の涙——魔力超载越界、自灭崩溃！
                GungnirProtection.obliterate(target, sp);
            }
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.0f, 1.35f);
        sp.displayClientMessage(RainbowTextUtil.flowing("◈ 涙の術式 · 伝播の涙 ◈", TEAR_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("奈芙蒂斯 · 泣女裹布", NEPHTHYS_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 泣女魔神 · 奈芙蒂斯 ✦", 1.3f, true));
        tooltip.add(Component.literal("短按右键：水の刃 | 潜行+右键：伝播の涙").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("长按右键 5 秒：泣女终焉 · 尼罗河大潮").withStyle(ChatFormatting.GOLD));
    }
}
