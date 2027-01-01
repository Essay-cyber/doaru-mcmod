package com.othinus.gungnir.item;

import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A.A.A. 对魔术式驱动铠（Anti-Art Attachment）——跨加载器可穿戴胸甲基类。
 * Fabric 端子类实现 FabricElytraItem；Forge 端子类覆写 IForgeItem#canElytraFly / elytraFlightTick。
 */
public class AaaArmorItem extends ArmorItem {

    public static final int[] AAA_CYBER_PALETTE = {
            0x00F5FF, 0x38A3FF, 0x7B2CBF, 0xFFD166, 0x48CAE4, 0xE0FBFC
    };

    public static final ArmorMaterial AAA_MATERIAL = new ArmorMaterial() {
        @Override
        public int getDurabilityForType(Type type) {
            return 0;
        }

        @Override
        public int getDefenseForType(Type type) {
            return 20;
        }

        @Override
        public int getEnchantmentValue() {
            return 25;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return "gungnir:aaa";
        }

        @Override
        public float getToughness() {
            return 12.0f;
        }

        @Override
        public float getKnockbackResistance() {
            return 1.0f;
        }
    };

    public AaaArmorItem() {
        super(AAA_MATERIAL, Type.CHESTPLATE, new Properties()
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.EPIC));
    }

    public static boolean isWearingAaa(@Nullable LivingEntity entity) {
        return entity != null && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof AaaArmorItem;
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public Component getDescription() {
        return RainbowTextUtil.flowing("对魔术式驱动铠 (A.A.A.)", AAA_CYBER_PALETTE, 1.6f, true, false);
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("对魔术式驱动铠 (A.A.A.)", AAA_CYBER_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(RainbowTextUtil.shimmer("「Anti-Art Attachment — 科学外壳、魔法黑箱」", AAA_CYBER_PALETTE, 1.15f, false));
        tooltip.add(Component.literal("穿戴胸甲槽：[空格] 自由推进飞行 | [V] 调速").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("[R] 电磁炮 | [G] 全弹发射 | [H] 彻甲切削锥").withStyle(ChatFormatting.GOLD));
    }
}
