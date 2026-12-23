package com.othinus.gungnir.item;

import com.othinus.gungnir.util.RainbowTextUtil;
import net.fabricmc.fabric.api.entity.event.v1.FabricElytraItem;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A.A.A. 对魔术式驱动铠（Anti-Art Attachment）——可穿戴胸甲形态。
 * 支持鞘翅式自由方向高速飞行（4 档调速）与脑内指令式要塞武装群。
 */
public class AaaArmorItem extends ArmorItem implements FabricElytraItem {

    // 赛博电磁青蓝×亚雷斯塔金紫调色板
    public static final int[] AAA_CYBER_PALETTE = {
            0x00F5FF, 0x38A3FF, 0x7B2CBF, 0xFFD166, 0x48CAE4, 0xE0FBFC
    };

    public static final ArmorMaterial AAA_MATERIAL = new ArmorMaterial() {
        @Override
        public int getDurability(Type type) {
            return 0; // 永不损坏
        }

        @Override
        public int getProtection(Type type) {
            return 20; // 极高护甲防护
        }

        @Override
        public int getEnchantability() {
            return 25;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE;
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
        super(AAA_MATERIAL, Type.CHESTPLATE, new Settings()
                .maxCount(1)
                .fireproof()
                .rarity(Rarity.EPIC));
    }

    public static boolean isWearingAaa(@Nullable LivingEntity entity) {
        return entity != null && entity.getEquippedStack(EquipmentSlot.CHEST).getItem() instanceof AaaArmorItem;
    }

    @Override
    public boolean useCustomElytra(LivingEntity entity, ItemStack chestStack, boolean tickElytra) {
        return true; // 始终可用且不损耗耐久
    }

    @Override
    public boolean isDamageable() {
        return false;
    }

    @Override
    public Text getName() {
        return RainbowTextUtil.flowing("对魔术式驱动铠 (A.A.A.)", AAA_CYBER_PALETTE, 1.6f, true, false);
    }

    @Override
    public Text getName(ItemStack stack) {
        return RainbowTextUtil.flowing("对魔术式驱动铠 (A.A.A.)", AAA_CYBER_PALETTE, 1.6f, true, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(RainbowTextUtil.shimmer("「Anti-Art Attachment — 科学外壳、魔法黑箱」", AAA_CYBER_PALETTE, 1.15f, false));
        tooltip.add(Text.empty());
        tooltip.add(RainbowTextUtil.shimmer("亚雷斯塔·克劳利设计、木原脑干运用的最高火力重装驱动铠。", RainbowTextUtil.PHASE_COSMIC_PALETTE, 0.85f, true));
        tooltip.add(RainbowTextUtil.flowing("“通电回路的磁场描绘出魔法阵天线，将力量远程投射至战场。”", RainbowTextUtil.GOD_GOLD_PALETTE, 0.9f, false, true));
        tooltip.add(Text.empty());
        tooltip.add(RainbowTextUtil.flowing("【穿戴于胸甲槽 · 鞘翅式推进】", AAA_CYBER_PALETTE, 1.1f, true, false)
                .append(Text.literal(" 空中按 [空格] 展开飞行，自由指向巡航且免疫撞墙/摔落").styled(s -> s.withColor(0xD8F3FF))));
        tooltip.add(RainbowTextUtil.flowing("【[V] 引擎调速】", AAA_CYBER_PALETTE, 1.1f, true, false)
                .append(Text.literal(" 切换 4 档推进速度（巡航 / 音速 / 超音速 / 20马赫）").styled(s -> s.withColor(0xD8F3FF))));
        tooltip.add(RainbowTextUtil.flowing("【[R] 大口径电磁炮】", AAA_CYBER_PALETTE, 1.2f, true, false)
                .append(Text.literal(" 要塞级铁路炮，120格超高速贯穿光束轰穿地形与目标").styled(s -> s.withColor(0xD8F3FF))));
        tooltip.add(RainbowTextUtil.flowing("【[G] 要塞全弹发射】", RainbowTextUtil.GOD_GOLD_PALETTE, 1.1f, true, false)
                .append(Text.literal(" 连续倾泻 16 发高速战术导弹与炮火弹幕").styled(s -> s.withColor(0xD8F3FF))));
        tooltip.add(RainbowTextUtil.flowing("【[H] 战术彻甲切削锥】", RainbowTextUtil.ABYSS_CRIMSON_PALETTE, 1.2f, true, false)
                .append(Text.literal(" 展开磁场魔法阵排开水体，发射巨型钨钢电磁钻头贯穿一切").styled(s -> s.withColor(0xFFD6E0))));
        tooltip.add(RainbowTextUtil.breathing("※ 当前武装无法击杀持有主神之枪的「完美魔神」", RainbowTextUtil.GOD_GOLD_PALETTE, 0.85f, true));
    }
}
