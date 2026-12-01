package com.higer1ch.colonyemi;

import com.ldtteam.blockui.BOScreen;
import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.controls.TextField;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.config.EmiConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Клавиши EMI в окнах BlockUI. Сам EMI слушает клавиши только в окнах с инвентарём (AbstractContainerScreen),
 * а окна MineColonies — не такие, поэтому ловим нажатие сами и вызываем EMI.
 */
public final class ColonyEmiKeys
{
    private ColonyEmiKeys() {}

    public static void onKeyPressed(final ScreenEvent.KeyPressed.Pre event)
    {
        if (!(event.getScreen() instanceof BOScreen screen))
        {
            onKeyPressedInEmi(event);
            return;
        }
        if (screen.getWindow() == null)
        {
            return;
        }
        // Игрок печатает в поле ввода (поиск и т.п.) — буквы его, не наши
        if (Pane.getFocus() instanceof TextField)
        {
            return;
        }
        final boolean recipes = matches(Bind.RECIPES, event.getKeyCode(), event.getScanCode());
        final boolean uses = !recipes && matches(Bind.USES, event.getKeyCode(), event.getScanCode());
        if (!recipes && !uses)
        {
            return;
        }
        final ItemStack stack = ColonyEmiPlugin.findHoveredItem(screen.getWindow());
        if (stack.isEmpty())
        {
            return;
        }
        // EMI откроет рецепты поверх инвентаря и по выходу вернёт в него — запоминаем окно, чтобы вернуть сюда
        returnTo = screen;
        if (recipes)
        {
            // Блок Domum Ornamentum — свой рецепт резака, EMI сам таких не знает
            if (!(DomumCutterRecipe.isLoaded() && showDomumRecipe(stack)))
            {
                EmiApi.displayRecipes(EmiStack.of(stack));
            }
        }
        else
        {
            EmiApi.displayUses(EmiStack.of(usesKey(stack)));
        }
        if (!isEmiScreen(Minecraft.getInstance().screen))
        {
            // EMI ничего не открыл (рецептов нет) — мы остались в окне, возвращать некуда
            returnTo = null;
        }
        event.setCanceled(true);
    }

    /**
     * R на блоке Domum Ornamentum в окнах самого EMI (рецепты, дерево рецептов): EMI таких рецептов не знает,
     * показываем свой рецепт резака. Если окно EMI открыто поверх резака — у рецепта будет кнопка «+».
     * <p>
     * В окнах с инвентарём (и в резаке) клавиши раньше нас забирает EMI, поэтому только окна EMI.
     */
    private static void onKeyPressedInEmi(final ScreenEvent.KeyPressed.Pre event)
    {
        if (!DomumCutterRecipe.isLoaded() || !isEmiScreen(event.getScreen()) || EmiApi.isSearchFocused()
            || !matches(Bind.RECIPES, event.getKeyCode(), event.getScanCode()))
        {
            return;
        }
        // Дерево рецептов: EMI не отдаёт оттуда предмет под курсором через API — спрашиваем само окно
        if (event.getScreen() instanceof dev.emi.emi.screen.BoMScreen tree)
        {
            if (TreeClicks.onRecipeKey(tree))
            {
                event.setCanceled(true);
            }
            return;
        }
        final var hovered = EmiApi.getHoveredStack(false).getStack();
        if (hovered.getEmiStacks().size() != 1)
        {
            return;
        }
        final ItemStack stack = hovered.getEmiStacks().get(0).getItemStack();
        if (!stack.isEmpty() && DomumCutterRecipe.isDomumBlock(stack) && showDomumRecipe(stack))
        {
            event.setCanceled(true);
        }
    }

    /** Окно MineColonies, из которого открыли рецепты; null — возвращать некуда. */
    private static BOScreen returnTo;

    /** Вернуть игрока в это окно, когда он закроет окно EMI, которое сейчас откроется. */
    static void rememberReturn(final BOScreen screen)
    {
        returnTo = screen;
    }

    /**
     * EMI закрывает рецепты возвратом в инвентарь, который сам же подложил. Если это наш случай —
     * открываем вместо инвентаря окно, из которого нажали R/U (так же MineColonies возвращается
     * в предыдущее окно своей кнопкой «назад»).
     */
    public static void onScreenOpening(final ScreenEvent.Opening event)
    {
        if (returnTo == null)
        {
            return;
        }
        final Screen next = event.getNewScreen();
        if (isInventory(next) && isEmiScreen(event.getCurrentScreen()))
        {
            event.setNewScreen(returnTo);
            returnTo = null;
        }
        else if (!isInventory(next) && !isEmiScreen(next))
        {
            // Игрок ушёл куда-то ещё (закрыл всё, открыл другое окно) — больше не возвращаем
            returnTo = null;
        }
    }

    /** Инвентарь, который подкладывает EMI. В креативе игра сразу подменяет его креативным. */
    private static boolean isInventory(final Screen screen)
    {
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
    }

    private static boolean isEmiScreen(final Screen screen)
    {
        return screen != null && screen.getClass().getName().startsWith("dev.emi.emi.screen.");
    }

    /**
     * Для U у блоков Domum Ornamentum берём блок без текстур: EMI различает их по текстурам,
     * а в рецептах они записаны без них — с текстурой не совпало бы ничего.
     */
    private static ItemStack usesKey(final ItemStack stack)
    {
        if (DomumCutterRecipe.isLoaded() && DomumCutterRecipe.isDomumBlock(stack))
        {
            return new ItemStack(stack.getItem());
        }
        return stack;
    }

    /** Показать рецепт резака, если это блок DO. Отдельный метод — чтобы классы DO не грузились без DO. */
    private static boolean showDomumRecipe(final ItemStack stack)
    {
        final DomumCutterRecipe recipe = DomumCutterRecipe.forStack(stack);
        if (recipe == null)
        {
            return false;
        }
        EmiApi.displayRecipe(recipe);
        return true;
    }

    private enum Bind { RECIPES, USES }

    /** Клавиши из настроек EMI; если их там не найти (другая версия EMI) — R и U. */
    private static boolean matches(final Bind bind, final int key, final int scan)
    {
        try
        {
            return (bind == Bind.RECIPES ? EmiConfig.viewRecipes : EmiConfig.viewUses).matchesKey(key, scan);
        }
        catch (final Exception | LinkageError e)
        {
            return key == (bind == Bind.RECIPES ? GLFW.GLFW_KEY_R : GLFW.GLFW_KEY_U);
        }
    }
}
