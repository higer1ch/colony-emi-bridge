package com.higer1ch.colonyemi;

import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.controls.ItemIcon;
import com.ldtteam.blockui.views.View;
import net.minecraft.world.item.ItemStack;

/** Предмет под курсором в окне BlockUI (MineColonies). Без EMI и JEI — нужен обоим. */
public final class HoveredItem
{
    private HoveredItem() {}

    /**
     * Иконка предмета под курсором внутри pane (включая вложенные). Если подходящих несколько,
     * берём ту, что рисуется последней, — она сверху.
     */
    public static ItemStack find(final Pane pane)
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
                final ItemStack inChild = find(child);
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
