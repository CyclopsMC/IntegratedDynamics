package org.cyclops.integrateddynamics.core.recipe.type;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import org.cyclops.cyclopscore.helper.IModHelpers;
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
        return (IEnergyStorageCapacity) itemStack.getCapability(Capabilities.Energy.ITEM, ItemAccess.forStack(itemStack));
    }

    @Override
    protected long getCapacity(ItemStack input) {
        return getEnergyStorage(input).getCapacityAsInt();
    }

    @Override
    protected void setCapacity(ItemStack output, long capacity) {
        getEnergyStorage(output).setCapacity((int) capacity);
    }

    @Override
    protected boolean combineContents(List<ItemStack> inputs, ItemStack output) {
        int totalEnergy = 0;
        for (ItemStack input : inputs) {
            totalEnergy = IModHelpers.get().getBaseHelpers().addSafe(totalEnergy, getEnergyStorage(input).getAmountAsInt());
        }
        ((IEnergyStorageMutable) getEnergyStorage(output)).setEnergy(totalEnergy);
        return true;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return RegistryEntries.RECIPESERIALIZER_ENERGY_CONTAINER_COMBINATION.get();
    }

}
