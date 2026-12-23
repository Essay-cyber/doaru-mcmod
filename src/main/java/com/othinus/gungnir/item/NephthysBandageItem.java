package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.NephthysRitualEntity;
import com.othinus.gungnir.entity.NephthysWaterBladeEntity;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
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
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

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
        super(new Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    /**
     * 常驻白绷带被动：防内外劣化腐败、宇宙真空生存防护。
     */
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient() || !(entity instanceof PlayerEntity player)) return;
        if (world.getTime() % 10 != 0) return;

        // 清除一切负面状态（防劣化/腐败/毒/凋零/缓降等）
        List<StatusEffect> harmful = new ArrayList<>();
        for (StatusEffectInstance inst : player.getStatusEffects()) {
            if (!inst.getEffectType().isBeneficial()) {
                harmful.add(inst.getEffectType());
            }
        }
        for (StatusEffect eff : harmful) {
            player.removeStatusEffect(eff);
        }

        // 宇宙真空级防护：满氧气、清除着火与冰冻、维持饱食度
        if (player.getAir() < player.getMaxAir()) {
            player.setAir(player.getMaxAir());
        }
        if (player.isOnFire()) {
            player.extinguish();
        }
        if (player.getFrozenTicks() > 0) {
            player.setFrozenTicks(0);
        }
        if (player.getHungerManager().getFoodLevel() < 20) {
            player.getHungerManager().setFoodLevel(20);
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
    public int getMaxUseTime(ItemStack stack) {
        return 72000;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int used = getMaxUseTime(stack) - remainingUseTicks;

        if (world.isClient()) {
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
                if (user instanceof PlayerEntity p) {
                    p.getItemCooldownManager().set(this, 30);
                }
                user.clearActiveItem();
            }
            return;
        }

        if (!(user instanceof ServerPlayerEntity sp)) return;

        if (used == 20 || used == 40 || used == 60 || used == 80) {
            int leftSec = (CHARGE_TICKS - used) / 20;
            sp.sendMessage(RainbowTextUtil.flowing("◈ 泣女终焉 蓄力 (" + leftSec + "s) ◈", NEPHTHYS_PALETTE, 1.4f, true, false), true);
        }

        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            sp.getItemCooldownManager().set(this, 30);
            ServerWorld sw = sp.getServerWorld();
            boolean faceWet = isFaceWet(sw, sp);
            NephthysRitualEntity.spawn(sw, sp, sp.getPos(), !faceWet);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 3.0f, 0.9f);
            sp.sendMessage(RainbowTextUtil.flowing(
                    faceWet ? "◈ 尼罗河大潮 · 万千殉葬者 ◈" : "◈ 泣女终焉 · 尼罗河大潮与伝播の涙 ◈",
                    NEPHTHYS_PALETTE, 1.6f, true, false), true);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;

        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used <= 15) {
            ServerWorld sw = sp.getServerWorld();
            if (sp.isSneaking()) {
                castPropagationTears(sw, sp);
            } else {
                castWaterBlade(sw, sp);
            }
            sp.getItemCooldownManager().set(this, 10);
        }
    }

    /**
     * 判断奈芙蒂斯的脸是否被打湿（淋雨或浸水）。
     * 原著唯一明确战术弱点：脸被打湿、泪水与外界水分无法区分时，涙の術式发动失败！
     */
    public static boolean isFaceWet(ServerWorld world, LivingEntity user) {
        if (user.isSubmergedInWater() || user.isTouchingWater()) {
            return true;
        }
        BlockPos eyePos = BlockPos.ofFloored(user.getX(), user.getEyeY(), user.getZ());
        return world.hasRain(eyePos);
    }

    /**
     * 「水の刃」：抽取周围一切水分，向前挥出尼罗河无防御巨型水刃。
     */
    private void castWaterBlade(ServerWorld world, ServerPlayerEntity sp) {
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        Vec3d spawnPos = sp.getEyePos().add(look.multiply(1.8));
        NephthysWaterBladeEntity.spawn(world, sp, spawnPos, look);

        // 蓄水瞬间从周围 10 格生物抽干水分（脱水压制）
        Box drainBox = sp.getBoundingBox().expand(10.0);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, drainBox,
                e -> e != sp && e.isAlive() && !GungnirProtection.hasGungnir(e))) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2));
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 2));
            world.spawnParticles(ParticleTypes.FALLING_WATER,
                    target.getX(), target.getY() + target.getHeight() * 0.6, target.getZ(),
                    14, 0.4, 0.5, 0.4, 0.08);
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.2f, 1.15f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 1.6f, 0.7f);
        sp.sendMessage(RainbowTextUtil.flowing("◈ 水の刃 · 尼罗河裁断 ◈", NEPHTHYS_PALETTE, 1.45f, true, false), true);
    }

    /**
     * 「涙の術式 · 伝播の涙」：强制精神共鸣，令目标魔力超载自灭；对完美魔神亦可施加精神干涉震荡。
     */
    private void castPropagationTears(ServerWorld world, ServerPlayerEntity sp) {
        if (isFaceWet(world, sp)) {
            world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.PLAYERS, 1.0f, 1.4f);
            sp.sendMessage(Text.literal("✦ 泪水被雨水/水流遮蔽，涙の術式失效 ✦").formatted(Formatting.GRAY), true);
            return;
        }

        double radius = 36.0;
        Box box = sp.getBoundingBox().expand(radius);
        // 泣女泪光共鸣环特效
        for (int i = 0; i < 64; i++) {
            double a = (i / 64.0) * Math.PI * 2.0;
            world.spawnParticles(ParticleTypes.GLOW,
                    sp.getX() + Math.cos(a) * 3.5, sp.getEyeY(), sp.getZ() + Math.sin(a) * 3.5,
                    1, 0, 0.04, 0, 0.02);
            world.spawnParticles(ParticleTypes.FALLING_WATER,
                    sp.getX() + Math.cos(a) * 5.0, sp.getEyeY() + 0.5, sp.getZ() + Math.sin(a) * 5.0,
                    1, 0, -0.05, 0, 0.02);
        }

        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, box,
                e -> e != sp && e.isAlive())) {
            // 仅对视野未完全阻隔的目标触发精神共鸣
            if (!sp.canSee(target)) continue;

            world.spawnParticles(ParticleTypes.END_ROD,
                    target.getX(), target.getY() + target.getHeight() * 0.8, target.getZ(),
                    18, 0.45, 0.55, 0.45, 0.08);
            world.spawnParticles(ParticleTypes.FALLING_WATER,
                    target.getX(), target.getEyeY(), target.getZ(),
                    12, 0.25, 0.25, 0.25, 0.04);

            if (GungnirProtection.hasGungnir(target)) {
                // 对完美魔神无法致死，但原著明确设定“精神干涉级别高到对魔神也有效”！
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 1));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 50, 0));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1));
                if (target instanceof ServerPlayerEntity tp) {
                    tp.sendMessage(RainbowTextUtil.flowing("◈ 泪之共鸣震荡 ◈", TEAR_PALETTE, 1.3f, true, false), true);
                }
            } else {
                // 非完美魔神：伝播の涙——魔力超载越界、自灭崩溃！
                GungnirProtection.obliterate(target, sp);
            }
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.0f, 1.35f);
        sp.sendMessage(RainbowTextUtil.flowing("◈ 涙の術式 · 伝播の涙 ◈", TEAR_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("奈芙蒂斯 · 泣女裹布", NEPHTHYS_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 埃及神话 · 真·格雷姆林集合体魔神奈芙蒂斯 ✦", 1.35f, true));
        tooltip.add(Text.literal("被动：完美魔神（绝对防御、免疫指令与虚空、无限魔力与创造飞行）").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("常驻防具【包帯】：防内外劣化腐败，清除负面状态、宇宙真空亦可生存").formatted(Formatting.WHITE));
        tooltip.add(Text.literal("左键：无穷大绝对抹杀（可击杀创造模式玩家，对完美魔神无效）").formatted(Formatting.RED));
        tooltip.add(Text.literal("短按右键：【水の刃】抽干周围水分，挥出 48 格尼罗河无防御巨型水刃").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("潜行+右键：【伝播の涙】强制精神共鸣令敌自灭，对魔神精神亦有效（淋雨/浸水时失效）").formatted(Formatting.GREEN));
        tooltip.add(Text.literal("长按右键 5 秒：【泣女终焉】古埃及倒金字塔大阵、螺旋圣绷带与尼罗河大潮").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("※ 仅限创造模式/指令获取，生存不可获得").formatted(Formatting.GRAY));
    }
}
