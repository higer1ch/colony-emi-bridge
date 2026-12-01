package com.higer1ch.colonyemi;

import net.minecraft.client.Minecraft;

import java.util.HashSet;
import java.util.Set;

/**
 * Чему игрок только что научил ремесленника (кнопка «Готово» / «Учить»). Рецепты с сервера приходят в окно
 * не сразу — без этого выученное висело бы в «Понадобится строителям» до переоткрытия окна.
 * <p>
 * Ключ включает ремесленника и окно (научил слиток в верстаке — в печи он не пропадает). Список живёт только
 * в текущем мире: при входе в другой мир или на другой сервер он очищается.
 */
final class Taught
{
    private static final Set<String> KEYS = new HashSet<>();
    private static Object world;

    private Taught() {}

    static boolean contains(final String key)
    {
        sameWorld();
        return KEYS.contains(key);
    }

    static void add(final String key)
    {
        sameWorld();
        KEYS.add(key);
    }

    private static void sameWorld()
    {
        final Object level = Minecraft.getInstance().level;
        if (level != world)
        {
            world = level;
            KEYS.clear();
        }
    }
}
