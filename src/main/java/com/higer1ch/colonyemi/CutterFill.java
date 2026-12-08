package com.higer1ch.colonyemi;

import com.ldtteam.domumornamentum.block.ModBlocks;
import com.ldtteam.domumornamentum.component.ModDataComponents;
import com.ldtteam.domumornamentum.container.ArchitectsCutterContainer;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Раскладывает блоки из инвентаря по слотам Architect's Cutter и выбирает нужную форму блока ({@link CutterLayout}).
 * Без EMI и JEI: зовут «+» в EMI ({@link CutterFillHandler}), «+» в JEI ({@link JeiCutter}) и панель «Нужно колонии».
 * <p>
 * Всё делается обычными кликами игрока — как если бы он сам перекладывал предметы и жал кнопки резака,
 * поэтому на сервере этот мод не нужен.
 */
public final class CutterFill
{
    private CutterFill() {}

    static boolean isCreative()
    {
        final LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getAbilities().instabuild;
    }

    /**
     * Разложить рецепт по резаку: выбрать форму и положить блоки (по одному или, если fullStacks, по стаку).
     * Зовётся из «+» в EMI и в JEI и из панели «Нужно колонии». false — не получилось начать (что-то на курсоре).
     */
    public static boolean fill(final ArchitectsCutterContainer menu, final CutterLayout layout, final boolean fullStacks)
    {
        final Minecraft mc = Minecraft.getInstance();
        final LocalPlayer player = mc.player;
        final MultiPlayerGameMode gameMode = mc.gameMode;
        if (player == null || gameMode == null)
        {
            return false;
        }
        // В руке (на курсоре) что-то есть — клики перепутают предметы, не трогаем
        if (!menu.getCarried().isEmpty())
        {
            return false;
        }
        final int inputCount = inputSlotCount(menu);
        final int perSlot = fullStacks ? 64 : 1;

        // 1. Убрать из резака то, что там уже лежит
        for (int i = 0; i < inputCount; i++)
        {
            if (menu.getSlot(i).hasItem())
            {
                gameMode.handleInventoryMouseClick(menu.containerId, i, 0, ClickType.QUICK_MOVE, player);
            }
        }

        // 2. Выбрать группу и вариант блока — как клик по кнопкам резака. До раскладки: слоты резака
        //    принимают только материалы, подходящие выбранной форме (mayPlace смотрит на текущий вариант)
        selectVariant(gameMode, player, menu, layout.result());

        // 3. Разложить входы рецепта по их слотам
        final List<List<ItemStack>> inputs = layout.inputs();
        final List<Integer> slots = layout.slots();
        boolean gave = false;
        for (int i = 0; i < inputs.size(); i++)
        {
            final int target = slots.get(i);
            if (target >= inputCount)
            {
                continue;
            }
            if (isCreative() && findSource(menu, inputCount, inputs.get(i), menu.getSlot(target).getItem()) < 0)
            {
                gave |= giveCreative(gameMode, player, inputs.get(i), perSlot);
            }
            int left = perSlot;
            while (left > 0)
            {
                final int source = findSource(menu, inputCount, inputs.get(i), menu.getSlot(target).getItem());
                if (source < 0)
                {
                    break;
                }
                left -= move(gameMode, player, menu, source, target, left);
            }
        }

        if (gave)
        {
            requestFullSync(menu);
        }
        return true;
    }

    /**
     * Выданный в креативе блок сервер подтверждает отдельным пакетом уже после того, как мы его переложили, —
     * и в инвентаре на клиенте появляется «призрак». Пустой клик (мимо окна, с пустой рукой) с заведомо
     * неверным номером состояния ничего не делает, но заставляет сервер прислать всё содержимое окна заново.
     */
    private static void requestFullSync(final ArchitectsCutterContainer menu)
    {
        final var connection = Minecraft.getInstance().getConnection();
        if (connection != null)
        {
            connection.send(new ServerboundContainerClickPacket(menu.containerId, -1, AbstractContainerMenu.SLOT_CLICKED_OUTSIDE,
                0, ClickType.PICKUP, ItemStack.EMPTY, new Int2ObjectOpenHashMap<>()));
        }
    }

    /** Слоты резака идут первыми: сначала входы, потом выход, потом инвентарь игрока (36 слотов). */
    static int inputSlotCount(final ArchitectsCutterContainer menu)
    {
        return menu.slots.size() - 1 - 36;
    }

    /**
     * Слот инвентаря с подходящим блоком. Если в целевом слоте уже что-то лежит — только такой же предмет,
     * чтобы не смешать разные блоки.
     */
    private static int findSource(final ArchitectsCutterContainer menu, final int inputCount, final List<ItemStack> options, final ItemStack already)
    {
        for (int s = inputCount + 1; s < menu.slots.size(); s++)
        {
            final ItemStack stack = menu.getSlot(s).getItem();
            if (stack.isEmpty())
            {
                continue;
            }
            if (!already.isEmpty() && !ItemStack.isSameItemSameComponents(stack, already))
            {
                continue;
            }
            for (final ItemStack option : options)
            {
                if (option.getItem() == stack.getItem())
                {
                    return s;
                }
            }
        }
        return -1;
    }

