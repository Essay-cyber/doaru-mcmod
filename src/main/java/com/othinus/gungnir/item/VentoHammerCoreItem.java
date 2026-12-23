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
import net.minecraft.entity.mob.HostileEntity;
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
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 罗马正教暗部 · 神之右席「前方之风（Vento of the Front）」核心：
 * - 右键 / [Z]：「空气钝器」——虚空具现铁丝巨槌砸击落点，造成 78 点重创与巨幅击飞；
 * - 潜行+右键 / [Shift+Z]：「天谴术式（天罚术式）」——夺取半径 28 格内所有敌意目标的意识（窒息/失明/缓慢 IV/虚弱 III/重创）。
 */
public class VentoHammerCoreItem extends Item {

    public VentoHammerCoreItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return TypedActionResult.success(stack);
        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        if (sp.isSneaking()) {
            castDivinePunishment(sp);
        } else {
            castAirHammer(sp);
        }
        return TypedActionResult.success(stack);
    }

    public void castAirHammer(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 95f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        HitResult hit = sp.raycast(26.0, 0.0f, false);
        Vec3d target = hit.getPos();

        MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 3, MagicCastEffectEntity.COLOR_THUNDER);
        sw.spawnParticles(ParticleTypes.CLOUD, target.x, target.y + 1.2, target.z, 65, 3.0, 2.0, 3.0, 0.25);
        sw.spawnParticles(ParticleTypes.SONIC_BOOM, target.x, target.y + 1.5, target.z, 2, 1.0, 0.5, 1.0, 0);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.PHASE_DESTROY, SoundCategory.PLAYERS, 2.4f, 0.85f);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.5f, 0.8f);

        Box box = new Box(target.x - 7.5, target.y - 4.0, target.z - 7.5, target.x + 7.5, target.y + 6.0, target.z + 7.5);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.damage(sw.getDamageSources().magic(), 78.0f);
                Vec3d push = living.getPos().subtract(target).normalize().multiply(2.0);
                living.addVelocity(push.x, 1.1, push.z);
            }
        }
        sp.getItemCooldownManager().set(this, 36);
    }

    public void castDivinePunishment(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 140f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 3);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_RIGHT_SEAT);

        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_COSMIC);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.6f, 0.6f);

        Box box = new Box(sp.getX() - 28, sp.getY() - 12, sp.getZ() - 28, sp.getX() + 28, sp.getY() + 16, sp.getZ() + 28);
        int affected = 0;
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                boolean hostile = (living instanceof HostileEntity)
                        || (living.getAttacker() == sp)
                        || (living instanceof PlayerEntity && living != sp);
                if (!hostile) continue;
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 140, 0));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 140, 4));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 140, 3));
                living.hurtTime = 0;
                living.damage(sw.getDamageSources().outOfWorld(), 64.0f);
                sw.spawnParticles(ParticleTypes.SMOKE, living.getX(), living.getY() + 1.2, living.getZ(), 18, 0.5, 0.8, 0.5, 0.05);
                affected++;
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 天谴术式 ✟",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.4f, true, false), true);
        sp.getItemCooldownManager().set(this, 80);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("神之右席 · 前方之风 (天罚核心)", RainbowTextUtil.PHASE_COSMIC_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("罗马正教暗部 · 神之右席「前方之风 (Vento)」").formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal("右键 / [Z]：召唤虚空「空气钝器」巨槌轰击落点 (78 伤害 + 强击飞，耗魔 95)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：「天谴术式」夺取 28 格内敌意目标意识并窒息压制 (耗魔 140)").formatted(Formatting.RED));
        tooltip.add(Text.literal("※ 可装入「魔导核心匣」[K] | 升华伯利恒之星必备媒介").formatted(Formatting.GRAY));
    }
}
