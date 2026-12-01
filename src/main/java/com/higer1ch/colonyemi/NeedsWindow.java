package com.higer1ch.colonyemi;

import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.controls.Button;
import com.ldtteam.blockui.controls.ItemIcon;
import com.ldtteam.blockui.controls.Text;
import com.ldtteam.blockui.views.ScrollingList;
import com.minecolonies.core.client.gui.AbstractModuleWindow;
import com.minecolonies.core.colony.buildings.moduleviews.CraftingModuleView;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;

/**
 * Список «Понадобится строителям» в стиле «Открытых запросов» MineColonies: то же окно модуля (бумага, вкладки
 * слева, «X»), строки «сколько × предмет», «кому нужен», кнопка «Выбрать».
 * Что делает «Выбрать» и «X» — решает тот, кто открывает окно (окно каменщика или окно верстака/печи).
 */
public class NeedsWindow extends AbstractModuleWindow<CraftingModuleView>
{
    private final List<ColonyNeeds.Need> needs;
    private final ScrollingList list;
    private final Consumer<ItemStack> onSelect;

    public NeedsWindow(final CraftingModuleView module, final List<ColonyNeeds.Need> needs,
        final Consumer<ItemStack> onSelect, final Runnable onCancel)
    {
        super(module, ResourceLocation.fromNamespaceAndPath(ColonyEmi.MOD_ID, "gui/do_needs.xml"));
        this.needs = needs;
        this.onSelect = onSelect;
        findPaneOfTypeByID("title", Text.class).setText(Component.translatable("colonyemi.do_needs.title"));
        list = findPaneOfTypeByID("needs", ScrollingList.class);
        registerButton("select", this::select);
        registerButton("cancel", b -> onCancel.run());
    }

    @Override
    public void onOpened()
    {
        super.onOpened();
        list.setDataProvider(new ScrollingList.DataProvider()
        {
            @Override
            public int getElementCount()
            {
                return needs.size();
            }

            @Override
            public void updateElement(final int index, final Pane row)
            {
                final ColonyNeeds.Need need = needs.get(index);
                row.findPaneOfTypeByID("stack", ItemIcon.class).setItem(need.stack());
                // Как «1-39 Framed Бумага» у запросов: сколько не хватает и что
                row.findPaneOfTypeByID("name", Text.class)
                    .setText(Component.literal(need.count() + " ").append(need.stack().getHoverName()));
                row.findPaneOfTypeByID("who", Text.class).setText(need.who().isEmpty()
                    ? Component.translatable("colonyemi.do_needs.from_clipboard")
                    : Component.literal(String.join(", ", need.who())));
                row.findPaneOfTypeByID("select", Button.class).setText(Component.translatable("colonyemi.do_needs.select"));
            }
        });
    }

    private void select(final Button button)
    {
        final int index = list.getListElementIndexByPane(button);
        if (index >= 0 && index < needs.size())
        {
            onSelect.accept(needs.get(index).stack());
        }
    }
}
