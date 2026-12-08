package com.higer1ch.colonyemi;

import com.ldtteam.domumornamentum.client.screens.ArchitectsCutterScreen;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Панель «Нужно колонии» слева от Architect's Cutter ({@link NeedsPanel}) — с EMI, JEI или без них.
 * <p>
 * Класс трогает классы DO — подключать только если DO установлен.
 */
public final class CutterPanel
{
    private CutterPanel() {}

    public static void onScreenInit(final ScreenEvent.Init.Post event)
    {
        if (!(event.getScreen() instanceof ArchitectsCutterScreen screen))
        {
            return;
        }
        // У края экрана — сколько поместится
        final int x = Math.max(2, screen.getGuiLeft() - NeedsPanel.WIDTH - 4);
        event.addListener(new NeedsPanel(screen, x, screen.getGuiTop(), screen.getYSize()));
    }
}
