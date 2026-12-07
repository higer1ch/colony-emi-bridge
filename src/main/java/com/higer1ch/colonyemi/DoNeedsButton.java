package com.higer1ch.colonyemi;

import com.ldtteam.blockui.BOScreen;
import com.ldtteam.blockui.controls.ItemIcon;
import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlock;
import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlockComponent;
import com.ldtteam.domumornamentum.client.model.data.MaterialTextureData;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.modules.IBuildingModuleView;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.api.crafting.IRecipeStorage;
import com.minecolonies.core.client.gui.AbstractModuleWindow;
import com.minecolonies.core.client.gui.modules.building.DOCraftingWindow;
import com.minecolonies.core.colony.buildings.moduleviews.CraftingModuleView;
import com.minecolonies.core.colony.buildings.moduleviews.DOCraftingModuleView;
import com.minecolonies.core.util.DomumOrnamentumUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.ScreenEvent;

import com.ldtteam.blockui.Pane;
import net.minecraft.core.registries.BuiltInRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Окно каменщика для рецептов Domum Ornamentum ({@link DOCraftingWindow}): кнопка «Понадобится строителям».
 * <p>
 * Родной список MineColonies («Открытые запросы») показывает только блоки, которые строитель уже запросил и ждёт.
 * Здесь — все блоки DO из списков ресурсов строителей, которые этот ремесленник может делать, но рецепта на них
 * ещё нет ни у одного ремесленника колонии. Выбрал блок — входы заполняются, остаётся нажать «Учить».
 */
public final class DoNeedsButton
{
    private static final String BUTTON_ID = "colonyemi_do_needs";
    // Календарь («понадобится потом»), нарисованный на кнопке-списке MineColonies (citizen/detail_button.png),
    // — чтобы выглядела как соседняя родная кнопка «Открытые запросы» (у неё подсветки нет, у нашей тоже)
    private static final ResourceLocation ICON =
        ResourceLocation.fromNamespaceAndPath(ColonyEmi.MOD_ID, "textures/gui/button_needs.png");
    private static final ResourceLocation ICON_HIGHLIGHT =
        ResourceLocation.fromNamespaceAndPath(ColonyEmi.MOD_ID, "textures/gui/button_needs_highlight.png");

    private DoNeedsButton() {}

    public static void onScreenInit(final ScreenEvent.Init.Post event)
    {
        if (!(event.getScreen() instanceof BOScreen screen) || !(screen.getWindow() instanceof DOCraftingWindow window))
        {
            return;
        }
        if (window.findPaneByID(BUTTON_ID) != null)
        {
            return;
        }
        final HintButtons.Blockui button = new HintButtons.Blockui(() -> neededFor(window).isEmpty(),
            Component.translatable("colonyemi.do_needs.tooltip"), Component.translatable("colonyemi.needs.none"));
        button.setID(BUTTON_ID);
        button.setImage(ICON);
        button.setImageHighlight(ICON_HIGHLIGHT);
        button.setSize(16, 16);
        // Напротив «Вход1», над родной кнопкой «Открытые запросы» (layoutdocrafting.xml: request — 155,51, 16×16,
        // напротив «Вход2»; строки входов по 17 px) — по кнопке на строку, в одну колонку, того же размера
        button.setPosition(155, 34);
        button.setHandler(b -> {
            try
            {
                if (button.ready())
                {
                    open(window);
                }
            }
            catch (final RuntimeException | LinkageError e)
            {
                ColonyEmi.LOGGER.warn("Could not open the Domum Ornamentum needs list", e);
            }
        });
        try
        {
            button.addTo(window);
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not add the Domum Ornamentum needs button", e);
        }
    }

    // ---------------------------------------------------------------- выученное в этом сеансе

    /**
     * Ключ «выучено только что» (Taught): набор материалов. Без ремесленника: выученный у каменщика рецепт
     * не нужно предлагать и плотнику — колония его уже умеет (все формы из этих материалов).
     */
    private static String taughtKey(final List<String> materials)
    {
        return "do|" + String.join(",", materials);
    }

    /** Клик мышью в окне каменщика: если по «Учить» — запоминаем материалы во входах. */
    public static void onMouseClicked(final ScreenEvent.MouseButtonPressed.Pre event)
    {
        if (!(event.getScreen() instanceof BOScreen screen) || !(screen.getWindow() instanceof DOCraftingWindow window))
        {
            return;
        }
        final Pane teach = window.findPaneByID("add");
        if (teach == null || !teach.isVisible() || !teach.wasCursorInPane())
        {
            return;
        }
        final IBuildingModuleView view = BuilderExport.fieldOfType(window, AbstractModuleWindow.class, IBuildingModuleView.class);
        // Мест под рецепты нет — MineColonies не выучит, и прятать блок нельзя
        if (!(view instanceof DOCraftingModuleView module) || module.getRecipes().size() >= module.getMaxRecipes())
        {
            return;
        }
        final List<Block> inputs = new ArrayList<>();
        for (int i = 0; i < window.inputInventory.getContainerSize(); i++)
        {
            final ItemStack stack = window.inputInventory.getItem(i);
            if (!stack.isEmpty())
            {
                inputs.add(Block.byItem(stack.getItem()));
            }
        }
        if (!inputs.isEmpty())
        {
            Taught.add(taughtKey(materials(inputs)));
        }
    }

    /** Набор материалов без учёта порядка: игрок мог расставить входы вручную в другом порядке. */
    private static List<String> materials(final Collection<Block> blocks)
    {
        return blocks.stream().map(b -> BuiltInRegistries.BLOCK.getKey(b).toString()).sorted().toList();
    }

