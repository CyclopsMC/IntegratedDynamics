package org.cyclops.integrateddynamics.fluid;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.SoundActions;
import org.cyclops.cyclopscore.config.extendedconfig.FluidConfigNeoForge;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.RegistryEntries;

/**
 * Config for Menril Resin.
 * @author rubensworks
 *
 */
public class FluidMenrilResinConfig extends FluidConfigNeoForge {

    public FluidMenrilResinConfig() {
        super(
                IntegratedDynamics._instance,
                "menril_resin",
                fluidConfig -> createDefaultFluid(properties -> properties
                                .bucketItem(RegistryEntries.ITEM_BUCKET_MENRIL_RESIN.key())
                                .soundEvent(SoundEvents.BUCKET_FILL)
                                .rarity(Rarity.RARE)
                                .supportsBoating(true)
                                .canHydrate(true)
                                .drag(0.5F)
                                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                                .descriptionId("block.integrateddynamics.block_menril_resin"),
                        RegistryEntries.BLOCK_FLUID_MENRIL_RESIN::get)
        );
    }
}
