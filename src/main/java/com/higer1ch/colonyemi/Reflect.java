package com.higer1ch.colonyemi;

import java.lang.reflect.Field;

/** Доступ к закрытым полям окон MineColonies. Без EMI и JEI — нужен обоим. */
public final class Reflect
{
    private Reflect() {}

    /** Закрытое поле окна MineColonies — ищем по типу, а не по имени (имена могут смениться). */
    public static <T> T fieldOfType(final Object owner, final Class<?> ownerClass, final Class<T> type)
    {
        for (final Field field : ownerClass.getDeclaredFields())
        {
            if (type.isAssignableFrom(field.getType()))
            {
                try
                {
                    field.setAccessible(true);
                    return type.cast(field.get(owner));
                }
                catch (final ReflectiveOperationException | RuntimeException e)
                {
                    return null;
                }
            }
        }
        return null;
    }
}
