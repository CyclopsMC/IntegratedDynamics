package org.cyclops.integrateddynamics.inventory.container;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import org.cyclops.cyclopscore.client.gui.ScreenFactorySafe;
import org.cyclops.cyclopscore.config.extendedconfig.GuiConfigScreenFactoryProvider;
import org.cyclops.integrateddynamics.client.gui.container.ContainerScreenEnergyBattery;

/**
 * @author rubensworks
 */
public class ContainerEnergyBatteryConfigScreenFactoryProvider extends GuiConfigScreenFactoryProvider<ContainerEnergyBattery> {
    @Override
    public <U extends Screen & MenuAccess<ContainerEnergyBattery>> MenuScreens.ScreenConstructor<ContainerEnergyBattery, U> getScreenFactory() {
        return new ScreenFactorySafe<>(ContainerScreenEnergyBattery::new);
    }
}
