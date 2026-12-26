package com.othinus.gungnir.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.blade.SlashBladeCombatManager;
import com.othinus.gungnir.blade.SlashBladeItemHelper;
import com.othinus.gungnir.blade.SlashBladeWeapon;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.entity.SlashEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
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
 * 「女武神圣人巨剑」（布伦希德·艾克特贝尔专属北欧圣人重型拔刀巨剑）：
 * 完整接入拔刀剑系统：宽刃重型北欧符文巨剑鞘 + 5 连霸气重斩 + 完美见切格挡 + 幻影剑 + 瞬步 + SA「次元裂空大拔刀」。
 */
public class ValkyrieSaintBladeItem extends Item implements SlashBladeWeapon {

    private static final SlashBladeProfile PROFILE = new SlashBladeProfile(
            "valkyrie_saint_blade",
            0x7FE8FF, // 北欧圣银冰蓝主刀光
            0xFFFBEA, // 圣金炽白锋刃
            0x1A2538, // 深海蓝钢符文重鞘
            0xFFE066, // 女武神流金护手
            2.02f,    // 巨剑长鞘
            1.42f,    // 宽刃重剑厚鞘
            26.0f,    // 基础重剑拔刀斩伤害
            4.35f,    // 超宽 3D 弧形刀光半径
            22,       // 1.1 秒蓄满 SA
            48,       // 2.4 秒二段极蓄
            45f,      // SA 耗魔
            18f,      // 幻影剑耗魔
            "女武神 · 次元裂空斩",
            RainbowTextUtil.GOD_GOLD_PALETTE
    );

    private final Multimap<EntityAttribute, EntityAttributeModifier> modifiers;

    public ValkyrieSaintBladeItem() {
        super(new Settings().maxCount(1).fireproof().rarity(Rarity.EPIC));
        ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> b = ImmutableMultimap.builder();
        b.put(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID, "Valkyrie Saint Blade", 22.0, EntityAttributeModifier.Operation.ADDITION));
        b.put(EntityAttributes.GENERIC_ATTACK_SPEED,
                new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID, "Valkyrie Saint Speed", -2.1, EntityAttributeModifier.Operation.ADDITION));
        this.modifiers = b.build();
    }

    @Override
    public SlashBladeProfile getBladeProfile() {
        return PROFILE;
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
    public UseAction getUseAction(ItemStack stack) {
        return SlashBladeItemHelper.getUseAction();
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return SlashBladeItemHelper.MAX_USE_TIME;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return SlashBladeItemHelper.handleUse(world, user, hand, this);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        SlashBladeItemHelper.handleUsageTick(world, user, stack, remainingUseTicks, this);
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        SlashBladeItemHelper.handleStoppedUsing(stack, world, user, remainingUseTicks, this);
    }

    @Override
    public boolean triggerQuickArt(ServerWorld sw, ServerPlayerEntity sp, ItemStack stack, boolean sneaking) {
        if (!sneaking) return false;
        if (!PlayerMagicData.consumeMana(sp, 28f)) return false;

        boolean stigma = SaintSystem.isStigmaActive(sp.getUuid());
        int rank = SlashBladeCombatManager.computeRankIndex(SlashBladeCombatManager.get(sp.getUuid()).styleScore);
        float dmg = SlashBladeCombatManager.computeFinalDamage(sp, stack, stigma ? 80.0f : 42.0f, rank);

        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        SlashEffectEntity.spawn(sw, eye.add(look.multiply(2.8)), sp.getYaw(), sp.getPitch() * 0.4f, 6f,
                5.6f, 0x7FE8FF, 0xFFFFFF, 10, true);

        Set<Entity> hit = new HashSet<>();
        for (double d = 2.0; d <= 16.0; d += 2.0) {
            Vec3d p = eye.add(look.multiply(d));
            sw.spawnParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 5, 0.7, 0.5, 0.7, 0.12);
            Box box = new Box(p.x - 2.6, p.y - 2.0, p.z - 2.6, p.x + 2.6, p.y + 2.0, p.z + 2.6);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    SlashBladeCombatManager.applyBladeDamage(sw, sp, stack, this, living, dmg, 41);
                }
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 1.8f, 1.15f);
        SlashBladeCombatManager.addStyleScore(sp, 20f, 41, "音爆真空斩", 0x7FE8FF);
        sp.getItemCooldownManager().set(this, 16);
        return true;
    }

    @Override
    public void triggerSlashArt(ServerWorld sw, ServerPlayerEntity sp, ItemStack stack, int rankIndex, boolean fullCharge) {
        boolean stigma = SaintSystem.isStigmaActive(sp.getUuid());
        MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);

        float baseDmg = (stigma ? 120.0f : 62.0f) * (fullCharge ? 1.4f : 1.0f);
        float finalDmg = SlashBladeCombatManager.computeFinalDamage(sp, stack, baseDmg, rankIndex);
        double maxDist = fullCharge ? 34.0 : 26.0;

        Vec3d eye = sp.getEyePos();
        Vec3d look = sp.getRotationVec(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();

        // 沿前方斩出 5~7 道渐次放大的交叉冰金巨型 3D 弧光斩波！
        int waveIdx = 0;
        for (double d = 3.0; d <= maxDist; d += 2.2) {
            Vec3d p = eye.add(look.multiply(d));
            if (waveIdx % 2 == 0) {
                float r = (float) (4.6 + d * 0.14) * (stigma ? 1.2f : 1.0f);
                float roll = (waveIdx % 4 == 0) ? 28f : -28f;
                SlashEffectEntity.spawn(sw, p, sp.getYaw(), sp.getPitch() * 0.35f, roll, r,
                        (waveIdx % 4 == 0) ? 0x7FE8FF : 0xFFE066, 0xFFFFFF, 11, true);
            }
            waveIdx++;
            sw.spawnParticles(stigma ? ParticleTypes.END_ROD : ParticleTypes.CRIT, p.x, p.y, p.z, 6, 0.9, 0.6, 0.9, 0.14);

            Box box = new Box(p.x - 3.2, p.y - 2.4, p.z - 3.2, p.x + 3.2, p.y + 2.4, p.z + 3.2);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    SlashBladeCombatManager.applyBladeDamage(sw, sp, stack, this, living, finalDmg, 50);
                    living.addVelocity(look.x * 0.9, 0.55, look.z * 0.9);
                    living.velocityModified = true;
                }
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 2.2f, 0.78f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.1f, 1.3f);
        sp.sendMessage(RainbowTextUtil.flowing(
                fullCharge ? "✦ 极·女武神次元裂空斩 ✦" : "✦ 女武神 · 次元裂空斩 ✦",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.45f, true, false), true);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("女武神圣人巨剑 · 布伦希德", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("✦ 北欧女武神 · 圣人布伦希德 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, false));
        tooltip.add(Text.literal("左键重剑连斩 | 右键格挡/蓄力「次元裂空斩」 | 潜行右键「真空斩」").formatted(Formatting.YELLOW));
        tooltip.add(Text.literal("[J] 幻影剑 | [Y] 瞬步突进").formatted(Formatting.AQUA));
        SlashBladeItemHelper.appendBladeGrowthLine(stack, tooltip);
    }
}
