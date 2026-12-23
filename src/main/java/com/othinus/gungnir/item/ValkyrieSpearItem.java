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
 * 女武神之枪（Valkyrie Spear）：北欧魔法中阶神枪，也是晋升半步魔神的仪式媒介。
 */
public class ValkyrieSpearItem extends Item {

    private final Multimap<EntityAttribute, EntityAttributeModifier> modifiers;

    public ValkyrieSpearItem() {
        super(new Settings().maxCount(1).fireproof().rarity(Rarity.RARE));
        ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> b = ImmutableMultimap.builder();
        b.put(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID, "Valkyrie Damage", 14.0, EntityAttributeModifier.Operation.ADDITION));
        b.put(EntityAttributes.GENERIC_ATTACK_SPEED,
                new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID, "Valkyrie Speed", -2.2, EntityAttributeModifier.Operation.ADDITION));
        this.modifiers = b.build();
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getAttributeModifiers(slot);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("女武神之枪", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            if (!PlayerMagicData.consumeMana(sp, 55f)) {
                return TypedActionResult.fail(stack);
            }
            PlayerMagicData.unlockNorseTier(sp, PlayerMagicData.TIER_YGGDRASIL_PRIEST);
            PlayerMagicData.learnSpell(sp, PlayerMagicData.SPELL_VALKYRIE_CHARGE);

            Vec3d look = sp.getRotationVec(1.0f).normalize();
            sp.setVelocity(look.multiply(2.1).add(0, 0.25, 0));
            sp.velocityModified = true;

            ServerWorld sw = sp.getServerWorld();
            MagicCastEffectEntity.spawn(sw, sp.getPos(), sp.getYaw(), 2, MagicCastEffectEntity.COLOR_GOLD);
            sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.MAGIC_THROW, SoundCategory.PLAYERS, 1.6f, 1.15f);
            sw.spawnParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 35, 1.5, 1.0, 1.5, 0.2);

            Box box = sp.getBoundingBox().expand(6.0);
            for (Entity e : sw.getOtherEntities(sp, box)) {
                if (e instanceof LivingEntity living && !GungnirProtection.hasGungnir(living)) {
                    living.damage(sw.getDamageSources().playerAttack(sp), 32.0f);
                    living.takeKnockback(1.8, sp.getX() - living.getX(), sp.getZ() - living.getZ());
                }
            }
            sp.getItemCooldownManager().set(this, 30);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("英灵殿女武神所持的北欧中阶神枪。", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, true));
        tooltip.add(Text.literal("§e右键消耗 55 魔力：§f向前突刺并释放金色冲击波击飞重创周围敌人"));
        tooltip.add(Text.literal("§7※ 可作为「世界树仪式祭坛」晋升半步魔神的媒介"));
    }
}
