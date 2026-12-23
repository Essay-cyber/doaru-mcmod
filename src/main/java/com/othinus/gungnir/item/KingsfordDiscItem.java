package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.RosicrucianDomainEntity;
import com.othinus.gungnir.magic.TranscendentHelper;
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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 蔷薇十字 · 魔法之母「安娜·金斯福德 (Anna Kingsford)」灵装 —— 「始祖之印 · 唱歌的圆盘」：
 * 仅次于完美魔神的顶级超绝者（仅限创造模式/指令，生存不可合成）：
 * - 被动：近乎无穷的防御（免疫一切常规与低阶伤害，仅同等位阶强者与魔神可伤）；
 * - 短按 / [Z]：「直线 & 占星术水象散弹」划出世界分割直线并齐射水象星座高压星流（近乎无穷伤害，秒杀非完美魔神）；
 * - 潜行+右键 / [Shift+Z]：「四大元素吞噬 & 偏移」剥夺 24 格空间活力令敌人窒息寂灭，同时恢复自身全状态；
 * - [N] 终极大招 / 手持长按 2.5s：「唱歌的圆盘 (Soror, Kingsford, 1888)」大宇宙行星圆盘封缄与近乎无穷裁决！
 */
public class KingsfordDiscItem extends Item {

    private static final int CHARGE_TICKS = 50;

    public KingsfordDiscItem() {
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
            castFourElementsDevour(sp);
            return TypedActionResult.success(stack);
        }
        sp.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(user instanceof ServerPlayerEntity sp)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used >= CHARGE_TICKS) {
            sp.clearActiveItem();
            castSingingDiscUltimate(sp);
        }
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) return;
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        int used = getMaxUseTime(stack) - remainingUseTicks;
        if (used < CHARGE_TICKS) {
            castStraightLineAstrology(sp);
        }
    }

    public void castStraightLineAstrology(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        ServerWorld sw = sp.getServerWorld();

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 2.4f, 1.35f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.0f, 1.3f);

        Vec3d eye = sp.getEyePos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 48; i++) {
            Vec3d p = eye.add(dir.multiply(i));
            sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 3, 0.25, 0.25, 0.25, 0.02);
            if (i % 2 == 0) sw.spawnParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 6, 0.5, 0.5, 0.5, 0.1);
            Box box = new Box(p.x - 2.6, p.y - 2.4, p.z - 2.6, p.x + 2.6, p.y + 2.4, p.z + 2.6);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
                }
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✿ 直线 · 水象占星术 ✿", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.45f, true, false), true);
        sp.getItemCooldownManager().set(this, 24);
    }

    public void castFourElementsDevour(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        ServerWorld sw = sp.getServerWorld();

        sp.clearStatusEffects();
        sp.setHealth(sp.getMaxHealth());
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 2));

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_GOLD);
        sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.5, sp.getZ(), 120, 8.0, 3.0, 8.0, 0.15);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.6f, 0.9f);

        Box box = sp.getBoundingBox().expand(24.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                TranscendentHelper.dealTranscendentDamage(sw, sp, living, TranscendentHelper.NEAR_INFINITE_DAMAGE);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✿ 四大元素吞噬 · 偏移 ✿", RainbowTextUtil.GOD_GOLD_PALETTE, 1.45f, true, false), true);
        sp.getItemCooldownManager().set(this, 45);
    }

    public void castSingingDiscUltimate(ServerPlayerEntity sp) {
        if (sp.getItemCooldownManager().isCoolingDown(this)) return;
        ServerWorld sw = sp.getServerWorld();

        Vec3d target = sp.raycast(32.0, 0.0f, false).getPos();
        RosicrucianDomainEntity.spawn(sw, sp, target, RosicrucianDomainEntity.MODE_KINGSFORD);

        sp.sendMessage(RainbowTextUtil.rainbow("✿ 唱歌的圆盘 · Soror, Kingsford, 1888 ✿", 1.65f, true), true);
        sp.getItemCooldownManager().set(this, 100);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("安娜·金斯福德 · 唱歌的圆盘", RainbowTextUtil.GOD_GOLD_PALETTE, 1.55f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.flowing("✿ 魔法之母 · 仅次于完美魔神的顶级超绝者 ✿", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false));
        tooltip.add(Text.literal("被动：近乎无穷的防御（仅同等位阶强者与魔神可伤）").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("短按 / [Z]：「直线 & 水象占星术」近乎无穷伤害穿透一切非完美魔神").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「四大元素吞噬 & 偏移」剥夺 24 格空间活力").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("[N] 大招 / 长按 2.5s：「唱歌的圆盘」大宇宙行星封缄与近乎无穷裁决").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal("※ 仅限创造模式/指令获取，生存不可合成 | 可装入「魔导核心匣」[K]").formatted(Formatting.GRAY));
    }
}
