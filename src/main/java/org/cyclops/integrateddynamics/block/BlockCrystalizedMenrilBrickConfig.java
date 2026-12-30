package org.cyclops.integrateddynamics.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import org.cyclops.cyclopscore.config.extendedconfig.BlockConfig;
import org.cyclops.integrateddynamics.IntegratedDynamics;

/**
 * Config for the Crystalized Menril block.
 * @author rubensworks
 *
 */
public class BlockCrystalizedMenrilBrickConfig extends BlockConfig {

    public BlockCrystalizedMenrilBrickConfig() {
        super(
                IntegratedDynamics._instance,
                "crystalized_menril_brick",
                eConfig -> new Block(Block.Properties.of()
                        .sound(SoundType.SNOW)
                        .strength(1.5F)
                        .mapColor(MapColor.COLOR_CYAN)),
                getDefaultItemConstructor(IntegratedDynamics._instance)
        );
    }

}
