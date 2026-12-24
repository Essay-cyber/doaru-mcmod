package com.othinus.gungnir.item;

import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 娘娘配套道教灵装 —— 「尸解仙 · 镇额黄符」：
 * - 右键（非潜行）：「时滞仙符」—— 凝滞周围 28 格内的敌对生物与飞行投射物时间；
 * - 潜行 + 右键：「生死简牍 · 尸解还魂」—— 改写生死软件，治愈自身与友方并直接超度湮灭范围内亡灵生物！
 */
public class TaoistTalismanHatItem extends Item {

    public static final int[] TALISMAN_PALETTE = {0xFFE066, 0xFF5252, 0x2EE59D, 0xFFF3B0};

    public TaoistTalismanHatItem() {
        super(com.othinus.gungnir.GungnirMod.baseItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient() || !(user instanceof ServerPlayerEntity sp)) {
            return ActionResult.SUCCESS;
        }
        if (sp.getItemCooldownManager().isCoolingDown(this.getDefaultStack())) {
            return ActionResult.FAIL;
        }

        ServerWorld sw = sp.getServerWorld();
        if (sp.isSneaking()) {
            castLifeDeathRewrite(sw, sp);
            sp.getItemCooldownManager().set(this.getDefaultStack(), 60);
        } else {
            castTimeSlowTalisman(sw, sp);
            sp.getItemCooldownManager().set(this.getDefaultStack(), 50);
        }
        return ActionResult.SUCCESS;
    }

    /**
     * 「时滞仙符」：让自身以外半径 28 格内的敌对生物与投射物时间极度减速凝滞！
     */
    private void castTimeSlowTalisman(ServerWorld world, ServerPlayerEntity sp) {
        double radius = 28.0;
        Box box = sp.getBoundingBox().expand(radius);

        // 环绕金色道符粒子环
        for (int i = 0; i < 64; i++) {
            double a = i * (Math.PI * 2.0 / 64.0);
            world.spawnParticles(ParticleTypes.WAX_ON,
                    sp.getX() + Math.cos(a) * 4.5, sp.getY() + 1.2, sp.getZ() + Math.sin(a) * 4.5,
                    1, 0, 0.05, 0, 0.01);
            if (i % 4 == 0) {
                world.spawnParticles(ParticleTypes.END_ROD,
                        sp.getX() + Math.cos(a) * 9.0, sp.getY() + 2.0, sp.getZ() + Math.sin(a) * 9.0,
                        1, 0, 0.02, 0, 0.01);
            }
        }

        for (Entity e : world.getOtherEntities(sp, box)) {
            if (e instanceof ProjectileEntity proj) {
                proj.setVelocity(proj.getVelocity().multiply(0.03));
                proj.setNoGravity(true);
                proj.velocityModified = true;
                world.spawnParticles(ParticleTypes.WAX_ON, proj.getX(), proj.getY(), proj.getZ(), 4, 0.15, 0.15, 0.15, 0.01);
            } else if (e instanceof LivingEntity living && living.isAlive()) {
                if (GungnirProtection.hasGungnir(living)) continue;
                living.setVelocity(living.getVelocity().multiply(0.05));
                living.velocityModified = true;
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 6));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 120, 4));
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 2));
                world.spawnParticles(ParticleTypes.WAX_ON,
                        living.getX(), living.getY() + living.getHeight() * 0.6, living.getZ(),
                        12, 0.4, 0.5, 0.4, 0.02);
            }
        }

        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 2.2f, 0.72f);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_CIRCLE, SoundCategory.PLAYERS, 1.8f, 1.25f);
        sp.sendMessage(RainbowTextUtil.flowing("☯ 时滞仙符 · 乾坤定刻 ☯", TALISMAN_PALETTE, 1.5f, true, false), true);
    }

    /**
     * 「生死简牍 · 尸解还魂」：改写生者与死者的软件——治愈生者与友方，并直接超度湮灭范围内亡灵！
     */
    private void castLifeDeathRewrite(ServerWorld world, ServerPlayerEntity sp) {
        sp.setHealth(sp.getMaxHealth());
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, 2));
        sp.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 240, 3));
        GungnirProtection.grantSpringDeathImmunity(sp.getUuid());

        Box box = sp.getBoundingBox().expand(24.0);
        for (LivingEntity living : world.getEntitiesByClass(LivingEntity.class, box, e -> e != sp && e.isAlive())) {
            if (living.getType().isIn(EntityTypeTags.UNDEAD)) {
                // 亡灵超度湮灭
                world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        living.getX(), living.getY() + living.getHeight() * 0.5, living.getZ(),
                        22, 0.5, 0.7, 0.5, 0.08);
                GungnirProtection.obliterate(living, sp);
            } else if (living instanceof PlayerEntity) {
                living.setHealth(living.getMaxHealth());
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 120, 2));
                world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        living.getX(), living.getY() + 1.0, living.getZ(), 14, 0.5, 0.6, 0.5, 0.05);
            }
        }

        world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 45, 1.0, 1.0, 1.0, 0.25);
        world.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.8f, 1.1f);
        sp.sendMessage(RainbowTextUtil.flowing("☯ 生死简牍 · 尸解还魂 ☯", TALISMAN_PALETTE, 1.5f, true, false), true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("尸解仙 · 镇额黄符", TALISMAN_PALETTE, 1.4f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.rainbow("✦ 道教尸解仙灵符 ✦", 1.25f, true));
        tooltip.add(Text.literal("右键：时滞仙符 | 潜行+右键：生死简牍").formatted(Formatting.YELLOW));
    }
}
