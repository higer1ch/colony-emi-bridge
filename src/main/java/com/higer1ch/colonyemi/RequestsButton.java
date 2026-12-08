package com.higer1ch.colonyemi;

import com.minecolonies.api.colony.buildings.modules.ICraftingBuildingModule;
import com.minecolonies.api.colony.buildings.registry.BuildingEntry;
import com.minecolonies.api.colony.requestsystem.manager.IRequestManager;
import com.minecolonies.api.colony.requestsystem.request.IRequest;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import com.minecolonies.api.crafting.ModCraftingTypes;
import com.minecolonies.api.crafting.registry.CraftingType;
import com.minecolonies.api.crafting.IGenericRecipe;
import com.minecolonies.core.colony.crafting.GenericRecipeUtils;
import com.minecolonies.core.colony.crafting.RecipeAnalyzer;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import java.util.ArrayList;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import java.util.HashSet;
import java.util.Set;
import com.minecolonies.api.colony.requestsystem.requestable.IConcreteDeliverable;
import com.minecolonies.api.colony.requestsystem.requestable.IDeliverable;
import com.minecolonies.api.util.constant.WindowConstants;
import com.minecolonies.core.client.gui.containers.WindowCrafting;
import com.minecolonies.core.client.gui.containers.WindowFurnaceCrafting;
import com.minecolonies.core.client.gui.modules.building.WindowSelectRequest;
import com.minecolonies.core.colony.buildings.moduleviews.CraftingModuleView;
import com.minecolonies.core.colony.buildings.views.AbstractBuildingView;
import com.minecolonies.core.util.DomumOrnamentumUtils;
import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.controls.ItemIcon;
import com.ldtteam.blockui.views.ScrollingList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.client.event.ScreenEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Кнопка «Открытые запросы» в окнах обучения рецептам (верстак и печь ремесленника).
 * <p>
 * В MineColonies такая кнопка есть, но видна только с JEI ({@code Compatibility.jeiProxy.isLoaded()}) и
 * показывает все запросы журнала. Ставим свою на то же место (родную прячем): тот же список запросов
 * ({@link WindowSelectRequest}), но только то, что этот ремесленник может выучить, а рецепты — в EMI или JEI.
 */
public final class RequestsButton
{
    // Позиции — как у кнопки MineColonies (WindowCrafting / WindowFurnaceCrafting: REQUEST_X_OFFSET, REQUEST_Y_OFFSET)
    private static final int CRAFTING_X = 100;
    private static final int FURNACE_X = 90;
    private static final int CENTER_Y = 70;
    private static final int NEEDS_TOP = 16;

    private RequestsButton() {}

    public static void onScreenInit(final ScreenEvent.Init.Post event)
    {
        if (event.getScreen() instanceof WindowCrafting window)
        {
            add(event, window, window.getBuildingView(), window.getMenu().getModuleId(), CRAFTING_X, false);
        }
        else if (event.getScreen() instanceof WindowFurnaceCrafting window)
        {
            add(event, window, window.getBuildingView(), window.getMenu().getModuleId(), FURNACE_X, true);
        }
    }

