package com.higer1ch.colonyemi;

import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.ICitizenDataView;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.core.colony.buildings.moduleviews.BuildingResourcesModuleView;
import com.minecolonies.core.colony.buildings.utils.BuildingBuilderResource;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Какие блоки Domum Ornamentum (из тех, что делаются в резаке) сейчас нужны колонии: чего не хватает строителям (данные строителей
 * MineColonies сама присылает клиенту вместе со зданиями) плюс блоки DO из последнего списка, открытого
 * кнопкой «EMI» в планшете или у строителя (запросы колонии на клиенте без окна планшета не достать).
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
        try
        {
            final IColonyView colony = IColonyManager.getInstance().getClosestColonyView(mc.level, mc.player.blockPosition());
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
        // Запросы из последнего открытого списка (планшет) — добавляем то, чего ещё нет
        for (final EmiIngredient ingredient : BuilderExport.lastMaterials())
        {
            if (ingredient instanceof EmiStack stack && !contains(needs, stack.getItemStack()))
            {
                add(needs, stack.getItemStack(), (int) stack.getAmount(), null, domum);
            }
        }
        return needs;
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
