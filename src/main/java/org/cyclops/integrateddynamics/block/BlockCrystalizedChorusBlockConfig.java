package org.cyclops.integrateddynamics.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import org.cyclops.cyclopscore.config.extendedconfig.BlockConfig;
import org.cyclops.integrateddynamics.IntegratedDynamics;

/**
 * Config for the Crystalized Chorus block.
 * @author rubensworks
 *
 */
public class BlockCrystalizedChorusBlockConfig extends BlockConfig {

    public BlockCrystalizedChorusBlockConfig() {
        super(
                IntegratedDynamics._instance,
                "crystalized_chorus_block",
                eConfig -> new Block(Block.Properties.of()
                        .sound(SoundType.SNOW)
                        .strength(1.5F)
                        .mapColor(MapColor.COLOR_PINK)),
                getDefaultItemConstructor(IntegratedDynamics._instance)
        );
    }

}