    private static void add(
        final ScreenEvent.Init.Post event, final AbstractContainerScreen<?> screen,
        final AbstractBuildingView building, final int moduleId, final int centerX, final boolean furnace)
    {
        if (!(building.getModuleView(moduleId) instanceof CraftingModuleView module))
        {
            return;
        }
        final int width = WindowConstants.CRAFTING_SWITCH_SIZE.width;
        final int height = WindowConstants.CRAFTING_SWITCH_SIZE.height;
        final int left = screen.getGuiLeft() + centerX - width / 2;
        final int top = screen.getGuiTop() + CENTER_Y - height;
        // Пусто — подсказка «Нет запросов», нажатие ничего не делает; подсветка только под мышью (HintButtons)
        final Component none = Component.translatable("colonyemi.needs.none");
        // С JEI у MineColonies своя кнопка на этом же месте, но без отбора: в ней все запросы журнала
        // (в их коде «todo filter?», отзыв 07.12). Прячем её и ставим свою — с тем же отбором, что с EMI
        // Без EMI и JEI рецепты открывать нечем — кнопку-список не ставим (родная MineColonies видна только с JEI)
        if (RecipeViewer.isEmi() || RecipeViewer.isJei())
        {
            hideNativeRequestsButton(event, left, top);
            // Картинка — родная кнопка-список MineColonies (вторая плитка craftingswitch.png, как в WindowCrafting)
            event.addListener(new HintButtons.Vanilla(left, top, width, height,
                WindowConstants.CRAFTING_SWITCH_TEXTURE, width + 1, 256, 256,
                () -> requests(module, learnable(module, furnace), new HashMap<>()).isEmpty(),
                Component.translatable("colonyemi.requests.tooltip"), none,
                () -> openRequests(screen, module, furnace)));
        }
        // «Понадобится строителям» — над стрелкой, в одной колонке с кнопкой-списком (она под стрелкой), тот же
        // размер и вид. Стрелка — y 35..49, надпись окна — y 8..15: кнопка 18 px на y 16 встаёт между ними
        event.addListener(new HintButtons.Vanilla(left, screen.getGuiTop() + NEEDS_TOP, width, height,
            NEEDS_TEXTURE, 0, NEEDS_TEXTURE_WIDTH, NEEDS_TEXTURE_HEIGHT,
            () -> needed(module, furnace).isEmpty(),
            Component.translatable("colonyemi.do_needs.tooltip"), none,
            () -> openNeeds(screen, module, furnace)));
    }

    /** Родная кнопка «Открытые запросы» (ImageButton ровно на месте нашей; видна только с JEI). */
    private static void hideNativeRequestsButton(final ScreenEvent.Init.Post event, final int left, final int top)
    {
        for (final net.minecraft.client.gui.components.events.GuiEventListener listener : event.getListenersList())
        {
            if (listener instanceof net.minecraft.client.gui.components.ImageButton button
                && !(button instanceof HintButtons.Vanilla)
                && button.getX() == left && button.getY() == top)
            {
                button.visible = false;
                button.active = false;
            }
        }
    }

    /**
     * Те же запросы, что покажет список MineColonies (WindowSelectRequest.getOpenRequests): запросы, ждущие игрока,
     * и их родители, — с нашим отбором. Нужно, чтобы заранее знать, пуст ли список.
     */
    private static List<IRequest<?>> requests(final CraftingModuleView module, final Set<Item> teachable,
        final Map<IRequest<?>, List<ItemStack>> items)
    {
        final List<IRequest<?>> result = new ArrayList<>();
        final IRequestManager manager = module.getBuildingView().getColony().getRequestManager();
        final Set<IToken<?>> tokens = new HashSet<>();
        tokens.addAll(manager.getPlayerResolver().getAllAssignedRequests());
        tokens.addAll(manager.getRetryingRequestResolver().getAllAssignedRequests());
        for (final IToken<?> token : tokens)
        {
            IRequest<?> request = manager.getRequestForToken(token);
            while (request != null && !result.contains(request))
            {
                if (matches(request, items, teachable))
                {
                    result.add(request);
                }
                request = request.hasParent() ? manager.getRequestForToken(request.getParent()) : null;
            }
        }
        return result;
    }

    // Календарь на кнопке-списке: сверху обычный вид, на 19 px ниже — подсвеченный (как craftingswitch.png)
    private static final ResourceLocation NEEDS_TEXTURE = new ResourceLocation(ColonyEmi.MOD_ID, "textures/gui/craftingneeds.png");
    private static final int NEEDS_TEXTURE_WIDTH = 20;
    private static final int NEEDS_TEXTURE_HEIGHT = 37;

    // ---------------------------------------------------------------- «Понадобится строителям»

    /** Ключ «выучено только что» (Taught): этот ремесленник, это окно, этот предмет. */
    private static String taughtKey(final CraftingModuleView module, final boolean furnace, final Item item)
    {
        return module.getProducer().key + (furnace ? "|furnace|" : "|crafting|") + BuiltInRegistries.ITEM.getKey(item);
    }

