package com.higer1ch.colonyemi;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Настройки мода (клиентские: config/colonyemi-client.toml).
 */
public final class ColonyEmiConfig
{
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue TEACH_WITHOUT_ITEMS = BUILDER
      .comment("\"+\" in EMI fills a crafter's teaching grid even when the items are not in your inventory.",
        "Creative mode always allows it; in survival it is off by default.")
      .translation("colonyemi.config.teachWithoutItems")
      .define("teachWithoutItems", false);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private ColonyEmiConfig() {}

    public static boolean teachWithoutItems()
    {
        return SPEC.isLoaded() && TEACH_WITHOUT_ITEMS.get();
    }
}
