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
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public ValkyrieSaintBladeItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Valkyrie Saint Blade", 22.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Valkyrie Saint Speed", -2.1, AttributeModifier.Operation.ADDITION));
        this.modifiers = b.build();
    }

    @Override
    public SlashBladeProfile getBladeProfile() {
        return PROFILE;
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
    public UseAnim getUseAnimation(ItemStack stack) {
        return SlashBladeItemHelper.getUseAction();
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return SlashBladeItemHelper.MAX_USE_TIME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        return SlashBladeItemHelper.handleUse(world, user, hand, this);
    }

    @Override
    public void onUseTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        SlashBladeItemHelper.handleUsageTick(world, user, stack, remainingUseTicks, this);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level world, LivingEntity user, int remainingUseTicks) {
        SlashBladeItemHelper.handleStoppedUsing(stack, world, user, remainingUseTicks, this);
    }

    @Override
    public boolean triggerQuickArt(ServerLevel sw, ServerPlayer sp, ItemStack stack, boolean sneaking) {
        if (!sneaking) return false;
        if (!PlayerMagicData.consumeMana(sp, 28f)) return false;

        boolean stigma = SaintSystem.isStigmaActive(sp.getUUID());
        int rank = SlashBladeCombatManager.computeRankIndex(SlashBladeCombatManager.get(sp.getUUID()).styleScore);
        float dmg = SlashBladeCombatManager.computeFinalDamage(sp, stack, stigma ? 80.0f : 42.0f, rank);

        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getViewVector(1.0f).normalize();
        SlashEffectEntity.spawn(sw, eye.add(look.scale(2.8)), sp.getYRot(), sp.getXRot() * 0.4f, 6f,
                5.6f, 0x7FE8FF, 0xFFFFFF, 10, true);

        Set<Entity> hit = new HashSet<>();
        for (double d = 2.0; d <= 16.0; d += 2.0) {
            Vec3 p = eye.add(look.scale(d));
            sw.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 5, 0.7, 0.5, 0.7, 0.12);
            AABB box = new AABB(p.x - 2.6, p.y - 2.0, p.z - 2.6, p.x + 2.6, p.y + 2.0, p.z + 2.6);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    SlashBladeCombatManager.applyBladeDamage(sw, sp, stack, this, living, dmg, 41);
                }
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 1.8f, 1.15f);
        SlashBladeCombatManager.addStyleScore(sp, 20f, 41, "音爆真空斩", 0x7FE8FF);
        sp.getCooldowns().addCooldown(this, 16);
        return true;
    }

    @Override
    public void triggerSlashArt(ServerLevel sw, ServerPlayer sp, ItemStack stack, int rankIndex, boolean fullCharge) {
        boolean stigma = SaintSystem.isStigmaActive(sp.getUUID());
        MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);

        float baseDmg = (stigma ? 120.0f : 62.0f) * (fullCharge ? 1.4f : 1.0f);
        float finalDmg = SlashBladeCombatManager.computeFinalDamage(sp, stack, baseDmg, rankIndex);
        double maxDist = fullCharge ? 34.0 : 26.0;

        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getViewVector(1.0f).normalize();
        Set<Entity> hit = new HashSet<>();

        // 沿前方斩出 5~7 道渐次放大的交叉冰金巨型 3D 弧光斩波！
        int waveIdx = 0;
        for (double d = 3.0; d <= maxDist; d += 2.2) {
            Vec3 p = eye.add(look.scale(d));
            if (waveIdx % 2 == 0) {
                float r = (float) (4.6 + d * 0.14) * (stigma ? 1.2f : 1.0f);
                float roll = (waveIdx % 4 == 0) ? 28f : -28f;
                SlashEffectEntity.spawn(sw, p, sp.getYRot(), sp.getXRot() * 0.35f, roll, r,
                        (waveIdx % 4 == 0) ? 0x7FE8FF : 0xFFE066, 0xFFFFFF, 11, true);
            }
            waveIdx++;
            sw.sendParticles(stigma ? ParticleTypes.END_ROD : ParticleTypes.CRIT, p.x, p.y, p.z, 6, 0.9, 0.6, 0.9, 0.14);

            AABB box = new AABB(p.x - 3.2, p.y - 2.4, p.z - 3.2, p.x + 3.2, p.y + 2.4, p.z + 3.2);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && hit.add(living) && !GungnirProtection.hasGungnir(living)) {
                    SlashBladeCombatManager.applyBladeDamage(sw, sp, stack, this, living, finalDmg, 50);
                    living.push(look.x * 0.9, 0.55, look.z * 0.9);
                    living.hurtMarked = true;
                }
            }
        }
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.2f, 0.78f);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.1f, 1.3f);
        sp.displayClientMessage(RainbowTextUtil.flowing(
                fullCharge ? "✦ 极·女武神次元裂空斩 ✦" : "✦ 女武神 · 次元裂空斩 ✦",
                RainbowTextUtil.GOD_GOLD_PALETTE, 1.45f, true, false), true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("女武神圣人巨剑 · 布伦希德", RainbowTextUtil.GOD_GOLD_PALETTE, 1.3f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("✦ 北欧女武神 · 圣人布伦希德 ✦", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, false));
        tooltip.add(Component.literal("左键重剑连斩 | 右键格挡/蓄力「次元裂空斩」 | 潜行右键「真空斩」").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("[J] 幻影剑 | [Y] 瞬步突进").withStyle(ChatFormatting.AQUA));
        SlashBladeItemHelper.appendBladeGrowthLine(stack, tooltip);
    }
}
