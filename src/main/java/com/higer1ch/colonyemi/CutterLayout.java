package com.higer1ch.colonyemi;

import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlock;
import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlockComponent;
import com.ldtteam.domumornamentum.client.model.data.MaterialTextureData;
import com.ldtteam.domumornamentum.recipe.architectscutter.ArchitectsCutterRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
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
 * Как разложить блок Domum Ornamentum по Architect's Cutter: что получится (форма блока), какие блоки-материалы
 * класть и в какие слоты резака. Без EMI и JEI — этим пользуются и «+» в EMI, и «+» в JEI, и панель «Нужно колонии».
 *
 * @param result что получится (блок DO; сколько штук даёт резак за раз)
 * @param inputs для каждого входа — подходящие блоки (один, если материал выбран, или все разрешённые)
 * @param slots  номер слота резака для каждого входа (по порядку компонентов блока)
 */
public record CutterLayout(ItemStack result, List<List<ItemStack>> inputs, List<Integer> slots)
{
    /** Раскладка для блока DO с текстурами (или null, если это не блок резака). */
    public static CutterLayout forStack(final ItemStack stack)
    {
        if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof IMateriallyTexturedBlock doBlock)
            || !Domum.isCutterCraftable(stack))
        {
            return null;
        }
        final Map<ResourceLocation, Block> textures = MaterialTextureData.readFromItemStack(stack).getTexturedComponents();

        final List<List<ItemStack>> inputs = new ArrayList<>();
        final List<Integer> slots = new ArrayList<>();
        int slot = 0;
        for (final IMateriallyTexturedBlockComponent component : doBlock.getComponents())
        {
            final Block chosen = textures.get(component.getId());
            if (chosen != null && chosen.asItem() != Items.AIR)
            {
                inputs.add(List.of(new ItemStack(chosen)));
                slots.add(slot);
            }
            else if (!component.isOptional())
            {
                // Текстура не выбрана — подойдёт любой блок из разрешённых для этого слота
                inputs.add(anyOf(component));
                slots.add(slot);
            }
            slot++;
        }
        if (inputs.isEmpty())
        {
            return null;
        }
        final ItemStack result = stack.copy();
        result.setCount(cutterCount(blockItem.getBlock()));
        return new CutterLayout(result, inputs, slots);
    }

    /** Все блоки, разрешённые для этого компонента (или блок по умолчанию). */
    public static List<ItemStack> anyOf(final IMateriallyTexturedBlockComponent component)
    {
        final List<ItemStack> options = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTag(component.getValidSkins()).ifPresent(tag -> {
            for (final Holder<Block> holder : tag)
            {
                if (holder.value().asItem() != Items.AIR)
                {
                    options.add(new ItemStack(holder.value()));
                }
            }
        });
        return options.isEmpty() ? List.of(new ItemStack(component.getDefault())) : options;
    }

    /** Сколько штук даёт резак за раз — берём из рецептов DO, по умолчанию 1. */
    public static int cutterCount(final Block block)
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
}
