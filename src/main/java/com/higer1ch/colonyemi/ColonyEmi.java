package com.higer1ch.colonyemi;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Мод только для клиента.
 * {@link ColonyEmiPlugin} — EMI находит его сам по @EmiEntrypoint и узнаёт от него предмет под курсором.
 * {@link ColonyEmiKeys} — клавиши R/U в окнах BlockUI (EMI сам слушает их только в окнах с инвентарём).
 */
@Mod(value = ColonyEmi.MOD_ID, dist = Dist.CLIENT)
public class ColonyEmi
{
    public static final String MOD_ID = "colonyemi";
    public static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    public ColonyEmi()
    {
        NeoForge.EVENT_BUS.addListener(ColonyEmiKeys::onKeyPressed);
        NeoForge.EVENT_BUS.addListener(ColonyEmiKeys::onScreenOpening);
        NeoForge.EVENT_BUS.addListener(BuilderExport::onScreenInit);
        if (DomumCutterRecipe.isLoaded())
        {
            NeoForge.EVENT_BUS.addListener(CutterButton::onScreenInit);
            NeoForge.EVENT_BUS.addListener(TreeClicks::onMouseClicked);
        }
    }
}
