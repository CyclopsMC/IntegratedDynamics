package org.cyclops.integrateddynamics.block;

import net.minecraft.world.level.block.sounds.BlockSoundSets;
import org.cyclops.cyclopscore.config.ConfigurablePropertyCommon;
import org.cyclops.cyclopscore.config.extendedconfig.BlockConfigCommon;
import org.cyclops.integrateddynamics.IntegratedDynamics;

/**
 * Config for {@link BlockMechanicalSqueezer}.
 * @author rubensworks
 */
public class BlockMechanicalSqueezerConfig extends BlockConfigCommon<IntegratedDynamics> {

    @ConfigurablePropertyCommon(category = "machine", comment = "The energy capacity of a mechanical squeezer.", minimalValue = 0)
    public static int capacity = 100000;

    @ConfigurablePropertyCommon(category = "machine", comment = "The energy consumption rate.", minimalValue = 0)
    public static int consumptionRate = 80;

    @ConfigurablePropertyCommon(category = "machine", comment = "How many mB per tick can be auto-ejected.", minimalValue = 0)
    public static int autoEjectFluidRate = 500;

    public BlockMechanicalSqueezerConfig() {
        super(
                IntegratedDynamics._instance,
                "mechanical_squeezer",
                (eConfig, properties) -> new BlockMechanicalSqueezer(properties
                        .strength(2.0F, 5.0F)
                        .sound(BlockSoundSets.METAL)),
                getDefaultItemConstructor(IntegratedDynamics._instance)
        );
    }
}
