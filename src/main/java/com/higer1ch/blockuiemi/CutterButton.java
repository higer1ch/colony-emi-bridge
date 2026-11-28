package com.higer1ch.blockuiemi;

import com.ldtteam.domumornamentum.client.screens.ArchitectsCutterScreen;
import dev.emi.emi.api.EmiApi;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Кнопка «EMI» у Architect's Cutter: открывает дерево рецептов EMI поверх резака.
 * <p>
 * Дерево — то, что собрала кнопка «EMI» у строителя или в планшете. Блоки Domum Ornamentum в нём
 * разложены через резак; R на таком блоке показывает рецепт, а его кнопка «+» раскладывает блоки по слотам
 * резака ({@link CutterFillHandler}). Прямо в окне резака R для блоков DO не сработает — клавиши в окнах
 * с инвентарём раньше нас забирает EMI.
 * <p>
 * Класс трогает классы DO — подключать только если DO установлен.
 */
public final class CutterButton
{
    private CutterButton() {}

    public static void onScreenInit(final ScreenEvent.Init.Post event)
    {
        if (!(event.getScreen() instanceof ArchitectsCutterScreen screen))
        {
            return;
        }
        final Button button = Button.builder(Component.literal("EMI"), b -> {
                // Последний список строителя/запросов; если его не было — дерево как есть
                BuilderExport.restoreLastGoal();
                EmiApi.viewRecipeTree();
            })
            .bounds(screen.getGuiLeft() + screen.getXSize() + 2, screen.getGuiTop(), 26, 16)
            .tooltip(Tooltip.create(Component.translatable("colonyemi.cutter.tree")))
            .build();
        event.addListener(button);

        // Панель «Нужно колонии» слева от резака (у края экрана — сколько поместится)
        final int x = Math.max(2, screen.getGuiLeft() - NeedsPanel.WIDTH - 4);
        event.addListener(new NeedsPanel(screen, x, screen.getGuiTop(), screen.getYSize()));
    }
}
