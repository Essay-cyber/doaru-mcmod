package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.BigBangBombEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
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
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 黄金黎明双顶点之一（10°=1□ 至圣者，人类最强魔术师）：
 * 亚雷斯塔·克劳利 [Beast666 / Perdurabo] —— 「冲击之杖 (Blasting Rod)」
 * - 精致纯 3D 黑色刻金符文魔杖建模！
 * - 短按 / [Z]：「冲击之杖 · 精神爆破 ×10」——将敌人认知中的威力放大十倍，在 42 格落点引爆 240 点穿透真伤（可破半步魔神）；
 * - 潜行+右键 / [Shift+Z]：「十亿可能性折射」——瞬间闪避脱离 14 格并在原地留影爆破 130 真伤 + 5 秒隐身抗性；
 * - [N] 终极大招 / 手持长按 2.5 秒：顶点术式「十倍宇宙大爆炸 (Big Bang Bomb ×10)」奇点坍缩→十倍增幅→超新星毁灭！
 */
public class BlastingRodItem extends Item {

    private static final int CHARGE_TICKS = 50; // 2.5 秒

    public BlastingRodItem() {
        super(new Settings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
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
        if (world.isClient()) {
            if (!user.isSneaking()) user.setCurrentHand(hand);
            return TypedActionResult.consume(stack);
        }
        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        if (sp.isSneaking()) {
            castPossibilityShift(sp);
            return TypedActionResult.success(stack);
        }
        sp.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayerEntity sp)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used == 10) {
            sp.sendMessage(RainbowTextUtil.flowing("✡ 十倍宇宙大爆炸 · 蓄力中 ✡",
                    RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        }
        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            castBigBangX10Ultimate(sp);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castTenfoldMentalBlast(sp);
        }
    }

    /**
     * [Z] / 短按：冲击之杖 · 精神爆破 ×10。
     */
    public void castTenfoldMentalBlast(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 145f)) return;

        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLASTING_ROD);

        Vec3d target = sp.raycast(42.0, 0.0f, false).getPos();
        MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 3, MagicCastEffectEntity.COLOR_COSMIC);
        sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.5, target.z, 3, 2.0, 1.5, 2.0, 0);
        sw.spawnParticles(ParticleTypes.REVERSE_PORTAL, target.x, target.y + 1.5, target.z, 90, 4.0, 3.0, 4.0, 0.25);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 2.8f, 1.05f);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 2.4f, 0.65f);

        Box box = new Box(target.x - 9.0, target.y - 5.0, target.z - 9.0, target.x + 9.0, target.y + 7.0, target.z + 9.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                MathersGrimoireItem.dealApexDamage(sw, living, 240.0f);
                Vec3d push = living.getPos().subtract(target).normalize().multiply(2.2);
                living.addVelocity(push.x, 0.9, push.z);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✡ 冲击之杖 · 精神爆破 ×10 ✡",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.45f, true, false), true);
        sp.getItemCooldownManager().set(this, 34);
    }

    /**
     * [Shift+Z] / 潜行+右键：十亿可能性折射（瞬移脱离 + 原地残影爆破）。
     */
    public void castPossibilityShift(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 130f)) return;

        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLASTING_ROD);

        Vec3d origin = sp.getPos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        Vec3d dest = origin;
        for (int i = 1; i <= 14; i++) {
            Vec3d p = origin.add(dir.multiply(i));
            if (sw.getBlockState(BlockPos.ofFloored(p.x, p.y + 1.0, p.z)).isSolid()) break;
            dest = p;
        }

        // 原地留影爆破
        MagicCastEffectEntity.spawn(sw, origin, sp.getYaw(), 2, MagicCastEffectEntity.COLOR_COSMIC);
        sw.spawnParticles(ParticleTypes.END_ROD, origin.x, origin.y + 1.0, origin.z, 70, 3.0, 2.0, 3.0, 0.16);
        sw.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 2.0f, 0.7f);

        Box box = new Box(origin.x - 14, origin.y - 5, origin.z - 14, origin.x + 14, origin.y + 7, origin.z + 14);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                MathersGrimoireItem.dealApexDamage(sw, living, 130.0f);
            }
        }

        sp.teleport(sw, dest.x, dest.y, dest.z, sp.getYaw(), sp.getPitch());
        sp.clearStatusEffects();
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 100, 0));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 3));
        sp.sendMessage(RainbowTextUtil.flowing("✡ 十亿可能性折射 ✡",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.35f, true, false), true);
        sp.getItemCooldownManager().set(this, 60);
    }

    /**
     * [N] 终极大招 / 手持长按 2.5 秒：顶点术式「十倍宇宙大爆炸 (Big Bang Bomb ×10)」！
     */
    public void castBigBangX10Ultimate(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 380f)) return;

        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockGoldenTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BLASTING_ROD);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_GD_BIG_BANG);

        Vec3d target = sp.raycast(26.0, 0.0f, false).getPos();
        BigBangBombEntity.spawn(sw, sp, target);

        sp.sendMessage(RainbowTextUtil.rainbow("✡ 十倍宇宙大爆炸 ✡", 1.7f, true), true);
        sp.getItemCooldownManager().set(this, 180);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("亚雷斯塔 · 冲击之杖 (Blasting Rod)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.55f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.flowing("✡ 黄金黎明双顶点 (10°=1□ 至圣者) · 亚雷斯塔 [Beast666] ✡", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Text.literal("短按 / [Z]：「精神爆破 ×10」42 格落点十倍认知增幅爆破 (240 真伤，耗魔 145)").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「十亿可能性折射」瞬移 14 格 + 原地残影 130 真伤 + 隐身抗性 (耗魔 130)").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("[N] 终极大招 / 长按 2.5s：顶点术式「十倍宇宙大爆炸」奇点坍缩→十倍膨胀超新星 (44格 620 真伤，耗魔 380)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("※ 与马瑟斯四象秘仪同位阶 | 可装入「魔导核心匣」[K] | 可击杀半步魔神").formatted(Formatting.GRAY));
    }
}
