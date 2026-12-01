package com.higer1ch.colonyemi;

import com.ldtteam.blockui.BOScreen;
import com.ldtteam.blockui.views.BOWindow;
import com.minecolonies.api.colony.requestsystem.request.IRequest;
import com.minecolonies.api.colony.requestsystem.requestable.IDeliverable;
import com.minecolonies.api.colony.buildings.modules.IBuildingModuleView;
import com.minecolonies.core.client.gui.AbstractModuleWindow;
import com.minecolonies.core.client.gui.WindowClipBoard;
import com.minecolonies.core.client.gui.modules.building.WindowBuilderResModule;
import com.minecolonies.core.client.gui.WindowResourceList;
import com.minecolonies.core.client.gui.modules.RequestTreeWindowModule;
import com.minecolonies.core.colony.buildings.moduleviews.BuildingResourcesModuleView;
import com.minecolonies.core.colony.buildings.utils.BuildingBuilderResource;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingBuilder;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.bom.BoM;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Кнопки «EMI» в окнах MineColonies: собирают список (чего не хватает строителю / что просит колония)
 * и открывают его в дереве рецептов EMI — что скрафтить и из чего. Окна MineColonies не подменяем:
 * кнопка добавляется в уже открытое окно кодом.
 */
public final class BuilderExport
{
    private static final String BUTTON_ID = "colonyemi_export";
    /** Мини-кнопка MineColonies с иконкой книги рецептов; при наведении — светлее. */
    private static final ResourceLocation BUTTON_TEXTURE =
        ResourceLocation.fromNamespaceAndPath(ColonyEmi.MOD_ID, "textures/gui/button_emi.png");
    private static final ResourceLocation BUTTON_TEXTURE_HIGHLIGHT =
        ResourceLocation.fromNamespaceAndPath(ColonyEmi.MOD_ID, "textures/gui/button_emi_highlight.png");

    private BuilderExport() {}

    public static void onScreenInit(final ScreenEvent.Init.Post event)
    {
        if (!(event.getScreen() instanceof BOScreen screen))
        {
            return;
        }
        if (screen.getWindow() instanceof WindowResourceList window)
        {
            // Справа от имени строителя
            addButton(screen, window, 168, 22, "colonyemi.export.tooltip", "colonyemi.export.empty",
                BuilderMaterialsRecipe.BUILDER, () -> builderMaterials(window));
        }
        else if (screen.getWindow() instanceof WindowBuilderResModule window)
        {
            // Вкладка «Ресурсы» в самой хижине строителя — правый верхний угол листа
            // (зеркально кнопке Crafters Ahead в левом углу, если она есть): внутри листа
            // (бумага — x 9..182, с рваным краем), справа от заголовка (он до x=160)
            addButton(screen, window, 162, 11, "colonyemi.export.tooltip", "colonyemi.export.empty",
                BuilderMaterialsRecipe.BUILDER, () -> missingOf(moduleOf(window)));
        }
        else if (screen.getWindow() instanceof WindowClipBoard window)
        {
            // В левом верхнем углу, напротив кнопки «!»: справа от заголовка места нет
            // (по-русски «Открытые запросы» длиннее и доходит почти до «!»)
            addButton(screen, window, 26, 23, "colonyemi.export.requests.tooltip", "colonyemi.export.requests.empty",
                BuilderMaterialsRecipe.REQUESTS, () -> requestedItems(window));
        }
    }

    private static void addButton(
        final BOScreen screen, final BOWindow window, final int x, final int y, final String tooltip, final String emptyTooltip,
        final BuilderMaterialsRecipe.Kind kind, final Supplier<List<EmiIngredient>> materials)
    {
        if (window.findPaneByID(BUTTON_ID) != null)
        {
            return;
        }
        // Пустой список — подсказка «Нет открытых запросов» / «Строителю ничего не нужно», нажатие ничего не делает
        final HintButtons.Blockui button = new HintButtons.Blockui(() -> materials.get().isEmpty(),
            Component.translatable(tooltip), Component.translatable(emptyTooltip));
        button.setID(BUTTON_ID);
        button.setImage(BUTTON_TEXTURE);
        button.setImageHighlight(BUTTON_TEXTURE_HIGHLIGHT);
        button.setSize(14, 15);
        button.setPosition(x, y);
        button.setHandler(b -> {
            try
            {
                if (button.ready())
                {
                    openTree(screen, kind, materials.get());
                }
            }
            catch (final RuntimeException | LinkageError e)
            {
                ColonyEmi.LOGGER.warn("Could not export to EMI", e);
            }
        });
        try
        {
            button.addTo(window);
        }
        catch (final RuntimeException | LinkageError e)
        {
            // Не роняем игру из-за кнопки: в худшем случае её просто не будет
            ColonyEmi.LOGGER.warn("Could not add the EMI button", e);
        }
    }

