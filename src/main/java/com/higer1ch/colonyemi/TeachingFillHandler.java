package com.higer1ch.colonyemi;

import com.minecolonies.api.inventory.container.ContainerCrafting;
import com.minecolonies.api.inventory.container.ContainerCraftingFurnace;
import com.minecolonies.core.network.messages.server.TransferRecipeCraftingTeachingMessage;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * «+» в EMI для окон обучения рецептам ремесленника (верстак и печь) — так же, как это делает MineColonies с JEI
 * (PrivateCraftingTeachingTransferHandler / PrivateSmeltingTeachingTransferHandler): сетка обучения «призрачная»,
 * предметы в неё кладутся копиями и не берутся из инвентаря, ничего не тратится. Без предметов в инвентаре «+»
 * работает в творческом режиме, а в выживании — только с настройкой teachWithoutItems (по умолчанию выкл).
 */
public final class TeachingFillHandler
{
    private TeachingFillHandler() {}

    /**
     * Инвентарь игрока для EMI: по нему EMI подсвечивает недостающие ингредиенты и решает, активна ли «+».
     * Не EmiPlayerInventory.of(player): он сам спрашивает инвентарь у этого обработчика — бесконечная рекурсия.
     */
    private static EmiPlayerInventory playerInventory()
    {
        final LocalPlayer player = Minecraft.getInstance().player;
        final List<EmiStack> stacks = new java.util.ArrayList<>();
        if (player != null)
        {
            for (final ItemStack stack : player.getInventory().items)
            {
                if (!stack.isEmpty())
                {
                    stacks.add(EmiStack.of(stack, stack.getCount()));
                }
            }
        }
        return new EmiPlayerInventory(stacks);
    }

    /**
     * Можно ли учить рецепт, не имея предметов. Сетка обучения «призрачная» и ничего не тратит, поэтому технически
     * предметы не нужны. Но в выживании это по умолчанию выключено (отзыв 01.12: удобно, но должно быть опцией):
     * в творческом режиме — всегда, в выживании — только с настройкой teachWithoutItems.
     */
    private static boolean itemsNotNeeded()
    {
        final LocalPlayer player = Minecraft.getInstance().player;
        return (player != null && player.getAbilities().instabuild) || ColonyEmiConfig.teachWithoutItems();
    }

    private static boolean haveItems(final EmiRecipe recipe, final EmiCraftContext<?> context)
    {
        return itemsNotNeeded() || context.getInventory().canCraft(recipe);
    }

    /**
     * «+» вызывается изнутри EMI, защита guarded его не покрывает. Сообщение и контейнеры — внутренние классы
     * MineColonies: если обновление их поменяет, «+» просто не сработает, а игра не упадёт.
     */
    private static boolean safely(final java.util.function.BooleanSupplier action)
    {
        try
        {
            return action.getAsBoolean();
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not fill the teaching grid", e);
            return false;
        }
    }

    private static ItemStack first(final EmiIngredient ingredient)
    {
        final List<EmiStack> stacks = ingredient.getEmiStacks();
        return stacks.isEmpty() ? ItemStack.EMPTY : stacks.get(0).getItemStack().copyWithCount(1);
    }

    // ---------------------------------------------------------------- верстак

    public static final class Crafting implements EmiRecipeHandler<ContainerCrafting>
    {
        @Override
        public EmiPlayerInventory getInventory(final AbstractContainerScreen<ContainerCrafting> screen)
        {
            return playerInventory();
        }

        @Override
        public boolean supportsRecipe(final EmiRecipe recipe)
        {
            return recipe.getCategory() == VanillaEmiRecipeCategories.CRAFTING;
        }

        @Override
        public boolean canCraft(final EmiRecipe recipe, final EmiCraftContext<ContainerCrafting> context)
        {
            return grid(recipe, context.getScreenHandler().isComplete()) != null && haveItems(recipe, context);
        }

        @Override
        public boolean craft(final EmiRecipe recipe, final EmiCraftContext<ContainerCrafting> context)
        {
            return safely(() -> fill(recipe, context));
        }

        private static boolean fill(final EmiRecipe recipe, final EmiCraftContext<ContainerCrafting> context)
        {
            final ContainerCrafting menu = context.getScreenHandler();
            final Map<Integer, ItemStack> grid = grid(recipe, menu.isComplete());
            if (grid == null)
            {
                return false;
            }
            // Как в JEI-обработчике MineColonies: сразу показываем в окне и отправляем серверу
            if (menu.isComplete())
            {
                for (int i = 0; i < 9; i++)
                {
                    menu.getInv().setItem(i, grid.get(i));
                }
            }
            else
            {
                menu.getInv().setItem(0, grid.get(0));
                menu.getInv().setItem(1, grid.get(1));
                menu.getInv().setItem(2, grid.get(3));
                menu.getInv().setItem(3, grid.get(4));
            }
            com.minecolonies.core.Network.getNetwork().sendToServer(new TransferRecipeCraftingTeachingMessage(grid, menu.isComplete()));
            Minecraft.getInstance().setScreen(context.getScreen());
            return true;
        }

