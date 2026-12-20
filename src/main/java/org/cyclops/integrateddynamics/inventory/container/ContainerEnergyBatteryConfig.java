package org.cyclops.integrateddynamics.inventory.container;

import net.minecraft.world.flag.FeatureFlags;
import org.cyclops.cyclopscore.config.extendedconfig.GuiConfigCommon;
import org.cyclops.cyclopscore.config.extendedconfig.GuiConfigScreenFactoryProvider;
import org.cyclops.cyclopscore.inventory.container.ContainerTypeData;
import org.cyclops.integrateddynamics.IntegratedDynamics;

/**
 * Config for {@link ContainerEnergyBattery}.
 * @author rubensworks
 */
public class ContainerEnergyBatteryConfig extends GuiConfigCommon<ContainerEnergyBattery, IntegratedDynamics> {

    public ContainerEnergyBatteryConfig() {
        super(IntegratedDynamics._instance,
                "energy_battery",
                eConfig -> new ContainerTypeData<>(ContainerEnergyBattery::new, FeatureFlags.VANILLA_SET));
    }

    @Override
    public GuiConfigScreenFactoryProvider<ContainerEnergyBattery> getScreenFactoryProvider() {
        return new ContainerEnergyBatteryConfigScreenFactoryProvider();
    }

}
