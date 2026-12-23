package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.BethlehemStarEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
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
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 十字教体系绝对顶点 —— 右方之火（Fiamma of the Right）「神圣之右 · 伯利恒之星」：
 * （不含纯天使级别，以右方之火本体与伯利恒之星为终极顶点）
 * - 短按右键 / [Z]：「神圣之右 · 第三只手」——无需弹道速度瞬间锁敌降下炽红巨手一击（220 真伤 + 8 格圣炎冲击，可破防半步魔神）；
 * - 潜行+右键 / [Shift+Z]：「救世圣盾 · 自动迎击」——10 秒圣盾守护并震飞 16 格内所有敌对目标；
 * - [N] 键大招 / 手持长按 2.5 秒：召唤终极顶点术式「伯利恒之星（Star of Bethlehem）」降临苍穹！
 */
public class FiammaHolyRightCoreItem extends Item {

    private static final int CHARGE_TICKS = 50; // 2.5 秒蓄力召唤伯利恒之星

    public FiammaHolyRightCoreItem(Settings settings) {
        super(settings);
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
            if (!user.isSneaking()) {
                user.setCurrentHand(hand);
            }
            return TypedActionResult.consume(stack);
        }
        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        if (sp.isSneaking()) {
            castHolyRightCounter(sp);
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
            sp.sendMessage(RainbowTextUtil.flowing("✟ 伯利恒之星 · 构筑中 ✟",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
        }
        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            castBethlehemStarUltimate(sp);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castThirdArmInstantStrike(sp);
        }
    }

    /**
     * [Z] / 短按：神圣之右 · 第三只手（无需速度的必中一击）。
     */
    public void castThirdArmInstantStrike(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 150f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_HOLY_RIGHT);

        // 搜索准星方向 48 格内最近的活体目标，若无则取射线落点
        LivingEntity locked = findLookTarget(sw, sp, 48.0);
        Vec3d targetPos = locked != null ? locked.getPos() : sp.raycast(40.0, 0.0f, false).getPos();

