package com.higer1ch.colonyemi;

import com.minecolonies.core.client.gui.modules.building.DOCraftingWindow;
import com.minecolonies.core.colony.buildings.moduleviews.DOCraftingModuleView;

import java.util.List;

/**
 * «Понадобится строителям» для окна каменщика (блоки Domum Ornamentum): «Выбрать» раскладывает материалы
 * блока по входам и возвращает в окно рецептов, «X» — просто возвращает.
 */
public final class DoNeedsWindow extends NeedsWindow
{
    public DoNeedsWindow(final DOCraftingWindow origin, final DOCraftingModuleView module, final List<ColonyNeeds.Need> needs)
    {
        super(module, needs,
            stack -> {
                DoNeedsButton.fill(origin, stack);
                origin.open();
            },
            origin::open);
    }
}