    private static void openTree(final BOScreen screen, final BuilderMaterialsRecipe.Kind kind, final List<EmiIngredient> materials)
    {
        if (materials.isEmpty())
        {
            // Пустой список: подсказка кнопки уже говорит «нет запросов» (HintButtons)
            return;
        }
        final BuilderMaterialsRecipe recipe = new BuilderMaterialsRecipe(kind, materials);
        ColonyEmiKeys.rememberReturn(screen);
        lastGoal = recipe;
        lastMaterials = materials;
        try
        {
            setGoal(recipe, materials);
            // Дерево EMI открывает только поверх своего экрана рецептов (или инвентаря),
            // из окна MineColonies — молча ничего. Поэтому сперва список, потом дерево поверх него.
            EmiApi.displayRecipe(recipe);
            EmiApi.viewRecipeTree();
        }
        catch (final Exception | LinkageError e)
        {
            // Внутренний API дерева EMI поменялся — хотя бы показываем список
            ColonyEmi.LOGGER.warn("EMI recipe tree failed, showing the list instead", e);
            EmiApi.displayRecipe(recipe);
        }
    }

    /** Последний список, открытый кнопкой «EMI» (строитель или планшет) — его же открывает кнопка у резака. */
    private static BuilderMaterialsRecipe lastGoal;
    private static List<EmiIngredient> lastMaterials = List.of();

    /** Последний открытый список (пустой, если кнопку «EMI» ещё не жали). */
    static List<EmiIngredient> lastMaterials()
    {
        return lastMaterials;
    }

    /**
     * Снова сделать целью дерева последний открытый список. false — списка ещё не было
     * (или внутренний API дерева EMI поменялся).
     */
    static boolean restoreLastGoal()
    {
        if (lastGoal == null)
        {
            return false;
        }
        try
        {
            setGoal(lastGoal, lastMaterials);
            return true;
        }
        catch (final Exception | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not restore the EMI recipe tree", e);
            return false;
        }
    }

    private static void setGoal(final BuilderMaterialsRecipe recipe, final List<EmiIngredient> materials)
    {
        BoM.setGoal(recipe);
        if (DomumCutterRecipe.isLoaded())
        {
            resolveDomum(materials);
        }
    }

    /** Блоки DO в дереве раскладываем через резак — сам EMI их рецептов не знает. */
    private static void resolveDomum(final List<EmiIngredient> materials)
    {
        for (final EmiIngredient material : materials)
        {
            if (material instanceof EmiStack stack)
            {
                final DomumCutterRecipe cutter = DomumCutterRecipe.forStack(stack.getItemStack());
                if (cutter != null)
                {
                    BoM.addResolution(EmiStack.of(stack.getItemStack()), cutter);
                }
            }
        }
    }

    // ---- Строитель ----

    /** Сколько каждого ресурса строителю ещё не хватает (нужно минус уже лежит у него). */
    private static List<EmiIngredient> builderMaterials(final WindowResourceList window)
    {
        final BuildingBuilder.View builder = fieldOfType(window, WindowResourceList.class, BuildingBuilder.View.class);
        if (builder == null)
        {
            return List.of();
        }
        return missingOf(builder.getModuleViewByType(BuildingResourcesModuleView.class));
    }

    /** Модуль ресурсов вкладки хижины (поле moduleView у окна модуля). */
    private static BuildingResourcesModuleView moduleOf(final WindowBuilderResModule window)
    {
        final IBuildingModuleView view = fieldOfType(window, AbstractModuleWindow.class, IBuildingModuleView.class);
        return view instanceof BuildingResourcesModuleView resources ? resources : null;
    }