    /**
     * Креатив: положить нужный блок в свободную ячейку инвентаря — так же, как это делает креативная вкладка
     * (пакет «поставить предмет в слот», сервер разрешает его только в креативе). Дальше он раскладывается как обычно.
     */
    private static boolean giveCreative(final MultiPlayerGameMode gameMode, final LocalPlayer player, final List<ItemStack> options, final int count)
    {
        if (options.isEmpty())
        {
            return false;
        }
        final ItemStack stack = options.get(0).copyWithCount(1);
        stack.setCount(Math.min(count, stack.getMaxStackSize()));
        final var inventory = player.getInventory();
        for (int index = 0; index < 36; index++)
        {
            if (inventory.getItem(index).isEmpty())
            {
                inventory.setItem(index, stack.copy());
                // Номер слота в меню инвентаря игрока: хотбар (0–8) — это 36–44, остальное (9–35) — так же
                gameMode.handleCreativeModeItemAdd(stack.copy(), index < 9 ? 36 + index : index);
                return true;
            }
        }
        return false;
    }

    /** Переложить до {@code amount} штук из слота source в слот target. Возвращает, сколько переложено. */
    private static int move(final MultiPlayerGameMode gameMode, final LocalPlayer player, final ArchitectsCutterContainer menu,
        final int source, final int target, final int amount)
    {
        final int id = menu.containerId;
        final int had = menu.getSlot(source).getItem().getCount();
        final int room = menu.getSlot(target).getMaxStackSize(menu.getSlot(source).getItem()) - menu.getSlot(target).getItem().getCount();
        final int count = Math.min(Math.min(had, amount), room);
        if (count <= 0)
        {
            return amount; // некуда класть — заканчиваем со слотом
        }
        // Взять весь стак, положить нужное число правым кликом по одной штуке (или весь — левым), остаток вернуть
        gameMode.handleInventoryMouseClick(id, source, 0, ClickType.PICKUP, player);
        if (count == had)
        {
            gameMode.handleInventoryMouseClick(id, target, 0, ClickType.PICKUP, player);
        }
        else
        {
            for (int k = 0; k < count; k++)
            {
                gameMode.handleInventoryMouseClick(id, target, 1, ClickType.PICKUP, player);
            }
            gameMode.handleInventoryMouseClick(id, source, 0, ClickType.PICKUP, player);
        }
        return count;
    }

    /**
     * Кнопки резака: номер меньше числа групп — выбрать группу, дальше — вариант внутри текущей группы
     * (так устроен {@code ArchitectsCutterContainer.clickMenuButton}).
     */
    private static void selectVariant(final MultiPlayerGameMode gameMode, final LocalPlayer player, final ArchitectsCutterContainer menu, final ItemStack result)
    {
        final Map<ResourceLocation, List<ItemStack>> groups = ModBlocks.getInstance().getOrComputeItemGroups();
        final List<ResourceLocation> keys = new ArrayList<>(groups.keySet());
        // Формы в одной группе бывают одним и тем же предметом с разными данными (состоянием блока),
        // поэтому сначала ищем точное совпадение без текстур, и только потом — просто по предмету
        final ItemStack shape = result.copy();
        shape.remove(ModDataComponents.TEXTURE_DATA.get());
        int[] byItem = null;
        for (int g = 0; g < keys.size(); g++)
        {
            final List<ItemStack> variants = groups.get(keys.get(g));
            for (int v = 0; v < variants.size(); v++)
            {
                final ItemStack variant = variants.get(v);
                if (variant.getItem() != result.getItem())
                {
                    continue;
                }
                final ItemStack bare = variant.copy();
                bare.remove(ModDataComponents.TEXTURE_DATA.get());
                if (ItemStack.isSameItemSameComponents(bare, shape))
                {
                    press(gameMode, player, menu, keys.size(), g, v);
                    return;
                }
                if (byItem == null)
                {
                    byItem = new int[] {g, v};
                }
            }
        }
        if (byItem != null)
        {
            press(gameMode, player, menu, keys.size(), byItem[0], byItem[1]);
        }
    }

    private static void press(final MultiPlayerGameMode gameMode, final LocalPlayer player, final ArchitectsCutterContainer menu,
        final int groupCount, final int group, final int variant)
    {
        pressButton(gameMode, player, menu, group);
        pressButton(gameMode, player, menu, groupCount + variant);
    }

    private static void pressButton(final MultiPlayerGameMode gameMode, final LocalPlayer player, final ArchitectsCutterContainer menu, final int button)
    {
        menu.clickMenuButton(player, button);
        gameMode.handleInventoryButtonClick(menu.containerId, button);
    }
}
