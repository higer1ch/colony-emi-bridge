package com.higer1ch.colonyemi;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Обращения к JEI. Вызывать только через {@link RecipeViewer} или из JEI-части мода. */
final class JeiViewer
{
    private JeiViewer() {}

    /** Рецепты: что даёт этот предмет (OUTPUT). Несколько предметов — JEI покажет рецепты любого из них. */
    static void showRecipes(final List<ItemStack> stacks)
    {
        show(stacks, RecipeIngredientRole.OUTPUT);
    }

    /** Применение: где этот предмет — ингредиент (INPUT). */
    static void showUses(final ItemStack stack)
    {
        show(List.of(stack), RecipeIngredientRole.INPUT);
    }

    private static void show(final List<ItemStack> stacks, final RecipeIngredientRole role)
    {
        final IJeiRuntime runtime = ColonyJeiPlugin.runtime();
        if (runtime == null || stacks.isEmpty())
        {
            return;
        }
        final List<IFocus<?>> focuses = new ArrayList<>();
        for (final ItemStack stack : stacks)
        {
            focuses.add(runtime.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack));
        }
        runtime.getRecipesGui().show(focuses);
    }
}
