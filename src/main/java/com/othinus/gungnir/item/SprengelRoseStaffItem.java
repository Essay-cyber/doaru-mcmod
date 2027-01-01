package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.TranscendentHelper;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.phys.Vec3;

/**
 * 蔷薇十字 · 安娜·施普伦格尔（Anna Sprengel）灵装 —— 「幻灭致死 · 蔷薇十字纹章」：
 * 位阶相当于黄金黎明创始者马瑟斯的异常超绝者（仅限创造模式/指令，生存不可合成）。
 * - 短按 / [Z]：「构造杀手 (Structure Breaker)」五道无视物质空间斩击（38 格，230 同阶穿透真伤）；
 * - 潜行+右键 / [Shift+Z]：「重力杀手 & 黑之卵隐身」操纵重力碾压甩飞敌群，并以「黑之卵」扰乱五感隐蔽自身、满血净化；
 * - [N] 终极大招 / 手持长按 2.5s：「幻灭致死」无需咏唱与魔法阵，凭空燃起染黑抹消空间的太古烈焰（36 格 560 同阶穿透真伤）。
 */
public class SprengelRoseStaffItem extends Item {

    private static final int CHARGE_TICKS = 50;

    public SprengelRoseStaffItem() {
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
            castGravityAndCoin(sp);
            return InteractionResult.SUCCESS;
        }
        sp.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayer sp)) return;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used >= CHARGE_TICKS) {
            sp.stopUsingItem();
            castMortalDisillusion(sp);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castStructureBreaker(sp);
        }
        return true;
    }

    public void castStructureBreaker(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 120f)) return;
        ServerLevel sw = sp.serverLevel();

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_FIRE);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.4f, 0.5f);

        Vec3 eye = sp.getEyePosition();
        Vec3 dir = sp.getViewVector(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 38; i++) {
            Vec3 p = eye.add(dir.scale(i));
            if (i % 3 == 0) {
                sw.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 2, 0.7, 0.5, 0.7, 0);
                sw.sendParticles(ParticleTypes.CRIMSON_SPORE, p.x, p.y, p.z, 5, 0.4, 0.4, 0.4, 0.04);
            }
            AABB box = new AABB(p.x - 2.2, p.y - 2.0, p.z - 2.2, p.x + 2.2, p.y + 2.0, p.z + 2.2);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    TranscendentHelper.dealTranscendentDamage(sw, sp, living, 230.0f);
                }
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✿ 构造杀手 ✿", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 28);
    }

    public void castGravityAndCoin(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 130f)) return;
        ServerLevel sw = sp.serverLevel();

        sp.removeAllEffects();
        sp.setHealth(sp.getMaxHealth());
        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 3));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 3));

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_COSMIC);
        sw.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 1.5, 1.2, 1.5, 0.05);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 2.2f, 1.1f);

        AABB box = sp.getBoundingBox().inflate(16.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, 145.0f);
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                Vec3 out = living.position().subtract(sp.position()).normalize().scale(2.4);
                living.push(out.x, 1.15, out.z);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✿ 重力杀手 · 黑之卵 ✿", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 60);
    }

    public void castMortalDisillusion(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        if (!PlayerMagicData.consumeMana(sp, 320f)) return;
        ServerLevel sw = sp.serverLevel();

        Vec3 target = sp.pick(36.0, 0.0f, false).getLocation();
        // 幻灭致死：无需魔法阵，凭空绽放染黑空间的太古红黑烈焰！
        sw.sendParticles(ParticleTypes.LARGE_SMOKE, target.x, target.y + 3.0, target.z, 220, 12.0, 6.0, 12.0, 0.12);
        sw.sendParticles(ParticleTypes.FLAME, target.x, target.y + 2.0, target.z, 240, 12.0, 5.0, 12.0, 0.22);
        sw.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.x, target.y + 2.5, target.z, 120, 10.0, 4.0, 10.0, 0.16);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundSource.PLAYERS, 3.8f, 0.75f);

        AABB box = new AABB(target.x - 36, target.y - 14, target.z - 36, target.x + 36, target.y + 22, target.z + 36);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                if (living.distanceToSqr(target) > 36.0 * 36.0) continue;
                living.igniteForSeconds(14);
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, 560.0f);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.rainbow("✿ 幻灭致死 ✿", 1.6f, true), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 140);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("安娜·施普伦格尔 · 幻灭致死", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.45f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Component.literal("✿ 蔷薇十字 · 安娜·施普伦格尔 ✿").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("短按 / [Z]：构造杀手 | 潜行：重力杀手 · 黑之卵").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("[N] / 长按右键：幻灭致死").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
