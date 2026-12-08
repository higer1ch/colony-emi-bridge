package com.higer1ch.colonyemi;

import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlock;
import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlockComponent;
import com.ldtteam.domumornamentum.client.screens.ArchitectsCutterScreen;
import com.ldtteam.domumornamentum.container.ArchitectsCutterContainer;
import com.ldtteam.domumornamentum.container.ModContainerTypes;
import com.ldtteam.domumornamentum.jei.ArchitectsCutterCategory;
import com.ldtteam.domumornamentum.recipe.architectscutter.ArchitectsCutterRecipe;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Architect's Cutter с JEI.
 * <ul>
 * <li>Кнопка «+» в рецептах резака (категория самого Domum Ornamentum в JEI): раскладывает блоки по слотам
 * и выбирает форму ({@link CutterFill}). Рецепт DO в JEI общий — в каждом слоте по кругу показаны все
 * подходящие блоки. Кладём показанный сейчас, если он есть в инвентаре, иначе первый подходящий из инвентаря.
 * Точные материалы для блока из запроса — в панели «Нужно колонии».</li>
 * <li>Панель «Нужно колонии» ({@link NeedsPanel}) — область, которую JEI обходит (закладки слева).</li>
 * </ul>
 * Класс трогает классы JEI и DO — подключать только из {@link ColonyJeiPlugin}.
 */
final class JeiCutter implements IRecipeTransferHandler<ArchitectsCutterContainer, RecipeHolder<ArchitectsCutterRecipe>>
{
    private final IRecipeTransferHandlerHelper helper;

    private JeiCutter(final IRecipeTransferHandlerHelper helper)
    {
        this.helper = helper;
    }

    static void registerTransfer(final IRecipeTransferRegistration registration)
    {
        registration.addRecipeTransferHandler(new JeiCutter(registration.getTransferHelper()), ArchitectsCutterCategory.TYPE);
    }

    static void registerGuiHandlers(final IGuiHandlerRegistration registration)
    {
        registration.addGuiContainerHandler(ArchitectsCutterScreen.class, new IGuiContainerHandler<ArchitectsCutterScreen>()
        {
            @Override
            public List<Rect2i> getGuiExtraAreas(final ArchitectsCutterScreen screen)
            {
                final NeedsPanel panel = NeedsPanel.currentFor(screen);
                return panel == null || !panel.visible ? List.of()
                    : List.of(new Rect2i(panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight()));
            }
        });
    }

    @Override
    public Class<? extends ArchitectsCutterContainer> getContainerClass()
    {
        return ArchitectsCutterContainer.class;
    }

    @Override
    public Optional<MenuType<ArchitectsCutterContainer>> getMenuType()
    {
        return Optional.of(ModContainerTypes.ARCHITECTS_CUTTER.get());
    }

    @Override
    public RecipeType<RecipeHolder<ArchitectsCutterRecipe>> getRecipeType()
    {
        return ArchitectsCutterCategory.TYPE;
    }

    /**
     * Зовётся изнутри JEI, защита guarded его не покрывает: ошибка (обновление DO или JEI поменяло классы) —
     * в лог, «+» просто не сработает.
     */
    @Override
    public IRecipeTransferError transferRecipe(final ArchitectsCutterContainer menu, final RecipeHolder<ArchitectsCutterRecipe> recipe,
        final IRecipeSlotsView slotsView, final Player player, final boolean maxTransfer, final boolean doTransfer)
    {
        try
        {
            final List<IRecipeSlotView> missing = new ArrayList<>();
            final CutterLayout layout = layout(menu, recipe.value().getBlock(), recipe.value().getCount(), slotsView, missing);
            if (layout == null)
            {
                return helper.createInternalError();
            }
            if (!missing.isEmpty())
            {
                return helper.createUserErrorForMissingSlots(Component.translatable("colonyemi.cutter.missing"), missing);
            }
            if (doTransfer)
            {
                CutterFill.fill(menu, layout, maxTransfer);
            }
            return null;
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not fill the Architect's Cutter from JEI", e);
            return helper.createInternalError();
        }
    }

    /** Раскладка по слотам рецепта JEI: вход i — компонент блока i (так их строит категория DO). */
    private static CutterLayout layout(final ArchitectsCutterContainer menu, final Block block, final int count,
        final IRecipeSlotsView slotsView, final List<IRecipeSlotView> missing)
    {
        if (!(block instanceof IMateriallyTexturedBlock doBlock))
        {
            return null;
        }
        final List<IRecipeSlotView> views = slotsView.getSlotViews(RecipeIngredientRole.INPUT);
        final List<IMateriallyTexturedBlockComponent> components = new ArrayList<>(doBlock.getComponents());
        final List<List<ItemStack>> inputs = new ArrayList<>();
        final List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < components.size() && i < views.size(); i++)
        {
            final IRecipeSlotView view = views.get(i);
            final List<ItemStack> options = view.getItemStacks().toList();
            if (options.isEmpty())
            {
                continue;
            }
            final ItemStack shown = view.getDisplayedItemStack().orElse(options.get(0));
            ItemStack pick = has(menu, shown) ? shown : options.stream().filter(s -> has(menu, s)).findFirst().orElse(null);
            if (pick == null)
            {
                if (components.get(i).isOptional())
                {
                    continue;
                }
                if (!CutterFill.isCreative())
                {
                    missing.add(view);
                    continue;
                }
                // В креативе недостающее выдаст CutterFill
                pick = shown;
            }
            inputs.add(List.of(pick.copyWithCount(1)));
            slots.add(i);
        }
        if (inputs.isEmpty() && missing.isEmpty())
        {
            return null;
        }
        return new CutterLayout(new ItemStack(block, Math.max(1, count)), inputs, slots);
    }

    /** Есть ли такой блок у игрока: в инвентаре или уже в резаке (его оттуда сначала вынем). */
    private static boolean has(final ArchitectsCutterContainer menu, final ItemStack stack)
    {
        for (int s = 0; s < menu.slots.size(); s++)
        {
            if (s != CutterFill.inputSlotCount(menu) && menu.getSlot(s).getItem().is(stack.getItem()))
            {
                return true;
            }
        }
        return false;
    }
}
