package org.cyclops.integrateddynamics.core.recipe.type;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.cyclops.cyclopscore.helper.Helpers;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.capability.energystorage.IEnergyStorageCapacity;
import org.cyclops.integrateddynamics.capability.energystorage.IEnergyStorageMutable;

import java.util.List;

/**
 * Recipe for combining energy batteries in a shapeless manner.
 * @author rubensworks
 */
public class RecipeEnergyContainerCombination extends RecipeCapacityCombinationBase {

    private final int maxCapacity;

    public RecipeEnergyContainerCombination(Ingredient batteryItem, int maxCapacity) {
        super(batteryItem);
        this.maxCapacity = maxCapacity;
    }

    public Ingredient getBatteryItem() {
        return getItem();
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    @Override
    public long getMaxCombinedCapacity() {
        return maxCapacity;
    }

    protected IEnergyStorageCapacity getEnergyStorage(ItemStack itemStack) {
        return (IEnergyStorageCapacity) itemStack.getCapability(Capabilities.EnergyStorage.ITEM);
    }

    @Override
    protected long getCapacity(ItemStack input) {
        return getEnergyStorage(input).getMaxEnergyStored();
    }

    @Override
    protected void setCapacity(ItemStack output, long capacity) {
        getEnergyStorage(output).setCapacity((int) capacity);
    }

    @Override
    protected boolean combineContents(List<ItemStack> inputs, ItemStack output) {
        int totalEnergy = 0;
        for (ItemStack input : inputs) {
            totalEnergy = Helpers.addSafe(totalEnergy, getEnergyStorage(input).getEnergyStored());
        }
        ((IEnergyStorageMutable) getEnergyStorage(output)).setEnergy(totalEnergy);
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RegistryEntries.RECIPESERIALIZER_ENERGY_CONTAINER_COMBINATION.get();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 9;
    }

}
