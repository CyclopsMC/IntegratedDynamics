package org.cyclops.integrateddynamics.client.gui.container;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.core.client.gui.container.ContainerScreenBatteryBase;
import org.cyclops.integrateddynamics.core.helper.Helpers;
import org.cyclops.integrateddynamics.core.helper.L10NValues;
import org.cyclops.integrateddynamics.inventory.container.ContainerEnergyBattery;

import java.util.Locale;

/**
 * Gui for the energy and network settings of an energy battery.
 * @author rubensworks
 */
public class ContainerScreenEnergyBattery extends ContainerScreenBatteryBase<ContainerEnergyBattery> {

    private static final int FIELD_PRIORITY_Y = 70;
    private static final int FIELD_CHANNEL_Y = 89;

    public ContainerScreenEnergyBattery(ContainerEnergyBattery container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.inventoryLabelX = ContainerEnergyBattery.INVENTORY_X;
        this.inventoryLabelY = ContainerEnergyBattery.INVENTORY_Y - 11;
    }

    @Override
    protected ResourceLocation constructGuiTexture() {
        return ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/energy_battery.png");
    }

    @Override
    protected int getBaseXSize() {
        return 176;
    }

    @Override
    protected int getBaseYSize() {
        return 204;
    }

    @Override
    protected int getFieldPriorityY() {
        return FIELD_PRIORITY_Y;
    }

    @Override
    protected int getFieldChannelY() {
        return FIELD_CHANNEL_Y;
    }

    @Override
    protected Component formatQuantity(long quantity) {
        return Component.literal(String.format(Locale.ROOT, "%,d ", quantity))
                .append(Component.translatable(L10NValues.GENERAL_ENERGY_UNIT));
    }

    @Override
    protected Component getQuantityText() {
        if (isInfinite()) {
            return super.getQuantityText();
        }
        return Helpers.getLocalizedEnergyLevel((int) getMenu().getUsed(), (int) getMenu().getCapacity());
    }

}
