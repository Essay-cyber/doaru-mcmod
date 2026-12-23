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
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 英国清教 · 必要恶教会 · 史提尔·马格努斯（Fortis931）符文核心：
 * 「猎杀魔女之王（Innocentius / 纯白之炎）」——3000℃ 符文火焰巨人！
 * - 右键 / [Z]：在视线落点刻下火焰符文阵，降下 3000℃ 纯白之炎巨人猛击（半径 7 格高额烈焰爆炸）；
 * - 潜行+右键 / [Shift+Z]：以自身为中心展开半径 9 格「符文火域」，灼烧敌群并赋予自身抗火。
 */
public class InnocentiusCoreItem extends Item {

    public InnocentiusCoreItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) return TypedActionResult.success(stack);

        ServerPlayerEntity sp = (ServerPlayerEntity) user;
        ServerWorld sw = (ServerWorld) world;

        if (sp.isSneaking()) {
            castRuneFireDomain(sp);
        } else {
            castInnocentiusStrike(sp);
        }
        return TypedActionResult.success(stack);
    }

    public void castInnocentiusStrike(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 75f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_INNOCENTIUS);

        HitResult hit = sp.raycast(28.0, 0.0f, false);
        Vec3d target = hit.getPos();

        MagicCastEffectEntity.spawn(sw, target, sp.getYaw(), 2, MagicCastEffectEntity.COLOR_FIRE);
        sw.spawnParticles(ParticleTypes.FLAME, target.x, target.y + 1.5, target.z, 120, 2.8, 3.5, 2.8, 0.14);
        sw.spawnParticles(ParticleTypes.LAVA, target.x, target.y + 1.0, target.z, 40, 2.2, 2.0, 2.2, 0.1);
        sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, target.x, target.y + 1.5, target.z, 2, 1.0, 1.0, 1.0, 0);
        sw.playSound(null, target.x, target.y, target.z, ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.2f, 0.85f);
        sw.playSound(null, target.x, target.y, target.z, SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 2.0f, 0.6f);

        Box box = new Box(target.x - 7.0, target.y - 4.0, target.z - 7.0, target.x + 7.0, target.y + 7.0, target.z + 7.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.setOnFireFor(10);
                living.damage(sw.getDamageSources().inFire(), 52.0f);
                living.addVelocity(0, 0.65, 0);
            }
        }
        sp.getItemCooldownManager().set(this, 36);
    }

    public void castRuneFireDomain(ServerPlayerEntity sp) {
        if (!PlayerMagicData.consumeMana(sp, 95f)) return;
        ServerWorld sw = sp.getServerWorld();
        PlayerMagicData.unlockChristianTier(sp, 2);
        PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_CH_INNOCENTIUS);

        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 240, 0));
        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_FIRE);
        sw.spawnParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 0.5, sp.getZ(), 160, 5.5, 1.2, 5.5, 0.08);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 2.2f, 0.8f);

        Box box = new Box(sp.getX() - 9.0, sp.getY() - 3.0, sp.getZ() - 9.0, sp.getX() + 9.0, sp.getY() + 5.0, sp.getZ() + 9.0);
        for (Entity e : sw.getOtherEntities(sp, box)) {
            if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                living.hurtTime = 0;
                living.setOnFireFor(12);
                living.damage(sw.getDamageSources().magic(), 44.0f);
                Vec3d push = living.getPos().subtract(sp.getPos()).normalize().multiply(1.4);
                living.addVelocity(push.x, 0.45, push.z);
            }
        }
        sp.sendMessage(RainbowTextUtil.flowing("✟ 猎杀魔女之王 · 符文火域 ✟",
                RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false), true);
        sp.getItemCooldownManager().set(this, 60);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("符文核心 · 猎杀魔女之王 (Innocentius)", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("英国清教 · 必要恶教会 · 史提尔·马格努斯 [Fortis931]").formatted(Formatting.RED));
        tooltip.add(Text.literal("右键 / [Z]：在落点召唤 3000℃ 纯白之炎巨人猛击 (耗魔 75)").formatted(Formatting.GOLD));
        tooltip.add(Text.literal("潜行+右键 / [Shift+Z]：展开 9 格符文火域并赋予自身抗火 (耗魔 95)").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("※ 可装入「魔导核心匣」[K] 快捷施放").formatted(Formatting.GRAY));
    }
}
