package com.higer1ch.colonyemi;

import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.ButtonImage;
import com.ldtteam.blockui.controls.Tooltip;
import com.ldtteam.blockui.views.View;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BooleanSupplier;

/**
 * Кнопки, которые сами показывают, что нажимать нечего: при наведении подсказка меняется на «Нет запросов»
 * (или похожий текст), а нажатие ничего не делает. Раньше в этом случае снизу всплывала надпись — она пропадала
 * раньше, чем её успевали прочитать (отзыв 01.12).
 */
public final class HintButtons
{
    /** Как часто пересчитывать «пусто ли» при наведении: подсчёт обходит здания колонии. */
    private static final long RECHECK_MS = 500;

    private HintButtons() {}

    private static boolean logged;

    /** Проверка «пусто ли» упала — кнопка считается непустой; в лог один раз, чтобы не спамить каждые полсекунды. */
    private static void logOnce(final Throwable e)
    {
        if (!logged)
        {
            logged = true;
            ColonyEmi.LOGGER.debug("Could not check whether a Colony Recipe Bridge button has anything to show", e);
        }
    }

    /** Кнопка-картинка BlockUI (окна MineColonies). */
    public static final class Blockui extends ButtonImage
    {
        private final BooleanSupplier empty;
        private final Component normal;
        private final Component emptyText;
        private Tooltip tooltip;
        private long checkedAt;
        private boolean wasEmpty;

        public Blockui(final BooleanSupplier empty, final Component normal, final Component emptyText)
        {
            this.empty = empty;
            this.normal = normal;
            this.emptyText = emptyText;
        }

        /** Добавить в окно и повесить подсказку (BlockUI требует, чтобы у кнопки уже было окно). */
        public void addTo(final View parent)
        {
            parent.addChild(this);
            tooltip = PaneBuilders.singleLineTooltip(normal.copy(), this);
        }

        /** Нажатие: true — можно действовать; false — нечего делать (подсказка уже говорит почему). */
        public boolean ready()
        {
            refresh(true);
            return !wasEmpty;
        }

        @Override
        protected void handleHover(final boolean hovered)
        {
            if (hovered)
            {
                refresh(false);
            }
            super.handleHover(hovered);
        }

        private void refresh(final boolean force)
        {
            final long now = System.currentTimeMillis();
            if (!force && now - checkedAt < RECHECK_MS)
            {
                return;
            }
            checkedAt = now;
            try
            {
                wasEmpty = empty.getAsBoolean();
            }
            catch (final RuntimeException | LinkageError e)
            {
                logOnce(e);
                wasEmpty = false;
            }
            if (tooltip != null)
            {
                tooltip.setText(wasEmpty ? emptyText : normal);
            }
        }
    }

    /** Ванильная кнопка-спрайт (окна обучения у верстака и печи). */
    public static final class Vanilla extends ImageButton
    {
        private final BooleanSupplier empty;
        private final Component normal;
        private final Component emptyText;
        private long checkedAt;
        private boolean wasEmpty;

        /**
         * Картинка — лист {@code texture} размером texWidth×texHeight: обычный вид с (u, 0), подсвеченный — на
         * height + 1 ниже (так устроены кнопки MineColonies 1.20.1, например craftingswitch.png).
         */
        public Vanilla(final int x, final int y, final int width, final int height,
            final ResourceLocation texture, final int u, final int texWidth, final int texHeight,
            final BooleanSupplier empty, final Component normal, final Component emptyText, final Runnable onPress)
        {
            super(x, y, width, height, u, 0, height + 1, texture, texWidth, texHeight, b -> {});
            this.empty = empty;
            this.normal = normal;
            this.emptyText = emptyText;
            this.onPressAction = onPress;
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(normal));
        }

        private final Runnable onPressAction;

        @Override
        public void onPress()
        {
            refresh(true);
            if (wasEmpty)
            {
                return;
            }
            // Клик приходит из ванильного mouseClicked, защита guarded его не покрывает. Внутри — внутренние классы
            // MineColonies: если обновление их поменяет, выключится кнопка, а не игра
            try
            {
                onPressAction.run();
            }
            catch (final RuntimeException | LinkageError e)
            {
                ColonyEmi.LOGGER.warn("A Colony Recipe Bridge button failed", e);
            }
        }

        /**
         * Подсветка — только под мышью. Ванильная кнопка после клика остаётся в фокусе и рисуется синей,
         * пока не уйдёшь из окна (фокус ставится уже после onPress, снять его там нельзя).
         */
        @Override
        public boolean isHoveredOrFocused()
        {
            return isHovered();
        }

        @Override
        public void renderWidget(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
        {
            if (isHovered())
            {
                refresh(false);
            }
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
        }

        private void refresh(final boolean force)
        {
            final long now = System.currentTimeMillis();
            if (!force && now - checkedAt < RECHECK_MS)
            {
                return;
            }
            checkedAt = now;
            try
            {
                wasEmpty = empty.getAsBoolean();
            }
            catch (final RuntimeException | LinkageError e)
            {
                logOnce(e);
                wasEmpty = false;
            }
            // Подсказку меняем только когда состояние сменилось: иначе она сбрасывается и мигает
            if (shownEmpty == null || shownEmpty != wasEmpty)
            {
                shownEmpty = wasEmpty;
                setTooltip(net.minecraft.client.gui.components.Tooltip.create(wasEmpty ? emptyText : normal));
            }
        }

        private Boolean shownEmpty;
    }
}
