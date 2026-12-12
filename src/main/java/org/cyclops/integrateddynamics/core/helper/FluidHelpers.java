package org.cyclops.integrateddynamics.core.helper;

import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.datamaps.builtin.FluidTemperature;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/**
 * Helpers for fluids.
 * @author rubensworks
 */
public class FluidHelpers {

    /**
     * @param fluid A fluid.
     * @return The temperature of the fluid in Kelvin, defaulting to that of water.
     */
    public static int getTemperature(Fluid fluid) {
        FluidTemperature temperature = fluid.builtInRegistryHolder().getData(NeoForgeDataMaps.FLUID_TEMPERATURES);
        return temperature != null ? temperature.kelvin() : FluidTemperature.WATER_TEMPERATURE;
    }

}
