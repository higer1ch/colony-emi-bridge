package com.higer1ch.blockuiemi;

import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlock;
import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlockComponent;
import com.ldtteam.domumornamentum.block.ModBlocks;
import com.ldtteam.domumornamentum.client.model.data.MaterialTextureData;
import com.ldtteam.domumornamentum.recipe.architectscutter.ArchitectsCutterRecipe;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Рецепт Architect's Cutter для одного блока Domum Ornamentum — со своими текстурами.
 * <p>
 * Сам DO показывает такие рецепты только в JEI, а вариантов текстур бесконечно много, поэтому заранее их
 * в EMI не зарегистрировать. Собираем рецепт в момент нажатия R: какие блоки в какие слоты резака класть,
 * чтобы получить именно этот предмет.
 * <p>
 * Класс трогает классы DO — вызывать только если DO установлен ({@link #isLoaded()}).
 */
public final class DomumCutterRecipe extends BasicEmiRecipe
{
    public static final ResourceLocation CATEGORY_ID = ResourceLocation.fromNamespaceAndPath(BlockUiEmi.MOD_ID, "architects_cutter");

    private static EmiRecipeCategory category;

    private DomumCutterRecipe(final ItemStack result, final List<EmiIngredient> inputs, final EmiStack cutter)
    {
        super(category(), ResourceLocation.fromNamespaceAndPath(BlockUiEmi.MOD_ID,
            "/cutter/" + BuiltInRegistries.ITEM.getKey(result.getItem()).getPath() + "/" + Integer.toHexString(result.hashCode())),
            inputs.size() * 18 + 58, 26);
        this.inputs = inputs;
        this.catalysts = List.of(cutter);
        this.outputs = List.of(EmiStack.of(result));
    }

    public static boolean isLoaded()
    {
        return net.neoforged.fml.ModList.get().isLoaded("domum_ornamentum");
    }

    public static EmiRecipeCategory category()
    {
        if (category == null)
        {
            final EmiStack icon = EmiStack.of(ModBlocks.getInstance().getArchitectsCutter());
            category = new EmiRecipeCategory(CATEGORY_ID, icon)
            {
                @Override
                public Component getName()
                {
                    return Component.translatable("emi.category.colonyemi.architects_cutter");
                }
            };
        }
        return category;
    }

    public static EmiStack cutter()
    {
        return EmiStack.of(ModBlocks.getInstance().getArchitectsCutter());
    }

    public static boolean isDomumBlock(final ItemStack stack)
    {
        return stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof IMateriallyTexturedBlock;
    }

    /** Рецепт для предмета, или null, если это не блок DO. */
    public static DomumCutterRecipe forStack(final ItemStack stack)
    {
        if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof IMateriallyTexturedBlock doBlock))
        {
            return null;
        }
        final Map<ResourceLocation, Block> textures = MaterialTextureData.readFromItemStack(stack).getTexturedComponents();

        final List<EmiIngredient> inputs = new ArrayList<>();
        for (final IMateriallyTexturedBlockComponent component : doBlock.getComponents())
        {
            final Block chosen = textures.get(component.getId());
            if (chosen != null && chosen.asItem() != Items.AIR)
            {
                inputs.add(EmiStack.of(chosen));
            }
            else if (!component.isOptional())
            {
                // Текстура не выбрана — подойдёт любой блок из разрешённых для этого слота
                inputs.add(anyOf(component));
            }
        }
        if (inputs.isEmpty())
        {
            return null;
        }

        final ItemStack result = stack.copy();
        result.setCount(cutterCount(blockItem.getBlock()));
        return new DomumCutterRecipe(result, inputs, cutter());
    }

    private static EmiIngredient anyOf(final IMateriallyTexturedBlockComponent component)
    {
        final List<EmiStack> options = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTag(component.getValidSkins()).ifPresent(tag -> {
            for (final Holder<Block> holder : tag)
            {
                if (holder.value().asItem() != Items.AIR)
                {
                    options.add(EmiStack.of(holder.value()));
                }
            }
        });
        if (options.isEmpty())
        {
            return EmiStack.of(component.getDefault());
        }
        return EmiIngredient.of(options);
    }

    /** Сколько штук даёт резак за раз — берём из рецептов DO, по умолчанию 1. */
    private static int cutterCount(final Block block)
    {
        final var level = Minecraft.getInstance().level;
        if (level == null)
        {
            return 1;
        }
        for (final RecipeHolder<?> holder : level.getRecipeManager().getRecipes())
        {
            if (holder.value() instanceof ArchitectsCutterRecipe recipe && recipe.getBlock() == block)
            {
                return Math.max(1, recipe.getCount());
            }
        }
        return 1;
    }

    @Override
    public boolean supportsRecipeTree()
    {
        return false;
    }

    @Override
    public void addWidgets(final WidgetHolder widgets)
    {
        int x = 0;
        for (final EmiIngredient input : inputs)
        {
            widgets.addSlot(input, x, 4);
            x += 18;
        }
        widgets.addTexture(EmiTexture.EMPTY_ARROW, x + 4, 5);
        widgets.addSlot(outputs.get(0), x + 32, 0).large(true).recipeContext(this);
    }
}
