package org.cyclops.integrateddynamics.core.inventory.container.slot;

import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import org.cyclops.cyclopscore.helper.IModHelpers;
import org.cyclops.cyclopscore.inventory.slot.SlotSingleItem;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.RegistryEntries;

/**
 * Slot for a variable item.
 * @author rubensworks
 */
public class SlotVariable extends SlotSingleItem {

    public static Identifier VARIABLE_EMPTY = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "slot/variable_empty");

    /**
     * Make a new instance.
     *
     * @param inventory The inventory this slot will be in.
     * @param index     The index of this slot.
     * @param x         X coordinate.
     * @param y         Y coordinate.
     */
    public SlotVariable(Container inventory, int index, int x, int y) {
        super(inventory, index, x, y, Section.CONTAINER, RegistryEntries.ITEM_VARIABLE.get());
        if (IModHelpers.get().getMinecraftHelpers().isClientSide()) {
            setBackground(SlotVariable.VARIABLE_EMPTY);
        }
    }
}
