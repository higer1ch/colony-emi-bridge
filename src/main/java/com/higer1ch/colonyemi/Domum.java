package com.higer1ch.colonyemi;

import com.ldtteam.domumornamentum.block.IMateriallyTexturedBlock;
import com.ldtteam.domumornamentum.client.model.data.MaterialTextureData;
import com.ldtteam.domumornamentum.recipe.architectscutter.ArchitectsCutterRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Блоки Domum Ornamentum: что это за блок и делается ли он в резаке. Без EMI и JEI — нужен обоим. */
public final class Domum
{
    private Domum() {}

    public static boolean isLoaded()
    {
        return net.minecraftforge.fml.ModList.get().isLoaded("domum_ornamentum");
    }

    /** NBT-тег с текстурами блока DO (в 1.20.1 текстуры хранятся в NBT предмета, а не в компонентах). */
    private static final String TEXTURE_TAG = "textureData";

    /** Текстуры (материалы) блока DO; без текстур — пустые. */
    public static MaterialTextureData textures(final ItemStack stack)
    {
        final net.minecraft.nbt.CompoundTag tag = stack.getTagElement(TEXTURE_TAG);
        return tag == null ? MaterialTextureData.EMPTY : MaterialTextureData.deserializeFromNBT(tag);
    }

    public static boolean isDomumBlock(final ItemStack stack)
    {
        return stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof IMateriallyTexturedBlock;
    }

    /**
     * Делается ли этот блок в резаке: есть ли для него рецепт резака (ArchitectsCutterRecipe) среди рецептов
     * мира — их же смотрит сам резак. Не все блоки DO с текстурами режутся в нём (например, полки).
     */
    public static boolean isCutterCraftable(final ItemStack stack)
    {
        if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof IMateriallyTexturedBlock))
        {
            return false;
        }
        final var level = Minecraft.getInstance().level;
        if (level == null)
        {
            return true; // не в мире — не отсекаем
        }
        final var manager = level.getRecipeManager();
        if (cutterBlocksFrom != manager)
        {
            // Рецепты меняются при входе в мир и /reload — пересчитываем для нового набора
            final java.util.Set<Block> blocks = new java.util.HashSet<>();
            for (final Recipe<?> holder : manager.getRecipes())
            {
                if (holder instanceof ArchitectsCutterRecipe recipe)
                {
                    blocks.add(BuiltInRegistries.BLOCK.get(recipe.getBlockName()));
                }
            }
            cutterBlocks = blocks;
            cutterBlocksFrom = manager;
        }
        return cutterBlocks.isEmpty() || cutterBlocks.contains(blockItem.getBlock());
    }

    private static java.util.Set<Block> cutterBlocks = java.util.Set.of();
    private static Object cutterBlocksFrom;
}
