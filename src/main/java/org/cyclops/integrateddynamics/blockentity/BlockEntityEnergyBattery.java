package org.cyclops.integrateddynamics.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.cyclopscore.helper.MinecraftHelpers;
import org.cyclops.cyclopscore.persist.nbt.NBTPersist;
import org.cyclops.integrateddynamics.Capabilities;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.network.INetworkElement;
import org.cyclops.integrateddynamics.api.network.INetworkElementProvider;
import org.cyclops.integrateddynamics.api.network.IPositionedAddonsNetwork;
import org.cyclops.integrateddynamics.block.BlockEnergyBatteryBase;
import org.cyclops.integrateddynamics.block.BlockEnergyBatteryConfig;
import org.cyclops.integrateddynamics.capability.energystorage.IEnergyStorageCapacity;
import org.cyclops.integrateddynamics.capability.networkelementprovider.NetworkElementProviderSingleton;
import org.cyclops.integrateddynamics.core.blockentity.BatteryAbsorbResult;
import org.cyclops.integrateddynamics.core.blockentity.BlockEntityCableConnectable;
import org.cyclops.integrateddynamics.core.helper.EnergyHelpers;
import org.cyclops.integrateddynamics.core.helper.NetworkHelpers;
import org.cyclops.integrateddynamics.core.item.ItemBlockEnergyContainer;
import org.cyclops.integrateddynamics.core.recipe.type.RecipeCapacityCombinationBase;
import org.cyclops.integrateddynamics.inventory.container.ContainerEnergyBattery;
import org.cyclops.integrateddynamics.network.EnergyBatteryNetworkElement;

import javax.annotation.Nullable;
import java.util.OptionalLong;
import java.util.function.Supplier;

/**
 * A part entity used to store variables.
 * Internally, this also acts as an expression cache
 * @author rubensworks
 */
public class BlockEntityEnergyBattery extends BlockEntityCableConnectable implements IEnergyStorageCapacity, MenuProvider {

    @NBTPersist
    private int energy;
    @NBTPersist(useDefaultValue = false)
    private int capacity = BlockEnergyBatteryConfig.capacity;
    @NBTPersist
    private int priority = 0;
    @NBTPersist(useDefaultValue = false)
    private int channel = IPositionedAddonsNetwork.DEFAULT_CHANNEL;

    public BlockEntityEnergyBattery(BlockPos blockPos, BlockState blockState) {
        super(RegistryEntries.BLOCK_ENTITY_ENERGY_BATTERY.get(), blockPos, blockState);
    }

    public static class CapabilityRegistrar extends BlockEntityCableConnectable.CapabilityRegistrar<BlockEntityEnergyBattery> {
        public CapabilityRegistrar(Supplier<BlockEntityType<? extends BlockEntityEnergyBattery>> blockEntityType) {
            super(blockEntityType);
        }

        @Override
        public void populate() {
            super.populate();

            add(
                    Capabilities.NetworkElementProvider.BLOCK,
                    (blockEntity, context) -> blockEntity.getNetworkElementProvider()
            );
            add(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    (blockEntity, context) -> blockEntity
            );
        }
    }

    @Override
    public INetworkElementProvider getNetworkElementProvider() {
        return new NetworkElementProviderSingleton() {
            @Override
            public INetworkElement createNetworkElement(Level world, BlockPos blockPos) {
                return createBatteryNetworkElement(world);
            }
        };
    }

    protected EnergyBatteryNetworkElement createBatteryNetworkElement(Level level) {
        return new EnergyBatteryNetworkElement(DimPos.of(level, getBlockPos()), priority, channel);
    }

    /**
     * @return The priority of this battery in the network, higher priorities are used first.
     */
    public int getPriority() {
        return priority;
    }

    /**
     * @return The energy channel on which this battery is available in the network.
     */
    public int getChannel() {
        return channel;
    }

    /**
     * Change the network settings of this battery, and move it to its new position in the network.
     * @param priority The new priority.
     * @param channel The new channel.
     */
    public void setPriorityAndChannel(int priority, int channel) {
        if (priority == this.priority && channel == this.channel) {
            return;
        }
        if (level != null && !level.isClientSide()) {
            // The element is created with the old settings, so that it leaves its old position
            EnergyBatteryNetworkElement element = createBatteryNetworkElement(level);
            NetworkHelpers.getNetwork(level, getBlockPos(), null)
                    .ifPresent(network -> network.setPriorityAndChannel(element, priority, channel));
        }
        this.priority = priority;
        this.channel = channel;
        setChanged();
    }

