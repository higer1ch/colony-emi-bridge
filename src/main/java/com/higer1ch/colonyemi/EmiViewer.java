package com.higer1ch.colonyemi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Обращения к EMI для общих функций (календари, списки запросов). Вызывать только через {@link RecipeViewer}. */
final class EmiViewer
{
    private EmiViewer() {}

    static void showRecipes(final List<ItemStack> stacks)
    {
        if (stacks.size() == 1)
        {
            EmiApi.displayRecipes(EmiStack.of(stacks.get(0)));
        }
        else
        {
            EmiApi.displayRecipes(EmiIngredient.of(stacks.stream().map(EmiStack::of).toList()));
        }
    }
}