    private static void openNeeds(final AbstractContainerScreen<?> screen, final CraftingModuleView module, final boolean furnace)
    {
        final List<ColonyNeeds.Need> needs = needed(module, furnace);
        // Пусто — подсказка кнопки уже говорит «нет запросов»
        if (needs.isEmpty())
        {
            return;
        }
        new NeedsWindow(module, needs,
            stack -> {
                // Как с «Открытыми запросами»: вернуть окно обучения и показать рецепт в EMI или JEI, там «+» заполнит сетку
                Minecraft.getInstance().setScreen(screen);
                RecipeViewer.showRecipes(stack);
            },
            () -> Minecraft.getInstance().setScreen(screen)).open();
    }

    /** Что нужно строителям, этот ремесленник может выучить в этом окне, а в колонии этого ещё никто не умеет. */
    private static List<ColonyNeeds.Need> needed(final CraftingModuleView module, final boolean furnace)
    {
        final Set<Item> teachable = teachable(module, furnace);
        if (teachable == null)
        {
            // Не вышло узнать, что умеет ремесленник (ошибка уже в логе) — без этого список был бы чужим
            return List.of();
        }
        // Что уже умеет кто-то в колонии — заказывать это можно и так, учить не нужно
        final Set<Item> known = new HashSet<>();
        for (final IBuildingView building : module.getBuildingView().getColony().getClientBuildingManager().getBuildings().values())
        {
            for (final CraftingModuleView crafting : building.getModuleViews(CraftingModuleView.class))
            {
                crafting.getRecipes().forEach(r -> known.add(r.getPrimaryOutput().getItem()));
            }
        }
        final List<ColonyNeeds.Need> needs = new ArrayList<>();
        for (final ColonyNeeds.Need need : ColonyNeeds.otherNeeds())
        {
            final Item item = need.stack().getItem();
            if (teachable.contains(item) && !known.contains(item) && !Taught.contains(taughtKey(module, furnace, item)))
            {
                needs.add(need);
            }
        }
        return needs;
    }

