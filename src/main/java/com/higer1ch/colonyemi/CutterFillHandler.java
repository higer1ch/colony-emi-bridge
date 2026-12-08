package com.higer1ch.colonyemi;

import com.ldtteam.domumornamentum.container.ArchitectsCutterContainer;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Кнопка «+» в рецепте резака EMI ({@link DomumCutterRecipe}), открытом поверх Architect's Cutter:
 * раскладывает блоки по слотам резака и выбирает форму ({@link CutterFill}).
 * <p>
 * Всё делается обычными кликами игрока — как если бы он сам перекладывал предметы и жал кнопки резака,
 * поэтому на сервере ни этот мод, ни EMI не нужны.
 * <p>
 * Shift + «+» кладёт по стаку (сколько есть, до 64) вместо одной штуки.
 */
public final class CutterFillHandler implements EmiRecipeHandler<ArchitectsCutterContainer>
{
    @Override
    public EmiPlayerInventory getInventory(final AbstractContainerScreen<ArchitectsCutterContainer> screen)
    {
        // Не EmiPlayerInventory.of(player): он сам спрашивает инвентарь у этого обработчика — бесконечная рекурсия
        final ArchitectsCutterContainer menu = screen.getMenu();
        final List<EmiStack> stacks = new ArrayList<>();
        for (int s = CutterFill.inputSlotCount(menu) + 1; s < menu.slots.size(); s++)
        {
            final ItemStack stack = menu.getSlot(s).getItem();
            if (!stack.isEmpty())
            {
                stacks.add(EmiStack.of(stack, stack.getCount()));
            }
        }
        return new EmiPlayerInventory(stacks);
    }

    @Override
    public boolean supportsRecipe(final EmiRecipe recipe)
    {
        return recipe instanceof DomumCutterRecipe;
    }

    @Override
    public boolean canCraft(final EmiRecipe recipe, final EmiCraftContext<ArchitectsCutterContainer> context)
    {
        // В креативе недостающее выдадим сами (см. giveCreative)
        return isCreative() || context.getInventory().canCraft(recipe);
    }

    private static boolean isCreative()
    {
        return CutterFill.isCreative();
    }

    /**
     * «+» вызывается изнутри EMI, защита guarded его не покрывает. Внутри — классы резака DO: если обновление
     * их поменяет, «+» просто не сработает (ошибка в логе), а игра не упадёт.
     */
    @Override
    public boolean craft(final EmiRecipe emiRecipe, final EmiCraftContext<ArchitectsCutterContainer> context)
    {
        try
        {
            if (!(emiRecipe instanceof DomumCutterRecipe recipe) || !CutterFill.fill(context.getScreenHandler(), recipe.layout(), context.getAmount() > 1))
            {
                return false;
            }
            Minecraft.getInstance().setScreen(context.getScreen());
            return true;
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not fill the Architect's Cutter", e);
            return false;
        }
    }
}
