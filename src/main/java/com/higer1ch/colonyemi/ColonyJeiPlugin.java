package com.higer1ch.colonyemi;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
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

    /** «+» в рецептах резака DO. Ошибка (DO или JEI поменялись) — в лог, без «+», остальное работает. */
    @Override
    public void registerRecipeTransferHandlers(final IRecipeTransferRegistration registration)
    {
        if (!Domum.isLoaded())
        {
            return;
        }
        try
        {
            JeiCutter.registerTransfer(registration);
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not add \"+\" to the Architect's Cutter recipes in JEI", e);
        }
    }

    /** Панель «Нужно колонии» у резака — JEI её обходит. */
    @Override
    public void registerGuiHandlers(final IGuiHandlerRegistration registration)
    {
        if (!Domum.isLoaded())
        {
            return;
        }
        try
        {
            JeiCutter.registerGuiHandlers(registration);
        }
        catch (final RuntimeException | LinkageError e)
        {
            ColonyEmi.LOGGER.warn("Could not register the \"Colony needs\" panel area with JEI", e);
        }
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
