package com.higer1ch.colonyemi;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Настройки мода (клиентские: config/colonyemi-client.toml, экран — «Моды» → Colony Recipe Bridge → «Настройки»).
 */
public final class ColonyEmiConfig
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue TEACH_WITHOUT_ITEMS = BUILDER
      .comment("\"+\" in EMI fills a crafter's teaching grid even when the items are not in your inventory.",
        "Creative mode always allows it; in survival it is off by default.")
      .translation("colonyemi.config.teachWithoutItems")
      .define("teachWithoutItems", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ColonyEmiConfig() {}

    public static boolean teachWithoutItems()
    {
        return SPEC.isLoaded() && TEACH_WITHOUT_ITEMS.get();
    }
}
