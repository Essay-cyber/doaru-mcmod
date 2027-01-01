package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import com.othinus.gungnir.magic.TranscendentHelper;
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
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 蔷薇十字传说祖师 · CRC（克里斯蒂安·罗森克鲁兹）灵装 —— 「蔷薇黄金十字架 · 七墙之墓」：
 * 长达一米以上的纯 3D 立体黄金十字架缠绕鲜红蔷薇，仅次于完美魔神的顶级超绝者（仅限创造模式/指令，生存不可合成）：
 * - 被动：「七墙之墓」近乎无穷防御（免疫一切常规与低阶伤害，仅同等位阶强者与魔神可伤）；
 * - 短按 / [Z]：「无咏唱碳元素操作」零延迟全方位齐射膨胀钻石碳弹（近乎无穷伤害，秒杀非完美魔神）；
 * - 潜行+右键 / [Shift+Z]：「变革烧瓶 & 水蒸气」清除负面满血、8 秒薛定谔水蒸气隐匿并将周围攻击合成为无限光反击；
 * - [N] 终极大招 / 手持长按 2.5s：「假地狱相位 & 78 张塔罗无限光 (Ain Soph Aur)」展开研钵假地狱与 78 塔罗圆环！
 */
public class CrcRoseCrossItem extends Item {

    private static final int CHARGE_TICKS = 50;

    public CrcRoseCrossItem() {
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
            castTransformationAndSteam(sp);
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
            castFakeHellTarotUltimate(sp);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) return false;
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return false;
        int used = getUseDuration(stack, user) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castCarbonBarrage(sp);
        }
        return true;
    }

    /**
     * [Z] / 短按：无咏唱、无动作、无法捕捉的膨胀碳弹瞬杀！
     */
    public void castCarbonBarrage(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        ServerLevel sw = sp.serverLevel();

        Vec3 target = sp.pick(56.0, 0.0f, false).getLocation();
        // 无需魔法阵，极速暗金钻石碳弹炸裂粒子
        sw.sendParticles(ParticleTypes.CRIT, target.x, target.y + 1.2, target.z, 90, 4.5, 3.0, 4.5, 0.35);
        sw.sendParticles(ParticleTypes.END_ROD, target.x, target.y + 1.5, target.z, 65, 4.0, 3.0, 4.0, 0.2);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.6f, 0.45f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.0f, 1.45f);

        AABB box = new AABB(target.x - 10, target.y - 5, target.z - 10, target.x + 10, target.y + 7, target.z + 10);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✿ 碳元素操作 · 膨胀碳弹 ✿", RainbowTextUtil.GOD_GOLD_PALETTE, 1.5f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 22);
    }

    /**
     * [Shift+Z] / 潜行+右键：变革烧瓶 & 水蒸气（薛定谔隐匿 + Ain Soph Aur 合成反击）。
     */
    public void castTransformationAndSteam(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        ServerLevel sw = sp.serverLevel();

        sp.removeAllEffects();
        sp.setHealth(sp.getMaxHealth());
        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0));
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 3));

        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_GOLD);
        sw.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 140, 5.0, 2.5, 5.0, 0.08);
        sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 80, 5.0, 2.5, 5.0, 0.14);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 2.2f, 0.8f);

        AABB box = sp.getBoundingBox().inflate(22.0);
        for (Entity e : sw.getEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
            }
        }
        sp.displayClientMessage(RainbowTextUtil.flowing("✿ 变革 · 水蒸气 ✿", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.45f, true, false), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 45);
    }

    /**
     * [N] 终极大招 / 手持长按 2.5 秒：假地狱相位 & 78 张塔罗无限光 (Ain Soph Aur)！
     */
    public void castFakeHellTarotUltimate(ServerPlayer sp) {
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) return;
        ServerLevel sw = sp.serverLevel();

        Vec3 target = sp.pick(34.0, 0.0f, false).getLocation();
        RosicrucianDomainEntity.spawn(sw, sp, target, RosicrucianDomainEntity.MODE_CRC);

        sp.displayClientMessage(RainbowTextUtil.rainbow("✿ 假地狱 · 78张塔罗无限光 ✿", 1.7f, true), true);
        sp.getCooldowns().addCooldown(new ItemStack(this), 100);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("CRC · 蔷薇黄金十字架 (七墙之墓)", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.flowing("✿ 蔷薇十字 · 七墙之墓 ✿", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false));
        tooltip.add(Component.literal("短按 / [Z]：膨胀碳弹 | 潜行：变革烧瓶").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("[N] / 长按右键：假地狱 · 无限光").withStyle(ChatFormatting.RED));
    }
}
