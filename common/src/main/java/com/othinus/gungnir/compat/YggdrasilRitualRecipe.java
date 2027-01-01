package com.othinus.gungnir.compat;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * JEI 展示用的「7×7 世界树神殿祭坛」仪式配方数据模型。
 */
public record YggdrasilRitualRecipe(
        String title,
        List<ItemStack> inputs,
        ItemStack output,
        String requirementLine1,
        String requirementLine2
) {}