    /**
     * Absorb energy battery items of this type: their capacity and energy are added to this battery.
     * Absorbed items are removed from the given stack.
     * @param itemStack Energy battery items.
     * @return Why items remain in the stack, or {@link BatteryAbsorbResult#ABSORBED} if none remain.
     */
    public BatteryAbsorbResult absorb(ItemStack itemStack) {
        if (isCreative() || level == null || !(itemStack.getItem() instanceof ItemBlockEnergyContainer item)
                || item.get() != getBlockState().getBlock()) {
            return BatteryAbsorbResult.INVALID;
        }
        // The capability of a stack holds the energy of all its items
        IEnergyStorage itemEnergyStorage = itemStack.copyWithCount(1).getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
        if (itemEnergyStorage == null) {
            return BatteryAbsorbResult.INVALID;
        }
        OptionalLong maxCapacity = RecipeCapacityCombinationBase.getMaxCombinedCapacity(level, itemStack);
        if (maxCapacity.isEmpty()) {
            return BatteryAbsorbResult.DISABLED;
        }
        long max = Math.min(maxCapacity.getAsLong(), Integer.MAX_VALUE);
        long itemCapacity = itemEnergyStorage.getMaxEnergyStored();
        long count = itemCapacity <= 0 ? itemStack.getCount()
                : Math.min(itemStack.getCount(), Math.max(0, max - capacity) / itemCapacity);
        if (count == 0) {
            return BatteryAbsorbResult.MAX_CAPACITY;
        }
        // Absorbed items all have the same energy, since they are in one stack
        this.capacity = (int) Math.min(Integer.MAX_VALUE, capacity + count * itemCapacity);
        this.energy = (int) Math.min(this.capacity, energy + count * itemEnergyStorage.getEnergyStored());
        itemStack.shrink((int) count);
        setChanged();
        sendUpdate();
        return itemStack.isEmpty() ? BatteryAbsorbResult.ABSORBED : BatteryAbsorbResult.MAX_CAPACITY;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new ContainerEnergyBattery(id, playerInventory, this);
    }

    public boolean isCreative() {
        Block block = getBlockState().getBlock();
        return block instanceof BlockEnergyBatteryBase && ((BlockEnergyBatteryBase) block).isCreative();
    }

    public void setEnergyStored(int energy) {
        this.energy = energy;
    }

    @Override
    public int getEnergyStored() {
        if(isCreative()) return Integer.MAX_VALUE;
        return this.energy;
    }

    @Override
    public int getMaxEnergyStored() {
        if(isCreative()) return Integer.MAX_VALUE;
        return capacity;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    protected void setEnergy(int energy) {
        if(!isCreative()) {
            int lastEnergy = this.energy;
            if (lastEnergy != energy) {
                this.energy = energy;
                setChanged();
                sendUpdate();
            }
        }
    }

    @Override
    public int getUpdateBackoffTicks() {
        return 20;
    }

    @Override
    public void onUpdateReceived() {
        super.onUpdateReceived();
    }

    public static int getEnergyPerTick(int capacity) {
        return Math.max(capacity / BlockEnergyBatteryConfig.energyRateCapacityFraction, BlockEnergyBatteryConfig.minEnergyRate);
    }

    protected int getEnergyPerTick() {
        return getEnergyPerTick(getMaxEnergyStored());
    }

    @Override
    public int receiveEnergy(int energy, boolean simulate) {
        if(!isCreative()) {
            int stored = getEnergyStored();
            int energyReceived = Math.min(getMaxEnergyStored() - stored, energy);
            if(!simulate) {
                setEnergy(stored + energyReceived);
            }
            return energyReceived;
        }
        return 0;
    }

    @Override
    public int extractEnergy(int energy, boolean simulate) {
        if(isCreative()) return energy;
        energy = Math.max(0, Math.min(energy, getEnergyPerTick()));
        int stored = getEnergyStored();
        int newEnergy = Math.max(stored - energy, 0);;
        if(!simulate) {
            setEnergy(newEnergy);
        }
        return stored - newEnergy;
    }

    protected int addEnergy(int energy) {
        int filled = addEnergyFe(energy, false);
        extractEnergy(filled, false);
        return filled;
    }

    protected int addEnergyFe(int energy, boolean simulate) {
        return EnergyHelpers.fillNeigbours(getLevel(), getBlockPos(), energy, simulate);
    }

    @Override
    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public static class Ticker extends BlockEntityCableConnectable.Ticker<BlockEntityEnergyBattery> {
        @Override
        protected void update(Level level, BlockPos pos, BlockState blockState, BlockEntityEnergyBattery blockEntity) {
            super.update(level, pos, blockState, blockEntity);

            if (blockEntity.getEnergyStored() > 0 && level.hasNeighborSignal(pos)) {
                blockEntity.addEnergy(Math.min(blockEntity.getEnergyPerTick(), blockEntity.getEnergyStored()));
            }
        }

        @Override
        protected void onSendUpdate(Level level, BlockPos pos) {
            BlockState blockState = level.getBlockState(pos);
            level.sendBlockUpdated(pos, blockState, blockState,
                    MinecraftHelpers.BLOCK_NOTIFY | MinecraftHelpers.BLOCK_NOTIFY_CLIENT | MinecraftHelpers.BLOCK_NOTIFY_NO_RERENDER);
        }
    }
}
