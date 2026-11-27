package com.higer1ch.blockuiemi;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * «Рецепт»-список: всё, что нужно колонии → значок (хижина строителя или журнал). Сам по себе ничего
 * не крафтит — нужен, чтобы дерево рецептов EMI посчитало, что и из чего делать для всего списка сразу.
 */
public final class BuilderMaterialsRecipe extends BasicEmiRecipe
{
    private static final int COLUMNS = 6;

    /** Ресурсы стройки (окно ресурсов строителя). */
    public static final Kind BUILDER = new Kind("builder_resources", "blockhutbuilder");
    /** Открытые запросы колонии (журнал). */
    public static final Kind REQUESTS = new Kind("colony_requests", "clipboard");

    public BuilderMaterialsRecipe(final Kind kind, final List<? extends EmiIngredient> materials)
    {
        super(kind.category(), ResourceLocation.fromNamespaceAndPath(BlockUiEmi.MOD_ID, "/" + kind.id),
            COLUMNS * 18 + 58, Math.max(26, (materials.size() + COLUMNS - 1) / COLUMNS * 18));
        this.inputs = new ArrayList<>(materials);
        this.outputs = List.of(kind.icon());
    }

    @Override
    public void addWidgets(final WidgetHolder widgets)
    {
        for (int i = 0; i < inputs.size(); i++)
        {
            widgets.addSlot(inputs.get(i), i % COLUMNS * 18, i / COLUMNS * 18);
        }
        final int x = COLUMNS * 18;
        widgets.addTexture(EmiTexture.EMPTY_ARROW, x + 4, 5);
        widgets.addSlot(outputs.get(0), x + 32, 0).large(true).recipeContext(this);
    }

    /** Вид списка: своя категория в EMI и свой значок-«результат». */
    public static final class Kind
    {
        private final String id;
        private final String iconItem;
        private EmiRecipeCategory category;

        private Kind(final String id, final String iconItem)
        {
            this.id = id;
            this.iconItem = iconItem;
        }

        public EmiRecipeCategory category()
        {
            if (category == null)
            {
                category = new EmiRecipeCategory(ResourceLocation.fromNamespaceAndPath(BlockUiEmi.MOD_ID, id), icon())
                {
                    @Override
                    public Component getName()
                    {
                        return Component.translatable("emi.category.colonyemi." + id);
                    }
                };
            }
            return category;
        }

        private EmiStack icon()
        {
            final var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("minecolonies", iconItem));
            return EmiStack.of(item == Items.AIR ? Items.CRAFTING_TABLE : item);
        }
    }
}
