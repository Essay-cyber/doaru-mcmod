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

import java.util.List;

/**
 * 罗马正教 / 英国清教 · 雅妮丝部队灵装「莲花杖（Lotus Wand）」：
 * 象征第五元素「以太」的银制仪式灵装，是十字教体系的入门核心装备。
 * - 右键：释放「以太波动冲击」，沿准星 20 格穿透造成魔法伤害并击退敌人；
 * - 潜行+右键：发动「净化祈祷」，清除自身负面效果并恢复 6 点生命。
 */
public class LotusWandItem extends Item {

    public LotusWandItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return TypedActionResult.success(stack);

        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        ServerWorld sw = (ServerWorld) world;

        if (sp.isSneaking()) {
            if (!PlayerMagicData.consumeMana(sp, 35f)) return TypedActionResult.fail(stack);
            PlayerMagicData.unlockChristianTier(sp, 1);
            PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_LOTUS);
            sp.clearStatusEffects();
            sp.heal(6.0f);
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0));
            MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 1, MagicCastEffectEntity.COLOR_GOLD);
            sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 28, 0.8, 1.0, 0.8, 0.06);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.4f, 1.15f);
            sp.getItemCooldownManager().set(this, 35);
            return TypedActionResult.success(stack);
        }

        if (!PlayerMagicData.consumeMana(sp, 25f)) return TypedActionResult.fail(stack);
        PlayerMagicData.unlockChristianTier(sp, 1);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_LOTUS);

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 1, MagicCastEffectEntity.COLOR_GOLD);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 1.6f, 1.15f);

        Vec3d start = sp.getEyePos();
        Vec3d dir = sp.getRotationVec(1.0f).normalize();
        for (int i = 1; i <= 20; i++) {
            Vec3d p = start.add(dir.multiply(i));
            sw.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.02);
            Box box = new Box(p.x - 1.3, p.y - 1.3, p.z - 1.3, p.x + 1.3, p.y + 1.3, p.z + 1.3);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.hurtTime = 0;
                    living.damage(sw.getDamageSources().magic(), 18.0f);
                    living.addVelocity(dir.x * 1.1, 0.35, dir.z * 1.1);
                }
            }
        }
        sp.getItemCooldownManager().set(this, 18);
        return TypedActionResult.success(stack);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("莲花杖 · 以太灵装 (Lotus Wand)", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("罗马正教 / 英国清教 · 雅妮丝部队制式灵装").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("右键：发射 20 格以太圣光冲击波 (耗魔 25)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("潜行+右键：净化祈祷，驱散负面并回复生命 (耗魔 35)").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("※ 十字教体系入门道具，解锁「莲花杖·以太冲击」术式").formatted(Formatting.GRAY));
    }
}