        MagicCastEffectEntity.spawn(sw, targetPos, sp.getYaw(), 4, MagicCastEffectEntity.COLOR_FIRE);
        sw.spawnParticles(ParticleTypes.FLAME, targetPos.x, targetPos.y + 2.5, targetPos.z, 120, 2.5, 4.0, 2.5, 0.16);
        sw.spawnParticles(ParticleTypes.END_ROD, targetPos.x, targetPos.y + 1.5, targetPos.z, 70, 2.2, 2.5, 2.2, 0.14);
        sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, targetPos.x, targetPos.y + 1.5, targetPos.z, 3, 1.5, 1.0, 1.5, 0);
        sw.playSound(null, targetPos.x, targetPos.y, targetPos.z, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 2.8f, 0.9f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_WITHER_SHOOT, SoundCategory.PLAYERS, 1.6f, 0.55f);

        Box box = new Box(targetPos.x - 8.0, targetPos.y - 4.0, targetPos.z - 8.0,
                targetPos.x + 8.0, targetPos.y + 7.0, targetPos.z + 8.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                float dmg = (living == locked) ? 220.0f : 120.0f;
                living.hurtTime = 0;
                living.setOnFireFor(10);
                if (living instanceof ServerPlayerEntity tp && HalfMagicGodHelper.isHalfMagicGod(tp)) {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    try {
                        tp.damage(sw.getDamageSources().outOfWorld(), dmg);
                    } finally {
                        HalfMagicGodHelper.endAaaPiercingDamage();
                    }
                } else {
                    living.damage(sw.getDamageSources().outOfWorld(), dmg);
                }
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 神圣之右 · 第三只手 ✟",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.5f, true, false), true);
        sp.getItemCooldownManager().set(this, 36);
    }

    /**
     * [Shift+Z] / 潜行+右键：神圣之右 · 妖精化 (Fairy Spell) 与救世圣盾。
     * 对非完美魔神具有特攻：使其持续衰弱并彻底剥离非完美魔神体质！
     */
    public void castHolyRightCounter(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 160f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_HOLY_RIGHT);

        sp.clearStatusEffects();
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 3));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 240, 4));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 300, 0));

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.spawnParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.2, sp.getZ(), 100, 5.0, 2.0, 5.0, 0.12);
        sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 70, 5.5, 2.0, 5.5, 0.12);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.4f, 0.9f);

        Box box = new Box(sp.getX() - 18, sp.getY() - 6, sp.getZ() - 18, sp.getX() + 18, sp.getY() + 8, sp.getZ() + 18);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.setOnFireFor(8);
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 180, 3));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 180, 2));
                if (living instanceof ServerPlayerEntity tp) {
                    HalfMagicGodHelper.applyFairySpellToHalfGod(tp);
                    if (HalfMagicGodHelper.isHalfMagicGod(tp)) {
                        HalfMagicGodHelper.beginAaaPiercingDamage();
                        try {
                            tp.damage(sw.getDamageSources().outOfWorld(), 95.0f);
                        } finally {
                            HalfMagicGodHelper.endAaaPiercingDamage();
                        }
                    } else {
                        tp.damage(sw.getDamageSources().outOfWorld(), 95.0f);
                    }
                } else {
                    living.damage(sw.getDamageSources().outOfWorld(), 95.0f);
                }
                Vec3d push = living.getPos().subtract(sp.getPos()).normalize().multiply(2.0);
                living.addVelocity(push.x, 0.8, push.z);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 神圣之右 · 妖精化 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 80);
    }

    /**
     * [N] 键大招 / 长按 2.5 秒：召唤十字教顶点术式「伯利恒之星（Star of Bethlehem）」！
     */
    public void castBethlehemStarUltimate(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        if (!PlayerMagicData.consumeMana(sp, 380f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_HOLY_RIGHT);

        // 以玩家脚下为圆心展开伯利恒之星仪式！
        BethlehemStarEntity.spawn(sw, sp, sp.getPos());
        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 4, MagicCastEffectEntity.COLOR_GOLD);

        sp.sendMessage(RainbowTextUtil.rainbow("✟ 伯利恒之星 ✟", 1.7f, true), true);
        sp.getItemCooldownManager().set(this, 180);
    }

    @Nullable
    private static LivingEntity findLookTarget(ServerWorld sw, ServerPlayerEntity sp, double range) {
        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        Box search = sp.getBoundingBox().stretch(look.multiply(range)).expand(5.0);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : sw.getOtherEntities(sp, search)) {
            if (e instanceof LivingEntity living && living.isAlive() && !GungnirProtection.hasGungnir(living)) {
                Vec3d to = living.getEyePos().subtract(eye);
                double dist = to.length();
                if (dist > range || dist < 0.5) continue;
                double dot = to.normalize().dotProduct(look);
                if (dot > 0.85) {
                    double score = dist * (1.15 - dot);
                    if (score < bestScore) {
                        bestScore = score;
                        best = living;
                    }
                }
            }
        }
        return best;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("右方之火 · 神圣之右「伯利恒之星」", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.flowing("✦ 十字教体系顶点 · 罗马正教神之右席最终形态 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Text.literal("短按 / [Z]：「第三只手」48 格无需速度瞬间锁敌必中一击 (220 真伤，耗魔 150)").formatted(Formatting.RED));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「妖精化 (Fairy Spell) & 救世圣盾」对非完美魔神特攻使其衰弱失格并展开圣盾 (耗魔 160)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("[N] 终极大招 / 手持长按 2.5s：召唤天体要塞「伯利恒之星」连环审判 + 42 格 550 真伤终局净化 (耗魔 380)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("※ 可装入「魔导核心匣」[K] 直接按 [Z]/[Shift+Z]/[N] 释放 | 可击杀半步魔神，对完美魔神无效").formatted(Formatting.GRAY));
    }
}
