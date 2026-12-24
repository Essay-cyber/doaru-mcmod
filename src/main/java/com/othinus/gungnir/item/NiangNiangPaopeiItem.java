package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.NiangNiangPaopeiEntity;
import com.othinus.gungnir.entity.NiangNiangRitualEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.block.Blocks;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.ActionResult;
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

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
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    /**
     * 仙人肉体被动：踏水而行（水面奔跑） + 仙人体魄（迅捷与轻盈跳跃）。
     */
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof PlayerEntity player)) return;

        // 踏水而行：客户端与服务端同步生效，非潜行且未飞行时踩在水面上自动稳步托举奔行
        if (!player.isSneaking() && !player.getAbilities().flying) {
            BlockPos below = BlockPos.ofFloored(player.getX(), player.getY() - 0.15, player.getZ());
            BlockPos atFeet = BlockPos.ofFloored(player.getX(), player.getY() + 0.05, player.getZ());
            boolean waterBelow = world.getBlockState(below).isOf(Blocks.WATER);
            boolean waterAtFeet = world.getBlockState(atFeet).isOf(Blocks.WATER);
            if (waterBelow || waterAtFeet) {
                Vec3d vel = player.getVelocity();
                if (waterAtFeet) {
                    player.setVelocity(vel.x * 1.04, Math.max(0.14, vel.y), vel.z * 1.04);
                } else if (vel.y < 0.0) {
                    player.setVelocity(vel.x * 1.04, 0.0, vel.z * 1.04);
                    player.setOnGround(true);
                    player.fallDistance = 0.0f;
                }
                if (world.isClient() && player.getVelocity().horizontalLengthSquared() > 0.001 && world.getTime() % 2 == 0) {
                    world.addParticle(ParticleTypes.SPLASH,
                            player.getX() + (world.random.nextDouble() - 0.5) * 0.6,
                            player.getY() + 0.05,
                            player.getZ() + (world.random.nextDouble() - 0.5) * 0.6,
                            0, 0.06, 0);
                }
            }
        }

        if (!world.isClient() && world.getTime() % 20 == 0) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1, false, false, false));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 60, 0, false, false, false));
        }
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.getWorld().isClient()) {
            GungnirProtection.obliterate(target, attacker);
        }
        return true;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) {
            return ActionResult.FAIL;
        }
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getMaxUseTime(stack, user) - remainingUseTicks;

        if (world.isClient()) {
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
                if (user instanceof PlayerEntity p) {
                    p.getItemCooldownManager().set(this.getDefaultStack(), 30);
                }
                user.clearActiveItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayerEntity sp)) return;

        if (used == 20 || used == 40 || used == 60 || used == 80) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            sp.sendMessage(RainbowTextUtil.flowing("☯ 万宝归框 蓄力 (" + leftSec + "s) ☯", TAOIST_PALETTE, 1.4f, true, false), true);
        }

        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            sp.getItemCooldownManager().set(this.getDefaultStack(), 30);
            ServerWorld sw = sp.getServerWorld();
            NiangNiangRitualEntity.spawn(sw, sp, sp.getPos());
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.2f, 0.95f);
            sp.sendMessage(RainbowTextUtil.flowing("☯ 万宝归框 · 相位大碰撞 ☯", TAOIST_PALETTE, 1.65f, true, false), true);
        }
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return false;
        if (sp.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) return false;

        int used = getMaxUseTime(stack, user) - remainingUseTicks;
        if (used <= 15) {
            ServerWorld sw = sp.getServerWorld();
            if (sp.isSneaking()) {
                castPhaseSpark(sw, sp);
            } else {
                castPaopeiVolley(sw, sp);
            }
            sp.getItemCooldownManager().set(this.getDefaultStack(), 10);
        }
    
        return true;
    }

    /**
     * 「百兵宝貝 · 框阵齐射」：同时展开 6 种仙人宝貝（青龙刀/仙剑/混天环/画戟/长枪/玉锤），各自装入独立小相位框向前高速齐射！
     */
    private void castPaopeiVolley(ServerWorld world, ServerPlayerEntity sp) {
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        Vec3d worldUp = Math.abs(look.y) > 0.92 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d right = look.crossProduct(worldUp).normalize();
        Vec3d up = right.crossProduct(look).normalize();

        // 围绕玩家双袖两侧弧形展开 6 件不同形态的仙人宝貝
        int count = 6;
        for (int i = 0; i < count; i++) {
            double ang = ((i / (double) (count - 1)) - 0.5) * Math.PI * 0.85;
            double side = Math.sin(ang) * 2.4;
            double lift = Math.cos(ang) * 1.1 - 0.1;
            Vec3d spawnPos = sp.getEyePos()
                    .add(look.multiply(1.4))
                    .add(right.multiply(side))
                    .add(up.multiply(lift));

            // 微收束朝向准星前方 26 格交汇点
            Vec3d focusPoint = sp.getEyePos().add(look.multiply(26.0));
            Vec3d shotDir = focusPoint.subtract(spawnPos).normalize();
            NiangNiangPaopeiEntity.spawn(world, sp, spawnPos, shotDir, i);
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.2f, 1.2f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.5f, 1.35f);
        sp.sendMessage(RainbowTextUtil.flowing("☯ 百兵宝貝 · 框阵齐射 ☯", TAOIST_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「位相の火花 · 异相摩擦」：将互不相容的宝貝小相位强行碰撞摩擦，从目标四面八方刁钻角度凭空迸发相位冲突火花！
     */
    private void castPhaseSpark(ServerWorld world, ServerPlayerEntity sp) {
        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        double range = 48.0;

        Box searchBox = sp.getBoundingBox().expand(range);
        List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, searchBox, e -> {
            if (e == sp || !e.isAlive()) return false;
            Vec3d toTarget = e.getPos().add(0, e.getHeight() * 0.5, 0).subtract(eye);
            double dist = toTarget.length();
            if (dist > range || dist < 0.5) return false;
            return toTarget.normalize().dotProduct(look) > 0.45;
        });

        // 即使视野内无目标，也在准星前方 18 格凭空引爆相位冲突火花点
        if (targets.isEmpty()) {
            Vec3d p = eye.add(look.multiply(18.0));
            spawnSparkBurst(world, p);
        } else {
            for (LivingEntity target : targets) {
                Vec3d center = target.getPos().add(0, target.getHeight() * 0.5, 0);
                // 从四面八方 4 个刁钻方位凭空迸出火花汇聚打击
                for (int k = 0; k < 4; k++) {
                    double a = k * (Math.PI * 0.5) + world.random.nextDouble() * 0.5;
                    Vec3d sidePos = center.add(Math.cos(a) * 2.6, (k % 2 == 0 ? 1.1 : -0.4), Math.sin(a) * 2.6);
                    spawnSparkLine(world, sidePos, center);
                }
                spawnSparkBurst(world, center);

                if (GungnirProtection.hasGungnir(target)) {
                    // 还原新约 22 娘娘压制科隆尊：对完美魔神无法直接致死，但仍可造成剧烈位相震荡与击退！
                    Vec3d push = target.getPos().subtract(sp.getPos()).normalize().multiply(1.8);
                    target.addVelocity(push.x, 0.55, push.z);
                    target.velocityModified = true;
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 45, 0));
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 80, 1));
                    if (target instanceof ServerPlayerEntity tp) {
                        tp.sendMessage(RainbowTextUtil.flowing("☯ 相位冲突火花震荡 ☯", SPARK_PALETTE, 1.35f, true, false), true);
                    }
                } else {
                    GungnirProtection.obliterate(target, sp);
                }
            }
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.PLAYERS, 2.5f, 1.3f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.0f, 1.4f);
        sp.sendMessage(RainbowTextUtil.flowing("☯ 位相の火花 · 异相摩擦 ☯", SPARK_PALETTE, 1.55f, true, false), true);
    }

    private static void spawnSparkLine(ServerWorld world, Vec3d from, Vec3d to) {
        int steps = 8;
        for (int i = 0; i <= steps; i++) {
            double f = i / (double) steps;
            double x = from.x + (to.x - from.x) * f;
            double y = from.y + (to.y - from.y) * f;
            double z = from.z + (to.z - from.z) * f;
            world.spawnParticles(i % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME,
                    x, y, z, 2, 0.12, 0.12, 0.12, 0.04);
        }
    }

    private static void spawnSparkBurst(ServerWorld world, Vec3d p) {
        world.spawnParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 26, 0.9, 0.9, 0.9, 0.22);
        world.spawnParticles(ParticleTypes.WAX_ON, p.x, p.y, p.z, 18, 0.7, 0.7, 0.7, 0.14);
        world.spawnParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 16, 0.6, 0.6, 0.6, 0.12);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("娘娘 · 仙人宝貝", TAOIST_PALETTE, 1.5f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 尸解仙魔神 · 娘娘 ✦", 1.3f, true));
        tooltip.add(Text.literal("短按右键：百兵宝貝 | 潜行+右键：位相の火花").formatted(Formatting.GREEN));
        tooltip.add(Text.literal("长按右键 5 秒：万宝归框 · 相位大碰撞").formatted(Formatting.GOLD));
    }
}
