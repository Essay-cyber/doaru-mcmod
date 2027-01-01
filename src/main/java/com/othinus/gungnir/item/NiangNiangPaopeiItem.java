package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.NiangNiangPaopeiEntity;
import com.othinus.gungnir.entity.NiangNiangRitualEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 中国道教 · 尸解仙真魔神「娘娘（Niang-Niang / 娘々）」核心灵装 —— 「仙人宝貝（Paopei）」：
 * - 持有即成为完美魔神（绝对防御、免疫指令与虚空、无限魔力与创造飞行）；
 * - 仙人肉体被动：常驻迅捷与跳跃，非潜行时可直接【踏水而行】（水面奔跑）；
 * - 左键：魔神级无穷大绝对抹杀；
 * - 短按右键（非潜行）：「百兵宝貝 · 框阵齐射」—— 指尖化作青龙刀/仙剑/混天环/画戟/长枪/玉锤等仙人武具，各自装入独立小相位「框」向前齐射；
 * - 潜行 + 短按右键：「位相の火花 · 异相摩擦」—— 令互不相容的宝貝小相位强行对撞摩擦，从四面八方刁钻角度凭空迸发相位冲突火花；
 * - 长按右键 5 秒（100 ticks）：「万宝归框 · 相位大碰撞」—— 展开先天八卦阵、悬浮阴阳太极、12 道镇尸黄符与 24 个宝貝小相位框，对撞引爆抹杀 84 格内一切非完美魔神！
 */
public class NiangNiangPaopeiItem extends Item {

    public static final int CHARGE_TICKS = 100; // 长按 5 秒
    public static final int[] TAOIST_PALETTE = {0x2EE59D, 0xFFD966, 0xFF5252, 0xA8FFDF};
    public static final int[] SPARK_PALETTE = {0xFF5252, 0xFFD966, 0x00F5C4, 0xFFFFFF};

