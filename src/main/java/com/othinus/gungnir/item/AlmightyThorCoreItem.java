package com.othinus.gungnir.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 「全能神·托尔雷核」（北欧体系 · 雷神/全能神托尔支线终极武装）：
 * 还原《新约 10 卷》格雷姆林战斗狂“全能神”托尔的终极术式：
 * - 并非自己瞬移，而是“转动整个世界”，强行将自己置于目标背后视觉死角的必胜位置，
 *   紧接着以高电压【雷神电浆刃 / 闪光雷电爪】发动必中雷霆重斩！
 */
public class AlmightyThorCoreItem extends Item {

    private final Multimap<EntityAttribute, EntityAttributeModifier> modifiers;

    public AlmightyThorCoreItem() {
        super(new Settings().maxCount(1).fireproof().rarity(Rarity.EPIC));
        ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> b = ImmutableMultimap.builder();
        b.put(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID, "Almighty Thor Blade", 18.0, EntityAttributeModifier.Operation.ADDITION));
        b.put(EntityAttributes.GENERIC_ATTACK_SPEED,
                new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID, "Almighty Thor Speed", -1.6, EntityAttributeModifier.Operation.ADDITION));
        this.modifiers = b.build();
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getAttributeModifiers(slot);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("全能神 · 托尔雷核", AaaArmorItem.AAA_CYBER_PALETTE, 1.5f, true, false);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.getWorld().isClient() && target.getWorld() instanceof ServerWorld sw && !GungnirProtection.hasGungnir(target)) {
            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw);
            if (bolt != null) {
                bolt.refreshPositionAfterTeleport(target.getX(), target.getY(), target.getZ());
                sw.spawnEntity(bolt);
            }
        }
        return super.postHit(stack, target, attacker);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            ServerWorld sw = sp.getServerWorld();
            PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_ALMIGHTY_THOR);

            // 潜行 + 右键：雷神电弧风暴（半径 14 格十重神雷矩阵）
            if (sp.isSneaking()) {
                if (!PlayerMagicData.consumeMana(sp, 100f)) return TypedActionResult.fail(stack);
                MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_THUNDER);
                for (int i = 0; i < 10; i++) {
                    double a = i * (Math.PI * 2.0 / 10.0);
                    double dist = 5.0 + (i % 2) * 5.0;
                    double lx = sp.getX() + Math.cos(a) * dist;
                    double lz = sp.getZ() + Math.sin(a) * dist;
                    LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw);
                    if (bolt != null) {
                        bolt.refreshPositionAfterTeleport(lx, sp.getY(), lz);
                        bolt.setChanneler(sp);
                        sw.spawnEntity(bolt);
                    }
                }
                Box box = sp.getBoundingBox().expand(14.0);
                for (Entity e : sw.getOtherEntities(sp, box)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.hurtTime = 0;
                        living.damage(sw.getDamageSources().playerAttack(sp), 72.0f);
                    }
                }
                sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_BEAM, SoundCategory.PLAYERS, 2.4f, 1.15f);
                sp.sendMessage(RainbowTextUtil.flowing("✦ 雷神电弧风暴 · 十重神雷降临 ✦", AaaArmorItem.AAA_CYBER_PALETTE, 1.4f, true, false), true);
                sp.getItemCooldownManager().set(this, 60);
                return TypedActionResult.success(stack, false);
            }

            // 普通右键：「全能神·世界转动」——瞬移到前方 32 格内目标背后绝对死角并发动雷神电浆刃必中重斩！
            if (!PlayerMagicData.consumeMana(sp, 60f)) return TypedActionResult.fail(stack);
            MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 3, MagicCastEffectEntity.COLOR_THUNDER);

            Vec3d eye = sp.getEyePos();
            Vec3d look = sp.getRotationVec(1.0f).normalize();
            Box scan = sp.getBoundingBox().expand(32.0);
            LivingEntity best = null;
            double bestScore = -1.0;

            for (LivingEntity cand : sw.getEntitiesByClass(LivingEntity.class, scan,
                    e -> e.isAlive() && e != sp && !GungnirProtection.hasGungnir(e))) {
                Vec3d toCand = cand.getEyePos().subtract(eye);
                double dist = toCand.length();
                if (dist > 32.0 || dist < 0.5) continue;
                double dot = toCand.normalize().dotProduct(look);
                if (dot > 0.55 && dot > bestScore) {
                    bestScore = dot;
                    best = cand;
                }
            }

            if (best != null) {
                // “世界为你转动”：出现在目标正后方 2.2 格视觉死角并朝向目标
                Vec3d targetLook = best.getRotationVec(1.0f);
                Vec3d flatBack = new Vec3d(-targetLook.x, 0, -targetLook.z);
                if (flatBack.lengthSquared() < 1e-4) flatBack = look.multiply(-1);
                flatBack = flatBack.normalize();
                Vec3d dest = best.getPos().add(flatBack.multiply(2.2));

                sp.teleport(sw, dest.x, best.getY() + 0.1, dest.z, best.getYaw(), 10.0f);
                sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, best.getX(), best.getY() + 1.0, best.getZ(), 70, 1.5, 1.5, 1.5, 0.35);
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(best.getX(), best.getY(), best.getZ());
                    bolt.setChanneler(sp);
                    sw.spawnEntity(bolt);
                }
                best.hurtTime = 0;
                best.timeUntilRegen = 0;
                best.damage(sw.getDamageSources().playerAttack(sp), 88.0f);
                sw.playSound(null, dest.x, dest.y, dest.z, ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.2f, 1.25f);
                sp.sendMessage(RainbowTextUtil.flowing("✦ 全能神 · 世界转动！电浆刃必中重斩 ✦",
                        AaaArmorItem.AAA_CYBER_PALETTE, 1.5f, true, false), true);
            } else {
                // 无锁敌目标时：向前方 14 格雷电闪现
                Vec3d dest = sp.getPos().add(look.multiply(14.0));
                sp.teleport(sw, dest.x, dest.y + 0.5, dest.z, sp.getYaw(), sp.getPitch());
                sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, dest.x, dest.y + 1.0, dest.z, 50, 1.5, 1.2, 1.5, 0.25);
                sw.playSound(null, dest.x, dest.y, dest.z, ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 1.8f, 1.3f);
            }
            sp.getItemCooldownManager().set(this, 25);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("「北欧支线 · 全能神托尔 — 转动世界立于不败之地」", AaaArmorItem.AAA_CYBER_PALETTE, 1.1f, false));
        tooltip.add(Text.literal("§b【左键】§f18 点雷霆电浆刃斩击，命中召唤神雷"));
        tooltip.add(Text.literal("§e【右键·消耗60魔力】§f全能神·世界转动：瞬移至视野内目标背后死角发动必中雷斩"));
        tooltip.add(Text.literal("§d【潜行+右键·消耗100魔力】§f雷神电弧风暴：召唤十重神雷矩阵轰炸周围 14 格"));
    }
}
