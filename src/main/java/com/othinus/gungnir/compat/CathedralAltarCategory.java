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
 * JEI 自定义配方类别：「5×5 大圣堂仪式（十字教体系）」。
 */
public class CathedralAltarCategory implements IRecipeCategory<YggdrasilRitualRecipe> {

    public static final RecipeType<YggdrasilRitualRecipe> RECIPE_TYPE =
            RecipeType.create(GungnirMod.MOD_ID, "cathedral_ritual", YggdrasilRitualRecipe.class);

    private final IDrawable background;
    private final IDrawable icon;

    public CathedralAltarCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(176, 86);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(GungnirMod.CATHEDRAL_ALTAR_ITEM));
    }

    @Override
    public RecipeType<YggdrasilRitualRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("5×5 大圣堂圣坛仪式");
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

        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 94, 27)
                .addItemStack(new ItemStack(GungnirMod.CATHEDRAL_ALTAR_ITEM));

        builder.addSlot(RecipeIngredientRole.OUTPUT, 144, 27)
                .addItemStack(recipe.output());
    }

    @Override
    public void draw(YggdrasilRitualRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics ctx, double mouseX, double mouseY) {
        var tr = Minecraft.getInstance().font;

        ctx.fill(0, 0, 176, 86, 0xDD1A1118);
        ctx.fill(0, 0, 176, 1, 0xFFE63946);
        ctx.fill(0, 85, 176, 86, 0xFFFFD166);

        ctx.drawString(tr, "✟ " + recipe.title(), 6, 4, 0xFFFFD166);
        ctx.drawString(tr, "⇒", 77, 31, 0xFFFF7675);
        ctx.drawString(tr, "⇒", 122, 31, 0xFFFFD166);

        ctx.drawString(tr, recipe.requirementLine1(), 6, 63, 0xFF55EFC4);
        ctx.drawString(tr, recipe.requirementLine2(), 6, 74, 0xFFFFE5B4);
    }
}
