package com.higer1ch.colonyemi;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

/**
 * Плагин JEI: JEI находит его сам по @JeiPlugin (только если JEI стоит в сборке) и отдаёт runtime —
 * через него открываем рецепты и узнаём клавиши JEI.
 */
@JeiPlugin
public final class ColonyJeiPlugin implements IModPlugin
{
    private static IJeiRuntime runtime;

    static IJeiRuntime runtime()
    {
        return runtime;
    }

    @Override
    public ResourceLocation getPluginUid()
    {
        return ResourceLocation.fromNamespaceAndPath(ColonyEmi.MOD_ID, "jei");
    }

    @Override
    public void onRuntimeAvailable(final IJeiRuntime jeiRuntime)
    {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable()
    {
        runtime = null;
    }
}