    /** Клик в окне обучения: если по «Готово» — запоминаем, чему учим (результат в сетке). */
    public static void onMouseClicked(final ScreenEvent.MouseButtonPressed.Pre event)
    {
        final ItemStack result;
        final AbstractBuildingView building;
        final int moduleId;
        final boolean furnace;
        if (event.getScreen() instanceof WindowCrafting window)
        {
            result = window.getMenu().craftResult.getItem(0);
            building = window.getBuildingView();
            moduleId = window.getMenu().getModuleId();
            furnace = false;
        }
        else if (event.getScreen() instanceof WindowFurnaceCrafting window)
        {
            // Слоты печи обучения: 0 — вход, 1 — результат (ContainerCraftingFurnace)
            result = window.getMenu().getSlot(1).getItem();
            building = window.getBuildingView();
            moduleId = window.getMenu().getModuleId();
            furnace = true;
        }
        else
        {
            return;
        }
        final AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) event.getScreen();
        // «Готово» у MineColonies: x+1, y+170, 150×20 (WindowCrafting/WindowFurnaceCrafting: BUTTON_*)
        final double x = event.getMouseX() - screen.getGuiLeft();
        final double y = event.getMouseY() - screen.getGuiTop();
        if (x < 1 || x >= 151 || y < 170 || y >= 190 || result.isEmpty())
        {
            return;
        }
        // Мест под рецепты нет — MineColonies не выучит, и прятать предмет нельзя
        if (!(building.getModuleView(moduleId) instanceof CraftingModuleView module) || module.getRecipes().size() >= module.getMaxRecipes())
        {
            return;
        }
        Taught.add(taughtKey(module, furnace, result.getItem()));
    }

    private static void openRequests(final AbstractContainerScreen<?> screen, final CraftingModuleView module, final boolean furnace)
    {
        // null — не удалось узнать, что умеет ремесленник: тогда показываем всё, как MineColonies
        final Set<Item> teachable = learnable(module, furnace);
        // Какие предметы просит каждый запрос — запоминаем, пока список фильтрует запросы
        final Map<IRequest<?>, List<ItemStack>> items = new HashMap<>();
        final WindowSelectRequest window = new WindowSelectRequest(module,
            request -> matches(request, items, teachable),
            request -> {
                // Как в MineColonies: сначала вернуть окно рецептов, потом показать рецепты поверх него
                Minecraft.getInstance().setScreen(screen);
                final List<ItemStack> stacks = request == null ? List.of() : items.getOrDefault(request, List.of());
                RecipeViewer.showRecipes(stacks);
            });
        window.open();
        showLearnableIcons(window, items);
    }

    /**
     * В строке запроса «любой подходящий» (инструмент нужного уровня — Tool) MineColonies крутит все подходящие
     * предметы: у плотника — все лопаты, хотя выучить он может только деревянную (отзыв 08.12). Подменяем значок
     * на то, что этот ремесленник выучит здесь. Окно ставит поставщика строк при открытии — оборачиваем его.
     * Не вышло (MineColonies поменяла окно) — строки остаются родными.
     */
    private static void showLearnableIcons(final WindowSelectRequest window, final Map<IRequest<?>, List<ItemStack>> items)
    {
        try
        {
            final ScrollingList list = Reflect.fieldOfType(window, WindowSelectRequest.class, ScrollingList.class);
            final ScrollingList.DataProvider original = list == null ? null
                : Reflect.fieldOfType(list, ScrollingList.class, ScrollingList.DataProvider.class);
            if (original == null)
            {
                return;
            }
            list.setDataProvider(new ScrollingList.DataProvider()
            {
                @Override
                public int getElementCount()
                {
                    return original.getElementCount();
                }

                @Override
                public boolean shouldUpdate()
                {
                    return original.shouldUpdate();
                }

                @Override
                public boolean shouldUpdate(final int index)
                {
                    return original.shouldUpdate(index);
                }

                @Override
                public void updateElement(final int index, final Pane row)
                {
                    original.updateElement(index, row);
                    // Список запросов поставщик пересобирает сам (getElementCount) — берём текущий
                    final List<?> requests = Reflect.fieldOfType(original, original.getClass(), List.class);
                    if (requests == null || index < 0 || index >= requests.size()
                        || !(requests.get(index) instanceof IRequest<?> request) || request.getRequest() instanceof IConcreteDeliverable)
                    {
                        return;
                    }
                    final List<ItemStack> own = items.get(request);
                    final ItemIcon icon = row.findPaneOfTypeByID("requestStack", ItemIcon.class);
                    if (own != null && !own.isEmpty() && icon != null)
                    {
                        // Как у MineColonies: несколько предметов сменяют друг друга
                        icon.setItem(own.get((int) (System.currentTimeMillis() / 1500 % own.size())));
                    }
                }
            });
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.debug("Could not replace the request icons", e);
        }
    }

    /**
     * Что этому ремесленнику ещё есть смысл учить: может выучить в этом окне, но рецепта пока нет.
     * Без вычитания в «Открытых запросах» были и уже выученные предметы (отзыв 01.12: доски у плотника) —
     * такой запрос висит по другой причине (нет ингредиентов, занят), и учить тут нечего.
     * null — посчитать не вышло (тогда список, как у MineColonies, без отбора).
     */
    private static Set<Item> learnable(final CraftingModuleView module, final boolean furnace)
    {
        final Set<Item> teachable = teachable(module, furnace);
        if (teachable == null)
        {
            return null;
        }
        final Set<Item> result = new HashSet<>(teachable);
        module.getRecipes().forEach(r -> result.remove(r.getPrimaryOutput().getItem()));
        return result;
    }

    /**
     * Отбор как у MineColonies (WindowCrafting.matchingRequest: блоки Domum Ornamentum — не здесь), плюс то, чего
     * MineColonies не делает («todo filter?»): только запросы, рецепт для которых этот ремесленник может выучить.
     */
    private static boolean matches(final IRequest<?> request, final Map<IRequest<?>, List<ItemStack>> items, final Set<Item> teachable)
    {
        if (!DomumOrnamentumUtils.getRequestedStack(request).isEmpty())
        {
            return false;
        }
        if (request.getRequest() instanceof IConcreteDeliverable deliverable)
        {
            final List<ItemStack> requested = deliverable.getRequestedItems();
            if (teachable != null && requested.stream().noneMatch(s -> teachable.contains(s.getItem())))
            {
                return false;
            }
            items.put(request, requested);
            return true;
        }
        // «Любой подходящий» запрос (инструмент или броня нужного уровня — Tool, и т. п.): конкретных предметов в нём
        // нет. MineColonies такие отбрасывает, и у кузнеца список был всегда пуст (отзыв 07.12). Берём то, что
        // ремесленник может выучить здесь и что подходит под запрос
        if (teachable != null && request.getRequest() instanceof IDeliverable deliverable)
        {
            final List<ItemStack> requested = new ArrayList<>();
            for (final Item item : teachable)
            {
                final ItemStack stack = new ItemStack(item);
                if (deliverable.matches(stack))
                {
                    requested.add(stack);
                }
            }
            if (requested.isEmpty())
            {
                return false;
            }
            items.put(request, requested);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- что ремесленник может выучить

    /** Кэш: ключ модуля + окно → предметы. Сбрасывается, когда меняются рецепты мира (другой мир, /reload). */
    private static final Map<String, Set<Item>> TEACHABLE = new HashMap<>();
    private static RecipeManager cachedFor;
    private static Map<CraftingType, List<IGenericRecipe>> vanilla;

    /**
     * Что ремесленник может выучить в этом окне — так же, как это считает интеграция MineColonies с JEI
     * (JEIPlugin + RecipeAnalyzer.findRecipes): серверный модуль без здания и его isRecipeCompatible.
     *
     * @return предметы-результаты или null, если посчитать не вышло
     */
    private static Set<Item> teachable(final CraftingModuleView view, final boolean furnace)
    {
        try
        {
            final Level level = Minecraft.getInstance().level;
            if (level == null || view.getProducer() == null)
            {
                return null;
            }
            final RecipeManager recipes = level.getRecipeManager();
            if (recipes != cachedFor)
            {
                TEACHABLE.clear();
                vanilla = null;
                cachedFor = recipes;
            }
            final String key = view.getProducer().key + (furnace ? "|furnace" : "|crafting");
            final Set<Item> cached = TEACHABLE.get(key);
            if (cached != null)
            {
                return cached;
            }
            if (!(BuildingEntry.produceModuleWithoutBuilding(view.getProducer().key) instanceof ICraftingBuildingModule crafting))
            {
                return null;
            }
            if (vanilla == null)
            {
                vanilla = RecipeAnalyzer.buildVanillaRecipesMap(recipes, level);
            }
            // Окно верстака учит только крафту, окно печи — только плавке
            final List<CraftingType> types = furnace
                ? List.of(ModCraftingTypes.SMELTING.get())
                : List.of(ModCraftingTypes.SMALL_CRAFTING.get(), ModCraftingTypes.LARGE_CRAFTING.get());
            final Set<Item> result = new HashSet<>();
            for (final CraftingType type : types)
            {
                if (!crafting.canLearn(type))
                {
                    continue;
                }
                for (final IGenericRecipe recipe : vanilla.getOrDefault(type, List.of()))
                {
                    final IGenericRecipe safe = GenericRecipeUtils.filterInputs(recipe, crafting.getIngredientValidator());
                    if (crafting.isRecipeCompatible(safe) && !safe.getPrimaryOutput().isEmpty())
                    {
                        result.add(safe.getPrimaryOutput().getItem());
                    }
                }
            }
            TEACHABLE.put(key, result);
            return result;
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not work out what this crafter can learn, showing all requests", e);
            return null;
        }
    }
}
