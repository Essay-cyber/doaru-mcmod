package com.othinus.gungnir.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 「全能神·托尔雷核」（北欧体系 · 雷神/全能神托尔支线终极武装）：
 * 还原《新约 10 卷》格雷姆林战斗狂“全能神”托尔的终极术式：
 * - 并非自己瞬移，而是“转动整个世界”，强行将自己置于目标背后视觉死角的必胜位置，
 *   紧接着以高电压【雷神电浆刃 / 闪光雷电爪】发动必中雷霆重斩！
 */
public class AlmightyThorCoreItem extends Item {

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public AlmightyThorCoreItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Almighty Thor Blade", 18.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Almighty Thor Speed", -1.6, AttributeModifier.Operation.ADDITION));
        this.modifiers = b.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("全能神 · 托尔雷核", AaaArmorItem.AAA_CYBER_PALETTE, 1.5f, true, false);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide() && target.level() instanceof ServerLevel sw && !GungnirProtection.hasGungnir(target)) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sw);
            if (bolt != null) {
                bolt.moveTo(target.getX(), target.getY(), target.getZ());
                sw.addFreshEntity(bolt);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer sp) {
            ServerLevel sw = sp.serverLevel();
            PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_ALMIGHTY_THOR);

            // 潜行 + 右键：雷神电弧风暴（半径 14 格十重神雷矩阵）
            if (sp.isShiftKeyDown()) {
                if (!PlayerMagicData.consumeMana(sp, 100f)) return InteractionResultHolder.fail(stack);
                MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_THUNDER);
                for (int i = 0; i < 10; i++) {
                    double a = i * (Math.PI * 2.0 / 10.0);
                    double dist = 5.0 + (i % 2) * 5.0;
                    double lx = sp.getX() + Math.cos(a) * dist;
                    double lz = sp.getZ() + Math.sin(a) * dist;
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sw);
                    if (bolt != null) {
                        bolt.moveTo(lx, sp.getY(), lz);
                        bolt.setCause(sp);
                        sw.addFreshEntity(bolt);
                    }
                }
                AABB box = sp.getBoundingBox().inflate(14.0);
                for (Entity e : sw.getEntities(sp, box)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.hurtTime = 0;
                        living.invulnerableTime = 0;
                        living.hurt(sw.damageSources().playerAttack(sp), 72.0f);
                    }
                }
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundSource.PLAYERS, 2.4f, 1.15f);
                sp.displayClientMessage(RainbowTextUtil.flowing("✦ 雷神电弧风暴 · 十重神雷降临 ✦", AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), true);
                sp.getCooldowns().addCooldown(this, 60);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }

            // 普通右键：「全能神·世界转动」——瞬移到前方 32 格内目标背后绝对死角并发动雷神电浆刃必中重斩！
            if (!PlayerMagicData.consumeMana(sp, 60f)) return InteractionResultHolder.fail(stack);
            MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 3, MagicCastEffectEntity.COLOR_THUNDER);

            Vec3 eye = sp.getEyePosition();
            Vec3 look = sp.getViewVector(1.0f).normalize();
            AABB scan = sp.getBoundingBox().inflate(32.0);
            LivingEntity best = null;
            double bestScore = -1.0;

            for (LivingEntity cand : sw.getEntitiesOfClass(LivingEntity.class, scan,
                    e -> e.isAlive() && e != sp && !GungnirProtection.hasGungnir(e))) {
                Vec3 toCand = cand.getEyePosition().subtract(eye);
                double dist = toCand.length();
                if (dist > 32.0 || dist < 0.5) continue;
                double dot = toCand.normalize().dot(look);
                if (dot > 0.55 && dot > bestScore) {
                    bestScore = dot;
                    best = cand;
                }
            }

            if (best != null) {
                // “世界为你转动”：出现在目标正后方 2.2 格视觉死角并朝向目标
                Vec3 targetLook = best.getViewVector(1.0f);
                Vec3 flatBack = new Vec3(-targetLook.x, 0, -targetLook.z);
                if (flatBack.lengthSqr() < 1e-4) flatBack = look.scale(-1);
                flatBack = flatBack.normalize();
                Vec3 dest = best.position().add(flatBack.scale(2.2));

                sp.teleportTo(sw, dest.x, best.getY() + 0.1, dest.z, best.getYRot(), 10.0f);
                sw.sendParticles(ParticleTypes.ELECTRIC_SPARK, best.getX(), best.getY() + 1.0, best.getZ(), 70, 1.5, 1.5, 1.5, 0.35);
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sw);
                if (bolt != null) {
                    bolt.moveTo(best.getX(), best.getY(), best.getZ());
                    bolt.setCause(sp);
                    sw.addFreshEntity(bolt);
                }
                best.hurtTime = 0;
                best.invulnerableTime = 0;
                best.hurt(sw.damageSources().playerAttack(sp), 88.0f);
                sw.playSound(null, dest.x, dest.y, dest.z, ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.2f, 1.25f);
                sp.displayClientMessage(RainbowTextUtil.flowing("✦ 全能神 · 世界转动！电浆刃必中重斩 ✦",
                        AaaArmorItem.AAA_CYBER_PALETTE, 1.5f, true, false), true);
            } else {
                // 无锁敌目标时：向前方 14 格雷电闪现
                Vec3 dest = sp.position().add(look.scale(14.0));
                sp.teleportTo(sw, dest.x, dest.y + 0.5, dest.z, sp.getYRot(), sp.getXRot());
                sw.sendParticles(ParticleTypes.ELECTRIC_SPARK, dest.x, dest.y + 1.0, dest.z, 50, 1.5, 1.2, 1.5, 0.25);
                sw.playSound(null, dest.x, dest.y, dest.z, ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 1.8f, 1.3f);
            }
            sp.getCooldowns().addCooldown(this, 25);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("「北欧支线 · 全能神托尔 — 转动世界立于不败之地」", AaaArmorItem.AAA_CYBER_PALETTE, 1.1f, false));
        tooltip.add(Component.literal("§b【左键】§f18 点雷霆电浆刃斩击，命中召唤神雷"));
        tooltip.add(Component.literal("§e【右键·消耗60魔力】§f全能神·世界转动：瞬移至视野内目标背后死角发动必中雷斩"));
        tooltip.add(Component.literal("§d【潜行+右键·消耗100魔力】§f雷神电弧风暴：召唤十重神雷矩阵轰炸周围 14 格"));
    }
}
