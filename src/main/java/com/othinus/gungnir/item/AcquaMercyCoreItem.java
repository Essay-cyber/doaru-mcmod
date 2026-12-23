package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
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
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 罗马正教暗部 · 神之右席「后方之水（Acqua of the Back）」核心：
 * 圣人与圣母双重资质，执掌「圣母的慈悲（惩罚缓和）」与水系大魔法！
 * - 右键 / [Z]：高压水龙卷冲击，24 格贯穿击飞并造成 82 点魔法伤害；
 * - 潜行+右键 / [Shift+Z]：「圣母的慈悲」——瞬间消除自身一切负面与圣人反噬、恢复满血，并剥离 14 格内敌人增益。
 */
public class AcquaMercyCoreItem extends Item {

    public AcquaMercyCoreItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return TypedActionResult.success(stack);
        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        if (sp.isSneaking()) {
            castMercyOfMary(sp);
        } else {
            castHydroTorrent(sp);
        }
        return TypedActionResult.success(stack);
    }

    public void castHydroTorrent(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 90f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_FROST);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 2.2f, 0.7f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.0f, 0.85f);

        Vec3d start = sp.getEyePos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();
        for (int i = 1; i <= 24; i++) {
            Vec3d p = start.add(dir.multiply(i));
            sw.spawnParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 12, 0.8, 0.8, 0.8, 0.12);
            sw.spawnParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 6, 0.6, 0.6, 0.6, 0.08);
            Box box = new Box(p.x - 2.2, p.y - 2.0, p.z - 2.2, p.x + 2.2, p.y + 2.0, p.z + 2.2);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    living.extinguish();
                    living.hurtTime = 0;
                    living.damage(sw.getDamageSources().magic(), 82.0f);
                    living.addVelocity(dir.x * 1.9, 0.75, dir.z * 1.9);
                }
            }
        }
        sp.getItemCooldownManager().set(this, 34);
    }

    public void castMercyOfMary(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 115f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        sp.clearStatusEffects();
        sp.extinguish();
        sp.setHealth(sp.getMaxHealth());
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 160, 2));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 2));

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_FROST);
        sw.spawnParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 1.2, sp.getZ(), 90, 3.0, 2.0, 3.0, 0.2);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.2f, 1.15f);

        Box box = new Box(sp.getX() - 14, sp.getY() - 5, sp.getZ() - 14, sp.getX() + 14, sp.getY() + 7, sp.getZ() + 14);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.clearStatusEffects();
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 2));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 1));
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 圣母的慈悲 ✟",
                RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 90);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神之右席 · 后方之水 (圣母的慈悲)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("罗马正教暗部 · 神之右席「后方之水 (Acqua)」").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("右键 / [Z]：高压水龙卷冲击，24 格贯穿击飞 (82 伤害，耗魔 90)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「圣母的慈悲」满血净化一切负面/圣人反噬并剥离敌方增益 (耗魔 115)").formatted(Formatting.GREEN));
        tooltip.add(Text.literal("※ 可装入「魔导核心匣」[K] | 升华伯利恒之星必备媒介").formatted(Formatting.GRAY));
    }
}
