package org.cyclops.integrateddynamics.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import org.cyclops.cyclopscore.config.extendedconfig.BlockClientConfig;
import org.cyclops.cyclopscore.config.extendedconfig.BlockConfigCommon;
import org.cyclops.integrateddynamics.IntegratedDynamics;

/**
 * Config for the Menril Leaves.
 * @author rubensworks
 *
 */
public class BlockMenrilLeavesConfig extends BlockConfigCommon<IntegratedDynamics> {

    public BlockMenrilLeavesConfig() {
        super(
                IntegratedDynamics._instance,
                "menril_leaves",
                (eConfig, properties) -> new TintedParticleLeavesBlock(0.1F, properties
                        .replaceable()
                        .strength(0.2F)
                        .randomTicks()
                        .sound(BlockSoundSets.GRASS)
                        .noOcclusion()) {
                    @Override
                    public int getIgniteOdds(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                        return 5;
                    }

                    @Override
                    public int getBurnOdds(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                        return 20;
                    }
                },
                getDefaultItemConstructor(IntegratedDynamics._instance,
                        properties -> properties.compostable(ContextIntProviders.COMPOSTABLE_LOW))
        );
    }


    @Override
    public BlockClientConfig<IntegratedDynamics> constructBlockClientConfig() {
        return new BlockMenrilLeavesClientConfig(this);
    }

}
