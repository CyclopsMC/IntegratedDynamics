package org.cyclops.integrateddynamics.inventory.container;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.cyclops.cyclopscore.client.gui.ScreenFactorySafe;
import org.cyclops.cyclopscore.config.extendedconfig.GuiConfig;
import org.cyclops.cyclopscore.inventory.container.ContainerTypeData;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.client.gui.container.ContainerScreenEnergyBattery;

/**
 * Config for {@link ContainerEnergyBattery}.
 * @author rubensworks
 */
public class ContainerEnergyBatteryConfig extends GuiConfig<ContainerEnergyBattery> {

    public ContainerEnergyBatteryConfig() {
        super(IntegratedDynamics._instance,
                "energy_battery",
                eConfig -> new ContainerTypeData<>(ContainerEnergyBattery::new, FeatureFlags.VANILLA_SET));
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public <U extends Screen & MenuAccess<ContainerEnergyBattery>> MenuScreens.ScreenConstructor<ContainerEnergyBattery, U> getScreenFactory() {
        return new ScreenFactorySafe<>(ContainerScreenEnergyBattery::new);
    }

}
