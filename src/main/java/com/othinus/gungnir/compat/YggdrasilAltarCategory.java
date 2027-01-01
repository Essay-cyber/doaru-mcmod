package com.othinus.gungnir.compat;

import com.othinus.gungnir.GungnirMod;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.List;

/**
 * JEI 自定义配方类别：「7×7 世界树神殿祭坛仪式」。
 */
public class YggdrasilAltarCategory implements IRecipeCategory<YggdrasilRitualRecipe> {

    public static final RecipeType<YggdrasilRitualRecipe> RECIPE_TYPE =
            RecipeType.create(GungnirMod.MOD_ID, "yggdrasil_ritual", YggdrasilRitualRecipe.class);

    private final IDrawable background;
    private final IDrawable icon;

    public YggdrasilAltarCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(176, 86);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(GungnirMod.YGGDRASIL_ALTAR_ITEM));
    }

    @Override
    public RecipeType<YggdrasilRitualRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("7×7 世界树神殿仪式");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, YggdrasilRitualRecipe recipe, IFocusGroup focuses) {
        List<ItemStack> inputs = recipe.inputs();
        for (int i = 0; i < inputs.size() && i < 6; i++) {
            int col = i % 3;
            int row = i / 3;
            builder.addSlot(RecipeIngredientRole.INPUT, 8 + col * 22, 16 + row * 22)
                    .addItemStack(inputs.get(i));
        }

        // 中央催化剂位置：世界树仪式祭坛
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 94, 27)
                .addItemStack(new ItemStack(GungnirMod.YGGDRASIL_ALTAR_ITEM));

        // 右侧产物槽位
        builder.addSlot(RecipeIngredientRole.OUTPUT, 144, 27)
                .addItemStack(recipe.output());
    }

    @Override
    public void draw(YggdrasilRitualRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics ctx, double mouseX, double mouseY) {
        var tr = Minecraft.getInstance().font;

        // 背景暗金仪式框
        ctx.fill(0, 0, 176, 86, 0xDD111426);
        ctx.fill(0, 0, 176, 1, 0xFFD4AF37);
        ctx.fill(0, 85, 176, 86, 0xFFD4AF37);

        // 标题与箭头
        ctx.drawString(tr, "✦ " + recipe.title(), 6, 4, 0xFFFFD166);
        ctx.drawString(tr, "⇒", 77, 31, 0xFF74B9FF);
        ctx.drawString(tr, "⇒", 122, 31, 0xFFFFD166);

        // 底部地脉、魔力与术式门槛提示
        ctx.drawString(tr, recipe.requirementLine1(), 6, 63, 0xFF55EFC4);
        ctx.drawString(tr, recipe.requirementLine2(), 6, 74, 0xFFE8D8FF);
    }
}
