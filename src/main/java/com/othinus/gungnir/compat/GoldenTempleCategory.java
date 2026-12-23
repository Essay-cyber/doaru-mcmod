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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;

/**
 * JEI 自定义配方类别：「5×5 布莱斯路神殿仪式（黄金黎明体系）」。
 */
public class GoldenTempleCategory implements IRecipeCategory<YggdrasilRitualRecipe> {

    public static final RecipeType<YggdrasilRitualRecipe> RECIPE_TYPE =
            RecipeType.create(GungnirMod.MOD_ID, "golden_temple_ritual", YggdrasilRitualRecipe.class);

    private final IDrawable background;
    private final IDrawable icon;

    public GoldenTempleCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(176, 86);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(GungnirMod.GOLDEN_TEMPLE_ALTAR_ITEM));
    }

    @Override
    public RecipeType<YggdrasilRitualRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Text getTitle() {
        return Text.literal("5×5 布莱斯路神殿仪式");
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

        builder.addSlot(RecipeIngredientRole.CATALYST, 94, 27)
                .addItemStack(new ItemStack(GungnirMod.GOLDEN_TEMPLE_ALTAR_ITEM));

        builder.addSlot(RecipeIngredientRole.OUTPUT, 144, 27)
                .addItemStack(recipe.output());
    }

    @Override
    public void draw(YggdrasilRitualRecipe recipe, IRecipeSlotsView recipeSlotsView, DrawContext ctx, double mouseX, double mouseY) {
        var tr = MinecraftClient.getInstance().textRenderer;

        ctx.fill(0, 0, 176, 86, 0xDD1A150E);
        ctx.fill(0, 0, 176, 1, 0xFFFFD166);
        ctx.fill(0, 85, 176, 86, 0xFF9B59B6);

        ctx.drawTextWithShadow(tr, "✡ " + recipe.title(), 6, 4, 0xFFFFD166);
        ctx.drawTextWithShadow(tr, "⇒", 77, 31, 0xFFE056FD);
        ctx.drawTextWithShadow(tr, "⇒", 122, 31, 0xFFFFD166);

        ctx.drawTextWithShadow(tr, recipe.requirementLine1(), 6, 63, 0xFF55EFC4);
        ctx.drawTextWithShadow(tr, recipe.requirementLine2(), 6, 74, 0xFFFFE5B4);
    }
}
