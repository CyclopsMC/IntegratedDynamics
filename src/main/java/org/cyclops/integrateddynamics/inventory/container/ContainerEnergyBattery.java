package org.cyclops.integrateddynamics.inventory.container;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.block.BlockEnergyBatteryBase;
import org.cyclops.integrateddynamics.blockentity.BlockEntityEnergyBattery;
import org.cyclops.integrateddynamics.core.blockentity.BatteryAbsorbResult;
import org.cyclops.integrateddynamics.core.inventory.container.ContainerBatteryBase;
import org.cyclops.integrateddynamics.core.item.ItemBlockEnergyContainer;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Container for the energy and network settings of an energy battery,
 * with a slot that absorbs energy battery items into the battery.
 * @author rubensworks
 */
public class ContainerEnergyBattery extends ContainerBatteryBase {

    public static final int ABSORB_SLOT_X = 152;
    public static final int ABSORB_SLOT_Y = 46;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 124;

    private final Optional<BlockEntityEnergyBattery> battery;
    private final Supplier<Integer> variableEnergy;
    private final Supplier<Integer> variableCapacity;

    public ContainerEnergyBattery(int id, Inventory playerInventory, FriendlyByteBuf packetBuffer) {
        this(id, playerInventory, (RegistryFriendlyByteBuf) packetBuffer);
    }

    public ContainerEnergyBattery(int id, Inventory playerInventory, RegistryFriendlyByteBuf packetBuffer) {
        this(id, playerInventory, BuiltInRegistries.BLOCK.getValue(packetBuffer.readIdentifier()), Optional.empty());
    }

    public ContainerEnergyBattery(int id, Inventory playerInventory, BlockEntityEnergyBattery battery) {
        this(id, playerInventory, battery.getBlockState().getBlock(), Optional.of(battery));
    }

    protected ContainerEnergyBattery(int id, Inventory playerInventory, Block block, Optional<BlockEntityEnergyBattery> battery) {
        super(RegistryEntries.CONTAINER_ENERGY_BATTERY.get(), id, playerInventory, block, battery, ABSORB_SLOT_X, ABSORB_SLOT_Y);
        this.battery = battery;
        addPlayerInventory(playerInventory, INVENTORY_X, INVENTORY_Y);
        this.variableEnergy = registerSyncedVariable(Integer.class, () -> battery.map(BlockEntityEnergyBattery::getEnergyStored).orElse(0));
        this.variableCapacity = registerSyncedVariable(Integer.class, () -> battery.map(BlockEntityEnergyBattery::getMaxEnergyStored).orElse(0));
    }

    @Override
    public boolean isCreative() {
        return getBlock() instanceof BlockEnergyBatteryBase block && block.isCreative();
    }

    @Override
    protected boolean isAbsorbable(ItemStack itemStack) {
        return itemStack.getItem() instanceof ItemBlockEnergyContainer item && item.get() == getBlock();
    }

    @Override
    protected BatteryAbsorbResult absorb(ItemStack itemStack) {
        return battery.orElseThrow().absorb(itemStack);
    }

    @Override
    public long getCapacity() {
        Integer capacity = variableCapacity.get();
        return capacity == null ? 0 : capacity;
    }

    @Override
    public long getUsed() {
        Integer energy = variableEnergy.get();
        return energy == null ? 0 : energy;
    }

    @Override
    protected int getBatteryPriority() {
        return battery.orElseThrow().getPriority();
    }

    @Override
    protected int getBatteryChannel() {
        return battery.orElseThrow().getChannel();
    }

    @Override
    protected void setBatteryPriorityAndChannel(int priority, int channel) {
        battery.orElseThrow().setPriorityAndChannel(priority, channel);
    }

    @Override
    protected int getSizeInventory() {
        return 1;
    }

}
