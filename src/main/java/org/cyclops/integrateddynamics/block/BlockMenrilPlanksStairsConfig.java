package org.cyclops.integrateddynamics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.cyclops.cyclopscore.config.extendedconfig.BlockConfigCommon;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.RegistryEntries;

/**
 * Config for the Menril Wood Stairs.
 * @author rubensworks
 *
 */
public class BlockMenrilPlanksStairsConfig extends BlockConfigCommon<IntegratedDynamics> {

    public BlockMenrilPlanksStairsConfig() {
        super(
                IntegratedDynamics._instance,
                "menril_planks_stairs",
                (eConfig, properties) -> new StairBlock(RegistryEntries.BLOCK_MENRIL_PLANKS.get().defaultBlockState(), properties
                        .mapColor(MapColor.COLOR_CYAN)
                        .strength(2.0F)
                        .sound(BlockSoundSets.WOOD)) {
                    @Override
                    public int getIgniteOdds(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                        return 5;
                    }

                    @Override
                    public int getBurnOdds(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                        return 20;
                    }
                },
                getDefaultItemConstructor(IntegratedDynamics._instance)
        );
    }

}
