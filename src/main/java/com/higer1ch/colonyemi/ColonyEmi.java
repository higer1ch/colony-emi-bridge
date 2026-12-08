package com.higer1ch.colonyemi;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.function.Consumer;

/**
 * Мод только для клиента (на сервере ничего не делает).
 * {@link ColonyEmiPlugin} — EMI находит его сам по @EmiEntrypoint и узнаёт от него предмет под курсором.
 * {@link ColonyJeiPlugin} — то же для JEI (@JeiPlugin). Работает с тем, что стоит в сборке: EMI или JEI.
 * {@link ColonyEmiKeys} — клавиши R/U в окнах BlockUI (EMI сам слушает их только в окнах с инвентарём).
 */
@Mod(ColonyEmi.MOD_ID)
public class ColonyEmi
{
    public static final String MOD_ID = "colonyemi";
    public static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    public ColonyEmi()
    {
        if (FMLEnvironment.dist != Dist.CLIENT)
        {
            return;
        }

        // Настройки (клиентские): config/colonyemi-client.toml. Экрана настроек в Forge 1.20.1 из коробки нет
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ColonyEmiConfig.SPEC);

        // Обработчики вызываются лямбдами, а не ссылками на методы (ColonyEmiKeys::onKeyPressed):
        // так их классы загружаются только при первом событии, внутри защиты guarded, а не здесь,
        // при загрузке мода, где ошибка остановила бы запуск игры
        // Общее (EMI или JEI): календари «Понадобится строителям», список запросов, подсказки «Нет запросов»
        listen(ScreenEvent.Init.Post.class,
            guarded("requests button in recipe windows", e -> RequestsButton.onScreenInit(e)));
        listen(ScreenEvent.MouseButtonPressed.Pre.class,
            guarded("teaching in recipe windows", e -> RequestsButton.onMouseClicked(e)));
        listen(ScreenEvent.Init.Post.class,
            guarded("Domum Ornamentum needs in the stonemason window", e -> DoNeedsButton.onScreenInit(e)));
        listen(ScreenEvent.MouseButtonPressed.Pre.class,
            guarded("teaching in the stonemason window", e -> DoNeedsButton.onMouseClicked(e)));
        listen(ScreenEvent.Init.Post.class,
            guarded("\"Colony needs\" panel at the Architect's Cutter", e -> CutterPanel.onScreenInit(e)));

        if (RecipeViewer.isEmi())
        {
            // Только EMI: R/U через EMI, дерево рецептов (книга), резак
            listen(ScreenEvent.KeyPressed.Pre.class,
                guarded("R/U keys", e -> ColonyEmiKeys.onKeyPressed(e)));
            listen(ScreenEvent.Opening.class,
                guarded("screen opening", e -> ColonyEmiKeys.onScreenOpening(e)));
            listen(ScreenEvent.Init.Post.class,
                guarded("EMI buttons in MineColonies windows", e -> BuilderExport.onScreenInit(e)));
            listen(ScreenEvent.Init.Post.class,
                guarded("Architect's Cutter button", e -> CutterButton.onScreenInit(e)));
            listen(ScreenEvent.MouseButtonPressed.Pre.class,
                guarded("clicks in the EMI recipe tree", e -> TreeClicks.onMouseClicked(e)));
        }
        else if (RecipeViewer.isJei())
        {
            // Только JEI: R/U в окнах MineColonies
            listen(ScreenEvent.KeyPressed.Pre.class,
                guarded("R/U keys (JEI)", e -> JeiKeys.onKeyPressed(e)));
        }
        else
        {
            LOGGER.warn("Colony Recipe Bridge: neither EMI nor JEI is installed, only the \"Needed by builders\" lists will work, without opening recipes");
        }
    }

    private static <T extends Event> void listen(final Class<T> type, final Consumer<T> handler)
    {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, type, handler);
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
