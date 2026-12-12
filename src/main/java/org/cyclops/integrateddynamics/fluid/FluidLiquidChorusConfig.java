package org.cyclops.integrateddynamics.fluid;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.SoundActions;
import org.cyclops.cyclopscore.config.extendedconfig.FluidConfigNeoForge;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.RegistryEntries;

/**
 * Config for Liquid Chorus.
 * @author rubensworks
 *
 */
public class FluidLiquidChorusConfig extends FluidConfigNeoForge {

    public FluidLiquidChorusConfig() {
        super(
                IntegratedDynamics._instance,
                "liquid_chorus",
                fluidConfig -> createDefaultFluid(properties -> properties
                                .bucketItem(RegistryEntries.ITEM_BUCKET_LIQUID_CHORUS.key())
                                .soundEvent(SoundEvents.BUCKET_FILL)
                                .rarity(Rarity.EPIC)
                                .supportsBoating(true)
                                .canHydrate(true)
                                .drag(0.5F)
                                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                                .descriptionId("block.integrateddynamics.block_liquid_chorus"),
                        RegistryEntries.BLOCK_FLUID_LIQUID_CHORUS::get)
        );
    }

}