    private static List<EmiIngredient> missingOf(final BuildingResourcesModuleView module)
    {
        if (module == null)
        {
            return List.of();
        }
        final List<BuildingBuilderResource> resources = new ArrayList<>(module.getResources().values());
        resources.sort(Comparator.comparing(BuildingBuilderResource::getName));

        final List<EmiIngredient> result = new ArrayList<>();
        for (final BuildingBuilderResource resource : resources)
        {
            final int missing = resource.getAmount() - resource.getAvailable();
            final ItemStack stack = resource.getItemStack();
            if (missing > 0 && stack != null && !stack.isEmpty())
            {
                result.add(EmiStack.of(stack.copyWithCount(1), missing));
            }
        }
        return result;
    }

    // ---- Журнал ----

    /**
     * Что просят открытые запросы колонии — ровно те, что сейчас показаны в журнале (с учётом «!»).
     * Одинаковые предметы складываем. Если запросу подходит любой из нескольких предметов
     * (инструменты, теги) — слот перебирает варианты.
     */
    private static List<EmiIngredient> requestedItems(final WindowClipBoard window)
    {
        final RequestTreeWindowModule module = fieldOfType(window, WindowClipBoard.class, RequestTreeWindowModule.class);
        if (module == null)
        {
            return List.of();
        }
        final Collection<IRequest<?>> requests = openRequests(module);

        final Map<ItemStack, Integer> single = new LinkedHashMap<>();
        final List<ItemStack> keys = new ArrayList<>();
        final List<EmiIngredient> anyOf = new ArrayList<>();
        for (final IRequest<?> request : requests)
        {
            final List<ItemStack> options = request.getDisplayStacks().stream().filter(s -> !s.isEmpty()).toList();
            if (options.isEmpty())
            {
                continue;
            }
            final int count = request.getRequest() instanceof IDeliverable deliverable
                ? Math.max(1, deliverable.getCount())
                : Math.max(1, options.get(0).getCount());
            if (options.size() == 1)
            {
                final ItemStack key = findSame(keys, options.get(0));
                single.merge(key, count, Integer::sum);
            }
            else
            {
                anyOf.add(EmiIngredient.of(options.stream().map(s -> EmiStack.of(s.copyWithCount(1))).toList(), count));
            }
        }

        final List<EmiIngredient> result = new ArrayList<>();
        single.forEach((stack, count) -> result.add(EmiStack.of(stack, count)));
        result.addAll(anyOf);
        return result;
    }

    /** Тот же предмет (с теми же компонентами), что уже встречался, — чтобы сложить количество. */
    private static ItemStack findSame(final List<ItemStack> keys, final ItemStack stack)
    {
        for (final ItemStack key : keys)
        {
            if (ItemStack.isSameItemSameComponents(key, stack))
            {
                return key;
            }
        }
        final ItemStack key = stack.copyWithCount(1);
        keys.add(key);
        return key;
    }

    /** Открытые запросы журнала. Метод у MineColonies закрытый, зовём его через рефлексию. */
    @SuppressWarnings("unchecked")
    private static Collection<IRequest<?>> openRequests(final RequestTreeWindowModule module)
    {
        try
        {
            final Method method = RequestTreeWindowModule.class.getDeclaredMethod("getOpenRequests");
            method.setAccessible(true);
            return (Collection<IRequest<?>>) method.invoke(module);
        }
        catch (final ReflectiveOperationException | RuntimeException e)
        {
            ColonyEmi.LOGGER.warn("Could not read open requests from the clipboard", e);
            return List.of();
        }
    }

    /** Закрытое поле окна MineColonies — ищем по типу, а не по имени (имена могут смениться). */
    static <T> T fieldOfType(final Object owner, final Class<?> ownerClass, final Class<T> type)
    {
        for (final Field field : ownerClass.getDeclaredFields())
        {
            if (type.isAssignableFrom(field.getType()))
            {
                try
                {
                    field.setAccessible(true);
                    return type.cast(field.get(owner));
                }
                catch (final ReflectiveOperationException | RuntimeException e)
                {
                    return null;
                }
            }
        }
        return null;
    }
}