        /**
         * Раскладка по сетке 3×3 (индексы 0..8, как ждёт TransferRecipeCraftingTeachingMessage).
         * Для сетки 2×2 заняты только 0, 1, 3, 4. null — рецепт в эту сетку не помещается.
         */
        private static Map<Integer, ItemStack> grid(final EmiRecipe recipe, final boolean complete)
        {
            final List<EmiIngredient> inputs = recipe.getInputs();
            final int[] slots = complete ? new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8} : new int[] {0, 1, 3, 4};
            final Map<Integer, ItemStack> grid = new HashMap<>();
            for (final int slot : slots)
            {
                grid.put(slot, ItemStack.EMPTY);
            }
            final boolean shapeless = recipe instanceof EmiCraftingRecipe crafting && crafting.shapeless;
            if (!shapeless && inputs.size() != 9)
            {
                // Формовый рецепт, который EMI не дополнил до сетки 3×3 (бывает у модовых): форму не угадать —
                // лучше неактивный «+», чем выученный не тот рецепт
                return null;
            }
            if (shapeless)
            {
                // Бесформенный рецепт: ингредиенты подряд в свободные клетки
                int next = 0;
                for (final EmiIngredient input : inputs)
                {
                    if (input.isEmpty())
                    {
                        continue;
                    }
                    if (next >= slots.length)
                    {
                        return null;
                    }
                    grid.put(slots[next++], first(input));
                }
                return grid;
            }
            // Формовый рецепт: EMI отдаёт входы сеткой 3×3 по строкам
            for (int i = 0; i < 9; i++)
            {
                if (inputs.get(i).isEmpty())
                {
                    continue;
                }
                if (!complete && !(i == 0 || i == 1 || i == 3 || i == 4))
                {
                    // Сдвигаем рецепт к левому верхнему углу, если он маленький, но стоит не в углу
                    return shiftedTo2x2(inputs);
                }
                grid.put(i, first(inputs.get(i)));
            }
            return grid;
        }

        /** Рецепт 2×2, который в сетке 3×3 стоит не в левом верхнем углу (например, справа внизу) — сдвигаем. */
        private static Map<Integer, ItemStack> shiftedTo2x2(final List<EmiIngredient> inputs)
        {
            int minRow = 3, minCol = 3, maxRow = -1, maxCol = -1;
            for (int i = 0; i < 9; i++)
            {
                if (!inputs.get(i).isEmpty())
                {
                    minRow = Math.min(minRow, i / 3);
                    minCol = Math.min(minCol, i % 3);
                    maxRow = Math.max(maxRow, i / 3);
                    maxCol = Math.max(maxCol, i % 3);
                }
            }
            if (maxRow - minRow > 1 || maxCol - minCol > 1)
            {
                return null;
            }
            final Map<Integer, ItemStack> grid = new HashMap<>();
            for (final int slot : new int[] {0, 1, 3, 4})
            {
                grid.put(slot, ItemStack.EMPTY);
            }
            for (int i = 0; i < 9; i++)
            {
                if (!inputs.get(i).isEmpty())
                {
                    grid.put((i / 3 - minRow) * 3 + (i % 3 - minCol), first(inputs.get(i)));
                }
            }
            return grid;
        }
    }

    // ---------------------------------------------------------------- печь

    public static final class Furnace implements EmiRecipeHandler<ContainerCraftingFurnace>
    {
        @Override
        public EmiPlayerInventory getInventory(final AbstractContainerScreen<ContainerCraftingFurnace> screen)
        {
            return playerInventory();
        }

        @Override
        public boolean supportsRecipe(final EmiRecipe recipe)
        {
            return recipe.getCategory() == VanillaEmiRecipeCategories.SMELTING;
        }

        @Override
        public boolean canCraft(final EmiRecipe recipe, final EmiCraftContext<ContainerCraftingFurnace> context)
        {
            return !input(recipe).isEmpty() && haveItems(recipe, context);
        }

        @Override
        public boolean craft(final EmiRecipe recipe, final EmiCraftContext<ContainerCraftingFurnace> context)
        {
            return safely(() -> fill(recipe, context));
        }

        private static boolean fill(final EmiRecipe recipe, final EmiCraftContext<ContainerCraftingFurnace> context)
        {
            // Как PrivateSmeltingTeachingTransferHandler: важен только первый вход
            final ItemStack input = input(recipe);
            if (input.isEmpty())
            {
                return false;
            }
            context.getScreenHandler().setFurnaceInput(input);
            final Map<Integer, ItemStack> grid = new HashMap<>();
            grid.put(0, input);
            com.minecolonies.core.Network.getNetwork().sendToServer(new TransferRecipeCraftingTeachingMessage(grid, false));
            Minecraft.getInstance().setScreen(context.getScreen());
            return true;
        }

        private static ItemStack input(final EmiRecipe recipe)
        {
            return recipe.getInputs().stream().filter(i -> !i.isEmpty()).findFirst().map(TeachingFillHandler::first).orElse(ItemStack.EMPTY);
        }
    }
}
