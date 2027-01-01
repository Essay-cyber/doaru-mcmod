package com.othinus.gungnir.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.othinus.gungnir.ModSounds;
import com.othinus.gungnir.entity.MagicCastEffectEntity;
import com.othinus.gungnir.magic.PlayerMagicData;
import com.othinus.gungnir.magic.SaintSystem;
import com.othinus.gungnir.util.GungnirProtection;
import com.othinus.gungnir.util.RainbowTextUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 「席微亚 · 王室圣人战甲手套」（与欧雷尔斯并肩作战的英国王室最强级圣人）：
 * - 左键：24 点超音速重拳，命中触发音爆冲击；
 * - 右键（耗魔 40）：「音爆碎岳突进」——以超音速突进 12 格，沿途引发黄金音爆冲击波重创敌人（圣人崩坏期间伤害翻倍至 120 点！）。
 */
public class SilviaGauntletItem extends Item {

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public SilviaGauntletItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Silvia Saint Fist", 24.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Silvia Saint Speed", -1.2, AttributeModifier.Operation.ADDITION));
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
        return RainbowTextUtil.flowing("王室圣人战甲手套 · 席微亚", RainbowTextUtil.GOD_GOLD_PALETTE, 1.35f, true, false);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide() && target.level() instanceof ServerLevel sw && !GungnirProtection.hasGungnir(target)) {
            sw.sendParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0, 0, 0, 0);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8f, 1.4f);
            target.knockback(1.6, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer sp) {
            if (!PlayerMagicData.consumeMana(sp, 40f)) {
                return InteractionResultHolder.fail(stack);
            }
            ServerLevel sw = sp.serverLevel();
            boolean stigma = SaintSystem.isStigmaActive(sp.getUUID());
            float dmg = stigma ? 120.0f : 65.0f;

            MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), stigma ? 3 : 2, MagicCastEffectEntity.COLOR_GOLD);

            Vec3 start = sp.position();
            Vec3 look = sp.getViewVector(1.0f).normalize();
            sp.setDeltaMovement(look.scale(2.8).add(0, 0.25, 0));
            sp.hurtMarked = true;

            for (double d = 1.5; d <= 12.0; d += 1.5) {
                Vec3 p = start.add(0, 1.0, 0).add(look.scale(d));
                sw.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                sw.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 8, 1.2, 0.8, 1.2, 0.15);
                AABB box = new AABB(p.x - 3.5, p.y - 2.5, p.z - 3.5, p.x + 3.5, p.y + 2.5, p.z + 3.5);
                for (Entity e : sw.getEntities(sp, box)) {
                    if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                        living.hurtTime = 0;
                        living.invulnerableTime = 0;
                        living.hurt(sw.damageSources().playerAttack(sp), dmg);
                        living.knockback(2.0, sp.getX() - living.getX(), sp.getZ() - living.getZ());
                    }
                }
            }
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 2.2f, 0.85f);
            sp.displayClientMessage(RainbowTextUtil.flowing("✦ 圣人席微亚 · 音爆碎岳突进 ✦",
                    RainbowTextUtil.GOD_GOLD_PALETTE, 1.4f, true, false), true);
            sp.getCooldowns().addCooldown(this, stigma ? 12 : 24);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("「英国王室女仆 · 圣人席微亚 — 将圣人肉体推向极限的体术强者」", RainbowTextUtil.GOD_GOLD_PALETTE, 1.0f, false));
        tooltip.add(Component.literal("§e【左键】§f24 点超音速音爆重拳，命中强力击退"));
        tooltip.add(Component.literal("§b【右键·消耗40魔力】§f音爆碎岳突进：12格高速突进并轰出黄金音爆冲击波（圣人崩坏伤害翻倍！）"));
        tooltip.add(Component.literal("§d【圣人崩坏】§f觉醒圣人席微亚体质后按 [X] 键解放 12 秒超音速圣痕状态"));
    }
}
