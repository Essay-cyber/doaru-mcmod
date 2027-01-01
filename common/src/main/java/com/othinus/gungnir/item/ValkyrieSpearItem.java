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
 * 女武神之枪（Valkyrie Spear）：北欧魔法中阶神枪，也是晋升半步魔神的仪式媒介。
 */
public class ValkyrieSpearItem extends Item {

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public ValkyrieSpearItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE));
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Valkyrie Damage", 14.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Valkyrie Speed", -2.2, AttributeModifier.Operation.ADDITION));
        this.modifiers = b.build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("女武神之枪", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide() && user instanceof ServerPlayer sp) {
            if (!PlayerMagicData.consumeMana(sp, 55f)) {
                return InteractionResultHolder.fail(stack);
            }
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_YGGDRASIL_PRIEST);
            PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_VALKYRIE_CHARGE);

            Vec3 look = sp.getViewVector(1.0f).normalize();
            sp.setDeltaMovement(look.scale(2.1).add(0, 0.25, 0));
            sp.hurtMarked = true;

            ServerLevel sw = sp.serverLevel();
            MagicCastEffectEntity.spawn(sw, sp.position(), sp.getYRot(), 2, MagicCastEffectEntity.COLOR_GOLD);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundSource.PLAYERS, 1.6f, 1.15f);
            sw.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 35, 1.5, 1.0, 1.5, 0.2);

            AABB box = sp.getBoundingBox().inflate(6.0);
            for (Entity e : sw.getEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.hurt(sw.damageSources().playerAttack(sp), 32.0f);
                    living.knockback(1.8, sp.getX() - living.getX(), sp.getZ() - living.getZ());
                }
            }
            sp.getCooldowns().addCooldown(this, 30);
        }
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("英灵殿女武神所持的北欧中阶神枪。", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, true));
        tooltip.add(Component.literal("§e右键消耗 55 魔力：§f向前突刺并释放金色冲击波击飞重创周围敌人"));
        tooltip.add(Component.literal("§7※ 可作为「世界树仪式祭坛」晋升半步魔神的媒介"));
    }
}
