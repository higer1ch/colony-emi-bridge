package com.higer1ch.colonyemi;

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
import net.minecraft.world.item.crafting.Recipe;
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
    public static final ResourceLocation CATEGORY_ID = new ResourceLocation(ColonyEmi.MOD_ID, "architects_cutter");

    private static EmiRecipeCategory category;

    /** Номер слота резака для каждого входа (по порядку компонентов блока; необязательные без текстуры пропущены). */
    private final List<Integer> slots;

    private DomumCutterRecipe(final ItemStack result, final List<EmiIngredient> inputs, final List<Integer> slots, final EmiStack cutter)
    {
        super(category(), new ResourceLocation(ColonyEmi.MOD_ID,
            "/cutter/" + BuiltInRegistries.ITEM.getKey(result.getItem()).getPath() + "/" + Integer.toHexString(result.hashCode())),
            inputs.size() * 18 + 58, 26);
        this.inputs = inputs;
        this.slots = slots;
        this.catalysts = List.of(cutter);
        this.outputs = List.of(EmiStack.of(result));
    }

    /** Номера слотов резака, в которые класть входы этого рецепта (в том же порядке, что и {@link #getInputs()}). */
    public List<Integer> getSlots()
    {
        return slots;
    }

    /** Предмет-результат (блок DO с текстурами). */
    public ItemStack getResult()
    {
        return outputs.get(0).getItemStack();
    }

    public static boolean isLoaded()
    {
        return net.minecraftforge.fml.ModList.get().isLoaded("domum_ornamentum");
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

    /** NBT-тег с текстурами блока DO в 1.20.1 (в 1.21 это компонент предмета). */
    public static final String TEXTURE_TAG = "textureData";

    /** Текстуры блока DO из предмета (пусто, если их нет). */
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

    /** Рецепт для предмета, или null, если это не блок DO (или он не делается в резаке). */
    public static DomumCutterRecipe forStack(final ItemStack stack)
    {
        if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof IMateriallyTexturedBlock doBlock)
            || !isCutterCraftable(stack))
        {
            return null;
        }
        final Map<ResourceLocation, Block> textures = DomumCutterRecipe.textures(stack).getTexturedComponents();

        final List<EmiIngredient> inputs = new ArrayList<>();
        final List<Integer> slots = new ArrayList<>();
        int slot = 0;
        for (final IMateriallyTexturedBlockComponent component : doBlock.getComponents())
        {
            final Block chosen = textures.get(component.getId());
            if (chosen != null && chosen.asItem() != Items.AIR)
            {
                inputs.add(EmiStack.of(chosen));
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
        return new DomumCutterRecipe(result, inputs, slots, cutter());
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
        for (final Recipe<?> holder : level.getRecipeManager().getRecipes())
        {
            if (holder instanceof ArchitectsCutterRecipe recipe && BuiltInRegistries.BLOCK.get(recipe.getBlockName()) == block)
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
