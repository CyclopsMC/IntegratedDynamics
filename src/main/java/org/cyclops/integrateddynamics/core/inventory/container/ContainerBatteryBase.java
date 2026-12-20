package org.cyclops.integrateddynamics.core.inventory.container;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.cyclops.cyclopscore.helper.ValueNotifierHelpers;
import org.cyclops.cyclopscore.inventory.container.ContainerExtended;
import org.cyclops.integrateddynamics.core.blockentity.BatteryAbsorbResult;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Base container for batteries, with their priority and channel in the network,
 * and a slot that absorbs battery items into the battery.
 *
 * The block entity is only present on the server.
 *
 * @author rubensworks
 */
public abstract class ContainerBatteryBase extends ContainerExtended {

    private final Block block;
    private final Optional<? extends BlockEntity> blockEntity;
    private final SimpleContainer absorbInventory = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            if (blockEntity.isPresent()) {
                absorbSlotItem();
            }
        }
    };
    private final Slot absorbSlot;
    private final int priorityValueId;
    private final int channelValueId;
    private final Supplier<Integer> variableAbsorbResult;
    @Nullable
    private BatteryAbsorbResult absorbResult;
    private boolean absorbing;

    protected ContainerBatteryBase(@Nullable MenuType<?> type, int id, Inventory playerInventory, Block block,
                                   Optional<? extends BlockEntity> blockEntity, int absorbSlotX, int absorbSlotY) {
        super(type, id, playerInventory);
        this.block = block;
        this.blockEntity = blockEntity;
        this.absorbSlot = addSlot(new SlotAbsorb(absorbInventory, absorbSlotX, absorbSlotY));
        this.priorityValueId = getNextValueId();
        this.channelValueId = getNextValueId();
        this.variableAbsorbResult = registerSyncedVariable(Integer.class, () -> absorbResult == null ? -1 : absorbResult.ordinal());
    }

    public Block getBlock() {
        return block;
    }

    /**
     * @return If the battery is creative, which can not absorb other batteries.
     */
    public abstract boolean isCreative();

    /**
     * @param itemStack An item.
     * @return If the item is a battery that this battery can absorb.
     */
    protected abstract boolean isAbsorbable(ItemStack itemStack);

    /**
     * Absorb battery items into the battery, and remove the absorbed items from the stack.
     * Only called on the server.
     * @param itemStack Battery items.
     * @return Why items remain in the stack, or {@link BatteryAbsorbResult#ABSORBED} if none remain.
     */
    protected abstract BatteryAbsorbResult absorb(ItemStack itemStack);

    /**
     * Called on the server after all items in the absorb slot were absorbed.
     */
    protected void onAbsorbed() {

    }

    /**
     * @return The capacity of the battery, as synced to the client.
     */
    public abstract long getCapacity();

    /**
     * @return The used capacity of the battery, as synced to the client.
     */
    public abstract long getUsed();

    /**
     * @return The current priority of the battery, only called on the server.
     */
    protected abstract int getBatteryPriority();

    /**
     * @return The current channel of the battery, only called on the server.
     */
    protected abstract int getBatteryChannel();

    /**
     * Change the priority and channel of the battery, only called on the server.
     * @param priority The new priority.
     * @param channel The new channel.
     */
    protected abstract void setBatteryPriorityAndChannel(int priority, int channel);

    // Items are absorbed as soon as they are put in the slot, and stay there if they can not be absorbed
    protected void absorbSlotItem() {
        if (absorbing) {
            return;
        }
        absorbing = true;
        try {
            ItemStack itemStack = absorbInventory.getItem(0);
            BatteryAbsorbResult result = itemStack.isEmpty() ? null : absorb(itemStack);
            if (result == BatteryAbsorbResult.ABSORBED) {
                onAbsorbed();
            }
            if (itemStack.isEmpty()) {
                absorbInventory.setItem(0, ItemStack.EMPTY);
                result = null;
            }
            absorbResult = result;
        } finally {
            absorbing = false;
        }
    }

    public Slot getAbsorbSlot() {
        return absorbSlot;
    }

    /**
     * @return Why the item in the absorb slot was not absorbed, or null if the slot is empty.
     */
    @Nullable
    public BatteryAbsorbResult getAbsorbResult() {
        Integer ordinal = variableAbsorbResult.get();
        BatteryAbsorbResult[] values = BatteryAbsorbResult.values();
        return ordinal == null || ordinal < 0 || ordinal >= values.length ? null : values[ordinal];
    }

    public int getPriorityValueId() {
        return priorityValueId;
    }

    public int getChannelValueId() {
        return channelValueId;
    }

    public int getPriority() {
        return ValueNotifierHelpers.getValueInt(this, priorityValueId);
    }

    public int getChannel() {
        return ValueNotifierHelpers.getValueInt(this, channelValueId);
    }

    @Override
    protected void initializeValues() {
        if (blockEntity.isPresent()) {
            ValueNotifierHelpers.setValue(this, priorityValueId, getBatteryPriority());
            ValueNotifierHelpers.setValue(this, channelValueId, getBatteryChannel());
        }
    }

    @Override
    public void onUpdate(int valueId, CompoundTag value) {
        super.onUpdate(valueId, value);
        if (blockEntity.isPresent() && (valueId == priorityValueId || valueId == channelValueId)) {
            setBatteryPriorityAndChannel(getPriority(), getChannel());
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity.map(b -> Container.stillValidBlockEntity(b, player)).orElse(true);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (blockEntity.isPresent()) {
            clearContainer(player, absorbInventory);
        }
    }

    /**
     * Slot for battery items that can be absorbed, which creative batteries do not have.
     */
    protected class SlotAbsorb extends Slot {

        public SlotAbsorb(Container container, int x, int y) {
            super(container, 0, x, y, Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack itemStack) {
            return isActive() && isAbsorbable(itemStack);
        }

        @Override
        public boolean isActive() {
            return !isCreative();
        }
    }

}
