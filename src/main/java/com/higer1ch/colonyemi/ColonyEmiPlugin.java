package com.higer1ch.colonyemi;

import com.ldtteam.blockui.BOScreen;
import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.controls.ItemIcon;
import com.ldtteam.blockui.views.BOWindow;
import com.ldtteam.blockui.views.View;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.api.stack.Comparison;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Подсказывает EMI, какой предмет под курсором в окнах BlockUI (все окна MineColonies и Structurize:
 * планшет, списки ресурсов, запросы, окна хижин). После этого в них работают клавиши EMI:
 * R — рецепты, U — где используется, A — в избранное.
 * <p>
 * Как ищем: BlockUI при каждой отрисовке запоминает у каждого элемента, был ли над ним курсор
 * ({@link Pane#wasCursorInPane()}). Проходим по дереву элементов открытого окна и берём иконку предмета,
 * над которой курсор. Скрытые ветки пропускаем — у них эта отметка могла остаться с прошлых кадров.
 */
@EmiEntrypoint
public class ColonyEmiPlugin implements EmiPlugin
{
    @Override
    public void register(final EmiRegistry registry)
    {
        registry.addStackProvider(BOScreen.class, (screen, mouseX, mouseY) -> {
            final BOWindow window = screen.getWindow();
            if (window == null)
            {
                return EmiStackInteraction.EMPTY;
            }
            final ItemStack stack = findHoveredItem(window);
            return stack.isEmpty() ? EmiStackInteraction.EMPTY : new EmiStackInteraction(EmiStack.of(stack));
        });
        registry.addCategory(BuilderMaterialsRecipe.BUILDER.category());
        registry.addCategory(BuilderMaterialsRecipe.REQUESTS.category());
        // «+» в рецептах крафта и плавки для окон обучения ремесленника: заполняет сетку без предметов, как JEI
        registry.addRecipeHandler(com.minecolonies.api.inventory.ModContainers.craftingGrid.get(), new TeachingFillHandler.Crafting());
        registry.addRecipeHandler(com.minecolonies.api.inventory.ModContainers.craftingFurnace.get(), new TeachingFillHandler.Furnace());
        if (DomumCutterRecipe.isLoaded())
        {
            registerDomum(registry);
        }
    }

    /** Категория «Architect's Cutter» для рецептов блоков Domum Ornamentum (сами рецепты собираются при нажатии R). */
    private static void registerDomum(final EmiRegistry registry)
    {
        registry.addCategory(DomumCutterRecipe.category());
        registry.addWorkstation(DomumCutterRecipe.category(), DomumCutterRecipe.cutter());
        // Кнопка «+» в рецепте резака: разложить блоки по слотам и выбрать вариант
        registry.addRecipeHandler(com.ldtteam.domumornamentum.container.ModContainerTypes.ARCHITECTS_CUTTER.get(), new CutterFillHandler());
        // Панель «Нужно колонии» и кнопка «EMI» у резака — боковые панели EMI их обходят
        registry.addExclusionArea(com.ldtteam.domumornamentum.client.screens.ArchitectsCutterScreen.class, (screen, out) -> {
            final NeedsPanel panel = NeedsPanel.currentFor(screen);
            if (panel != null)
            {
                out.accept(new dev.emi.emi.api.widget.Bounds(panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight()));
            }
            out.accept(new dev.emi.emi.api.widget.Bounds(screen.getGuiLeft() + screen.getXSize() + 2, screen.getGuiTop(), 26, 16));
        });
        // Блоки DO с разными текстурами — разные блоки: иначе дерево рецептов сольёт их в один
        for (final Item item : BuiltInRegistries.ITEM)
        {
            if (DomumCutterRecipe.isDomumBlock(new ItemStack(item)))
            {
                registry.setDefaultComparison(item, Comparison.compareComponents());
            }
        }
    }

    /**
     * Иконка предмета под курсором внутри pane (включая вложенные). Если подходящих несколько,
     * берём ту, что рисуется последней, — она сверху.
     */
    static ItemStack findHoveredItem(final Pane pane)
    {
        if (!pane.isVisible())
        {
            return ItemStack.EMPTY;
        }
        ItemStack found = ItemStack.EMPTY;
        if (pane instanceof View view)
        {
            for (final Pane child : view.getChildren())
            {
                final ItemStack inChild = findHoveredItem(child);
                if (!inChild.isEmpty())
                {
                    found = inChild;
                }
            }
        }
        if (found.isEmpty() && pane instanceof ItemIcon icon && pane.wasCursorInPane())
        {
            final ItemStack item = icon.getItem();
            if (item != null && !item.isEmpty())
            {
                return item;
            }
        }
        return found;
    }
}
