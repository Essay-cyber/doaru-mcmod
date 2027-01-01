package com.othinus.gungnir.item;
import net.minecraft.world.InteractionResult;

import com.othinus.gungnir.ModSounds;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * 娘娘配套道教灵装 —— 「尸解仙 · 镇额黄符」：
 * - 右键（非潜行）：「时滞仙符」—— 凝滞周围 28 格内的敌对生物与飞行投射物时间；
 * - 潜行 + 右键：「生死简牍 · 尸解还魂」—— 改写生死软件，治愈自身与友方并直接超度湮灭范围内亡灵生物！
 */
public class TaoistTalismanHatItem extends Item {

    public static final int[] TALISMAN_PALETTE = {0xFFE066, 0xFF5252, 0x2EE59D, 0xFFF3B0};

    public TaoistTalismanHatItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemProperties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide() || !(user instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (sp.getCooldowns().isOnCooldown(new ItemStack(this))) {
            return InteractionResult.FAIL;
        }

        ServerLevel sw = sp.serverLevel();
        if (sp.isShiftKeyDown()) {
            castLifeDeathRewrite(sw, sp);
            sp.getCooldowns().addCooldown(new ItemStack(this), 60);
        } else {
            castTimeSlowTalisman(sw, sp);
            sp.getCooldowns().addCooldown(new ItemStack(this), 50);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * 「时滞仙符」：让自身以外半径 28 格内的敌对生物与投射物时间极度减速凝滞！
     */
    private void castTimeSlowTalisman(ServerLevel world, ServerPlayer sp) {
        double radius = 28.0;
        AABB box = sp.getBoundingBox().inflate(radius);

        // 环绕金色道符粒子环
        for (int i = 0; i < 64; i++) {
            double a = i * (Math.PI * 2.0 / 64.0);
            world.sendParticles(ParticleTypes.WAX_ON,
                    sp.getX() + Math.cos(a) * 4.5, sp.getY() + 1.2, sp.getZ() + Math.sin(a) * 4.5,
                    1, 0, 0.05, 0, 0.01);
            if (i % 4 == 0) {
                world.sendParticles(ParticleTypes.END_ROD,
                        sp.getX() + Math.cos(a) * 9.0, sp.getY() + 2.0, sp.getZ() + Math.sin(a) * 9.0,
                        1, 0, 0.02, 0, 0.01);
            }
        }

        for (Entity e : world.getEntities(sp, box)) {
            if (e instanceof Projectile proj) {
                proj.setDeltaMovement(proj.getDeltaMovement().scale(0.03));
                proj.setNoGravity(true);
                proj.hurtMarked = true;
                world.sendParticles(ParticleTypes.WAX_ON, proj.getX(), proj.getY(), proj.getZ(), 4, 0.15, 0.15, 0.15, 0.01);
            } else if (e instanceof LivingEntity living && living.isAlive()) {
                if (GungnirProtection.hasGungnir(living)) continue;
                living.setDeltaMovement(living.getDeltaMovement().scale(0.05));
                living.hurtMarked = true;
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 6));
                living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 120, 4));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 2));
                world.sendParticles(ParticleTypes.WAX_ON,
                        living.getX(), living.getY() + living.getBbHeight() * 0.6, living.getZ(),
                        12, 0.4, 0.5, 0.4, 0.02);
            }
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2.2f, 0.72f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundSource.PLAYERS, 1.8f, 1.25f);
        sp.displayClientMessage(RainbowTextUtil.flowing("☯ 时滞仙符 · 乾坤定刻 ☯", TALISMAN_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「生死简牍 · 尸解还魂」：改写生者与死者的软件——治愈生者与友方，并直接超度湮灭范围内亡灵！
     */
    private void castLifeDeathRewrite(ServerLevel world, ServerPlayer sp) {
        sp.setHealth(sp.getMaxHealth());
        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 2));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 3));
        GungnirProtection.grantSpringDeathImmunity(sp.getUUID());

        AABB box = sp.getBoundingBox().inflate(24.0);
        for (LivingEntity living : world.getEntitiesOfClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
            if (living.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD)) {
                // 亡灵超度湮灭
                world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(),
                        22, 0.5, 0.7, 0.5, 0.08);
                GungnirProtection.obliterate(living, sp);
            } else if (living instanceof Player) {
                living.setHealth(living.getMaxHealth());
                living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2));
                world.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        living.getX(), living.getY() + 1.0, living.getZ(), 14, 0.5, 0.6, 0.5, 0.05);
            }
        }

        world.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 45, 1.0, 1.0, 1.0, 0.25);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.8f, 1.1f);
        sp.displayClientMessage(RainbowTextUtil.flowing("☯ 生死简牍 · 尸解还魂 ☯", TALISMAN_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("尸解仙 · 镇额黄符", TALISMAN_PALETTE, 1.4f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 道教尸解仙灵符 ✦", 1.25f, true));
        tooltip.add(Component.literal("右键：时滞仙符 | 潜行+右键：生死简牍").withStyle(ChatFormatting.YELLOW));
    }
}
