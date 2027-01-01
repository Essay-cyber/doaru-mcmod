package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.BethlehemStarEntity;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.HalfMagicGodHelper;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 十字教体系绝对顶点 —— 右方之火（Fiamma of the Right）「神圣之右 · 伯利恒之星」：
 * （不含纯天使级别，以右方之火本体与伯利恒之星为终极顶点）
 * - 短按右键 / [Z]：「神圣之右 · 第三只手」——无需弹道速度瞬间锁敌降下炽红巨手一击（220 真伤 + 8 格圣炎冲击，可破防半步魔神）；
 * - 潜行+右键 / [Shift+Z]：「救世圣盾 · 自动迎击」——10 秒圣盾守护并震飞 16 格内所有敌对目标；
 * - [N] 键大招 / 手持长按 2.5 秒：召唤终极顶点术式「伯利恒之星（Star of Bethlehem）」降临苍穹！
 */
public class FiammaHolyRightCoreItem extends Item {

    private static final int CHARGE_TICKS = 50; // 2.5 秒蓄力召唤伯利恒之星

    public FiammaHolyRightCoreItem(Properties settings) {
        super(settings);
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
            if (!user.isShiftKeyDown()) {
                user.startUsingItem(hand);
            }
            return InteractionResult.CONSUME;
        }
        ServerPlayer sp = (ServerPlayer) user;
        if (sp.isShiftKeyDown()) {
            castHolyRightCounter(sp);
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
            sp.displayClientMessage(RainbowTextUtil.flowing("✟ 伯利恒之星 · 构筑中 ✟",
                    RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
        }
        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            castBethlehemStarUltimate(sp);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castThirdArmInstantStrike(sp);
        }
        return true;
    }

    /**
     * [Z] / 短按：神圣之右 · 第三只手（无需速度的必中一击）。
     */
    public void castThirdArmInstantStrike(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 150f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_HOLY_RIGHT);

        // 搜索准星方向 48 格内最近的活体目标，若无则取射线落点
        LivingEntity locked = findLookTarget(sw, sp, 48.0);
        Vec3 targetPos = locked != null ? locked.position() : sp.pick(40.0, 0.0f, false).getLocation();

        MagicCastEffectEntity.spawn(sw, targetPos, sp.getYRot(), 4, MagicCastEffectEntity.COLOR_FIRE);
        sw.sendParticles(ParticleTypes.FLAME, targetPos.x, targetPos.y + 2.5, targetPos.z, 120, 2.5, 4.0, 2.5, 0.16);
        sw.sendParticles(ParticleTypes.END_ROD, targetPos.x, targetPos.y + 1.5, targetPos.z, 70, 2.2, 2.5, 2.2, 0.14);
        sw.sendParticles(ParticleTypes.EXPLOSION_EMITTER, targetPos.x, targetPos.y + 1.5, targetPos.z, 3, 1.5, 1.0, 1.5, 0);
        sw.playSound(null, targetPos.x, targetPos.y, targetPos.z, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 2.8f, 0.9f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.6f, 0.55f);

        AABB box = new AABB(targetPos.x - 8.0, targetPos.y - 4.0, targetPos.z - 8.0,
                targetPos.x + 8.0, targetPos.y + 7.0, targetPos.z + 8.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                float dmg = (living == locked) ? 220.0f : 120.0f;
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.igniteForSeconds(10);
                if (living instanceof ServerPlayer tp && HalfMagicGodHelper.isHalfMagicGod(tp)) {
                    HalfMagicGodHelper.beginAaaPiercingDamage();
                    try {
                        tp.hurtServer(sw, sw.damageSources().fellOutOfWorld(), dmg);
                    } finally {
                        HalfMagicGodHelper.endAaaPiercingDamage();
                    }
                } else {
                    living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), dmg);
                }
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 神圣之右 · 第三只手 ✟",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.5f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 36);
    }

    /**
     * [Shift+Z] / 潜行+右键：神圣之右 · 妖精化 (Fairy Spell) 与救世圣盾。
     * 对非完美魔神具有特攻：使其持续衰弱并彻底剥离非完美魔神体质！
     */
    public void castHolyRightCounter(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 160f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_HOLY_RIGHT);

        sp.removeAllEffects();
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 3));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 4));
        sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.2, sp.getZ(), 100, 5.0, 2.0, 5.0, 0.12);
        sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 70, 5.5, 2.0, 5.5, 0.12);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.4f, 0.9f);

        AABB box = new AABB(sp.getX() - 18, sp.getY() - 6, sp.getZ() - 18, sp.getX() + 18, sp.getY() + 8, sp.getZ() + 18);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.invulnerableTime = 0;
                living.igniteForSeconds(8);
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 180, 3));
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 180, 2));
                if (living instanceof ServerPlayer tp) {
                    HalfMagicGodHelper.applyFairySpellToHalfGod(tp);
                    if (HalfMagicGodHelper.isHalfMagicGod(tp)) {
                        HalfMagicGodHelper.beginAaaPiercingDamage();
                        try {
                            tp.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 95.0f);
                        } finally {
                            HalfMagicGodHelper.endAaaPiercingDamage();
                        }
                    } else {
                        tp.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 95.0f);
                    }
                } else {
                    living.hurtServer(sw, sw.damageSources().fellOutOfWorld(), 95.0f);
                }
                Vec3 push = living.position().subtract(sp.position()).normalize().scale(2.0);
                living.push(push.x, 0.8, push.z);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✟ 神圣之右 · 妖精化 ✟",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 80);
    }

    /**
     * [N] 键大招 / 长按 2.5 秒：召唤十字教顶点术式「伯利恒之星（Star of Bethlehem）」！
     */
    public void castBethlehemStarUltimate(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 380f)) return;
        ServerLevel sw = sp.serverLevel();
        PlayerMagicData.unlockChristianTier(sp, 4);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_HOLY_RIGHT);

        // 以玩家脚下为圆心展开伯利恒之星仪式！
        BethlehemStarEntity.spawn(sw, sp, sp.position());
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 4, MagicCastEffectEntity.COLOR_GOLD);

        sp.displayClientMessage(RainbowTextUtil.rainbow("✟ 伯利恒之星 ✟", 1.7f, true), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 180);
    }

    @Nullable
    private static LivingEntity findLookTarget(ServerLevel sw, ServerPlayer sp, double range) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getViewVector(1.0f).normalize();
        AABB search = sp.getBoundingBox().expandTowards(look.scale(range)).inflate(5.0);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : sw.getEntities(sp, search)) {
            if (e instanceof LivingEntity living && living.isAlive() && !GungnirProtection.hasGungnir(living)) {
                Vec3 to = living.getEyePosition().subtract(eye);
                double dist = to.length();
                if (dist > range || dist < 0.5) continue;
                double dot = to.normalize().dot(look);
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
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("右方之火 · 神圣之右「伯利恒之星」", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.flowing("✦ 神之右席 · 右方之火 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Component.literal("短按 / [Z]：第三只手 | 潜行：妖精化 · 救世圣盾").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("[N] / 长按右键：伯利恒之星").withStyle(ChatFormatting.GOLD));
    }
}
