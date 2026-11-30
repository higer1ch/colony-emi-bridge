package com.higer1ch.colonyemi;

import com.minecolonies.api.colony.IColonyManager;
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

    /** Нужный блок и сколько его не хватает. */
    public record Need(ItemStack stack, int count) {}

    public static List<Need> domumNeeds()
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
                    for (final BuildingBuilderResource resource : resources.getResources().values())
                    {
                        final ItemStack stack = resource.getItemStack();
                        add(needs, stack, resource.getAmount() - resource.getAvailable());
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
                add(needs, stack.getItemStack(), (int) stack.getAmount());
            }
        }
        return needs;
    }

    private static void add(final List<Need> needs, final ItemStack stack, final int missing)
    {
        if (missing <= 0 || stack == null || stack.isEmpty() || !DomumCutterRecipe.isDomumBlock(stack))
        {
            return;
        }
        if (!DomumCutterRecipe.isCutterCraftable(stack))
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
                needs.set(i, new Need(needs.get(i).stack(), needs.get(i).count() + missing));
                return;
            }
        }
        needs.add(new Need(stack.copyWithCount(1), missing));
    }

    /** Что уже записали в лог как «не для резака» — чтобы не повторять каждую секунду. */
    private static final java.util.Set<String> loggedSkipped = new java.util.HashSet<>();

    private static boolean contains(final List<Need> needs, final ItemStack stack)
    {
        return needs.stream().anyMatch(n -> ItemStack.isSameItemSameComponents(n.stack(), stack));
    }
}
