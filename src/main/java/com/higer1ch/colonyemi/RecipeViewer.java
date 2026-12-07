package com.higer1ch.colonyemi;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.util.List;

/**
 * Какой просмотрщик рецептов стоит в сборке: EMI или JEI. Если оба — EMI (у него больше функций мода).
 * <p>
 * Классы, которые обращаются к EMI или JEI напрямую, вызываются только отсюда и только когда нужный мод есть:
 * иначе Java не найдёт их классы и функция сломается.
 */
public final class RecipeViewer
{
    private RecipeViewer() {}

    private static Boolean emi;
    private static Boolean jei;

    public static boolean isEmi()
    {
        if (emi == null)
        {
            emi = ModList.get().isLoaded("emi");
        }
        return emi;
    }

    /** JEI — только если EMI нет. */
    public static boolean isJei()
    {
        if (jei == null)
        {
            jei = !isEmi() && ModList.get().isLoaded("jei");
        }
        return jei;
    }

    /** Показать рецепты этого предмета (или любого из этих — запрос «на выбор»). */
    public static void showRecipes(final List<ItemStack> stacks)
    {
        if (stacks.isEmpty())
        {
            return;
        }
        if (isEmi())
        {
            EmiViewer.showRecipes(stacks);
        }
        else if (isJei())
        {
            JeiViewer.showRecipes(stacks);
        }
    }

    public static void showRecipes(final ItemStack stack)
    {
        showRecipes(List.of(stack));
    }
}
