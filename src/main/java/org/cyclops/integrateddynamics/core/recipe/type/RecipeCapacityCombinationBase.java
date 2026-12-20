package org.cyclops.integrateddynamics.core.recipe.type;

import com.google.common.collect.Lists;
import com.google.common.math.LongMath;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.cyclops.cyclopscore.helper.IModHelpers;

import java.util.List;
import java.util.OptionalLong;

/**
 * Base class for shapeless recipes that combine at least two items of the same kind,
 * such as {@link org.cyclops.integrateddynamics.block.BlockEnergyBattery} items,
 * into a single item of that kind with the summed capacity of all inputs.
 *
 * Subclasses define how the capacity of an item is read and written,
 * and can combine other contents, such as stored energy, in {@link #combineContents(List, ItemStack)}.
 *
 * @author rubensworks
 */
public abstract class RecipeCapacityCombinationBase extends CustomRecipe {

    private final Ingredient item;

    protected RecipeCapacityCombinationBase(Ingredient item) {
        super();
        this.item = item;
    }

    /**
     * @return The items that can be combined. The first item is used as output.
     */
    public Ingredient getItem() {
        return item;
    }

    /**
     * @return The maximum capacity of the output. Combinations that exceed this capacity have no output.
     */
    public abstract long getMaxCombinedCapacity();

    /**
     * @param level The level.
     * @param item An item that can be combined.
     * @return The highest maximum capacity of the combination recipes for the item,
     *         or empty if it has none or if the level is not a server level.
     */
    public static OptionalLong getMaxCombinedCapacity(Level level, ItemStack item) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return OptionalLong.empty();
        }
        return IModHelpers.get().getCraftingHelpers().findRecipes(serverLevel, RecipeType.CRAFTING).stream()
                .map(RecipeHolder::value)
                .filter(recipe -> recipe instanceof RecipeCapacityCombinationBase combination && combination.getItem().test(item))
                .mapToLong(recipe -> ((RecipeCapacityCombinationBase) recipe).getMaxCombinedCapacity())
                .max();
    }

    /**
     * @param input An input item with a count of one.
     * @return The capacity of the given item.
     */
    protected abstract long getCapacity(ItemStack input);

    /**
     * @param output The output item.
     * @param capacity The summed capacity of all inputs, which is never above {@link #getMaxCombinedCapacity()}.
     */
    protected abstract void setCapacity(ItemStack output, long capacity);

    /**
     * Combine the contents of the given inputs into the output, after the output's capacity was set.
     * This is called whenever the output is determined, so it must not have side effects outside the output.
     * @param inputs The input items, each with a count of one.
     * @param output The output item.
     * @return If the inputs can be combined, otherwise the recipe has no output.
     */
    protected boolean combineContents(List<ItemStack> inputs, ItemStack output) {
        return true;
    }

    @Override
    public boolean matches(CraftingInput grid, Level world) {
        return !assemble(grid).isEmpty();
    }

    protected ItemStack getResultItem() {
        return new ItemStack(this.item.items().findFirst().get());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput inventory) {
        NonNullList<ItemStack> aitemstack = NonNullList.withSize(inventory.size(), ItemStack.EMPTY);

        for (int i = 0; i < aitemstack.size(); ++i) {
            ItemStack itemstack = inventory.getItem(i);
            ItemStackTemplate remainder = itemstack.getItem().getCraftingRemainder(itemstack);
            aitemstack.set(i, remainder != null ? remainder.create() : ItemStack.EMPTY);
        }

        return aitemstack;
    }

    @Override
    public ItemStack assemble(CraftingInput grid) {
        List<ItemStack> inputs = Lists.newArrayList();
        long totalCapacity = 0;

        // Loop over the grid and sum the capacities, all items must be combinable
        for (int j = 0; j < grid.size(); j++) {
            ItemStack element = grid.getItem(j).copy().split(1);
            if (!element.isEmpty()) {
                if (this.item.test(element)) {
                    inputs.add(element);
                    totalCapacity = LongMath.saturatedAdd(totalCapacity, getCapacity(element));
                } else {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (inputs.size() < 2 || totalCapacity > getMaxCombinedCapacity()) {
            return ItemStack.EMPTY;
        }

        ItemStack output = getResultItem();
        setCapacity(output, totalCapacity);
        if (!combineContents(inputs, output)) {
            return ItemStack.EMPTY;
        }
        return output;
    }

}
