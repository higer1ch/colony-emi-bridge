package com.higer1ch.colonyemi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.bom.MaterialNode;
import dev.emi.emi.screen.BoMScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Дерево рецептов EMI: ЛКМ или R на блоке Domum Ornamentum открывает рецепт резака (а не выбор рецептов EMI,
 * где для таких блоков ничего нет). Если дерево открыто поверх резака — у рецепта будет кнопка «+».
 * <p>
 * Использует внутренний класс EMI ({@link BoMScreen}) — при любой ошибке молча отдаём клик самому EMI.
 */
public final class TreeClicks
{
    private TreeClicks() {}

    public static void onMouseClicked(final ScreenEvent.MouseButtonPressed.Pre event)
    {
        if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT && event.getScreen() instanceof BoMScreen screen
            && openCutterRecipe(screen, event.getMouseX(), event.getMouseY()))
        {
            event.setCanceled(true);
        }
    }

    /** Для клавиши R (вызывается из {@link ColonyEmiKeys}). */
    static boolean onRecipeKey(final BoMScreen screen)
    {
        final Minecraft mc = Minecraft.getInstance();
        final double x = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        final double y = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
        return openCutterRecipe(screen, x, y);
    }

    private static boolean openCutterRecipe(final BoMScreen screen, final double mouseX, final double mouseY)
    {
        try
        {
            // BoMScreen.Hover — непубличный класс EMI, его поля читаем рефлексией
            final Object hover = screen.getHoveredStack((int) mouseX, (int) mouseY);
            if (hover == null)
            {
                return false;
            }
            if (!(field(hover, "stack") instanceof EmiIngredient hovered))
            {
                return false; // клик по рамке рецепта (свернуть/развернуть) — это EMI
            }
            DomumCutterRecipe recipe = null;
            if (field(hover, "node") instanceof MaterialNode node && node.recipe instanceof DomumCutterRecipe resolved)
            {
                recipe = resolved;
            }
            else
            {
                final ItemStack stack = single(hovered);
                if (!stack.isEmpty() && DomumCutterRecipe.isDomumBlock(stack))
                {
                    recipe = DomumCutterRecipe.forStack(stack);
                }
            }
            if (recipe == null)
            {
                return false;
            }
            EmiApi.displayRecipe(recipe);
            return true;
        }
        catch (final Exception | LinkageError e)
        {
            ColonyEmi.LOGGER.debug("EMI tree click not handled", e);
            return false;
        }
    }

    private static Object field(final Object owner, final String name) throws ReflectiveOperationException
    {
        final java.lang.reflect.Field f = owner.getClass().getField(name);
        f.setAccessible(true); // класс непубличный — без этого доступ запрещён даже к публичному полю
        return f.get(owner);
    }

    private static ItemStack single(final EmiIngredient ingredient)
    {
        return ingredient.getEmiStacks().size() == 1 ? ingredient.getEmiStacks().get(0).getItemStack() : ItemStack.EMPTY;
    }
}
