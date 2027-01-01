package com.othinus.gungnir.item;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A.A.A. 对魔术式驱动铠（Anti-Art Attachment）——1.21.4 原生 GLIDER 鞘翅推进胸甲形态。
 */
public class AaaArmorItem extends ArmorItem {

    public static final int[] AAA_CYBER_PALETTE = {
            0x00F5FF, 0x38A3FF, 0x7B2CBF, 0xFFD166, 0x48CAE4, 0xE0FBFC
    };

    private static Map<ArmorType, Integer> createDefenseMap() {
        EnumMap<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        map.put(ArmorType.BOOTS, 12);
        map.put(ArmorType.LEGGINGS, 16);
        map.put(ArmorType.CHESTPLATE, 20);
        map.put(ArmorType.HELMET, 12);
        map.put(ArmorType.BODY, 20);
        return map;
    }

    public static final ArmorMaterial AAA_MATERIAL = new ArmorMaterial(
            0,
            createDefenseMap(),
            25,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            12.0f,
            1.0f,
            ItemTags.REPAIRS_NETHERITE_ARMOR,
            EquipmentAssets.NETHERITE
    );

    public AaaArmorItem() {
        super(AAA_MATERIAL, ArmorType.CHESTPLATE, GungnirMod.baseItemProperties()
                .stacksTo(1)
                .fireResistant()
                .rarity(Rarity.EPIC)
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false))
                .component(DataComponents.GLIDER, Unit.INSTANCE));
    }

    public static boolean isWearingAaa(@Nullable LivingEntity entity) {
        return entity != null && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof AaaArmorItem;
    }

    @Override
    public Component getName(ItemStack stack) {
        return RainbowTextUtil.flowing("对魔术式驱动铠 (A.A.A.)", AAA_CYBER_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(RainbowTextUtil.shimmer("「Anti-Art Attachment — 科学外壳、魔法黑箱」", AAA_CYBER_PALETTE, 1.15f, false));
        tooltip.add(Component.literal("穿戴胸甲槽：[空格] 自由推进飞行 | [V] 调速").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("[R] 电磁炮 | [G] 全弹发射 | [H] 彻甲切削锥").withStyle(ChatFormatting.GOLD));
    }
}
