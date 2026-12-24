package com.othinus.gungnir.item;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.util.RainbowTextUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentAssetKeys;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.minecraft.util.Unit;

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

    private static Map<EquipmentType, Integer> createDefenseMap() {
        EnumMap<EquipmentType, Integer> map = new EnumMap<>(EquipmentType.class);
        map.put(EquipmentType.BOOTS, 12);
        map.put(EquipmentType.LEGGINGS, 16);
        map.put(EquipmentType.CHESTPLATE, 20);
        map.put(EquipmentType.HELMET, 12);
        map.put(EquipmentType.BODY, 20);
        return map;
    }

    public static final ArmorMaterial AAA_MATERIAL = new ArmorMaterial(
            0,
            createDefenseMap(),
            25,
            SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
            12.0f,
            1.0f,
            ItemTags.REPAIRS_NETHERITE_ARMOR,
            EquipmentAssetKeys.NETHERITE
    );

    public AaaArmorItem() {
        super(AAA_MATERIAL, EquipmentType.CHESTPLATE, GungnirMod.baseItemSettings()
                .maxCount(1)
                .fireproof()
                .rarity(Rarity.EPIC)
                .component(DataComponentTypes.UNBREAKABLE, new net.minecraft.component.type.UnbreakableComponent(false))
                .component(DataComponentTypes.GLIDER, Unit.INSTANCE));
    }

    public static boolean isWearingAaa(LivingEntity entity) {
        return entity != null && entity.getEquippedStack(EquipmentSlot.CHEST).getItem() instanceof AaaArmorItem;
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("对魔术式驱动铠 (A.A.A.)", AAA_CYBER_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(RainbowTextUtil.shimmer("「Anti-Art Attachment — 科学外壳、魔法黑箱」", AAA_CYBER_PALETTE, 1.15f, false));
        tooltip.add(Text.literal("穿戴胸甲槽：[空格] 自由推进飞行 | [V] 调速").formatted(Formatting.AQUA));
        tooltip.add(Text.literal("[R] 电磁炮 | [G] 全弹发射 | [H] 彻甲切削锥").formatted(Formatting.GOLD));
    }
}