    public NiangNiangPaopeiItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    /**
     * 仙人肉体被动：踏水而行（水面奔跑） + 仙人体魄（迅捷与轻盈跳跃）。
     */
    @Override
    public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof Player player)) return;

        // 踏水而行：客户端与服务端同步生效，非潜行且未飞行时踩在水面上自动稳步托举奔行
        if (!player.isShiftKeyDown() && !player.getAbilities().flying) {
            BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.15, player.getZ());
            BlockPos atFeet = BlockPos.containing(player.getX(), player.getY() + 0.05, player.getZ());
            boolean waterBelow = world.getBlockState(below).is(Blocks.WATER);
            boolean waterAtFeet = world.getBlockState(atFeet).is(Blocks.WATER);
            if (waterBelow || waterAtFeet) {
                Vec3 vel = player.getDeltaMovement();
                if (waterAtFeet) {
                    player.setDeltaMovement(vel.x * 1.04, Math.max(0.14, vel.y), vel.z * 1.04);
                } else if (vel.y < 0.0) {
                    player.setDeltaMovement(vel.x * 1.04, 0.0, vel.z * 1.04);
                    player.setOnGround(true);
                    player.fallDistance = 0.0f;
                }
                if (world.isClientSide() && player.walkAnimation.speed() > 0.02f && world.getGameTime() % 2 == 0) {
                    world.addParticle(ParticleTypes.SPLASH,
                            player.getX() + (world.random.nextDouble() - 0.5) * 0.6,
                            player.getY() + 0.05,
                            player.getZ() + (world.random.nextDouble() - 0.5) * 0.6,
                            0, 0.06, 0);
                }
            }
        }

        if (!world.isClientSide() && world.getGameTime() % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 0, false, false, false));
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
                double r = 2.0 + (used / (double) CHARGE_TICKS) * 3.2;
                double a = used * 0.32;
                world.addParticle(ParticleTypes.WAX_ON,
                        user.getX() + Math.cos(a) * r,
                        user.getY() + 1.0 + Math.sin(used * 0.2) * 0.9,
                        user.getZ() + Math.sin(a) * r,
                        0, 0.05, 0);
                if (used % 4 == 0) {
                    world.addParticle(ParticleTypes.FLAME,
                            user.getX() - Math.cos(a) * r,
                            user.getY() + 0.6 + (used / (double) CHARGE_TICKS) * 2.0,
                            user.getZ() - Math.sin(a) * r,
                            0, 0.04, 0);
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
            sp.displayClientMessage(RainbowTextUtil.flowing("☯ 万宝归框 蓄力 (" + leftSec + "s) ☯", TAOIST_PALETTE, 1.4f, true, false), true);
        }

        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            sp.getCooldowns().addCooldown(new ItemStack(this), 30);
            ServerLevel sw = sp.serverLevel();
            NiangNiangRitualEntity.spawn(sw, sp, sp.position());
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 3.2f, 0.95f);
            sp.displayClientMessage(RainbowTextUtil.flowing("☯ 万宝归框 · 相位大碰撞 ☯", TAOIST_PALETTE, 1.65f, true, false), true);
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
                castPhaseSpark(sw, sp);
            } else {
                castPaopeiVolley(sw, sp);
            }
            sp.getCooldowns().addCooldown(new ItemStack(this), 10);
        }
        return true;
    }

    /**
     * 「百兵宝貝 · 框阵齐射」：同时展开 6 种仙人宝貝（青龙刀/仙剑/混天环/画戟/长枪/玉锤），各自装入独立小相位框向前高速齐射！
     */
    private void castPaopeiVolley(ServerLevel world, ServerPlayer sp) {
        Vec3 look = sp.getViewVector(1.0f).normalize();
        Vec3 worldUp = Math.abs(look.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = look.cross(worldUp).normalize();
        Vec3 up = right.cross(look).normalize();

        // 围绕玩家双袖两侧弧形展开 6 件不同形态的仙人宝貝
        int count = 6;
        for (int i = 0; i < count; i++) {
            double ang = ((i / (double) (count - 1)) - 0.5) * Math.PI * 0.85;
            double side = Math.sin(ang) * 2.4;
            double lift = Math.cos(ang) * 1.1 - 0.1;
            Vec3 spawnPos = sp.getEyePosition()
                    .add(look.scale(1.4))
                    .add(right.scale(side))
                    .add(up.scale(lift));

            // 微收束朝向准星前方 26 格交汇点
            Vec3 focusPoint = sp.getEyePosition().add(look.scale(26.0));
            Vec3 shotDir = focusPoint.subtract(spawnPos).normalize();
            NiangNiangPaopeiEntity.spawn(world, sp, spawnPos, shotDir, i);
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.2f, 1.2f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1.35f);
        sp.displayClientMessage(RainbowTextUtil.flowing("☯ 百兵宝貝 · 框阵齐射 ☯", TAOIST_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「位相の火花 · 异相摩擦」：将互不相容的宝貝小相位强行碰撞摩擦，从目标四面八方刁钻角度凭空迸发相位冲突火花！
     */
    private void castPhaseSpark(ServerLevel world, ServerPlayer sp) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getViewVector(1.0f).normalize();
        double range = 48.0;

        AABB searchBox = sp.getBoundingBox().inflate(range);
        List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, searchBox, e -> {
            if (e == sp || !e.isAlive()) return false;
            Vec3 toTarget = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            double dist = toTarget.length();
            if (dist > range || dist < 0.5) return false;
            return toTarget.normalize().dot(look) > 0.45;
        });

        // 即使视野内无目标，也在准星前方 18 格凭空引爆相位冲突火花点
        if (targets.isEmpty()) {
            Vec3 p = eye.add(look.scale(18.0));
            spawnSparkBurst(world, p);
        } else {
            for (LivingEntity target : targets) {
                Vec3 center = target.position().add(0, target.getBbHeight() * 0.5, 0);
                // 从四面八方 4 个刁钻方位凭空迸出火花汇聚打击
                for (int k = 0; k < 4; k++) {
                    double a = k * (Math.PI * 0.5) + world.random.nextDouble() * 0.5;
                    Vec3 sidePos = center.add(Math.cos(a) * 2.6, (k % 2 == 0 ? 1.1 : -0.4), Math.sin(a) * 2.6);
                    spawnSparkLine(world, sidePos, center);
                }
                spawnSparkBurst(world, center);

                if (GungnirProtection.hasGungnir(target)) {
                    // 还原新约 22 娘娘压制科隆尊：对完美魔神无法直接致死，但仍可造成剧烈位相震荡与击退！
                    Vec3 push = target.position().subtract(sp.position()).normalize().scale(1.8);
                    target.push(push.x, 0.55, push.z);
                    target.hurtMarked = true;
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 1));
                    if (target instanceof ServerPlayer tp) {
                        tp.displayClientMessage(RainbowTextUtil.flowing("☯ 相位冲突火花震荡 ☯", SPARK_PALETTE, 1.35f, true, false), true);
                    }
                } else {
                    GungnirProtection.obliterate(target, sp);
                }
            }
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 2.5f, 1.3f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.0f, 1.4f);
        sp.displayClientMessage(RainbowTextUtil.flowing("☯ 位相の火花 · 异相摩擦 ☯", SPARK_PALETTE, 1.55f, true, false), true);
    }

    private static void spawnSparkLine(ServerLevel world, Vec3 from, Vec3 to) {
        int steps = 8;
        for (int i = 0; i <= steps; i++) {
            double f = i / (double) steps;
            double x = from.x + (to.x - from.x) * f;
            double y = from.y + (to.y - from.y) * f;
            double z = from.z + (to.z - from.z) * f;
            world.sendParticles(i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME,
                    x, y, z, 2, 0.12, 0.12, 0.12, 0.04);
        }
    }

    private static void spawnSparkBurst(ServerLevel world, Vec3 p) {
        world.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        world.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 26, 0.9, 0.9, 0.9, 0.22);
        world.sendParticles(ParticleTypes.WAX_ON, p.x, p.y, p.z, 18, 0.7, 0.7, 0.7, 0.14);
        world.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 16, 0.6, 0.6, 0.6, 0.12);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("娘娘 · 仙人宝貝", TAOIST_PALETTE, 1.5f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 尸解仙魔神 · 娘娘 ✦", 1.3f, true));
        tooltip.add(Component.literal("短按右键：百兵宝貝 | 潜行+右键：位相の火花").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("长按右键 5 秒：万宝归框 · 相位大碰撞").withStyle(ChatFormatting.GOLD));
    }
}
