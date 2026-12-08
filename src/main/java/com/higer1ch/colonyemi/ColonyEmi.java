package com.higer1ch.colonyemi;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.Consumer;

/**
 * Мод только для клиента.
 * {@link ColonyEmiPlugin} — EMI находит его сам по @EmiEntrypoint и узнаёт от него предмет под курсором.
 * {@link ColonyJeiPlugin} — то же для JEI (@JeiPlugin). Работает с тем, что стоит в сборке: EMI или JEI.
 * {@link ColonyEmiKeys} — клавиши R/U в окнах BlockUI (EMI сам слушает их только в окнах с инвентарём).
 */
@Mod(value = ColonyEmi.MOD_ID, dist = Dist.CLIENT)
public class ColonyEmi
{
    public static final String MOD_ID = "colonyemi";
    public static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    public ColonyEmi(final ModContainer modContainer)
    {
        // Настройки (клиентские) и экран для них в списке модов
        modContainer.registerConfig(ModConfig.Type.CLIENT, ColonyEmiConfig.SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        // Обработчики вызываются лямбдами, а не ссылками на методы (ColonyEmiKeys::onKeyPressed):
        // так их классы загружаются только при первом событии, внутри защиты guarded, а не здесь,
        // при загрузке мода, где ошибка остановила бы запуск игры
        // Общее (EMI или JEI): календари «Понадобится строителям», список запросов, подсказки «Нет запросов»
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class,
            guarded("requests button in recipe windows", e -> RequestsButton.onScreenInit(e)));
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class,
            guarded("teaching in recipe windows", e -> RequestsButton.onMouseClicked(e)));
        if (Domum.isLoaded())
        {
            NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class,
                guarded("Domum Ornamentum needs in the stonemason window", e -> DoNeedsButton.onScreenInit(e)));
            NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class,
                guarded("teaching in the stonemason window", e -> DoNeedsButton.onMouseClicked(e)));
            NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class,
                guarded("\"Colony needs\" panel at the Architect's Cutter", e -> CutterPanel.onScreenInit(e)));
        }

        if (RecipeViewer.isEmi())
        {
            // Только EMI: R/U через EMI, дерево рецептов (книга), резак
            NeoForge.EVENT_BUS.addListener(ScreenEvent.KeyPressed.Pre.class,
                guarded("R/U keys", e -> ColonyEmiKeys.onKeyPressed(e)));
            NeoForge.EVENT_BUS.addListener(ScreenEvent.Opening.class,
                guarded("screen opening", e -> ColonyEmiKeys.onScreenOpening(e)));
            NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class,
                guarded("EMI buttons in MineColonies windows", e -> BuilderExport.onScreenInit(e)));
            if (Domum.isLoaded())
            {
                NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class,
                    guarded("Architect's Cutter button", e -> CutterButton.onScreenInit(e)));
                NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class,
                    guarded("clicks in the EMI recipe tree", e -> TreeClicks.onMouseClicked(e)));
            }
        }
        else if (RecipeViewer.isJei())
        {
            // Только JEI: R/U в окнах MineColonies
            NeoForge.EVENT_BUS.addListener(ScreenEvent.KeyPressed.Pre.class,
                guarded("R/U keys (JEI)", e -> JeiKeys.onKeyPressed(e)));
        }
        else
        {
            LOGGER.warn("Colony Recipe Bridge: neither EMI nor JEI is installed, only the \"Needed by builders\" lists will work, without opening recipes");
        }
    }

    /**
     * Мод опирается на внутренние классы MineColonies, EMI и JEI. Если обновление их переименует или поменяет,
     * Java бросит LinkageError (NoClassDefFoundError, NoSuchMethodError…) — без защиты игра упала бы
     * при каждом открытии окна или клике. Здесь такая ошибка пишется в лог один раз, и дальше этот
     * обработчик просто пропускается: пропадает одна функция, остальные работают.
     */
    private static <T extends Event> Consumer<T> guarded(final String what, final Consumer<T> handler)
    {
        final boolean[] broken = {false};
        return event -> {
            if (broken[0])
            {
                return;
            }
            try
            {
                handler.accept(event);
            }
            catch (final LinkageError e)
            {
                broken[0] = true;
                LOGGER.error("Colony Recipe Bridge: \"{}\" turned off, probably MineColonies, EMI or JEI changed. Please report it.", what, e);
            }
            catch (final RuntimeException e)
            {
                // Разовая ошибка (например, окно в странном состоянии) — не выключаем, просто пишем в лог
                LOGGER.warn("Colony Recipe Bridge: \"{}\" failed", what, e);
            }
        };
    }
}
