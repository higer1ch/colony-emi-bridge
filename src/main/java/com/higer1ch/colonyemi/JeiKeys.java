package com.higer1ch.colonyemi;

import com.ldtteam.blockui.BOScreen;
import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.controls.TextField;
import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Клавиши JEI («показать рецепт» / «показать применение», по умолчанию R / U) в окнах MineColonies.
 * JEI сам слушает их только в окнах, о которых знает (с инвентарём), окна BlockUI ему не такие.
 * Окно рецептов JEI по закрытию само возвращает в окно, из которого его открыли.
 */
public final class JeiKeys
{
    private JeiKeys() {}

    public static void onKeyPressed(final ScreenEvent.KeyPressed.Pre event)
    {
        if (!(event.getScreen() instanceof BOScreen screen) || screen.getWindow() == null)
        {
            return;
        }
        // Игрок печатает в поле ввода (поиск и т.п.) — буквы его, не наши
        if (Pane.getFocus() instanceof TextField)
        {
            return;
        }
        final IJeiRuntime runtime = ColonyJeiPlugin.runtime();
        if (runtime == null)
        {
            return;
        }
        final InputConstants.Key key = InputConstants.getKey(event.getKeyCode(), event.getScanCode());
        final boolean recipes = runtime.getKeyMappings().getShowRecipe().isActiveAndMatches(key);
        final boolean uses = !recipes && runtime.getKeyMappings().getShowUses().isActiveAndMatches(key);
        if (!recipes && !uses)
        {
            return;
        }
        final ItemStack stack = HoveredItem.find(screen.getWindow());
        if (stack.isEmpty())
        {
            return;
        }
        if (recipes)
        {
            JeiViewer.showRecipes(java.util.List.of(stack));
        }
        else
        {
            JeiViewer.showUses(stack);
        }
        event.setCanceled(true);
    }
}
