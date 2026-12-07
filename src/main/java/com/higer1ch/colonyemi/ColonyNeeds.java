package com.higer1ch.colonyemi;

import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.ICitizenDataView;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.core.colony.buildings.moduleviews.BuildingResourcesModuleView;
import com.minecolonies.core.colony.buildings.utils.BuildingBuilderResource;
import com.minecolonies.api.colony.requestsystem.manager.IRequestManager;
import com.minecolonies.api.colony.requestsystem.request.IRequest;
import com.minecolonies.api.colony.requestsystem.requestable.IDeliverable;
import com.minecolonies.api.colony.requestsystem.requestable.MinimumStack;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Какие блоки Domum Ornamentum (из тех, что делаются в резаке) сейчас нужны колонии: чего не хватает строителям (данные строителей
 * MineColonies сама присылает клиенту вместе со зданиями) плюс открытые запросы колонии, как в планшете
 * (их MineColonies тоже присылает клиенту вместе с колонией).
 */
public final class ColonyNeeds
{
    private ColonyNeeds() {}

    /**
     * Нужный блок, сколько его не хватает и кому (имена строителей; пусто — блок из списка планшета).
     */
    public record Need(ItemStack stack, int count, List<String> who) {}

    /** Блоки Domum Ornamentum, которые делаются в резаке. */
    public static List<Need> domumNeeds()
    {
        return collect(true);
    }

    /** Всё остальное, что нужно строителям (обычные предметы, без блоков Domum Ornamentum). */
    public static List<Need> otherNeeds()
    {
        return collect(false);
    }

    private static List<Need> collect(final boolean domum)
    {
        final List<Need> needs = new ArrayList<>();
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null)
        {
            return needs;
        }
        IColonyView colony = null;
        try
        {
            colony = IColonyManager.getInstance().getClosestColonyView(mc.level, mc.player.blockPosition());
            if (colony != null)
            {
                for (final IBuildingView building : colony.getClientBuildingManager().getBuildings().values())
                {
                    final BuildingResourcesModuleView resources = building.getModuleViewByType(BuildingResourcesModuleView.class);
                    if (resources == null)
                    {
                        continue;
                    }
                    final String who = builderName(colony, building);
                    for (final BuildingBuilderResource resource : resources.getResources().values())
                    {
                        final ItemStack stack = resource.getItemStack();
                        add(needs, stack, resource.getAmount() - resource.getAvailable(), who, domum);
                    }
                }
            }
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.debug("Could not read colony needs", e);
        }
        // Открытые запросы колонии (как в планшете) — добавляем то, чего ещё нет.
        // Раньше здесь был снимок последнего списка, выгруженного книгой EMI, и отменённый запрос висел
        // до перезахода (отзыв 07.12: доски, однажды выставленные топливом). Теперь читаем живые запросы.
        if (colony != null)
        {
            for (final ItemStack stack : openRequestStacks(colony))
            {
                if (!contains(needs, stack))
                {
                    add(needs, stack, stack.getCount(), null, domum);
                }
            }
        }
        return needs;
    }

    /**
     * Что сейчас просят открытые запросы колонии — те же, что планшет MineColonies показывает по умолчанию
     * (WindowClipBoard.getOpenRequests без «!»): запросы, ждущие игрока, поднятые до корня; без минимального
     * запаса и без заказов наперёд (async). Берём только запросы на один конкретный предмет — запросы
     * «на выбор» (топливо из нескольких, инструменты) здесь не к месту. Одинаковые предметы складываем.
     */
    private static List<ItemStack> openRequestStacks(final IColonyView colony)
    {
        final List<ItemStack> result = new ArrayList<>();
        try
        {
            final IRequestManager manager = colony.getRequestManager();
            if (manager == null)
            {
                return result;
            }
            final Set<IToken<?>> async = new HashSet<>();
            for (final ICitizenDataView citizen : colony.getCitizens().values())
            {
                if (citizen.getJobView() != null)
                {
                    async.addAll(citizen.getJobView().getAsyncRequests());
                }
            }
            final Set<IToken<?>> tokens = new HashSet<>();
            tokens.addAll(manager.getPlayerResolver().getAllAssignedRequests());
            tokens.addAll(manager.getRetryingRequestResolver().getAllAssignedRequests());
            final Set<IToken<?>> seen = new HashSet<>();
            for (final IToken<?> token : tokens)
            {
                IRequest<?> request = manager.getRequestForToken(token);
                while (request != null && request.hasParent())
                {
                    request = manager.getRequestForToken(request.getParent());
                }
                if (request == null || !seen.add(request.getId()) || async.contains(request.getId())
                    || request.getRequest() instanceof MinimumStack)
                {
                    continue;
                }
                final List<ItemStack> options = request.getDisplayStacks().stream().filter(s -> !s.isEmpty()).toList();
                if (options.size() != 1)
                {
                    continue;
                }
                final int count = request.getRequest() instanceof IDeliverable deliverable
                    ? Math.max(1, deliverable.getCount())
                    : Math.max(1, options.get(0).getCount());
                merge(result, options.get(0), count);
            }
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.debug("Could not read open requests", e);
        }
        return result;
    }

    private static void merge(final List<ItemStack> list, final ItemStack stack, final int count)
    {
        for (int i = 0; i < list.size(); i++)
        {
            if (ItemStack.isSameItemSameComponents(list.get(i), stack))
            {
                list.set(i, list.get(i).copyWithCount(list.get(i).getCount() + count));
                return;
            }
        }
        list.add(stack.copyWithCount(count));
    }

    /** Имя строителя (колониста) или, если строителя нет, название хижины. */
    private static String builderName(final IColonyView colony, final IBuildingView building)
    {
        for (final int id : building.getAllAssignedCitizens())
        {
            final ICitizenDataView citizen = colony.getCitizen(id);
            if (citizen != null)
            {
                return citizen.getName();
            }
        }
        return net.minecraft.network.chat.Component.translatable(building.getBuildingDisplayName()).getString();
    }

    private static void add(final List<Need> needs, final ItemStack stack, final int missing, final String who, final boolean domum)
    {
        if (missing <= 0 || stack == null || stack.isEmpty())
        {
            return;
        }
        final boolean isDomum = DomumCutterRecipe.isLoaded() && DomumCutterRecipe.isDomumBlock(stack);
        if (isDomum != domum)
        {
            return;
        }
        if (domum && !DomumCutterRecipe.isCutterCraftable(stack))
        {
            final String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (loggedSkipped.add(id))
            {
                ColonyEmi.LOGGER.debug("[colonyemi] not in the cutter panel (no Architect's Cutter recipe for its block): {} / {}",
                    id, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(((net.minecraft.world.item.BlockItem) stack.getItem()).getBlock()));
            }
            return;
        }
        for (int i = 0; i < needs.size(); i++)
        {
            if (ItemStack.isSameItemSameComponents(needs.get(i).stack(), stack))
            {
                final Need old = needs.get(i);
                final List<String> names = new ArrayList<>(old.who());
                if (who != null && !names.contains(who))
                {
                    names.add(who);
                }
                needs.set(i, new Need(old.stack(), old.count() + missing, names));
                return;
            }
        }
        needs.add(new Need(stack.copyWithCount(1), missing, who == null ? List.of() : List.of(who)));
    }

    /** Что уже записали в лог как «не для резака» — чтобы не повторять каждую секунду. */
    private static final java.util.Set<String> loggedSkipped = new java.util.HashSet<>();

    private static boolean contains(final List<Need> needs, final ItemStack stack)
    {
        return needs.stream().anyMatch(n -> ItemStack.isSameItemSameComponents(n.stack(), stack));
    }
}