    private static void open(final DOCraftingWindow window)
    {
        final IBuildingModuleView view = BuilderExport.fieldOfType(window, AbstractModuleWindow.class, IBuildingModuleView.class);
        if (!(view instanceof DOCraftingModuleView module))
        {
            return;
        }
        final List<ColonyNeeds.Need> needs = needed(module);
        // Пусто — подсказка кнопки уже говорит «нет запросов» (HintButtons)
        if (!needs.isEmpty())
        {
            new DoNeedsWindow(window, module, needs).open();
        }
    }

    /** То же, что покажет список, — для подсказки кнопки (пусто или нет). */
    private static List<ColonyNeeds.Need> neededFor(final DOCraftingWindow window)
    {
        final IBuildingModuleView view = BuilderExport.fieldOfType(window, AbstractModuleWindow.class, IBuildingModuleView.class);
        return view instanceof DOCraftingModuleView module ? needed(module) : List.of();
    }

    /** Блоки DO, нужные строителям: этот ремесленник может их делать, а рецепта ещё нет ни у кого в колонии. */
    private static List<ColonyNeeds.Need> needed(final DOCraftingModuleView module)
    {
        final List<IRecipeStorage> known = new ArrayList<>();
        final IColonyView colony = module.getBuildingView().getColony();
        for (final IBuildingView building : colony.getClientBuildingManager().getBuildings().values())
        {
            for (final CraftingModuleView crafting : building.getModuleViews(CraftingModuleView.class))
            {
                known.addAll(crafting.getRecipes());
            }
        }

        final List<ColonyNeeds.Need> result = new ArrayList<>();
        for (final ColonyNeeds.Need need : ColonyNeeds.domumNeeds())
        {
            final ItemStack stack = need.stack();
            if (canMake(module, stack)
                && known.stream().noneMatch(r -> produces(r, stack))
                && !Taught.contains(taughtKey(materials(MaterialTextureData.readFromItemStack(stack).getTexturedComponents().values()))))
            {
                result.add(need);
            }
        }
        return result;
    }

    /**
     * Делает ли рецепт этот блок. Рецепт DO в MineColonies — сразу все формы из этих материалов: основная
     * (getPrimaryOutput) плюс остальные (getAlternateOutputs). Раньше сверяли только основную, и выученный у
     * каменщика рецепт черепицы висел у плотника, если основной формой записалась панель (отзыв 07.12).
     */
    private static boolean produces(final IRecipeStorage recipe, final ItemStack stack)
    {
        if (sameBlock(recipe.getPrimaryOutput(), stack))
        {
            return true;
        }
        for (final ItemStack output : recipe.getAlternateOutputs())
        {
            if (sameBlock(output, stack))
            {
                return true;
            }
        }
        return false;
    }

    /** Тот же блок DO: тот же предмет и те же материалы (остальные компоненты — у блока из схемы бывают лишние). */
    private static boolean sameBlock(final ItemStack a, final ItemStack b)
    {
        return !a.isEmpty() && a.is(b.getItem())
            && MaterialTextureData.readFromItemStack(a).getTexturedComponents()
                .equals(MaterialTextureData.readFromItemStack(b).getTexturedComponents());
    }

    /** Как в MineColonies (DOCraftingWindow.matchingRequest): хотя бы один материал блока подходит этому ремесленнику. */
    private static boolean canMake(final DOCraftingModuleView module, final ItemStack stack)
    {
        final MaterialTextureData textures = MaterialTextureData.readFromItemStack(stack);
        if (textures.isEmpty())
        {
            return false;
        }
        for (final Block block : textures.getTexturedComponents().values())
        {
            if (module.getIngredientValidator().test(new ItemStack(block)).orElse(false))
            {
                return true;
            }
        }
        return false;
    }

    /** Раскладывает материалы выбранного блока по входам — так же, как «Выбрать» в «Открытых запросах». */
    @SuppressWarnings("unchecked")
    static void fill(final DOCraftingWindow window, final ItemStack stack)
    {
        final IMateriallyTexturedBlock block = DomumOrnamentumUtils.getBlock(stack);
        final MaterialTextureData textures = MaterialTextureData.readFromItemStack(stack);
        if (block == null || textures.isEmpty())
        {
            return;
        }
        // Значки входов — закрытое поле окна (единственный List в классе)
        final List<ItemIcon> icons = BuilderExport.fieldOfType(window, DOCraftingWindow.class, List.class);
        int slot = 0;
        for (final IMateriallyTexturedBlockComponent component : block.getComponents())
        {
            final ItemStack material = new ItemStack(textures.getTexturedComponents().getOrDefault(component.getId(), Blocks.AIR));
            setInput(window, icons, slot++, material);
        }
        for (; slot < window.inputInventory.getContainerSize(); slot++)
        {
            setInput(window, icons, slot, ItemStack.EMPTY);
        }
        try
        {
            // Список «что получится» под входами — закрытый метод; без него входы всё равно заполнены
            final Method update = DOCraftingWindow.class.getDeclaredMethod("updateStockList");
            update.setAccessible(true);
            update.invoke(window);
        }
        catch (final ReflectiveOperationException | RuntimeException e)
        {
            ColonyEmi.LOGGER.debug("Could not refresh the Domum Ornamentum result list", e);
        }
    }

    private static void setInput(final DOCraftingWindow window, final List<ItemIcon> icons, final int slot, final ItemStack stack)
    {
        window.inputInventory.setItem(slot, stack);
        if (icons != null && slot < icons.size() && icons.get(slot) != null)
        {
            icons.get(slot).setItem(stack);
        }
    }
}
