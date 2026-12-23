package com.othinus.gungnir.compat;

import net.minecraft.item.ItemStack;

import java.util.List;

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
