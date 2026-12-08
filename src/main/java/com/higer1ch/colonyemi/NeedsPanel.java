package com.higer1ch.colonyemi;

import com.ldtteam.domumornamentum.client.screens.ArchitectsCutterScreen;
import com.ldtteam.domumornamentum.container.ArchitectsCutterContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Панель «Нужно колонии» слева от Architect's Cutter: блоки Domum Ornamentum, которых не хватает колонии
 * ({@link ColonyNeeds}). Клик — разложить блоки для него в резак и выбрать форму (как «+» в EMI),
 * Shift+клик — по стаку. Колесо мыши листает список.
 * <p>
 * Класс трогает классы DO — создавать только если DO установлен.
 */
public final class NeedsPanel extends AbstractWidget
{
    private static final int COLS = 5;
    private static final int CELL = 18;
    private static final int PAD = 4;
    private static final int HEADER = 14;
    public static final int WIDTH = COLS * CELL + PAD * 2;

    private static final int BG = 0xFFC6C6C6;
    private static final int BORDER_LIGHT = 0xFFFFFFFF;
    private static final int BORDER_DARK = 0xFF555555;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int TEXT = 0xFF404040;

    /** Панель открытого сейчас резака — для области, которую EMI должен обходить. */
    private static NeedsPanel current;

    private final ArchitectsCutterScreen screen;
    private List<ColonyNeeds.Need> needs = List.of();
    private long refreshedAt;
    private int scrollRow;

    public NeedsPanel(final ArchitectsCutterScreen screen, final int x, final int y, final int height)
    {
        super(x, y, WIDTH, height, Component.translatable("colonyemi.needs.title"));
        this.screen = screen;
        current = this;
        refresh();
    }

    /** Панель на экране (или null, если резак закрыт). */
    public static NeedsPanel currentFor(final Screen screen)
    {
        return current != null && current.screen == screen ? current : null;
    }

    private void refresh()
    {
        needs = ColonyNeeds.domumNeeds();
        refreshedAt = System.currentTimeMillis();
        scrollRow = Math.min(scrollRow, maxScroll());
    }

    private int visibleRows()
    {
        return Math.max(1, (height - HEADER - PAD) / CELL);
    }

    private int maxScroll()
    {
        final int rows = (needs.size() + COLS - 1) / COLS;
        return Math.max(0, rows - visibleRows());
    }

    /** Панель сломалась (обновление DO или MineColonies поменяло их классы) — больше не рисуем и не трогаем. */
    private boolean broken;

    /**
     * Отрисовка зовётся из обычного кода игры каждый кадр, защита guarded её не покрывает. Внутри — классы
     * DO и MineColonies: если обновление их поменяет, панель прячется с ошибкой в логе, а игра не падает.
     */
    @Override
    protected void renderWidget(final GuiGraphics g, final int mouseX, final int mouseY, final float partialTick)
    {
        if (broken)
        {
            return;
        }
        try
        {
            draw(g, mouseX, mouseY);
        }
        catch (final RuntimeException | LinkageError e)
        {
            broken = true;
            visible = false;
            ColonyEmi.LOGGER.error("Colony Recipe Bridge: the \"Colony needs\" panel turned off, probably Domum Ornamentum or MineColonies changed. Please report it.", e);
        }
    }

    private void draw(final GuiGraphics g, final int mouseX, final int mouseY)
    {
        // Список строителей меняется — обновляем раз в секунду
        if (System.currentTimeMillis() - refreshedAt > 1000)
        {
            refresh();
        }
        final Font font = Minecraft.getInstance().font;
        final int x = getX();
        final int y = getY();

        // Фон в стиле окон с инвентарём
        g.fill(x, y, x + width, y + height, BG);
        g.fill(x, y, x + width - 1, y + 1, BORDER_LIGHT);
        g.fill(x, y, x + 1, y + height - 1, BORDER_LIGHT);
        g.fill(x + 1, y + height - 1, x + width, y + height, BORDER_DARK);
        g.fill(x + width - 1, y + 1, x + width, y + height, BORDER_DARK);
        g.drawString(font, getMessage(), x + PAD + 1, y + 4, TEXT, false);

        if (needs.isEmpty())
        {
            g.drawWordWrap(font, Component.translatable("colonyemi.needs.empty"), x + PAD + 1, y + HEADER + 2, width - PAD * 2 - 2, TEXT);
            return;
        }

        ItemStack hovered = ItemStack.EMPTY;
        int hoveredCount = 0;
        final int first = scrollRow * COLS;
        final int last = Math.min(needs.size(), first + visibleRows() * COLS);
        for (int i = first; i < last; i++)
        {
            final int cx = x + PAD + ((i - first) % COLS) * CELL;
            final int cy = y + HEADER + ((i - first) / COLS) * CELL;
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, SLOT);
            final ColonyNeeds.Need need = needs.get(i);
            g.renderItem(need.stack(), cx, cy);
            g.renderItemDecorations(font, need.stack(), cx, cy, shortCount(need.count()));
            if (mouseX >= cx && mouseX < cx + CELL - 1 && mouseY >= cy && mouseY < cy + CELL - 1)
            {
                g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, 0x80FFFFFF);
                hovered = need.stack();
                hoveredCount = need.count();
            }
        }
        if (maxScroll() > 0)
        {
            final String pages = (scrollRow + 1) + "/" + (maxScroll() + 1);
            g.drawString(font, pages, x + width - PAD - font.width(pages), y + 4, TEXT, false);
        }

        if (!hovered.isEmpty())
        {
            final List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), hovered));
            lines.add(Component.translatable("colonyemi.needs.missing", hoveredCount).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("colonyemi.needs.click").withStyle(ChatFormatting.GRAY));
            g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
        }
    }

    private static String shortCount(final int count)
    {
        return count >= 1000 ? (count / 1000) + "k" : String.valueOf(count);
    }

    /** Номер блока под курсором, или -1. */
    private int indexAt(final double mouseX, final double mouseY)
    {
        final int col = (int) Math.floor((mouseX - getX() - PAD) / CELL);
        final int row = (int) Math.floor((mouseY - getY() - HEADER) / CELL);
        if (col < 0 || col >= COLS || row < 0 || row >= visibleRows())
        {
            return -1;
        }
        final int index = (scrollRow + row) * COLS + col;
        return index < needs.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button)
    {
        if (!visible || button != 0 || !isMouseOver(mouseX, mouseY))
        {
            return false;
        }
        final int index = indexAt(mouseX, mouseY);
        if (index < 0)
        {
            return true; // клик по самой панели — не отдаём его окну под ней
        }
        // Клик тоже приходит из обычного кода игры: ошибка внутри — в лог, а не краш
        try
        {
            final DomumCutterRecipe recipe = DomumCutterRecipe.forStack(needs.get(index).stack());
            if (recipe != null)
            {
                playDownSound(Minecraft.getInstance().getSoundManager());
                final ArchitectsCutterContainer menu = screen.getMenu();
                CutterFillHandler.fill(menu, recipe, Screen.hasShiftDown());
            }
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not fill the Architect's Cutter from the \"Colony needs\" panel", e);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY)
    {
        if (!isMouseOver(mouseX, mouseY))
        {
            return false;
        }
        scrollRow = Math.max(0, Math.min(maxScroll(), scrollRow - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    protected void updateWidgetNarration(final NarrationElementOutput output)
    {
        defaultButtonNarrationText(output);
    }
}
